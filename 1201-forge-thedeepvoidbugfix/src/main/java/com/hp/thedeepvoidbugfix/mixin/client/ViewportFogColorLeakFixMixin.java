package com.hp.thedeepvoidbugfix.mixin.client;

import com.hp.thedeepvoidbugfix.config.TdvBugFixConfig;
import net.minecraft.client.Minecraft;
import net.minecraftforge.client.event.ViewportEvent;
import net.sombrius.thedeepvoid.procedures.ApostleFogColorProcedure;
import net.sombrius.thedeepvoid.procedures.FogColorProcedure;
import net.sombrius.thedeepvoid.procedures.HivemindStomachFogColorProcedure;
import net.sombrius.thedeepvoid.procedures.LiquidIchorRenderFogColorProcedure;
import net.sombrius.thedeepvoid.procedures.MistedRemnantsFogColorProcedure;
import net.sombrius.thedeepvoid.procedures.ThePitFogColorProcedure;
import net.sombrius.thedeepvoid.procedures.TotalBlindnessFogColorProcedure;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 修复全部 7 个 ViewportEvent.ComputeFogColor 过程类静态 provider 永不清空导致的 ClientLevel/Camera 内存泄漏，
 * 并在入口补充 getConnection() != null 判空保护（MCR-49）。
 */
@Mixin({
        ApostleFogColorProcedure.class,
        FogColorProcedure.class,
        HivemindStomachFogColorProcedure.class,
        LiquidIchorRenderFogColorProcedure.class,
        MistedRemnantsFogColorProcedure.class,
        ThePitFogColorProcedure.class,
        TotalBlindnessFogColorProcedure.class
})
public abstract class ViewportFogColorLeakFixMixin {

    @Shadow(remap = false)
    public static ViewportEvent.ComputeFogColor provider;

    @Inject(method = "computeFogColor", at = @At("HEAD"), cancellable = true, remap = false)
    private static void tdvbugfix$guardFogColorConnection(ViewportEvent.ComputeFogColor event, CallbackInfo ci) {
        if (!TdvBugFixConfig.isClientHudAndFogFixEnabled()) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.getConnection() == null) {
            provider = null;
            ci.cancel();
        }
    }

    @Inject(method = "computeFogColor", at = @At("RETURN"), remap = false)
    private static void tdvbugfix$clearFogColorProvider(ViewportEvent.ComputeFogColor event, CallbackInfo ci) {
        if (TdvBugFixConfig.isClientHudAndFogFixEnabled()) {
            provider = null;
        }
    }
}
