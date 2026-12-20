package com.hp.thedeepvoidbugfix.mixin.block;

import com.hp.thedeepvoidbugfix.config.TdvBugFixConfig;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.sombrius.thedeepvoid.init.TheDeepVoidModMobEffects;
import net.sombrius.thedeepvoid.procedures.DebilitatorOnTickUpdateProcedure;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 修复 MCR-10 / MCR-32：将 DebilitatorOnTickUpdateProcedure 每 20 tick 扫描 600x600x600 全实体并排序
 * 重构为纯服务端遍历 serverLevel.players() 进行包围盒距离判定，保持游戏逻辑完全等价并消除巨型卡顿。
 */
@Pseudo
@Mixin(value = DebilitatorOnTickUpdateProcedure.class, remap = false)
public abstract class DebilitatorTickOptimizeMixin {

    @Inject(method = "execute", at = @At("HEAD"), cancellable = true, remap = false)
    private static void tdvbugfix$optimizeDebilitatorScan(
            LevelAccessor world,
            double x,
            double y,
            double z,
            BlockState blockstate,
            CallbackInfo ci) {
        if (!TdvBugFixConfig.isBlocksAndBlockEntitiesEnabled()) {
            return;
        }
        ci.cancel();
        if (!(world instanceof ServerLevel serverLevel) || blockstate == null) {
            return;
        }
        int stateValue = blockstate.getBlock().getStateDefinition().getProperty("blockstate") instanceof IntegerProperty prop
                ? blockstate.getValue(prop)
                : -1;
        if (stateValue != 0 && stateValue != 1) {
            return;
        }
        MobEffect debilitated = TheDeepVoidModMobEffects.DEBILITATED.get();
        if (stateValue == 1) {
            for (ServerPlayer player : serverLevel.players()) {
                if (Math.abs(player.getX() - x) <= 300.0
                        && Math.abs(player.getY() - y) <= 300.0
                        && Math.abs(player.getZ() - z) <= 300.0
                        && !player.hasEffect(debilitated)) {
                    player.addEffect(new MobEffectInstance(debilitated, Integer.MAX_VALUE, 0, true, true));
                }
            }
            if (serverLevel.getRandom().nextFloat() < 0.25F) {
                serverLevel.playSound(
                        null,
                        BlockPos.containing(x, y, z),
                        SoundEvents.BEACON_AMBIENT,
                        SoundSource.BLOCKS,
                        0.2F,
                        1.0F
                );
            }
        } else {
            for (ServerPlayer player : serverLevel.players()) {
                if (Math.abs(player.getX() - x) <= 300.0
                        && Math.abs(player.getY() - y) <= 300.0
                        && Math.abs(player.getZ() - z) <= 300.0
                        && player.hasEffect(debilitated)) {
                    player.removeEffect(debilitated);
                }
            }
        }
    }
}
