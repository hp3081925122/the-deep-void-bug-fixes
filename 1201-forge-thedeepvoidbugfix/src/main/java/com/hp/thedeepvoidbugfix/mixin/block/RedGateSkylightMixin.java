package com.hp.thedeepvoidbugfix.mixin.block;

import com.hp.thedeepvoidbugfix.config.TdvBugFixConfig;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.sombrius.thedeepvoid.block.RedGateBlock;
import net.sombrius.thedeepvoid.block.RedGateNonSolidBlock;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * 修复 MCR-09：为 RedGateBlock 与 RedGateNonSolidBlock 补齐 Block#propagatesSkylightDown 返回 true。
 */
@Mixin(Block.class)
public abstract class RedGateSkylightMixin {

    @Inject(method = "propagatesSkylightDown", at = @At("HEAD"), cancellable = true)
    private void tdvbugfix$fixRedGateSkylight(
            BlockState state,
            BlockGetter level,
            BlockPos pos,
            CallbackInfoReturnable<Boolean> cir) {
        if (TdvBugFixConfig.isBlocksAndBlockEntitiesEnabled()
                && ((Object) this instanceof RedGateBlock || (Object) this instanceof RedGateNonSolidBlock)) {
            cir.setReturnValue(true);
        }
    }
}
