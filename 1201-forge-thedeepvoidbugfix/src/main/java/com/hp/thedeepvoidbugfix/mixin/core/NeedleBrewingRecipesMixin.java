package com.hp.thedeepvoidbugfix.mixin.core;

import com.hp.thedeepvoidbugfix.config.TdvBugFixConfig;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.sombrius.thedeepvoid.init.TheDeepVoidModBlocks;
import net.sombrius.thedeepvoid.init.TheDeepVoidModItems;
import net.sombrius.thedeepvoid.recipes.brewing.*;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * 修复 B1-P1：优化全部 30 个酿造配方热路径（零分配替代每次构造 Ingredient/TagKey），
 * 并对 18 个堆叠 64 针类配方拦截 count > 1 的输入堆叠，防止自动化或模组酿造台一次吞掉整组最多 63 支针。
 */
@Mixin(value = {
        AbsorptionNeedleRecipeBrewingRecipe.class,
        AmplifiedCrateMagnetRecipeBrewingRecipe.class,
        BadLuckRecipeBrewingRecipe.class,
        CrateMagnetPotionRecipeBrewingRecipe.class,
        CreatureRepellentPotionRecipeBrewingRecipe.class,
        ExtendedCrateMagnetRecipeBrewingRecipe.class,
        ExtendedCreatureRepellentBrewingRecipe.class,
        FireResistanceNeedleRecipeBrewingRecipe.class,
        FishyPotionRecipeBrewingRecipe.class,
        GlowingNeedleRecipeBrewingRecipe.class,
        HealthBoostNeedleRecipeBrewingRecipe.class,
        HexedNeedleRecipeBrewingRecipe.class,
        InstantDamageNeedleRecipeBrewingRecipe.class,
        InvisibilityNeedleRecipeBrewingRecipe.class,
        JumpBoostNeedleRecipeBrewingRecipe.class,
        LuckPotionRecipeBrewingRecipe.class,
        PoisonNeedleRecipeBrewingRecipe.class,
        PotionOfVanishmentBrewingRecipe.class,
        PotionOfVanishmentEnhancedBrewingRecipe.class,
        PotionOfVanishmentPlusBrewingRecipe.class,
        RegenerationNeedleRecipeBrewingRecipe.class,
        ResistanceNeedleRecipeBrewingRecipe.class,
        RotNeedleRecipeBrewingRecipe.class,
        RotPotionRecipeBrewingRecipe.class,
        SaturationNeedleRecipeBrewingRecipe.class,
        SlownessNeedleRecipeBrewingRecipe.class,
        SpeedNeedleRecipeBrewingRecipe.class,
        StrengthNeedleRecipeBrewingRecipe.class,
        WeaknessNeedleRecipeBrewingRecipe.class,
        WitherNeedleRecipeBrewingRecipe.class
}, remap = false)
public abstract class NeedleBrewingRecipesMixin {

    @Unique
    private static final TagKey<Item> TDV_CRATE_TAG = ItemTags.create(new ResourceLocation("the_deep_void", "crate"));
    @Unique
    private static final TagKey<Item> TDV_FISHED_UP_CREATURE_TAG = ItemTags.create(new ResourceLocation("the_deep_void", "fished_up_creature"));

