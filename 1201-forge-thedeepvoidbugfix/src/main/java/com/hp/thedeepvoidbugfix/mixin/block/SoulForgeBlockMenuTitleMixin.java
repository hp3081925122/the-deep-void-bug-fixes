package com.hp.thedeepvoidbugfix.mixin.block;

import com.hp.thedeepvoidbugfix.config.TdvBugFixConfig;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * 修复 MCR-43：将 SoulForgeBlock 打开容器界面时硬编码的英文标题 "Soul Forge"
 * 替换为可本地化的原生方块翻译键 block.the_deep_void.soul_forge。
 */
@Mixin(targets = "net.sombrius.thedeepvoid.block.SoulForgeBlock$1")
public abstract class SoulForgeBlockMenuTitleMixin {

    @Inject(method = "getDisplayName", at = @At("HEAD"), cancellable = true)
    private void tdvbugfix$localizeSoulForgeMenuTitle(CallbackInfoReturnable<Component> cir) {
        if (TdvBugFixConfig.isHardcodedLocalizationEnabled()) {
            cir.setReturnValue(Component.translatable("block.the_deep_void.soul_forge"));
        }
    }
}
