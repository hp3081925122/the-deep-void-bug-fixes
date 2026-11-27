package com.hp.thedeepvoidbugfix.mixin.entity;

import com.hp.thedeepvoidbugfix.config.TdvBugFixConfig;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.level.Level;
import net.sombrius.thedeepvoid.entity.HiveFangsEntity;
import net.sombrius.thedeepvoid.entity.LightEntity;
import net.sombrius.thedeepvoid.entity.MimicEntity;
import net.sombrius.thedeepvoid.entity.SummonedHiveFangsEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * 修复 MCR-29：为全部 4 个 /kill 与虚空无法击杀的实体（Light、Mimic、HiveFangs、SummonedHiveFangs）
 * 在 hurt() 入口强制放行 DamageTypeTags.BYPASSES_INVULNERABILITY，直接调用 super.hurt()。
 */
@Mixin({
        LightEntity.class,
        MimicEntity.class,
        HiveFangsEntity.class,
        SummonedHiveFangsEntity.class
})
public abstract class UnkillableEntitiesBypassMixin extends PathfinderMob {
    protected UnkillableEntitiesBypassMixin(EntityType<? extends PathfinderMob> entityType, Level level) {
        super(entityType, level);
    }

    @Inject(method = "hurt", at = @At("HEAD"), cancellable = true)
    private void tdv$allowBypassInvulnerabilityDamage(DamageSource source, float amount, CallbackInfoReturnable<Boolean> cir) {
        if (!TdvBugFixConfig.isEntitiesAndProjectilesEnabled() || source == null) {
            return;
        }
        if (source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
            cir.setReturnValue(super.hurt(source, amount));
        }
    }
}
