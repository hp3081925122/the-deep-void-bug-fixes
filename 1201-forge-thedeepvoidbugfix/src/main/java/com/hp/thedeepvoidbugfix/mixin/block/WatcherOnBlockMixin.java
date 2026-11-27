package com.hp.thedeepvoidbugfix.mixin.block;

import com.hp.thedeepvoidbugfix.config.TdvBugFixConfig;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.sombrius.thedeepvoid.block.WatcherOnBlock;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * 修复 MCR-12：修复 WatcherOnBlock#getSignal 直接裸强转 (Level) blockAccess，
 * 避免传入非 Level 的 BlockGetter（如 ChunkCache、RenderChunkRegion、机械动力等）时抛出 ClassCastException。
 */
@Mixin(WatcherOnBlock.class)
public abstract class WatcherOnBlockMixin {

    @Inject(method = "getSignal", at = @At("HEAD"), cancellable = true)
    private void tdvbugfix$safeGetSignal(
            BlockState state,
            BlockGetter blockAccess,
            BlockPos pos,
            Direction side,
            CallbackInfoReturnable<Integer> cir) {
        if (!TdvBugFixConfig.isBlocksAndBlockEntitiesEnabled()) {
            return;
        }
        BlockEntity be = blockAccess != null ? blockAccess.getBlockEntity(pos) : null;
        cir.setReturnValue(be != null && be.getPersistentData().getBoolean("sees") ? 10 : 0);
    }
}
