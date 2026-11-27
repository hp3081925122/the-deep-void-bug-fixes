package com.hp.thedeepvoidbugfix.mixin.potion;

import com.hp.thedeepvoidbugfix.config.TdvBugFixConfig;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.phys.AABB;
import net.sombrius.thedeepvoid.procedures.RottenHeartOnEffectActiveTickProcedure;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 修复 MCR-27 与 MCR-32：RottenHeartOnEffectActiveTickProcedure 仅在服务端运行，
 * 节流刷新隐身效果并改为直接查询 Mob.class（移除无意义的 Entity.class 流排序）。
 */
@Mixin(value = RottenHeartOnEffectActiveTickProcedure.class, remap = false)
public abstract class RottenHeartActiveTickMixin {

    @Inject(method = "execute", at = @At("HEAD"), cancellable = true)
    private static void tdvbugfix$optimizedRottenHeartTick(LevelAccessor world, Entity entity, CallbackInfo ci) {
        if (!TdvBugFixConfig.isCombatEffectsAndProceduresEnabled()) {
            return;
        }
        ci.cancel();
        if (!(entity instanceof LivingEntity living) || living.level().isClientSide()) {
            return;
        }
        MobEffectInstance invis = living.getEffect(MobEffects.INVISIBILITY);
        if (invis == null || invis.getDuration() <= 2) {
            living.addEffect(new MobEffectInstance(MobEffects.INVISIBILITY, 10, 0, false, false));
        }
        AABB box = living.getBoundingBox().inflate(10.0);
        for (Mob mob : living.level().getEntitiesOfClass(Mob.class, box, m -> m.getTarget() == living)) {
            mob.setTarget(null);
        }
    }
}
