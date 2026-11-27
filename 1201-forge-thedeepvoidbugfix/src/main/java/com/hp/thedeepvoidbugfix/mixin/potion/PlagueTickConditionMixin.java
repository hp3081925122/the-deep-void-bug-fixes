package com.hp.thedeepvoidbugfix.mixin.potion;

import com.hp.thedeepvoidbugfix.config.TdvBugFixConfig;
import net.sombrius.thedeepvoid.procedures.PlagueActiveTickConditionProcedure;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * 修复 B1-P1-05：PlagueActiveTickConditionProcedure 周期钳位 >= 1.0，
 * 修复 amplifier == 15 时 30.0 - 15 * 2.0 == 0.0 导致取模除零 NaN 永久停转。
 */
@Mixin(value = PlagueActiveTickConditionProcedure.class, remap = false)
public abstract class PlagueTickConditionMixin {

    @Inject(method = "execute", at = @At("HEAD"), cancellable = true)
    private static void tdvbugfix$clampPlagueInterval(double amplifier, double duration, CallbackInfoReturnable<Boolean> cir) {
        if (!TdvBugFixConfig.isCombatEffectsAndProceduresEnabled()) {
            return;
        }
        double interval = Math.max(1.0, 30.0 - amplifier * 2.0);
        cir.setReturnValue(duration % interval == 0.0);
    }
}
