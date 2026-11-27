package com.hp.thedeepvoidbugfix.mixin.procedure.perf;

import com.hp.thedeepvoidbugfix.config.TdvBugFixConfig;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.sombrius.thedeepvoid.procedures.EntityImmobilizerItemInInventoryTickProcedure;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.List;

/**
 * 修复 EntityImmobilizerItemInInventoryTickProcedure 双端每 tick 扫描 600 格全实体、NBT 污染与药水刷屏（MCR-32/MCR-22/MCR-27）。
 */
@Mixin(EntityImmobilizerItemInInventoryTickProcedure.class)
public abstract class EntityImmobilizerOptimizeMixin {

    @Inject(method = "execute", at = @At("HEAD"), cancellable = true, remap = false)
    private static void tdvbugfix$optimizeImmobilizer(
            LevelAccessor world,
            double x,
            double y,
            double z,
            Entity entity,
            ItemStack itemstack,
            CallbackInfo ci) {
        if (!TdvBugFixConfig.isCombatEffectsAndProceduresEnabled()) {
            return;
        }
        ci.cancel();
        if (!(world instanceof ServerLevel serverLevel) || entity == null || itemstack == null) {
            return;
        }
        // 每 2 tick 同步冻结周围 64 格半径内的 LivingEntity，大幅降低服务端负载
        if ((entity.tickCount & 1) != 0) {
            return;
        }

        boolean glowEnabled = itemstack.hasTag() && itemstack.getTag().getBoolean("glow");
        boolean refreshEffects = glowEnabled && (entity.tickCount % 10 == 0);
        Vec3 center = new Vec3(x, y, z);
        List<LivingEntity> targets = serverLevel.getEntitiesOfClass(
                LivingEntity.class,
                new AABB(center, center).inflate(64.0),
                living -> living != entity && living.isAlive()
        );
        for (LivingEntity target : targets) {
            target.setDeltaMovement(Vec3.ZERO);
            if (refreshEffects) {
                MobEffectInstance glowing = target.getEffect(MobEffects.GLOWING);
                if (glowing == null || glowing.getDuration() < 15) {
                    target.addEffect(new MobEffectInstance(MobEffects.GLOWING, 30, 0, false, false));
                }
                MobEffectInstance slow = target.getEffect(MobEffects.MOVEMENT_SLOWDOWN);
                if (slow == null || slow.getDuration() < 15 || slow.getAmplifier() < 99) {
                    target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 30, 99, false, false));
                }
            }
        }
    }
}
