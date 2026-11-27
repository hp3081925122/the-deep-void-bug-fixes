package com.hp.thedeepvoidbugfix.mixin.core;

import com.hp.thedeepvoidbugfix.config.TdvBugFixConfig;
import net.minecraft.core.RegistryAccess;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Recipe;
import net.sombrius.thedeepvoid.jei_recipes.GluttonBlockJEITypeRecipe;
import net.sombrius.thedeepvoid.jei_recipes.SoulForgeJEITypeRecipe;
import net.sombrius.thedeepvoid.jei_recipes.TreasureBagJeiTypeRecipe;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * 修复 MCR-41：为 3 个自定义 JEI 展示配方覆写 isSpecial() -> true 消除配方书警告，
 * 并确保 assemble() 返回产物拷贝而非共享单例 ItemStack。
 */
@Mixin({GluttonBlockJEITypeRecipe.class, SoulForgeJEITypeRecipe.class, TreasureBagJeiTypeRecipe.class})
public abstract class JeiRecipesSpecialMixin implements Recipe<SimpleContainer> {

    @Shadow(remap = false)
    @Final
    private ItemStack output;

    @Override
    public boolean isSpecial() {
        return TdvBugFixConfig.isCoreAndVariablesEnabled();
    }

    @Inject(
            method = "assemble(Lnet/minecraft/world/SimpleContainer;Lnet/minecraft/core/RegistryAccess;)Lnet/minecraft/world/item/ItemStack;",
            at = @At("HEAD"),
            cancellable = true,
            remap = false
    )
    private void tdvbugfix$copyAssembleOutput(SimpleContainer container, RegistryAccess registryAccess, CallbackInfoReturnable<ItemStack> cir) {
        if (TdvBugFixConfig.isCoreAndVariablesEnabled()) {
            cir.setReturnValue(this.output == null ? ItemStack.EMPTY : this.output.copy());
        }
    }
}
