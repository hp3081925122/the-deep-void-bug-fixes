package com.hp.thedeepvoidbugfix.mixin.core;

import com.hp.thedeepvoidbugfix.config.TdvBugFixConfig;
import com.hp.thedeepvoidbugfix.helper.TdvBugFixHelper;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.Enchantments;
import net.sombrius.thedeepvoid.enchantment.AkimboEnchantment;
import net.sombrius.thedeepvoid.enchantment.BoneWalkerEnchantment;
import net.sombrius.thedeepvoid.enchantment.CurseOfBloodMendingEnchantment;
import net.sombrius.thedeepvoid.enchantment.MarksmanEnchantment;
import net.sombrius.thedeepvoid.enchantment.PointBlankEnchantment;
import net.sombrius.thedeepvoid.enchantment.QuickTriggerEnchantment;
import net.sombrius.thedeepvoid.enchantment.RadianceEnchantment;
import net.sombrius.thedeepvoid.enchantment.ScourgeOfFleshEnchantment;
import net.sombrius.thedeepvoid.init.TheDeepVoidModEnchantments;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * 修复 B1-P1（MCR-36）：优化 8 个自定义附魔的 checkCompatibility，
 * 用零分配直接引用比较替代每次检查创建 List.of(...)。
 */
@Mixin({
        AkimboEnchantment.class,
        BoneWalkerEnchantment.class,
        CurseOfBloodMendingEnchantment.class,
        MarksmanEnchantment.class,
        PointBlankEnchantment.class,
        QuickTriggerEnchantment.class,
        RadianceEnchantment.class,
        ScourgeOfFleshEnchantment.class
})
public abstract class EnchantmentCompatibilityMixin {

    @Inject(method = "checkCompatibility", at = @At("HEAD"), cancellable = true)
    private void tdvbugfix$fastCheckCompatibility(Enchantment other, CallbackInfoReturnable<Boolean> cir) {
        if (!TdvBugFixConfig.isCoreAndVariablesEnabled()) {
            return;
        }
        Object self = this;
        if (self == other) {
            cir.setReturnValue(false);
            return;
        }
        // 新版增加三种互斥附魔，由原作按完整的互斥表判断。
        if (TdvBugFixHelper.has1996Content() && (self instanceof AkimboEnchantment
                || self instanceof MarksmanEnchantment || self instanceof PointBlankEnchantment)) {
            return;
        }
        if (self instanceof AkimboEnchantment) {
            cir.setReturnValue(other != TheDeepVoidModEnchantments.MARKSMAN.get()
                    && other != TheDeepVoidModEnchantments.POINT_BLANK.get());
        } else if (self instanceof BoneWalkerEnchantment) {
            cir.setReturnValue(other != Enchantments.SOUL_SPEED);
        } else if (self instanceof CurseOfBloodMendingEnchantment) {
            cir.setReturnValue(other != Enchantments.MENDING);
        } else if (self instanceof MarksmanEnchantment) {
            cir.setReturnValue(other != TheDeepVoidModEnchantments.POINT_BLANK.get()
                    && other != TheDeepVoidModEnchantments.AKIMBO.get());
        } else if (self instanceof PointBlankEnchantment) {
            cir.setReturnValue(other != TheDeepVoidModEnchantments.MARKSMAN.get()
                    && other != TheDeepVoidModEnchantments.AKIMBO.get());
        } else if (self instanceof QuickTriggerEnchantment) {
            cir.setReturnValue(other != TheDeepVoidModEnchantments.DIMENSIONAL_BURST.get());
        } else if (self instanceof RadianceEnchantment) {
            cir.setReturnValue(other != Enchantments.SMITE
                    && other != Enchantments.BANE_OF_ARTHROPODS
                    && other != TheDeepVoidModEnchantments.SCOURGE_OF_FLESH.get()
                    && other != Enchantments.SHARPNESS);
        } else if (self instanceof ScourgeOfFleshEnchantment) {
            cir.setReturnValue(other != Enchantments.BANE_OF_ARTHROPODS
                    && other != Enchantments.SMITE
                    && other != Enchantments.SHARPNESS
                    && other != TheDeepVoidModEnchantments.RADIANCE.get());
        }
    }
}
