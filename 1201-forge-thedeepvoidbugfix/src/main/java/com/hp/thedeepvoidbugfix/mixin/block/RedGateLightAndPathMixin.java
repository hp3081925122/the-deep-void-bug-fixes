package com.hp.thedeepvoidbugfix.mixin.block;

import com.hp.thedeepvoidbugfix.config.TdvBugFixConfig;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.pathfinder.BlockPathTypes;
import net.sombrius.thedeepvoid.block.RedGateBlock;
import net.sombrius.thedeepvoid.block.RedGateNonSolidBlock;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * 修复 MCR-09：修正半透明能量门 RedGateBlock 与 RedGateNonSolidBlock 阻光值为 15 导致的光照断层，
 * 并将可通行开启态 RedGateNonSolidBlock 的寻路类型修正为 OPEN。
 */
@Mixin({RedGateBlock.class, RedGateNonSolidBlock.class})
public abstract class RedGateLightAndPathMixin {

    @Inject(method = "getLightBlock", at = @At("HEAD"), cancellable = true)
    private void tdvbugfix$fixRedGateLightBlock(
            BlockState state,
            BlockGetter level,
            BlockPos pos,
            CallbackInfoReturnable<Integer> cir) {
        if (TdvBugFixConfig.isBlocksAndBlockEntitiesEnabled()) {
            cir.setReturnValue(0);
        }
    }

    @Inject(method = "getBlockPathType", at = @At("HEAD"), cancellable = true, remap = false)
    private void tdvbugfix$fixRedGateNonSolidPathType(
            BlockState state,
            BlockGetter level,
            BlockPos pos,
            Mob mob,
            CallbackInfoReturnable<BlockPathTypes> cir) {
        if (TdvBugFixConfig.isBlocksAndBlockEntitiesEnabled() && (Object) this instanceof RedGateNonSolidBlock) {
            cir.setReturnValue(BlockPathTypes.OPEN);
        }
    }
}
