package com.hp.thedeepvoidbugfix.mixin.entity;

import com.hp.thedeepvoidbugfix.config.TdvBugFixConfig;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.AreaEffectCloud;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.projectile.ThrownPotion;
import net.minecraft.world.level.Level;
import net.sombrius.thedeepvoid.entity.ThumperEntityEntity;
import net.sombrius.thedeepvoid.procedures.ThumperEntityEntityIsHurtProcedure;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * 修复 MCR-21 与 MCR-29（ThumperEntityEntity）：
 * 1. hurt() 头部放行 DamageTypeTags.BYPASSES_INVULNERABILITY，且 /kill 清理不刷出多余物品；
 * 2. 先校验全部免疫伤害与有效伤害量再调用 super.hurt()，仅在受击成功且 !isRemoved() 时按幂等锁执行一次销毁与掉落，
 *    彻底封堵同 tick 多段伤害刷多份 THUMPER 与免疫伤害误掉落漏洞。
 */
@Mixin(ThumperEntityEntity.class)
public abstract class ThumperEntityHurtOrderMixin extends PathfinderMob {
    @Unique
    private boolean tdv$broken;

    protected ThumperEntityHurtOrderMixin(EntityType<? extends PathfinderMob> entityType, Level level) {
        super(entityType, level);
    }

    @Unique
    private static boolean tdv$isImmuneDamage(DamageSource source) {
        Entity direct = source.getDirectEntity();
        return source.is(DamageTypes.IN_FIRE)
                || direct instanceof ThrownPotion
                || direct instanceof AreaEffectCloud
                || source.is(DamageTypes.FALL)
                || source.is(DamageTypes.CACTUS)
                || source.is(DamageTypes.DROWN)
                || source.is(DamageTypes.LIGHTNING_BOLT)
                || source.is(DamageTypes.FALLING_ANVIL)
                || source.is(DamageTypes.DRAGON_BREATH)
                || source.is(DamageTypes.WITHER)
                || source.is(DamageTypes.WITHER_SKULL);
    }

    @Inject(method = "hurt", at = @At("HEAD"), cancellable = true)
    private void tdv$fixThumperHurtOrder(DamageSource source, float amount, CallbackInfoReturnable<Boolean> cir) {
        if (!TdvBugFixConfig.isEntitiesAndProjectilesEnabled() || source == null) {
            return;
        }
        if (source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
            this.tdv$broken = true;
            cir.setReturnValue(super.hurt(source, amount));
            return;
        }
        if (this.tdv$broken || this.isRemoved() || !this.isAlive() || amount <= 0.0F || tdv$isImmuneDamage(source)) {
            cir.setReturnValue(false);
            return;
        }
        boolean hurtResult = super.hurt(source, amount);
        if (hurtResult && !this.tdv$broken && !this.isRemoved() && !this.level().isClientSide() && source.getEntity() != null) {
            this.tdv$broken = true;
            ThumperEntityEntityIsHurtProcedure.execute(this.level(), this.getX(), this.getY(), this.getZ(), this, source.getEntity());
        }
        cir.setReturnValue(hurtResult);
    }
}
