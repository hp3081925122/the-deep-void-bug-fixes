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
import net.sombrius.thedeepvoid.entity.SleepingPrimordialCrawlerEntity;
import net.sombrius.thedeepvoid.procedures.SleepingPrimordialCrawlerEntityIsHurtProcedure;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * 修复 MCR-21 与 MCR-29（SleepingPrimordialCrawlerEntity）：
 * 1. hurt() 优先放行 DamageTypeTags.BYPASSES_INVULNERABILITY，且 /kill 击杀时不误唤醒 Boss；
 * 2. 过滤免疫环境伤害并施加幂等锁与 !isRemoved() 守卫，彻底阻断同 tick 多段攻击双刷原始骨爬者 Boss。
 */
@Mixin(SleepingPrimordialCrawlerEntity.class)
public abstract class SleepingPrimordialCrawlerHurtOrderMixin extends PathfinderMob {
    @Unique
    private boolean tdv$awakened;

    protected SleepingPrimordialCrawlerHurtOrderMixin(EntityType<? extends PathfinderMob> entityType, Level level) {
        super(entityType, level);
    }

    @Unique
    private static boolean tdv$isImmuneEnvironmentalDamage(DamageSource source) {
        Entity direct = source.getDirectEntity();
        return source.is(DamageTypes.IN_FIRE)
                || direct instanceof ThrownPotion
                || direct instanceof AreaEffectCloud
                || source.is(DamageTypes.FALL)
                || source.is(DamageTypes.CACTUS)
                || source.is(DamageTypes.DROWN)
                || source.is(DamageTypes.LIGHTNING_BOLT)
                || source.is(DamageTypeTags.IS_EXPLOSION)
                || source.is(DamageTypes.FALLING_ANVIL)
                || source.is(DamageTypes.DRAGON_BREATH)
                || source.is(DamageTypes.WITHER)
                || source.is(DamageTypes.WITHER_SKULL);
    }

    @Inject(method = "hurt", at = @At("HEAD"), cancellable = true)
    private void tdv$guardSleepingCrawlerHurt(DamageSource source, float amount, CallbackInfoReturnable<Boolean> cir) {
        if (!TdvBugFixConfig.isEntitiesAndProjectilesEnabled() || source == null) {
            return;
        }
        if (source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
            this.tdv$awakened = true;
            cir.setReturnValue(super.hurt(source, amount));
            return;
        }
        if (this.tdv$awakened || this.isRemoved() || !this.isAlive() || amount <= 0.0F || tdv$isImmuneEnvironmentalDamage(source)) {
            cir.setReturnValue(false);
            return;
        }
        if (source.getEntity() != null) {
            if (!this.level().isClientSide()) {
                this.tdv$awakened = true;
                SleepingPrimordialCrawlerEntityIsHurtProcedure.execute(this.level(), this.getX(), this.getY(), this.getZ(), this);
            }
            cir.setReturnValue(false);
            return;
        }
        cir.setReturnValue(false);
    }

    @Inject(method = "die", at = @At("HEAD"), cancellable = true)
    private void tdv$guardSleepingCrawlerDie(DamageSource source, CallbackInfo ci) {
        if (!TdvBugFixConfig.isEntitiesAndProjectilesEnabled()) {
            return;
        }
        if (this.tdv$awakened || (source != null && source.is(DamageTypeTags.BYPASSES_INVULNERABILITY))) {
            super.die(source);
            ci.cancel();
            return;
        }
        this.tdv$awakened = true;
    }
}
