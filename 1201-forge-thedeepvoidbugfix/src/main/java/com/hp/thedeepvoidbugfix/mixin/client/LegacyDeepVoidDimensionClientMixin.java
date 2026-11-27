package com.hp.thedeepvoidbugfix.mixin.client;

import com.hp.thedeepvoidbugfix.config.TdvBugFixConfig;
import net.mcreator.thedeepvoid.world.dimension.DeepVoidDimension;
import net.minecraftforge.client.event.RegisterDimensionSpecialEffectsEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 修复旧包名 net.mcreator.thedeepvoid.world.dimension.DeepVoidDimension 残留类重复注册
 * the_deep_void:deep_void 维度渲染效果的问题，保留 net.sombrius 包下的正式实现。
 */
@Mixin(value = DeepVoidDimension.DeepVoidSpecialEffectsHandler.class, remap = false)
public abstract class LegacyDeepVoidDimensionClientMixin {

    @Inject(method = "registerDimensionSpecialEffects", at = @At("HEAD"), cancellable = true, remap = false)
    private static void tdvbugfix$skipLegacyDuplicateRegistration(RegisterDimensionSpecialEffectsEvent event, CallbackInfo ci) {
        if (TdvBugFixConfig.isCoreAndVariablesEnabled()) {
            ci.cancel();
        }
    }
}
