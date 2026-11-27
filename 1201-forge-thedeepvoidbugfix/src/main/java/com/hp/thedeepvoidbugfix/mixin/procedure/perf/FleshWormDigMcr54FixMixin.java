package com.hp.thedeepvoidbugfix.mixin.procedure.perf;

import com.hp.thedeepvoidbugfix.config.TdvBugFixConfig;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.registries.ForgeRegistries;
import net.sombrius.thedeepvoid.TheDeepVoidMod;
import net.sombrius.thedeepvoid.entity.FleshWormEntity;
import net.sombrius.thedeepvoid.procedures.FleshWormDigProcedure;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 修复 FleshWormDigProcedure 的 3 处 MCR-54 动态随机循环边界、延迟回调存活校验与目标坐标安全缓存。
 */
@Mixin(FleshWormDigProcedure.class)
public abstract class FleshWormDigMcr54FixMixin {

    @Unique
    private static final ResourceLocation TDV_SOUND_IMPACT =
            new ResourceLocation("the_deep_void", "primordial_crawler_impact");

    @Inject(method = "execute", at = @At("HEAD"), cancellable = true, remap = false)
    private static void tdvbugfix$fixFleshWormDig(
            LevelAccessor world,
            Entity entity,
            CallbackInfo ci) {
        if (!TdvBugFixConfig.isCombatEffectsAndProceduresEnabled()) {
            return;
        }
        ci.cancel();
        if (!(world instanceof ServerLevel serverLevel) || entity == null || !entity.isAlive()) {
            return;
        }

        if (entity instanceof FleshWormEntity worm) {
            worm.getEntityData().set(FleshWormEntity.DATA_attacking, true);
            worm.setAnimation("empty");
            worm.setAnimation("animation.fleshWorm_dig");
        }

        tdvbugfix$scheduleDigWave(serverLevel, entity, 35, 40);
        tdvbugfix$scheduleDigWave(serverLevel, entity, 55, 60);
        tdvbugfix$scheduleDigWave(serverLevel, entity, 75, 80);

        TheDeepVoidMod.queueServerWork(105, () -> {
            if (!entity.isRemoved() && entity instanceof FleshWormEntity worm) {
                worm.getEntityData().set(FleshWormEntity.DATA_attacking, false);
            }
        });
    }

    @Unique
    private static void tdvbugfix$scheduleDigWave(ServerLevel serverLevel, Entity entity, int teleportDelay, int impactDelay) {
        TheDeepVoidMod.queueServerWork(teleportDelay, () -> {
            if (!entity.isAlive() || entity.isRemoved()) {
                return;
            }
            LivingEntity target = entity instanceof Mob mob ? mob.getTarget() : null;
            if (target != null && target.isAlive()) {
                entity.teleportTo(target.getX(), target.getY(), target.getZ());
            }
        });

        TheDeepVoidMod.queueServerWork(impactDelay, () -> {
            if (!entity.isAlive() || entity.isRemoved()) {
                return;
            }
            RandomSource random = serverLevel.getRandom();
            double ex = entity.getX();
            double ey = entity.getY();
            double ez = entity.getZ();

            SoundEvent impactSound = ForgeRegistries.SOUND_EVENTS.getValue(TDV_SOUND_IMPACT);
            if (impactSound != null) {
                serverLevel.playSound(null, BlockPos.containing(ex, ey, ez), impactSound, SoundSource.HOSTILE, 1.0F, 1.0F);
            }

            // 前置求值循环次数，修复 MCR-54 动态随机循环边界并复用世界随机源
            int blockId = Block.getId(serverLevel.getBlockState(BlockPos.containing(ex, ey - 1.0, ez)));
            int burstCount = Mth.nextInt(random, 4, 8);
            for (int i = 0; i < burstCount; i++) {
                serverLevel.levelEvent(
                        2001,
                        BlockPos.containing(
                                ex + Mth.nextInt(random, -3, 3) + 0.5,
                                ey + Mth.nextInt(random, 0, 1),
                                ez + Mth.nextInt(random, -3, 3) + 0.5
                        ),
                        blockId
                );
            }

            Vec3 center = new Vec3(ex, ey, ez);
            DamageSource mobAttack = new DamageSource(
                    serverLevel.registryAccess().registryOrThrow(Registries.DAMAGE_TYPE).getHolderOrThrow(DamageTypes.MOB_ATTACK),
                    entity
            );
            for (LivingEntity victim : serverLevel.getEntitiesOfClass(
                    LivingEntity.class, new AABB(center, center).inflate(1.0), e -> e != entity && e.isAlive())) {
                victim.hurt(mobAttack, 18.0F);
            }
        });
    }
}
