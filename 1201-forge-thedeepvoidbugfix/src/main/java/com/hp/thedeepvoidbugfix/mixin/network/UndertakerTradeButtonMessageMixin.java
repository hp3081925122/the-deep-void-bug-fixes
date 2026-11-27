package com.hp.thedeepvoidbugfix.mixin.network;

import com.hp.thedeepvoidbugfix.config.TdvBugFixConfig;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.network.NetworkEvent;
import net.sombrius.thedeepvoid.network.UndertakerTradeGuiButtonMessage;
import net.sombrius.thedeepvoid.world.inventory.UndertakerTradeGuiMenu;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.Map;
import java.util.function.Supplier;

/**
 * 修复 MCR-05 与 B11-P0-04：UndertakerTradeGuiButtonMessage 强制校验服务端方向、
 * 发送者存活非旁观、containerMenu 确为有效的 UndertakerTradeGuiMenu，并在服务端记录权威选中交易索引。
 */
@Mixin(value = UndertakerTradeGuiButtonMessage.class, remap = false)
public abstract class UndertakerTradeButtonMessageMixin {

    @Unique
    private static final int[] TDV_GOODS_SLOTS = {2, 3, 4, 5, 10, 12};

    @Inject(method = "handler", at = @At("HEAD"), cancellable = true)
    private static void tdvbugfix$guardButtonPacket(
            UndertakerTradeGuiButtonMessage message,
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
    private static void tdvbugfix$strictUndertakerButtonAction(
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
        if (!(player.containerMenu instanceof UndertakerTradeGuiMenu menu) || !menu.stillValid(player)) {
            return;
        }
        if (buttonID < 0 || buttonID >= TDV_GOODS_SLOTS.length) {
            return;
        }
        Map<Integer, Slot> slots = menu.get();
        Slot outSlot = slots.get(1);
        Slot goodsSlot = slots.get(TDV_GOODS_SLOTS[buttonID]);
        if (outSlot == null || goodsSlot == null) {
            return;
        }
        ItemStack goods = goodsSlot.getItem();
        if (goods.isEmpty()) {
            outSlot.set(ItemStack.EMPTY);
            player.getPersistentData().putInt("tdvbugfix_undertaker_trade_idx", -1);
        } else {
            outSlot.set(goods.copy());
            player.getPersistentData().putInt("tdvbugfix_undertaker_trade_idx", buttonID);
        }
        menu.broadcastChanges();
    }
}
