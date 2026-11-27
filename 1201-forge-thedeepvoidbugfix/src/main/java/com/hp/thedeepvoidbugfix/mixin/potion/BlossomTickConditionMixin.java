package com.hp.thedeepvoidbugfix.mixin.potion;

import com.hp.thedeepvoidbugfix.config.TdvBugFixConfig;
import net.sombrius.thedeepvoid.procedures.BlossomActiveTickConditionProcedure;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * 修复 B1-P1-05：BlossomActiveTickConditionProcedure 周期钳位 >= 1.0，
 * 修复 amplifier == 64 时 80 - round(64 * 1.25) == 0 导致取模除零 NaN 永久停转。
 */
@Mixin(value = BlossomActiveTickConditionProcedure.class, remap = false)
public abstract class BlossomTickConditionMixin {

    @Inject(method = "execute", at = @At("HEAD"), cancellable = true)
    private static void tdvbugfix$clampBlossomInterval(double amplifier, double duration, CallbackInfoReturnable<Boolean> cir) {
        if (!TdvBugFixConfig.isCombatEffectsAndProceduresEnabled()) {
            return;
        }
        double interval = Math.max(1.0, 80.0 - Math.round(amplifier * 1.25));
        cir.setReturnValue(duration % interval == 0.0);
    }
}
