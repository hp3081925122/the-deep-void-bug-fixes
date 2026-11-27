package com.hp.thedeepvoidbugfix.mixin.client;

import com.hp.thedeepvoidbugfix.config.TdvBugFixConfig;
import net.minecraftforge.client.event.RegisterDimensionSpecialEffectsEvent;
import net.sombrius.thedeepvoid.procedures.RenderSkyDeepVoidProcedure;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 清理 RenderSkyDeepVoidProcedure 注册维度特效后残留的静态事件引用（MCR-49）。
 */
@Mixin(RenderSkyDeepVoidProcedure.class)
public abstract class RenderSkyLeakFixMixin {

    @Shadow(remap = false)
    private static RegisterDimensionSpecialEffectsEvent provider;

    @Inject(method = "setupDimensions", at = @At("RETURN"), remap = false)
    private static void tdvbugfix$clearSkyProvider(RegisterDimensionSpecialEffectsEvent event, CallbackInfo ci) {
        if (TdvBugFixConfig.isClientHudAndFogFixEnabled()) {
            provider = null;
        }
    }
}
