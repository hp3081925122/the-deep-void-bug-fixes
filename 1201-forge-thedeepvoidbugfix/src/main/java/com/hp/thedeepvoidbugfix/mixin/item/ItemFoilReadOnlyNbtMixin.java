package com.hp.thedeepvoidbugfix.mixin.item;

import com.hp.thedeepvoidbugfix.config.TdvBugFixConfig;
import net.minecraft.world.item.ItemStack;
import net.sombrius.thedeepvoid.procedures.BismuthVialHasItemGlowingEffectProcedure;
import net.sombrius.thedeepvoid.procedures.GrimScytheHasItemGlowingEffectProcedure;
import net.sombrius.thedeepvoid.procedures.TheHarvestHasItemGlowingEffectProcedure;
import net.sombrius.thedeepvoid.procedures.VoidPendantHasItemGlowingEffectProcedure;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * 修复 MCR-22：拦截全部 4 个 isFoil 发光判断过程（覆盖 6 个物品），
 * 在物品栈没有 NBT 时直接返回 false，消除每帧渲染调用 getOrCreateTag() 强建空 NBT 污染。
 */
@Mixin(value = {
        BismuthVialHasItemGlowingEffectProcedure.class,
        GrimScytheHasItemGlowingEffectProcedure.class,
        TheHarvestHasItemGlowingEffectProcedure.class,
        VoidPendantHasItemGlowingEffectProcedure.class
}, remap = false)
public abstract class ItemFoilReadOnlyNbtMixin {

    @Inject(method = "execute", at = @At("HEAD"), cancellable = true, remap = false)
    private static void tdvbugfix$returnFalseWhenNoTag(ItemStack itemstack, CallbackInfoReturnable<Boolean> cir) {
        if (TdvBugFixConfig.isCombatEffectsAndProceduresEnabled() && (itemstack == null || !itemstack.hasTag())) {
            cir.setReturnValue(false);
        }
    }
}
