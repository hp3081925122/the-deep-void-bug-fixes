package com.hp.thedeepvoidbugfix.mixin.core;

import com.hp.thedeepvoidbugfix.config.TdvBugFixConfig;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.sombrius.thedeepvoid.item.ApostasyItem;
import net.sombrius.thedeepvoid.item.BlackHoleItem;
import net.sombrius.thedeepvoid.item.DoubleBarrelShotgunItem;
import net.sombrius.thedeepvoid.item.EldritchMawItem;
import net.sombrius.thedeepvoid.item.HeresyItem;
import net.sombrius.thedeepvoid.item.MisanthropyItem;
import net.sombrius.thedeepvoid.item.OnyxFlareGunItem;
import net.sombrius.thedeepvoid.item.PerilItem;
import net.sombrius.thedeepvoid.item.PerilOffHandItem;
import net.sombrius.thedeepvoid.item.VehemenceItem;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * 修复 B1-P1：为 10 把原 getEnchantmentValue() == 0 且部分无耐久的枪械、黑洞与信号枪
 * 补齐合理附魔力（10）与可附魔判定，使 Akimbo、Marksman、PointBlank 等附魔可在附魔台正常生效。
 */
@Mixin(Item.class)
public abstract class GunEnchantabilityMixin {

    @Unique
    private boolean tdvbugfix$isEnchantableDeepVoidGun() {
        Object self = this;
        return self instanceof PerilItem
                || self instanceof PerilOffHandItem
                || self instanceof BlackHoleItem
                || self instanceof OnyxFlareGunItem
                || self instanceof HeresyItem
                || self instanceof ApostasyItem
                || self instanceof MisanthropyItem
                || self instanceof EldritchMawItem
                || self instanceof DoubleBarrelShotgunItem
                || self instanceof VehemenceItem;
    }

    @Inject(method = "getEnchantmentValue", at = @At("HEAD"), cancellable = true)
    private void tdvbugfix$gunEnchantmentValue(CallbackInfoReturnable<Integer> cir) {
        if (TdvBugFixConfig.isCoreAndVariablesEnabled() && tdvbugfix$isEnchantableDeepVoidGun()) {
            cir.setReturnValue(10);
        }
    }

    @Inject(method = "isEnchantable", at = @At("HEAD"), cancellable = true)
    private void tdvbugfix$gunIsEnchantable(ItemStack stack, CallbackInfoReturnable<Boolean> cir) {
        if (TdvBugFixConfig.isCoreAndVariablesEnabled() && tdvbugfix$isEnchantableDeepVoidGun()) {
            cir.setReturnValue(stack != null && stack.getCount() == 1);
        }
    }
}
