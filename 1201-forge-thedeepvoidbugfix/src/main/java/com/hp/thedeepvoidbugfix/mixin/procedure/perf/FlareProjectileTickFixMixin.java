package com.hp.thedeepvoidbugfix.mixin.procedure.perf;

import com.hp.thedeepvoidbugfix.config.TdvBugFixConfig;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.sombrius.thedeepvoid.entity.LightEntity;
import net.sombrius.thedeepvoid.init.TheDeepVoidModEntities;
import net.sombrius.thedeepvoid.procedures.FlareWhileProjectileFlyingTickProcedure;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 修复 FlareWhileProjectileFlyingTickProcedure 每 tick 塞入 workQueue 并每 tick 刷持久 LightEntity 的严重泄漏（MCR-01/MCR-15）。
 */
@Mixin(FlareWhileProjectileFlyingTickProcedure.class)
public abstract class FlareProjectileTickFixMixin {

    @Inject(method = "execute", at = @At("HEAD"), cancellable = true, remap = false)
    private static void tdvbugfix$fixFlareProjectileTick(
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

        if (world.isClientSide()) {
            world.addParticle(ParticleTypes.FLASH, x, y, z, 0.0, -0.1, 0.0);
            world.addParticle(ParticleTypes.END_ROD, x, y, z, 0.0, -0.1, 0.0);
            return;
        }

        if (world instanceof ServerLevel serverLevel) {
            RandomSource random = serverLevel.getRandom();
            serverLevel.sendParticles(
                    ParticleTypes.FIREWORK,
                    x,
                    y,
                    z,
                    3,
                    Mth.nextDouble(random, -0.025, 0.025),
                    -0.5,
                    Mth.nextDouble(random, -0.025, 0.025),
                    0.1
            );

            // 使用 tickCount 定时销毁，彻底消除每 tick 入队 queueServerWork(48)
            if (entity.tickCount >= 48) {
                entity.discard();
                return;
            }

            // 禁止每 tick 刷 48 个持久 LightEntity，改为每 8 tick 且局部去重限量生成
            if (entity.tickCount > 0 && entity.tickCount <= 40 && entity.tickCount % 8 == 0) {
                Vec3 center = new Vec3(x, y, z);
                boolean hasNearbyLight = !serverLevel.getEntitiesOfClass(
                        LightEntity.class,
                        new AABB(center, center).inflate(2.5),
                        Entity::isAlive
                ).isEmpty();
                if (!hasNearbyLight) {
                    int totalNearby = serverLevel.getEntitiesOfClass(
                            LightEntity.class,
                            new AABB(center, center).inflate(16.0),
                            Entity::isAlive
                    ).size();
                    if (totalNearby < 12) {
                        Entity spawned = TheDeepVoidModEntities.LIGHT.get().spawn(
                                serverLevel,
                                BlockPos.containing(x, y, z),
                                MobSpawnType.MOB_SUMMONED
                        );
                        if (spawned != null) {
                            spawned.setYRot(random.nextFloat() * 360.0F);
                        }
                    }
                }
            }
        }
    }
}