    @Inject(method = "isInput", at = @At("HEAD"), cancellable = true)
    private void tdvbugfix$fastAndSafeIsInput(ItemStack input, CallbackInfoReturnable<Boolean> cir) {
        if (!TdvBugFixConfig.isCoreAndVariablesEnabled()) {
            return;
        }
        if (input == null || input.isEmpty()) {
            cir.setReturnValue(false);
            return;
        }
        Object self = this;
        // 18 个堆叠 64 针类配方：仅允许单支输入，防止酿造输出 count=1 吞掉整组剩余堆叠
        if (self instanceof AbsorptionNeedleRecipeBrewingRecipe
                || self instanceof FireResistanceNeedleRecipeBrewingRecipe
                || self instanceof GlowingNeedleRecipeBrewingRecipe
                || self instanceof InvisibilityNeedleRecipeBrewingRecipe
                || self instanceof JumpBoostNeedleRecipeBrewingRecipe
                || self instanceof PoisonNeedleRecipeBrewingRecipe
                || self instanceof ResistanceNeedleRecipeBrewingRecipe
                || self instanceof RotNeedleRecipeBrewingRecipe
                || self instanceof SpeedNeedleRecipeBrewingRecipe
                || self instanceof StrengthNeedleRecipeBrewingRecipe) {
            cir.setReturnValue(input.getCount() == 1 && input.is(TheDeepVoidModItems.BONE_NEEDLE.get()));
            return;
        }
        if (self instanceof HealthBoostNeedleRecipeBrewingRecipe
                || self instanceof RegenerationNeedleRecipeBrewingRecipe) {
            cir.setReturnValue(input.getCount() == 1 && input.is(TheDeepVoidModItems.ABSORPTION_NEEDLE.get()));
            return;
        }
        if (self instanceof HexedNeedleRecipeBrewingRecipe
                || self instanceof WitherNeedleRecipeBrewingRecipe) {
            cir.setReturnValue(input.getCount() == 1 && input.is(TheDeepVoidModItems.POISON_NEEDLE.get()));
            return;
        }
        if (self instanceof InstantDamageNeedleRecipeBrewingRecipe
                || self instanceof SaturationNeedleRecipeBrewingRecipe) {
            cir.setReturnValue(input.getCount() == 1 && input.is(TheDeepVoidModItems.REGENERATION_NEEDLE.get()));
            return;
        }
        if (self instanceof SlownessNeedleRecipeBrewingRecipe) {
            cir.setReturnValue(input.getCount() == 1 && input.is(TheDeepVoidModItems.SPEED_NEEDLE.get()));
            return;
        }
        if (self instanceof WeaknessNeedleRecipeBrewingRecipe) {
            cir.setReturnValue(input.getCount() == 1 && input.is(TheDeepVoidModItems.STRENGTH_NEEDLE.get()));
            return;
        }
        // 4 个鱼药水配方：零分配匹配并防堆叠吞物
        if (self instanceof BadLuckRecipeBrewingRecipe
                || self instanceof CrateMagnetPotionRecipeBrewingRecipe
                || self instanceof CreatureRepellentPotionRecipeBrewingRecipe
                || self instanceof LuckPotionRecipeBrewingRecipe) {
            cir.setReturnValue(input.getCount() == 1 && input.is(TheDeepVoidModItems.FISHY_POTION.get()));
        }
        // 其余 8 个原版药水瓶配方本身已是零分配判断，保持原实现
    }

