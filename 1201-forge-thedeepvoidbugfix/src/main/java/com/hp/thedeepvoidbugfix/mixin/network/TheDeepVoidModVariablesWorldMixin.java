package com.hp.thedeepvoidbugfix.mixin.network;

import com.hp.thedeepvoidbugfix.helper.TdvBugFixHelper;
import net.sombrius.thedeepvoid.network.TheDeepVoidModVariables;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 修复 MCR-04：在停服清理回调中重置 WorldVariables.clientSide，避免跨存档残留。
 */
@Mixin(value = TheDeepVoidModVariables.WorldVariables.class, remap = false)
public abstract class TheDeepVoidModVariablesWorldMixin {

    @Shadow
    static TheDeepVoidModVariables.WorldVariables clientSide;

    @Inject(method = "<clinit>", at = @At("TAIL"))
    private static void tdvbugfix$registerWorldVarsReset(CallbackInfo ci) {
        Runnable previous = TdvBugFixHelper.clearVariablesCallback;
        TdvBugFixHelper.clearVariablesCallback = () -> {
            if (previous != null) {
                previous.run();
            }
            clientSide = new TheDeepVoidModVariables.WorldVariables();
        };
    }
}
