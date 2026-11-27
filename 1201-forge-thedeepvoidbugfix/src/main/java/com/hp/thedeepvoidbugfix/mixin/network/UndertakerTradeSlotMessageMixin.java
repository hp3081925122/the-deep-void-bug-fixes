package com.hp.thedeepvoidbugfix.mixin.network;

import com.hp.thedeepvoidbugfix.config.TdvBugFixConfig;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.network.NetworkEvent;
import net.sombrius.thedeepvoid.network.UndertakerTradeGuiSlotMessage;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.function.Supplier;

/**
 * 修复 MCR-05 与 B11-P0-04：禁用客户端可伪造的 UndertakerTradeGuiSlotMessage 触发路径，
 * 全部交易扣款与扣库存已迁入服务端 Slot#onTake 与 quickMoveStack 原子执行。
 */
@Mixin(value = UndertakerTradeGuiSlotMessage.class, remap = false)
public abstract class UndertakerTradeSlotMessageMixin {

    @Inject(method = "handler", at = @At("HEAD"), cancellable = true)
    private static void tdvbugfix$ignoreForgedSlotPacket(
            UndertakerTradeGuiSlotMessage message,
            Supplier<NetworkEvent.Context> contextSupplier,
            CallbackInfo ci) {
        if (TdvBugFixConfig.isContainerAndPacketFixesEnabled()) {
            contextSupplier.get().setPacketHandled(true);
            ci.cancel();
        }
    }

    @Inject(method = "handleSlotAction", at = @At("HEAD"), cancellable = true)
    private static void tdvbugfix$ignoreSlotAction(
            Player entity,
            int slotID,
            int changeType,
            int meta,
            int x,
            int y,
            int z,
            CallbackInfo ci) {
        if (TdvBugFixConfig.isContainerAndPacketFixesEnabled()) {
            ci.cancel();
        }
    }
}
