package com.hp.thedeepvoidbugfix.mixin.entity;

import com.hp.thedeepvoidbugfix.config.TdvBugFixConfig;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.Level;
import net.sombrius.thedeepvoid.entity.FleshWormEntity;
import net.sombrius.thedeepvoid.procedures.FleshWormEntityIsHurtProcedure;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * 修复 MCR-21 与 MCR-29（FleshWormEntity）：
 * 1. hurt() 优先放行 DamageTypeTags.BYPASSES_INVULNERABILITY，并正确承接 FleshWormEntityIsHurtProcedure 的 boolean 门控返回值；
 * 2. readAdditionalSaveData() 读档后自动重置易失战斗状态锁（attacking/spawning/teleporting/spit），根治重启存档后永久瘫痪软锁。
 */
@Mixin(FleshWormEntity.class)
public abstract class FleshWormFixMixin extends Monster {
    protected FleshWormFixMixin(EntityType<? extends Monster> entityType, Level level) {
        super(entityType, level);
    }

    @Inject(method = "hurt", at = @At("HEAD"), cancellable = true)
    private void tdv$fixFleshWormHurtGate(DamageSource source, float amount, CallbackInfoReturnable<Boolean> cir) {
        if (!TdvBugFixConfig.isEntitiesAndProjectilesEnabled() || source == null) {
            return;
        }
        if (source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
            cir.setReturnValue(super.hurt(source, amount));
            return;
        }
        if (!FleshWormEntityIsHurtProcedure.execute(this)) {
            cir.setReturnValue(false);
            return;
        }
        if (source.is(DamageTypes.FALL) || source.is(DamageTypes.DROWN)) {
            cir.setReturnValue(false);
            return;
        }
        cir.setReturnValue(super.hurt(source, amount));
    }

    @Inject(method = "readAdditionalSaveData", at = @At("TAIL"))
    private void tdv$resetVolatileCombatLocksOnLoad(CompoundTag compound, CallbackInfo ci) {
        if (!TdvBugFixConfig.isEntitiesAndProjectilesEnabled()) {
            return;
        }
        // 停服或卸载区块会清空 workQueue 中的解锁回调，读档后必须复位易失技能状态锁防止永久卡死
        this.entityData.set(FleshWormEntity.DATA_attacking, false);
        this.entityData.set(FleshWormEntity.DATA_spawning, false);
        this.entityData.set(FleshWormEntity.DATA_teleporting, false);
        this.entityData.set(FleshWormEntity.DATA_spit, false);
    }
}
