package com.hp.thedeepvoidbugfix.mixin.entity;

import com.hp.thedeepvoidbugfix.config.TdvBugFixConfig;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.sombrius.thedeepvoid.entity.AcidSpitEntity;
import net.sombrius.thedeepvoid.entity.AmbrosiaSpitEntity;
import net.sombrius.thedeepvoid.entity.BarbedArrowEntity;
import net.sombrius.thedeepvoid.entity.BigShadeArrowEntity;
import net.sombrius.thedeepvoid.entity.BloodSpikeEntity;
import net.sombrius.thedeepvoid.entity.BloodSpitEntity;
import net.sombrius.thedeepvoid.entity.BloodshotEntity;
import net.sombrius.thedeepvoid.entity.BloodthirstyClawsBloodSpitEntity;
import net.sombrius.thedeepvoid.entity.BoneBallProjectileEntity;
import net.sombrius.thedeepvoid.entity.BoneBoulderEntity;
import net.sombrius.thedeepvoid.entity.BrightFlareShotEntity;
import net.sombrius.thedeepvoid.entity.DarkDaggerEntity;
import net.sombrius.thedeepvoid.entity.FlareEntity;
import net.sombrius.thedeepvoid.entity.FleshArrowEntity;
import net.sombrius.thedeepvoid.entity.FleshFlareShotEntity;
import net.sombrius.thedeepvoid.entity.GoldenBloodshotEntity;
import net.sombrius.thedeepvoid.entity.GoldenFlareShotEntity;
import net.sombrius.thedeepvoid.entity.GoldenRotArrowEntity;
import net.sombrius.thedeepvoid.entity.GooBlockEntity;
import net.sombrius.thedeepvoid.entity.GreaterXpBottleEntity;
import net.sombrius.thedeepvoid.entity.GrimHookEntity;
import net.sombrius.thedeepvoid.entity.HookEntity;
import net.sombrius.thedeepvoid.entity.IchorFlameShotEntity;
import net.sombrius.thedeepvoid.entity.IchorFlareShotEntity;
import net.sombrius.thedeepvoid.entity.IchorSpitEntity;
import net.sombrius.thedeepvoid.entity.InvisibleEntity;
import net.sombrius.thedeepvoid.entity.IronSpikeEntity;
import net.sombrius.thedeepvoid.entity.KunaiEntity;
import net.sombrius.thedeepvoid.entity.LavenditeShardProjEntity;
import net.sombrius.thedeepvoid.entity.ManiacShotgunPelletEntity;
import net.sombrius.thedeepvoid.entity.NeedlefishProjEntity;
import net.sombrius.thedeepvoid.entity.PerilBulletEntity;
import net.sombrius.thedeepvoid.entity.PerilBulletNoCooldownEntity;
import net.sombrius.thedeepvoid.entity.PoisonKnifeEntity;
import net.sombrius.thedeepvoid.entity.PusBallProjectileEntity;
import net.sombrius.thedeepvoid.entity.RedFlareShotEntity;
import net.sombrius.thedeepvoid.entity.RotKnifeEntity;
import net.sombrius.thedeepvoid.entity.RottenDartProjectileEntity;
import net.sombrius.thedeepvoid.entity.ShadeArrowEntity;
import net.sombrius.thedeepvoid.entity.ShadowArrowEntity;
import net.sombrius.thedeepvoid.entity.ShotgunPelletEntity;
import net.sombrius.thedeepvoid.entity.SoulFusedShotEntity;
import net.sombrius.thedeepvoid.entity.SoulHookEntity;
import net.sombrius.thedeepvoid.entity.SpiteArrowEntity;
import net.sombrius.thedeepvoid.entity.StalkerTreatThrownEntity;
import net.sombrius.thedeepvoid.entity.SulfurBombProjEntity;
import net.sombrius.thedeepvoid.entity.SulfurFlareShotEntity;
import net.sombrius.thedeepvoid.entity.TenebrisCultroEntity;
import net.sombrius.thedeepvoid.entity.ThrowableIchorProjEntity;
import net.sombrius.thedeepvoid.entity.ThrownNoxiousBrewEntity;
import net.sombrius.thedeepvoid.entity.VoidArrowEntity;
import net.sombrius.thedeepvoid.entity.VoidPelletEntity;
import net.sombrius.thedeepvoid.entity.VoidriumFlareShotEntity;
import net.sombrius.thedeepvoid.entity.XpFlareShotEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * 修复 MCR-18 与 MCR-19（通用端，覆盖两版的 AbstractArrow 弹射物）：
 * 1. getPickupItem() 返回副本，杜绝静态 PROJECTILE_ITEM 单例数量归零污染；
 * 2. doPostHurtEffects() 保护箭头计数不低于 0，防止负数下溢；
 * 3. tick() 服务端禁用落地即毁弹射物的生存拾取（阻断 13 种真实物品弹射物卡网/盾反刷弹药），
 *    并施加可配置最大存活刻上限与无主无重力弹射物快速清理，彻底解决卡黏液网或无主永久滞空泄漏。
 */
