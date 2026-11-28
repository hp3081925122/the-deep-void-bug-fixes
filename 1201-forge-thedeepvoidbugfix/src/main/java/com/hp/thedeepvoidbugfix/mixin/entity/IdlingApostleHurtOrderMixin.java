package com.hp.thedeepvoidbugfix.mixin.entity;

import com.hp.thedeepvoidbugfix.config.TdvBugFixConfig;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.AreaEffectCloud;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.ThrownPotion;
import net.minecraft.world.level.Level;
import net.sombrius.thedeepvoid.entity.IdlingApostleEntity;
import net.sombrius.thedeepvoid.procedures.IdlingApostleEntityIsHurtProcedure;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * 修复 MCR-21 与 MCR-29（IdlingApostleEntity）：
 * 1. hurt() 优先放行 DamageTypeTags.BYPASSES_INVULNERABILITY，且 /kill 击杀时不误唤醒 Boss；
 * 2. 过滤无效/免疫环境伤害并施加幂等唤醒锁与 !isRemoved() 检查，阻断同 tick 多段攻击或双人击中双刷 Boss。
 */
@Mixin(IdlingApostleEntity.class)
public abstract class IdlingApostleHurtOrderMixin extends PathfinderMob {
    @Unique
    private boolean tdv$awakened;

    protected IdlingApostleHurtOrderMixin(EntityType<? extends PathfinderMob> entityType, Level level) {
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
    private void tdv$guardIdlingApostleHurt(DamageSource source, float amount, CallbackInfoReturnable<Boolean> cir) {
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
        // 原设计允许玩家通过攻击唤醒沉睡使徒，仅在服务端对首次有效玩家伤害幂等触发一次
        Entity attacker = source.getEntity();
        if (attacker instanceof Player) {
            if (!this.level().isClientSide()) {
                this.tdv$awakened = true;
                IdlingApostleEntityIsHurtProcedure.execute(this.level(), this.getX(), this.getY(), this.getZ(), this, attacker);
            }
            cir.setReturnValue(false);
            return;
        }
        cir.setReturnValue(false);
    }

    @Inject(method = "die", at = @At("HEAD"), cancellable = true)
    private void tdv$guardIdlingApostleDie(DamageSource source, CallbackInfo ci) {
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
