package com.hp.thedeepvoidbugfix.mixin.core;

import com.hp.thedeepvoidbugfix.config.TdvBugFixConfig;
import net.minecraft.world.level.block.ComposterBlock;
import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent;
import net.sombrius.thedeepvoid.init.TheDeepVoidModCompostableItems;
import net.sombrius.thedeepvoid.init.TheDeepVoidModItems;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 修复 MCR-02：将 ComposterBlock.COMPOSTABLES 注册包裹进 FMLCommonSetupEvent.enqueueWork，避免并行启动写冲突。
 */
@Mixin(value = TheDeepVoidModCompostableItems.class, remap = false)
public abstract class TheDeepVoidModCompostableItemsMixin {

    @Inject(method = "addComposterItems", at = @At("HEAD"), cancellable = true)
    private static void tdvbugfix$enqueueComposterRegistration(FMLCommonSetupEvent event, CallbackInfo ci) {
        if (!TdvBugFixConfig.isCoreAndVariablesEnabled()) {
            return;
        }
        ci.cancel();
        event.enqueueWork(() -> ComposterBlock.COMPOSTABLES.put(TheDeepVoidModItems.SULFUR.get(), 1.0F));
    }
}