@Pseudo
@Mixin(value = {
        AcidSpitEntity.class,
        AmbrosiaSpitEntity.class,
        BarbedArrowEntity.class,
        BigShadeArrowEntity.class,
        BloodSpikeEntity.class,
        BloodSpitEntity.class,
        BloodshotEntity.class,
        BloodthirstyClawsBloodSpitEntity.class,
        BoneBallProjectileEntity.class,
        BoneBoulderEntity.class,
        BrightFlareShotEntity.class,
        DarkDaggerEntity.class,
        FlareEntity.class,
        FleshArrowEntity.class,
        FleshFlareShotEntity.class,
        GoldenBloodshotEntity.class,
        GoldenFlareShotEntity.class,
        GoldenRotArrowEntity.class,
        GooBlockEntity.class,
        GreaterXpBottleEntity.class,
        GrimHookEntity.class,
        HookEntity.class,
        IchorFlameShotEntity.class,
        IchorFlareShotEntity.class,
        IchorSpitEntity.class,
        InvisibleEntity.class,
        IronSpikeEntity.class,
        KunaiEntity.class,
        LavenditeShardProjEntity.class,
        ManiacShotgunPelletEntity.class,
        NeedlefishProjEntity.class,
        PerilBulletEntity.class,
        PerilBulletNoCooldownEntity.class,
        PoisonKnifeEntity.class,
        PusBallProjectileEntity.class,
        RedFlareShotEntity.class,
        RotKnifeEntity.class,
        RottenDartProjectileEntity.class,
        ShadeArrowEntity.class,
        ShadowArrowEntity.class,
        ShotgunPelletEntity.class,
        SoulFusedShotEntity.class,
        SoulHookEntity.class,
        SpiteArrowEntity.class,
        StalkerTreatThrownEntity.class,
        SulfurBombProjEntity.class,
        SulfurFlareShotEntity.class,
        TenebrisCultroEntity.class,
        ThrowableIchorProjEntity.class,
        ThrownNoxiousBrewEntity.class,
        VoidArrowEntity.class,
        VoidPelletEntity.class,
        VoidriumFlareShotEntity.class,
        XpFlareShotEntity.class
}, targets = {
        "net.sombrius.thedeepvoid.entity.VoidSpitEntity"
})
public abstract class AbstractArrowProjectilesFixMixin extends AbstractArrow {
    protected AbstractArrowProjectilesFixMixin(EntityType<? extends AbstractArrow> entityType, Level level) {
        super(entityType, level);
    }

    @Inject(method = "getPickupItem", at = @At("RETURN"), cancellable = true)
    private void tdv$copyStaticProjectileItem(CallbackInfoReturnable<ItemStack> cir) {
        if (!TdvBugFixConfig.isEntitiesAndProjectilesEnabled()) {
            return;
        }
        ItemStack stack = cir.getReturnValue();
        if (stack != null && !stack.isEmpty()) {
            cir.setReturnValue(stack.copy());
        }
    }

    @Redirect(
            method = "doPostHurtEffects",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/world/entity/LivingEntity;setArrowCount(I)V"
            )
    )
    private void tdv$clampNonNegativeArrowCount(LivingEntity target, int arrowCount) {
        if (!TdvBugFixConfig.isEntitiesAndProjectilesEnabled()) {
            target.setArrowCount(arrowCount);
            return;
        }
        target.setArrowCount(Math.max(0, arrowCount));
    }

    @Inject(method = "tick", at = @At("HEAD"), cancellable = true)
    private void tdv$enforceLifetimeAndPickupSafety(CallbackInfo ci) {
        if (!TdvBugFixConfig.isEntitiesAndProjectilesEnabled() || this.level().isClientSide()) {
            return;
        }
        // 两版的弹射物均在落地时直接 discard，强制禁用生存拾取防止卡黏液网/盾反同 tick 刷弹药
        if (this.pickup == AbstractArrow.Pickup.ALLOWED) {
            this.pickup = AbstractArrow.Pickup.DISALLOWED;
        }

        int maxLifetime = TdvBugFixConfig.getProjectileMaxLifetimeTicks();
        if (this.tickCount >= maxLifetime) {
            this.discard();
            ci.cancel();
            return;
        }

        // 无重力弹射物在发射者死亡/跨维/离线变为无主后原定时清理失效，超过安全窗口后自动销毁
        if (this.isNoGravity() && this.getOwner() == null && this.tickCount >= Math.min(100, maxLifetime)) {
            this.discard();
            ci.cancel();
        }
    }
}
