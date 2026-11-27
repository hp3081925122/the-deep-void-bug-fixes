package com.hp.thedeepvoidbugfix.mixin.network;

import com.hp.thedeepvoidbugfix.config.TdvBugFixConfig;
import com.hp.thedeepvoidbugfix.helper.TdvBugFixHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.network.PacketDistributor;
import net.sombrius.thedeepvoid.TheDeepVoidMod;
import net.sombrius.thedeepvoid.network.TheDeepVoidModVariables;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 修复 MCR-04 与 B1-P1-08：
 * 1. clonePlayer 将错误的 Entity#revive() 替换为 reviveCaps() 并在结束后 invalidateCaps()，
 *    且在死亡重生时重置 noGravity 避免永久失重继承；
 * 2. 登录与切维跳过无业务字段的空壳 WorldVariables 同步，减少冗余磁盘创建与空包。
 */
@Mixin(value = TheDeepVoidModVariables.EventBusVariableHandlers.class, remap = false)
public abstract class TheDeepVoidModVariablesEventHandlersMixin {

    @Redirect(
            method = "clonePlayer",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/player/Player;revive()V", remap = false)
    )
    private static void tdvbugfix$useReviveCapsInsteadOfRevive(Player original) {
        if (TdvBugFixConfig.isCoreAndVariablesEnabled()) {
            original.reviveCaps();
        } else {
            original.revive();
        }
    }

    @Inject(method = "clonePlayer", at = @At("RETURN"))
    private static void tdvbugfix$invalidateCapsAndResetSoftlock(PlayerEvent.Clone event, CallbackInfo ci) {
        if (!TdvBugFixConfig.isCoreAndVariablesEnabled()) {
            return;
        }
        event.getOriginal().invalidateCaps();
        if (event.isWasDeath()) {
            event.getEntity().getCapability(TheDeepVoidModVariables.PLAYER_VARIABLES_CAPABILITY, null)
                    .ifPresent(vars -> vars.noGravity = false);
        }
    }

    @Inject(method = "onPlayerLoggedIn", at = @At("HEAD"), cancellable = true)
    private static void tdvbugfix$skipEmptyWorldVariablesOnLogin(PlayerEvent.PlayerLoggedInEvent event, CallbackInfo ci) {
        if (!TdvBugFixConfig.isCoreAndVariablesEnabled()) {
            return;
        }
        ci.cancel();
        if (event.getEntity() instanceof ServerPlayer serverPlayer && TdvBugFixHelper.hasActiveNetworkChannel(serverPlayer)) {
            SavedData mapData = TheDeepVoidModVariables.MapVariables.get(serverPlayer.level());
            if (mapData != null) {
                TheDeepVoidMod.PACKET_HANDLER.send(
                        PacketDistributor.PLAYER.with(() -> serverPlayer),
                        new TheDeepVoidModVariables.SavedDataSyncMessage(0, mapData)
                );
            }
        }
    }

    @Inject(method = "onPlayerChangedDimension", at = @At("HEAD"), cancellable = true)
    private static void tdvbugfix$skipEmptyWorldVariablesOnDimChange(PlayerEvent.PlayerChangedDimensionEvent event, CallbackInfo ci) {
        if (TdvBugFixConfig.isCoreAndVariablesEnabled()) {
            ci.cancel();
        }
    }
}
