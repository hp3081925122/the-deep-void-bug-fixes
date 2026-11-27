package com.hp.thedeepvoidbugfix.mixin.core;

import com.hp.thedeepvoidbugfix.config.TdvBugFixConfig;
import net.minecraft.network.chat.Component;
import net.sombrius.thedeepvoid.jei_recipes.GluttonBlockJEITypeRecipeCategory;
import net.sombrius.thedeepvoid.jei_recipes.SoulForgeJEITypeRecipeCategory;
import net.sombrius.thedeepvoid.jei_recipes.TreasureBagJeiTypeRecipeCategory;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * 修复 MCR-43：将 3 个 JEI 配方分类的硬编码英文标题替换为可翻译组件键。
 */
@Mixin(value = {
        GluttonBlockJEITypeRecipeCategory.class,
        SoulForgeJEITypeRecipeCategory.class,
        TreasureBagJeiTypeRecipeCategory.class
}, remap = false)
public abstract class JeiCategoryTitleMixin {

    @Inject(method = "getTitle", at = @At("HEAD"), cancellable = true)
    private void tdvbugfix$localizeCategoryTitle(CallbackInfoReturnable<Component> cir) {
        if (!TdvBugFixConfig.isHardcodedLocalizationEnabled()) {
            return;
        }
        Object self = this;
        if (self instanceof GluttonBlockJEITypeRecipeCategory) {
            cir.setReturnValue(Component.translatable("jei.the_deep_void.glutton_block"));
        } else if (self instanceof SoulForgeJEITypeRecipeCategory) {
            cir.setReturnValue(Component.translatable("jei.the_deep_void.soul_forge"));
        } else if (self instanceof TreasureBagJeiTypeRecipeCategory) {
            cir.setReturnValue(Component.translatable("jei.the_deep_void.treasure_bag"));
        }
    }
}
