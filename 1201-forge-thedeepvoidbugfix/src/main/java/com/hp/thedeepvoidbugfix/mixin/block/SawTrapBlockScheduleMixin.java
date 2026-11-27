package com.hp.thedeepvoidbugfix.mixin.block;

import com.hp.thedeepvoidbugfix.config.TdvBugFixConfig;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.sombrius.thedeepvoid.block.AncientDeepslateSawTrapBlock;
import net.sombrius.thedeepvoid.block.VoidriumSawTrapBlock;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 修复 MCR-10：消除 AncientDeepslateSawTrapBlock 与 VoidriumSawTrapBlock 在静止时的永久每 20 tick 空转，
 * 改为仅在冷却大于 0 时按需调度倒计时并在归零后自动停止，同时彻底消除冷却期的 sendBlockUpdated(..., 3) 区块重编译风暴。
 */
@Mixin({AncientDeepslateSawTrapBlock.class, VoidriumSawTrapBlock.class})
public abstract class SawTrapBlockScheduleMixin {

    @Redirect(
            method = "onPlace",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/world/level/Level;scheduleTick(Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/block/Block;I)V"
            )
    )
    private void tdvbugfix$skipIdleInitialSchedule(Level level, BlockPos pos, Block block, int delay) {
        if (!TdvBugFixConfig.isBlocksAndBlockEntitiesEnabled()) {
            level.scheduleTick(pos, block, delay);
        }
    }

    @Inject(method = "neighborChanged", at = @At("TAIL"))
    private void tdvbugfix$scheduleCooldownWhenTriggered(
            BlockState state,
            Level level,
            BlockPos pos,
            Block neighborBlock,
            BlockPos neighborPos,
            boolean movedByPiston,
            CallbackInfo ci) {
        if (!TdvBugFixConfig.isBlocksAndBlockEntitiesEnabled() || level.isClientSide()) {
            return;
        }
        BlockEntity be = level.getBlockEntity(pos);
        if (be != null && be.getPersistentData().getDouble("cooldown") > 0.0) {
            level.scheduleTick(pos, (Block) (Object) this, 20);
        }
    }

    @Inject(method = "tick", at = @At("HEAD"), cancellable = true)
    private void tdvbugfix$tickCooldownWithoutChunkRebuild(
            BlockState state,
            ServerLevel level,
            BlockPos pos,
            RandomSource random,
            CallbackInfo ci) {
        if (!TdvBugFixConfig.isBlocksAndBlockEntitiesEnabled()) {
            return;
        }
        ci.cancel();
        BlockEntity be = level.getBlockEntity(pos);
        if (be == null) {
            return;
        }
        double cooldown = be.getPersistentData().getDouble("cooldown");
        if (cooldown > 0.0) {
            double next = Math.max(0.0, cooldown - 1.0);
            be.getPersistentData().putDouble("cooldown", next);
            be.setChanged();
            if (next > 0.0) {
                level.scheduleTick(pos, (Block) (Object) this, 20);
            }
        }
    }
}
