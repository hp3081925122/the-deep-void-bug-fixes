package com.hp.thedeepvoidbugfix.mixin.client;

import com.hp.thedeepvoidbugfix.config.TdvBugFixConfig;
import net.minecraft.client.Minecraft;
import net.minecraftforge.client.event.ViewportEvent;
import net.sombrius.thedeepvoid.procedures.ApostleFogProcedure;
import net.sombrius.thedeepvoid.procedures.FogStartCaveProcedure;
import net.sombrius.thedeepvoid.procedures.HallucinateFogProcedure;
import net.sombrius.thedeepvoid.procedures.HivemindStomachFogProcedure;
import net.sombrius.thedeepvoid.procedures.MistedRemnantsFogProcedure;
import net.sombrius.thedeepvoid.procedures.PlayerInLiquidIchorProcedure;
import net.sombrius.thedeepvoid.procedures.ThePitFogProcedure;
import net.sombrius.thedeepvoid.procedures.TotalBlindnessFogProcedure;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 修复全部 8 个 ViewportEvent.RenderFog 过程类静态 provider 永不清空导致的 ClientLevel/Camera 内存泄漏，
 * 并在入口补充 getConnection() != null 判空保护（MCR-49）。
 */
@Mixin({
        ApostleFogProcedure.class,
        FogStartCaveProcedure.class,
        HallucinateFogProcedure.class,
        HivemindStomachFogProcedure.class,
        MistedRemnantsFogProcedure.class,
        PlayerInLiquidIchorProcedure.class,
        ThePitFogProcedure.class,
        TotalBlindnessFogProcedure.class
})
public abstract class ViewportRenderFogLeakFixMixin {

    @Shadow(remap = false)
    public static ViewportEvent.RenderFog provider;

    @Inject(method = "renderFog", at = @At("HEAD"), cancellable = true, remap = false)
    private static void tdvbugfix$guardRenderFogConnection(ViewportEvent.RenderFog event, CallbackInfo ci) {
        if (!TdvBugFixConfig.isClientHudAndFogFixEnabled()) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.getConnection() == null) {
            provider = null;
            ci.cancel();
        }
    }

    @Inject(method = "renderFog", at = @At("RETURN"), remap = false)
    private static void tdvbugfix$clearRenderFogProvider(ViewportEvent.RenderFog event, CallbackInfo ci) {
        if (TdvBugFixConfig.isClientHudAndFogFixEnabled()) {
            provider = null;
        }
    }
}
