package com.hp.thedeepvoidbugfix.mixin.potion;

import com.hp.thedeepvoidbugfix.config.TdvBugFixConfig;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.phys.AABB;
import net.sombrius.thedeepvoid.procedures.VanishOnEffectActiveTickProcedure;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 修复 MCR-32：VanishOnEffectActiveTickProcedure 仅服务端运行，
 * 静态缓存 the_deep_void:boss 标签并改为直接查询 Mob.class（移除 24^3 全实体流排序）。
 */
@Mixin(value = VanishOnEffectActiveTickProcedure.class, remap = false)
public abstract class VanishActiveTickMixin {

    @Unique
    private static final TagKey<EntityType<?>> TDV_BOSS_TAG =
            TagKey.create(Registries.ENTITY_TYPE, new ResourceLocation("the_deep_void", "boss"));

    @Inject(method = "execute", at = @At("HEAD"), cancellable = true)
    private static void tdvbugfix$optimizedVanishTick(
            LevelAccessor world,
            double x,
            double y,
            double z,
            Entity entity,
            CallbackInfo ci) {
        if (!TdvBugFixConfig.isCombatEffectsAndProceduresEnabled()) {
            return;
        }
        ci.cancel();
        if (!(entity instanceof LivingEntity living) || living.level().isClientSide()) {
            return;
        }
        if (!living.hasEffect(MobEffects.INVISIBILITY)) {
            return;
        }
        AABB box = living.getBoundingBox().inflate(12.0);
        for (Mob mob : living.level().getEntitiesOfClass(Mob.class, box, m -> m.getTarget() == living && !m.getType().is(TDV_BOSS_TAG))) {
            mob.setTarget(null);
        }
    }
}
