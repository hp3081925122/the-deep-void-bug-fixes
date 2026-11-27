package com.hp.thedeepvoidbugfix.mixin.block;

import com.hp.thedeepvoidbugfix.config.TdvBugFixConfig;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.sombrius.thedeepvoid.block.VoidRootsBlock;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 修复 MCR-10：移除 VoidRootsBlock 全地形每 10 tick 永久自调度空转
 * （原过程仅在服务端调用无任何效果的 LevelAccessor#addParticle）。
 */
@Mixin(VoidRootsBlock.class)
public abstract class VoidRootsBlockScheduleMixin {

    @Redirect(
            method = "onPlace",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/world/level/Level;scheduleTick(Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/block/Block;I)V"
            )
    )
    private void tdvbugfix$skipInitialScheduleTick(Level level, BlockPos pos, Block block, int delay) {
        if (!TdvBugFixConfig.isBlocksAndBlockEntitiesEnabled()) {
            level.scheduleTick(pos, block, delay);
        }
    }

    @Inject(method = "tick", at = @At("HEAD"), cancellable = true)
    private void tdvbugfix$stopLegacyTickLoop(
            BlockState state,
            ServerLevel level,
            BlockPos pos,
            RandomSource random,
            CallbackInfo ci) {
        if (TdvBugFixConfig.isBlocksAndBlockEntitiesEnabled()) {
            ci.cancel();
        }
    }
}
