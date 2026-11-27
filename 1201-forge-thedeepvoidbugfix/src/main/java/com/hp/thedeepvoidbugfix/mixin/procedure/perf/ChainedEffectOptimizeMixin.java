package com.hp.thedeepvoidbugfix.mixin.procedure.perf;

import com.hp.thedeepvoidbugfix.config.TdvBugFixConfig;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.sombrius.thedeepvoid.TheDeepVoidMod;
import net.sombrius.thedeepvoid.entity.ApostleBossEntity;
import net.sombrius.thedeepvoid.init.TheDeepVoidModItems;
import net.sombrius.thedeepvoid.init.TheDeepVoidModMobEffects;
import net.sombrius.thedeepvoid.init.TheDeepVoidModParticleTypes;
import net.sombrius.thedeepvoid.procedures.ChainedOnEffectActiveTickProcedure;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.List;

/**
 * 修复 ChainedOnEffectActiveTickProcedure 在粒子循环内重复 40 格实体扫描、18 处除零与 4 格近距解除死代码分支（MCR-32）。
 */
@Mixin(ChainedOnEffectActiveTickProcedure.class)
public abstract class ChainedEffectOptimizeMixin {

    @Inject(method = "execute", at = @At("HEAD"), cancellable = true, remap = false)
    private static void tdvbugfix$optimizeChainedTick(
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
        if (world == null || entity == null) {
            return;
        }

        Vec3 center = new Vec3(x, y, z);
        if (entity instanceof Player) {
            // 单次查找 40 格内最近的使徒 Boss，彻底替代循环体内上百次重复扫描与流排序
            List<ApostleBossEntity> apostles = world.getEntitiesOfClass(
                    ApostleBossEntity.class,
                    AABB.ofSize(center, 40.0, 40.0, 40.0),
                    Entity::isAlive
            );
            ApostleBossEntity nearestApostle = tdvbugfix$findNearest(apostles, center);
            if (nearestApostle != null) {
                // 优先恢复原本被 40 格判断遮蔽而永不可达的 4 格近距解除分支
                if (Math.abs(nearestApostle.getX() - x) <= 2.0
                        && Math.abs(nearestApostle.getY() - y) <= 2.0
                        && Math.abs(nearestApostle.getZ() - z) <= 2.0) {
                    if (!world.isClientSide() && entity instanceof LivingEntity living) {
                        MobEffect chained = TheDeepVoidModMobEffects.CHAINED.get();
                        if (living.hasEffect(chained)) {
                            // 延迟 1 tick 移除，避免在 applyEffectTick 迭代 activeEffects 期间触发并发修改异常
                            TheDeepVoidMod.queueServerWork(1, () -> {
                                if (living.isAlive() && !living.isRemoved() && living.hasEffect(chained)) {
                                    living.removeEffect(chained);
                                }
                            });
                        }
                    }
                    return;
                }

                int amplifier = 0;
                if (entity instanceof LivingEntity living) {
                    MobEffectInstance inst = living.getEffect(TheDeepVoidModMobEffects.CHAINED.get());
                    if (inst != null) {
                        amplifier = inst.getAmplifier();
                    }
                }
                if (amplifier == 0) {
                    entity.setDeltaMovement(Vec3.ZERO);
                } else {
                    entity.setDeltaMovement(new Vec3(
                            (nearestApostle.getX() - entity.getX()) * 0.1,
                            (nearestApostle.getY() - entity.getY()) * 0.1,
                            (nearestApostle.getZ() - entity.getZ()) * 0.1
                    ));
                }

                if (world instanceof ServerLevel serverLevel) {
                    tdvbugfix$spawnChainLine(
                            serverLevel,
                            entity.getX(),
                            entity.getY() + entity.getBbHeight() / 1.4,
                            entity.getZ(),
                            nearestApostle.getX(),
                            nearestApostle.getY() + 1.8,
                            nearestApostle.getZ()
                    );
                }
                return;
            }
        }

        // 未绑定使徒时，仅单次扫描 20 格半径内持有锁链护手或自适应利爪的生物
        Item chainGauntlet = TheDeepVoidModItems.CHAIN_GAUNTLET.get();
        Item adaptiveClaw = TheDeepVoidModItems.ADAPTIVE_CLAW.get();
        List<LivingEntity> holders = world.getEntitiesOfClass(
                LivingEntity.class,
                new AABB(center, center).inflate(20.0),
                other -> {
                    if (other == entity || !other.isAlive()) {
                        return false;
                    }
                    Item held = other.getMainHandItem().getItem();
                    return held == chainGauntlet || held == adaptiveClaw;
                }
        );
        if (holders.isEmpty()) {
            return;
        }

        LivingEntity nearestHolder = tdvbugfix$findNearest(holders, center);
        if (nearestHolder == null) {
            return;
        }
        entity.setDeltaMovement(new Vec3(
                (nearestHolder.getX() - entity.getX()) * 0.1,
                (nearestHolder.getY() - entity.getY()) * 0.1,
                (nearestHolder.getZ() - entity.getZ()) * 0.1
        ));
        if (world instanceof ServerLevel serverLevel) {
            tdvbugfix$spawnChainLine(
                    serverLevel,
                    entity.getX(),
                    entity.getY() + entity.getBbHeight() / 1.4,
                    entity.getZ(),
                    nearestHolder.getX(),
                    nearestHolder.getY() + 1.4,
                    nearestHolder.getZ()
            );
        }
    }

    @Unique
    private static <T extends Entity> T tdvbugfix$findNearest(List<T> entities, Vec3 center) {
        T best = null;
        double bestDistSq = Double.MAX_VALUE;
        for (T candidate : entities) {
            double distSq = candidate.distanceToSqr(center);
            if (distSq < bestDistSq) {
                bestDistSq = distSq;
                best = candidate;
            }
        }
        return best;
    }

    /**
     * 使用参数化线性插值绘制锁链粒子，彻底消除单轴重合导致的除零 NaN 并限制发包上限。
     */
    @Unique
    private static void tdvbugfix$spawnChainLine(
            ServerLevel level,
            double x1,
            double y1,
            double z1,
            double x2,
            double y2,
            double z2) {
        double dx = x2 - x1;
        double dy = y2 - y1;
        double dz = z2 - z1;
        double dist = Math.sqrt(dx * dx + dy * dy + dz * dz);
        if (dist < 0.25 || Double.isNaN(dist)) {
            return;
        }
        SimpleParticleType particle = TheDeepVoidModParticleTypes.CHAIN.get();
        int steps = Mth.clamp((int) Math.ceil(dist / 0.45), 1, 32);
        for (int i = 1; i <= steps; i++) {
            double t = (double) i / (double) (steps + 1);
            level.sendParticles(particle, x1 + dx * t, y1 + dy * t, z1 + dz * t, 1, 0.0, 0.0, 0.0, 0.0);
        }
    }
}
