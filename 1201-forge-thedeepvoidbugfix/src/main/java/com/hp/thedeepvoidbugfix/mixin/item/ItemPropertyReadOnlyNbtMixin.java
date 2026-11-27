package com.hp.thedeepvoidbugfix.mixin.item;

import com.hp.thedeepvoidbugfix.config.TdvBugFixConfig;
import net.minecraft.world.item.ItemStack;
import net.sombrius.thedeepvoid.procedures.BallAndChainPropertyValueProviderProcedure;
import net.sombrius.thedeepvoid.procedures.BismuthVialPropertyValueProviderProcedure;
import net.sombrius.thedeepvoid.procedures.BlackHolePropertyValueProviderProcedure;
import net.sombrius.thedeepvoid.procedures.BloodBowPropertyValueProviderProcedure;
import net.sombrius.thedeepvoid.procedures.BloodyChainsawPropertyValueProviderProcedure;
import net.sombrius.thedeepvoid.procedures.ClawScythePropertyValueProviderProcedure;
import net.sombrius.thedeepvoid.procedures.HammerAndChiselPropertyValueProviderProcedure;
import net.sombrius.thedeepvoid.procedures.HunterBowValueProviderProcedure;
import net.sombrius.thedeepvoid.procedures.KnivesGlovePropertyValueProviderProcedure;
import net.sombrius.thedeepvoid.procedures.NervesOfSteelPropertyValueProvider2Procedure;
import net.sombrius.thedeepvoid.procedures.NervesOfSteelPropertyValueProviderProcedure;
import net.sombrius.thedeepvoid.procedures.OnyxFlareGunPropertyValueProviderProcedure;
import net.sombrius.thedeepvoid.procedures.RotTonguePropertyValueProviderProcedure;
import net.sombrius.thedeepvoid.procedures.ShadestormPropertyValueProviderProcedure;
import net.sombrius.thedeepvoid.procedures.SharpshooterValueProviderProcedure;
import net.sombrius.thedeepvoid.procedures.TheCatcherPropertyValueProviderProcedure;
import net.sombrius.thedeepvoid.procedures.VoidBowPropertyProcedure;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * 修复 MCR-22：拦截全部 17 个 ItemProperties 谓词过程类，在物品栈不存在 NBT 时直接返回 0.0，
 * 杜绝每帧模型渲染调用 getOrCreateTag() 强行污染干净物品栈的 NBT。
 */
@Mixin(value = {
        BallAndChainPropertyValueProviderProcedure.class,
        BismuthVialPropertyValueProviderProcedure.class,
        BlackHolePropertyValueProviderProcedure.class,
        BloodBowPropertyValueProviderProcedure.class,
        BloodyChainsawPropertyValueProviderProcedure.class,
        ClawScythePropertyValueProviderProcedure.class,
        HammerAndChiselPropertyValueProviderProcedure.class,
        HunterBowValueProviderProcedure.class,
        KnivesGlovePropertyValueProviderProcedure.class,
        NervesOfSteelPropertyValueProvider2Procedure.class,
        NervesOfSteelPropertyValueProviderProcedure.class,
        OnyxFlareGunPropertyValueProviderProcedure.class,
        RotTonguePropertyValueProviderProcedure.class,
        ShadestormPropertyValueProviderProcedure.class,
        SharpshooterValueProviderProcedure.class,
        TheCatcherPropertyValueProviderProcedure.class,
        VoidBowPropertyProcedure.class
}, remap = false)
public abstract class ItemPropertyReadOnlyNbtMixin {

    @Inject(method = "execute", at = @At("HEAD"), cancellable = true, remap = false)
    private static void tdvbugfix$returnZeroWhenNoTag(ItemStack itemstack, CallbackInfoReturnable<Double> cir) {
        if (TdvBugFixConfig.isCombatEffectsAndProceduresEnabled() && (itemstack == null || !itemstack.hasTag())) {
            cir.setReturnValue(0.0);
        }
    }
}
