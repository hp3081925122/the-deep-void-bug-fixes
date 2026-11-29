package com.hp.thedeepvoidbugfix.mixin.item;

import com.hp.thedeepvoidbugfix.config.TdvBugFixConfig;
import com.hp.thedeepvoidbugfix.helper.TdvBugFixHelper;
import net.minecraft.world.item.ItemStack;
import net.sombrius.thedeepvoid.item.VoidedHeartItem;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * 修复虚空之心（VoidedHeartItem）参与工作台合成留存时直接返回空白 new ItemStack(this)，
 * 导致原有附魔、铁砧自定义名称与全部 NBT 被彻底清空的问题（MCR-66）。
 */
@Mixin(VoidedHeartItem.class)
public abstract class VoidedHeartCraftingRemainingMixin {
    // Forge IForgeItem#getCraftingRemainingItem(ItemStack) 为非混淆方法，必须使用 remap = false
    @Inject(
            method = "getCraftingRemainingItem(Lnet/minecraft/world/item/ItemStack;)Lnet/minecraft/world/item/ItemStack;",
            at = @At("HEAD"),
            cancellable = true,
            remap = false
    )
    private void tdvbugfix$preserveVoidedHeartNbtOnCraft(ItemStack itemstack, CallbackInfoReturnable<ItemStack> cir) {
        if (!TdvBugFixConfig.isCombatEffectsAndProceduresEnabled()) {
            return;
        }
        cir.setReturnValue(TdvBugFixHelper.createPreservedCraftingRemaining(itemstack));
    }
}
