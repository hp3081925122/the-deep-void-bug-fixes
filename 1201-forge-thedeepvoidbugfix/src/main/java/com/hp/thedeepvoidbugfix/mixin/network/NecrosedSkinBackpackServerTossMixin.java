package com.hp.thedeepvoidbugfix.mixin.network;

import com.hp.thedeepvoidbugfix.config.TdvBugFixConfig;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.common.ForgeHooks;
import net.sombrius.thedeepvoid.init.TheDeepVoidModItems;
import net.sombrius.thedeepvoid.world.inventory.NecrosedSkinBackpackGUIMenu;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * 修复 MCR-06：原 NecrosedSkinBackpackInventoryCapability 错标 Dist.CLIENT 导致服务端丢弃背包不关闭 GUI；
 * 在 ForgeHooks#onPlayerTossEvent 服务端丢出坏死皮背包时立即同步关闭玩家已打开的背包容器。
 */
@Mixin(value = ForgeHooks.class, remap = false)
public abstract class NecrosedSkinBackpackServerTossMixin {

    @Inject(method = "onPlayerTossEvent", at = @At("HEAD"))
    private static void tdvbugfix$closeBackpackMenuOnServerToss(
            Player player,
            ItemStack item,
            boolean includeName,
            CallbackInfoReturnable<ItemEntity> cir) {
        if (!TdvBugFixConfig.isContainerAndPacketFixesEnabled()) {
            return;
        }
        if (player instanceof ServerPlayer serverPlayer
                && item != null
                && !item.isEmpty()
                && item.is(TheDeepVoidModItems.NECROSED_SKIN_BACKPACK.get())
                && serverPlayer.containerMenu instanceof NecrosedSkinBackpackGUIMenu) {
            serverPlayer.closeContainer();
        }
    }
}
