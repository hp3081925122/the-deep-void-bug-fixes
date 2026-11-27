package com.hp.thedeepvoidbugfix.mixin.network;

import com.hp.thedeepvoidbugfix.config.TdvBugFixConfig;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.network.NetworkEvent;
import net.sombrius.thedeepvoid.network.SoulForgeGUISlotMessage;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.function.Supplier;

/**
 * 修复 MCR-05 与 B11-P0-05：禁用客户端发包主导灵魂熔炉扣料的脆弱路径，
 * 防止伪造 SoulForgeGUISlotMessage 越权操作其他容器槽位。
 */
@Mixin(value = SoulForgeGUISlotMessage.class, remap = false)
public abstract class SoulForgeSlotMessageMixin {

    @Inject(method = "handler", at = @At("HEAD"), cancellable = true)
    private static void tdvbugfix$ignoreForgedSoulForgePacket(
            SoulForgeGUISlotMessage message,
            Supplier<NetworkEvent.Context> contextSupplier,
            CallbackInfo ci) {
        if (TdvBugFixConfig.isContainerAndPacketFixesEnabled()) {
            contextSupplier.get().setPacketHandled(true);
            ci.cancel();
        }
    }

    @Inject(method = "handleSlotAction", at = @At("HEAD"), cancellable = true)
    private static void tdvbugfix$ignoreSoulForgeSlotAction(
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
