package com.hp.thedeepvoidbugfix.mixin.network;

import com.hp.thedeepvoidbugfix.config.TdvBugFixConfig;
import com.hp.thedeepvoidbugfix.helper.TdvBackpackHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraftforge.network.NetworkEvent;
import net.sombrius.thedeepvoid.init.TheDeepVoidModItems;
import net.sombrius.thedeepvoid.network.NecrosedSkinBackpackGUIButtonMessage;
import net.sombrius.thedeepvoid.world.inventory.NecrosedSkinBackpackGUIMenu;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.function.Supplier;

/**
 * 修复 MCR-05 与 MCR-43：
 * 1. NecrosedSkinBackpackGUIButtonMessage 服务端严格校验发送者存活、非旁观、
 *    当前打开的容器确为有效的 NecrosedSkinBackpackGUIMenu 且手持背包，堵死远程白嫖随身工作台；
 * 2. 将工作台界面标题由服务端预翻译 .getString() 修正为 Component.translatable("container.crafting")。
 */
@Mixin(value = NecrosedSkinBackpackGUIButtonMessage.class, remap = false)
public abstract class NecrosedSkinBackpackGUIButtonMessageMixin {

    @Inject(method = "handler", at = @At("HEAD"), cancellable = true)
    private static void tdvbugfix$guardPacketDirectionAndSender(
            NecrosedSkinBackpackGUIButtonMessage message,
            Supplier<NetworkEvent.Context> contextSupplier,
            CallbackInfo ci) {
        if (!TdvBugFixConfig.isContainerAndPacketFixesEnabled()) {
            return;
        }
        NetworkEvent.Context context = contextSupplier.get();
        if (!context.getDirection().getReceptionSide().isServer()) {
            context.setPacketHandled(true);
            ci.cancel();
            return;
        }
        ServerPlayer sender = context.getSender();
        if (sender == null || !sender.isAlive() || sender.isSpectator()) {
            context.setPacketHandled(true);
            ci.cancel();
        }
    }

    @Inject(method = "handleButtonAction", at = @At("HEAD"), cancellable = true)
    private static void tdvbugfix$strictBackpackCraftingButton(
            Player entity,
            int buttonID,
            int x,
            int y,
            int z,
            CallbackInfo ci) {
        if (!TdvBugFixConfig.isContainerAndPacketFixesEnabled()) {
            return;
        }
        ci.cancel();
        if (!(entity instanceof ServerPlayer player) || !player.isAlive() || player.isSpectator()) {
            return;
        }
        if (buttonID != 0) {
            return;
        }
        if (!(player.containerMenu instanceof NecrosedSkinBackpackGUIMenu menu) || !menu.stillValid(player)) {
            return;
        }
        boolean holdingBackpack = player.getMainHandItem().is(TheDeepVoidModItems.NECROSED_SKIN_BACKPACK.get())
                || player.getOffhandItem().is(TheDeepVoidModItems.NECROSED_SKIN_BACKPACK.get());
        if (!holdingBackpack) {
            return;
        }
        Component title = TdvBugFixConfig.isHardcodedLocalizationEnabled()
                ? Component.translatable("container.crafting")
                : Component.literal("Crafting");
        player.openMenu(new SimpleMenuProvider(
                (id, inv, p) -> TdvBackpackHelper.createPortableCraftingMenu(
                        id, inv, ContainerLevelAccess.create(player.level(), player.blockPosition())),
                title
        ));
    }
}
