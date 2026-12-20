package com.hp.thedeepvoidbugfix.mixin.client;

import org.spongepowered.asm.mixin.Pseudo;
import com.hp.thedeepvoidbugfix.config.TdvBugFixConfig;
import net.minecraft.world.item.ItemStack;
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
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * 覆盖两版的 AbstractArrow 弹射物类的客户端 getItem()，返回副本防止静态 PROJECTILE_ITEM 单例被渲染器损坏（MCR-18/MCR-44）。
 */
@Pseudo
@Mixin(value = {
        AcidSpitEntity.class,
        AmbrosiaSpitEntity.class,
        BarbedArrowEntity.class,
        BigShadeArrowEntity.class,
        BloodshotEntity.class,
        BloodSpikeEntity.class,
        BloodSpitEntity.class,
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
}, targets = "net.sombrius.thedeepvoid.entity.VoidSpitEntity")
public abstract class ProjectileClientItemCopyMixin {

    @Inject(method = "getItem", at = @At("RETURN"), cancellable = true)
    private void tdvbugfix$copyProjectileRenderItem(CallbackInfoReturnable<ItemStack> cir) {
        if (!TdvBugFixConfig.isClientRenderOptimizationEnabled()) {
            return;
        }
        ItemStack stack = cir.getReturnValue();
        if (stack != null && !stack.isEmpty()) {
            cir.setReturnValue(stack.copy());
        }
    }
}
