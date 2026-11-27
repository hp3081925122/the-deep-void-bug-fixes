package com.hp.thedeepvoidbugfix.mixin.core;

import com.hp.thedeepvoidbugfix.config.TdvBugFixConfig;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.sombrius.thedeepvoid.enchantment.AkimboEnchantment;
import net.sombrius.thedeepvoid.enchantment.ConservationEnchantment;
import net.sombrius.thedeepvoid.enchantment.DimensionalBurstEnchantment;
import net.sombrius.thedeepvoid.enchantment.MarksmanEnchantment;
import net.sombrius.thedeepvoid.enchantment.PointBlankEnchantment;
import net.sombrius.thedeepvoid.enchantment.QuickTriggerEnchantment;
import net.sombrius.thedeepvoid.enchantment.RadianceEnchantment;
import net.sombrius.thedeepvoid.enchantment.ScourgeOfFleshEnchantment;
import net.sombrius.thedeepvoid.enchantment.VoidVisionEnchantment;
import net.sombrius.thedeepvoid.init.TheDeepVoidModItems;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * 修复 B1-P1（MCR-36）：优化 9 个自定义附魔的 canApplyAtEnchantingTable，
 * 使用静态缓存 TagKey 与直接 Item 引用比较替代每次查询构造 Ingredient/ItemStack 数组。
 */
@Mixin(value = {
        AkimboEnchantment.class,
        ConservationEnchantment.class,
        DimensionalBurstEnchantment.class,
        MarksmanEnchantment.class,
        PointBlankEnchantment.class,
        QuickTriggerEnchantment.class,
        RadianceEnchantment.class,
        ScourgeOfFleshEnchantment.class,
        VoidVisionEnchantment.class
}, remap = false)
public abstract class EnchantmentFixesMixin {

    @Unique
    private static final TagKey<Item> TDV_GUNS_TAG = ItemTags.create(new ResourceLocation("the_deep_void", "guns"));

    @Inject(method = "canApplyAtEnchantingTable", at = @At("HEAD"), cancellable = true)
    private void tdvbugfix$fastCanApplyAtEnchantingTable(ItemStack stack, CallbackInfoReturnable<Boolean> cir) {
        if (!TdvBugFixConfig.isCoreAndVariablesEnabled()) {
            return;
        }
        if (stack == null || stack.isEmpty()) {
            cir.setReturnValue(false);
            return;
        }
        Object self = this;
        if (self instanceof AkimboEnchantment) {
            cir.setReturnValue(stack.is(TheDeepVoidModItems.PERIL.get()) || stack.is(TheDeepVoidModItems.PERIL_OFF_HAND.get()));
        } else if (self instanceof ConservationEnchantment) {
            cir.setReturnValue(stack.is(TheDeepVoidModItems.ONYX_FLARE_GUN.get()));
        } else if (self instanceof DimensionalBurstEnchantment || self instanceof QuickTriggerEnchantment) {
            cir.setReturnValue(stack.is(TheDeepVoidModItems.BLACK_HOLE.get()));
        } else if (self instanceof MarksmanEnchantment || self instanceof PointBlankEnchantment) {
            cir.setReturnValue(stack.is(TDV_GUNS_TAG) || stack.is(TheDeepVoidModItems.PERIL_OFF_HAND.get()));
        } else if (self instanceof RadianceEnchantment || self instanceof ScourgeOfFleshEnchantment) {
            cir.setReturnValue(stack.is(ItemTags.AXES) || stack.is(ItemTags.SWORDS));
        } else if (self instanceof VoidVisionEnchantment) {
            cir.setReturnValue(stack.is(Items.SPYGLASS));
        }
    }
}