    @Inject(method = "isIngredient", at = @At("HEAD"), cancellable = true)
    private void tdvbugfix$fastIsIngredient(ItemStack ingredient, CallbackInfoReturnable<Boolean> cir) {
        if (!TdvBugFixConfig.isCoreAndVariablesEnabled()) {
            return;
        }
        if (ingredient == null || ingredient.isEmpty()) {
            cir.setReturnValue(false);
            return;
        }
        Object self = this;
        if (self instanceof AbsorptionNeedleRecipeBrewingRecipe) {
            cir.setReturnValue(ingredient.is(Items.GOLD_INGOT));
        } else if (self instanceof AmplifiedCrateMagnetRecipeBrewingRecipe
                || self instanceof GlowingNeedleRecipeBrewingRecipe
                || self instanceof PotionOfVanishmentEnhancedBrewingRecipe) {
            cir.setReturnValue(ingredient.is(Items.GLOWSTONE_DUST));
        } else if (self instanceof BadLuckRecipeBrewingRecipe) {
            cir.setReturnValue(ingredient.is(TheDeepVoidModItems.CURSED_PEARL.get()));
        } else if (self instanceof CrateMagnetPotionRecipeBrewingRecipe) {
            cir.setReturnValue(ingredient.is(TDV_CRATE_TAG));
        } else if (self instanceof CreatureRepellentPotionRecipeBrewingRecipe) {
            cir.setReturnValue(ingredient.is(TDV_FISHED_UP_CREATURE_TAG));
        } else if (self instanceof ExtendedCrateMagnetRecipeBrewingRecipe
                || self instanceof ExtendedCreatureRepellentBrewingRecipe
                || self instanceof PotionOfVanishmentPlusBrewingRecipe) {
            cir.setReturnValue(ingredient.is(Items.REDSTONE));
        } else if (self instanceof FireResistanceNeedleRecipeBrewingRecipe) {
            cir.setReturnValue(ingredient.is(Items.MAGMA_CREAM));
        } else if (self instanceof FishyPotionRecipeBrewingRecipe) {
            cir.setReturnValue(ingredient.is(TheDeepVoidModItems.VOIDFISH.get()));
        } else if (self instanceof HealthBoostNeedleRecipeBrewingRecipe) {
            cir.setReturnValue(ingredient.is(TheDeepVoidModItems.CINNABAR.get()));
        } else if (self instanceof HexedNeedleRecipeBrewingRecipe) {
            cir.setReturnValue(ingredient.is(Blocks.SOUL_SAND.asItem()));
        } else if (self instanceof InstantDamageNeedleRecipeBrewingRecipe
                || self instanceof SlownessNeedleRecipeBrewingRecipe
                || self instanceof WeaknessNeedleRecipeBrewingRecipe) {
            cir.setReturnValue(ingredient.is(Items.FERMENTED_SPIDER_EYE));
        } else if (self instanceof InvisibilityNeedleRecipeBrewingRecipe) {
            cir.setReturnValue(ingredient.is(TheDeepVoidModItems.MISTED_BONE.get()));
        } else if (self instanceof JumpBoostNeedleRecipeBrewingRecipe) {
            cir.setReturnValue(ingredient.is(Items.RABBIT));
        } else if (self instanceof LuckPotionRecipeBrewingRecipe) {
            cir.setReturnValue(ingredient.is(TheDeepVoidModItems.BLESSED_PEARL.get()));
        } else if (self instanceof PoisonNeedleRecipeBrewingRecipe) {
            cir.setReturnValue(ingredient.is(Items.SPIDER_EYE));
        } else if (self instanceof PotionOfVanishmentBrewingRecipe) {
            cir.setReturnValue(ingredient.is(TheDeepVoidModBlocks.BLOCK_OF_MISTED_BONE_PILE.get().asItem()));
        } else if (self instanceof RegenerationNeedleRecipeBrewingRecipe) {
            cir.setReturnValue(ingredient.is(Items.GHAST_TEAR));
        } else if (self instanceof ResistanceNeedleRecipeBrewingRecipe) {
            cir.setReturnValue(ingredient.is(TheDeepVoidModItems.DARK_STEEL_SCRAP.get()));
        } else if (self instanceof RotNeedleRecipeBrewingRecipe
                || self instanceof WitherNeedleRecipeBrewingRecipe) {
            cir.setReturnValue(ingredient.is(TheDeepVoidModItems.ROTTEN_BONE.get()));
        } else if (self instanceof RotPotionRecipeBrewingRecipe) {
            cir.setReturnValue(ingredient.is(TheDeepVoidModItems.ROTFISH.get()));
        } else if (self instanceof SaturationNeedleRecipeBrewingRecipe) {
            cir.setReturnValue(ingredient.is(Items.GOLDEN_APPLE));
        } else if (self instanceof SpeedNeedleRecipeBrewingRecipe) {
            cir.setReturnValue(ingredient.is(Items.SUGAR));
        } else if (self instanceof StrengthNeedleRecipeBrewingRecipe) {
            cir.setReturnValue(ingredient.is(Items.BLAZE_POWDER));
        }
    }
}
