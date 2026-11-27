package com.hp.thedeepvoidbugfix.mixin.item;

import com.hp.thedeepvoidbugfix.config.TdvBugFixConfig;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.sombrius.thedeepvoid.item.BloodyChainsawItem;
import net.sombrius.thedeepvoid.item.ClawScytheItem;
import net.sombrius.thedeepvoid.item.HammerAndChiselItem;
import net.sombrius.thedeepvoid.item.IchorGreatswordItem;
import net.sombrius.thedeepvoid.item.RotTongueItem;
import net.sombrius.thedeepvoid.item.StingerItem;
import net.sombrius.thedeepvoid.item.TheCatcherItem;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

import java.util.function.Consumer;

/**
 * 修复 MCR-23：修正全部 7 把自定义近战武器在 hurtEnemy 中将受害目标 target 错传给 hurtAndBreak 的缺陷，
 * 改为传入攻击者 attacker，使创造模式不扣耐久且武器损毁粒子与音效在攻击者主手正确播放。
 */
@Mixin({
        BloodyChainsawItem.class,
        ClawScytheItem.class,
        HammerAndChiselItem.class,
        IchorGreatswordItem.class,
        RotTongueItem.class,
        StingerItem.class,
        TheCatcherItem.class
})
public abstract class MeleeWeaponHurtEnemyDurabilityMixin {

    @Redirect(
            method = "hurtEnemy",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/world/item/ItemStack;hurtAndBreak(ILnet/minecraft/world/entity/LivingEntity;Ljava/util/function/Consumer;)V"
            )
    )
    private void tdvbugfix$useAttackerForDurability(
            ItemStack instance,
            int amount,
            LivingEntity wrongTarget,
            Consumer<LivingEntity> onBroken,
            ItemStack stack,
            LivingEntity target,
            LivingEntity attacker) {
        LivingEntity holder = TdvBugFixConfig.isCombatEffectsAndProceduresEnabled() && attacker != null
                ? attacker
                : wrongTarget;
        instance.hurtAndBreak(amount, holder, onBroken);
    }
}
