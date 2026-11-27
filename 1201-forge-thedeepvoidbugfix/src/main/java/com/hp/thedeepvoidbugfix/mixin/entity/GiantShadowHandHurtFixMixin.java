package com.hp.thedeepvoidbugfix.mixin.entity;

import com.hp.thedeepvoidbugfix.config.TdvBugFixConfig;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.Level;
import net.sombrius.thedeepvoid.entity.GiantShadowHandEntity;
import net.sombrius.thedeepvoid.procedures.GiantShadowHandEntityIsHurtProcedure;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * 修复 MCR-21 与 MCR-29（GiantShadowHandEntity）：
 * 优先放行 DamageTypeTags.BYPASSES_INVULNERABILITY（确保 /kill 与虚空可清除），
 * 同时正确生效 GiantShadowHandEntityIsHurtProcedure 返回的 boolean 受击门控，修复原方法丢弃返回值的问题。
 */
@Mixin(GiantShadowHandEntity.class)
public abstract class GiantShadowHandHurtFixMixin extends Monster {
    protected GiantShadowHandHurtFixMixin(EntityType<? extends Monster> entityType, Level level) {
        super(entityType, level);
    }

    @Inject(method = "hurt", at = @At("HEAD"), cancellable = true)
    private void tdv$fixGiantShadowHandHurtGate(DamageSource source, float amount, CallbackInfoReturnable<Boolean> cir) {
        if (!TdvBugFixConfig.isEntitiesAndProjectilesEnabled() || source == null) {
            return;
        }
        if (source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
            cir.setReturnValue(super.hurt(source, amount));
            return;
        }
        if (!GiantShadowHandEntityIsHurtProcedure.execute()) {
            cir.setReturnValue(false);
        }
    }
}
