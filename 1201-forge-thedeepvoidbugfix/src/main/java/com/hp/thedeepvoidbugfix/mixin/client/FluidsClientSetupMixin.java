package com.hp.thedeepvoidbugfix.mixin.client;

import com.hp.thedeepvoidbugfix.config.TdvBugFixConfig;
import net.minecraft.client.renderer.ItemBlockRenderTypes;
import net.minecraft.client.renderer.RenderType;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;
import net.sombrius.thedeepvoid.init.TheDeepVoidModFluids;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 修复 MCR-02：TheDeepVoidModFluids$FluidsClientSideHandler#clientSetup 在 FMLClientSetupEvent
 * 并行阶段直接修改非线程安全的 ItemBlockRenderTypes 映射表，改为通过 event.enqueueWork 在主线程串行执行。
 */
@Mixin(value = TheDeepVoidModFluids.FluidsClientSideHandler.class, remap = false)
public abstract class FluidsClientSetupMixin {

    @Inject(method = "clientSetup", at = @At("HEAD"), cancellable = true, remap = false)
    private static void tdvbugfix$enqueueFluidRenderLayers(FMLClientSetupEvent event, CallbackInfo ci) {
        if (event == null || !TdvBugFixConfig.isCoreAndVariablesEnabled()) {
            return;
        }
        ci.cancel();
        event.enqueueWork(() -> {
            ItemBlockRenderTypes.setRenderLayer(TheDeepVoidModFluids.LIQUID_VOID.get(), RenderType.translucent());
            ItemBlockRenderTypes.setRenderLayer(TheDeepVoidModFluids.FLOWING_LIQUID_VOID.get(), RenderType.translucent());
            ItemBlockRenderTypes.setRenderLayer(TheDeepVoidModFluids.LIQUID_ICHOR.get(), RenderType.translucent());
            ItemBlockRenderTypes.setRenderLayer(TheDeepVoidModFluids.FLOWING_LIQUID_ICHOR.get(), RenderType.translucent());
        });
    }
}
