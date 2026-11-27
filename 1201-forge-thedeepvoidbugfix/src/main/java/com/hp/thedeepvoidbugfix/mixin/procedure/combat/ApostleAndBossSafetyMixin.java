package com.hp.thedeepvoidbugfix.mixin.procedure.combat;

import com.hp.thedeepvoidbugfix.config.TdvBugFixConfig;
import com.hp.thedeepvoidbugfix.helper.TdvBugFixHelper;
import net.minecraft.commands.arguments.EntityAnchorArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.eventbus.api.Event;
import net.minecraftforge.registries.ForgeRegistries;
import net.sombrius.thedeepvoid.TheDeepVoidMod;
import net.sombrius.thedeepvoid.configuration.DeepVoidConfigConfiguration;
import net.sombrius.thedeepvoid.entity.ApostleBossEntity;
import net.sombrius.thedeepvoid.entity.BoneBoulderEntity;
import net.sombrius.thedeepvoid.entity.ExecutionerEntity;
import net.sombrius.thedeepvoid.entity.FalseHydraEntity;
import net.sombrius.thedeepvoid.entity.FleshWormEntity;
import net.sombrius.thedeepvoid.init.TheDeepVoidModEntities;
import net.sombrius.thedeepvoid.init.TheDeepVoidModMobEffects;
import net.sombrius.thedeepvoid.network.TheDeepVoidModVariables;
import net.sombrius.thedeepvoid.procedures.ApostleResetAttackStatusProcedure;
import net.sombrius.thedeepvoid.procedures.FalseHydraApplyDebuffProcedure;
import net.sombrius.thedeepvoid.procedures.FalseHydraLaughterProcedure;
import net.sombrius.thedeepvoid.procedures.FalseHydraOnEntityTickUpdateProcedure;
import net.sombrius.thedeepvoid.procedures.FalseHydraPokeProcedure;
import net.sombrius.thedeepvoid.procedures.FalseHydraSummonArmsProcedure;
import net.sombrius.thedeepvoid.procedures.FalseHydraSummonKnockbackArmProcedure;
import net.sombrius.thedeepvoid.procedures.FalseHydraSweepProcedure;
import net.sombrius.thedeepvoid.procedures.FalseHydraThrowBoulderProcedure;
import net.sombrius.thedeepvoid.procedures.FalseHydraVolleyProcedure;
import net.sombrius.thedeepvoid.procedures.WeaverBootsBootsTickEventProcedure;
import net.sombrius.thedeepvoid.procedures.WeaverBossMusicProcedure;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import javax.annotation.Nullable;
import java.util.List;

/**
 * 修复使徒/血肉蠕虫/行刑者、伪九头蛇 Boss 与织魂靴失重软锁：
 * 1. ApostleResetAttackStatusProcedure：移除物理专用服失效的 isSingleplayer() 限制；
 * 2. FalseHydraThrowBoulderProcedure：修复 2*X, 2*Z 重复叠加坐标导致千里外同步加载区块的严重缺陷；
 * 3. FalseHydraOnEntityTickUpdateProcedure：增加存活守卫，禁止复活已死亡的 Boss；
 * 4. WeaverBootsBootsTickEventProcedure：写入 TAG_WEAVER_NO_GRAVITY 标记并在关闭/着地时安全恢复重力。
 */
public final class ApostleAndBossSafetyMixin {

    private ApostleAndBossSafetyMixin() {
    }

    @Mixin(ApostleResetAttackStatusProcedure.class)
    public static abstract class ApostleResetAttackStatusMixin {

        @Inject(
                method = "execute(Lnet/minecraftforge/eventbus/api/Event;Lnet/minecraft/world/level/LevelAccessor;DDDLnet/minecraft/world/entity/Entity;)V",
                at = @At("HEAD"),
                cancellable = true,
                remap = false
        )
        private static void tdvbugfix$fixApostleResetDedicated(
                @Nullable Event event,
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
            if (world == null || world.isClientSide() || entity == null) {
                return;
            }

            Vec3 center = new Vec3(x, y, z);
            AABB range = new AABB(center, center).inflate(20.0);

            List<ApostleBossEntity> apostles = world.getEntitiesOfClass(ApostleBossEntity.class, range, Entity::isAlive);
            if (!apostles.isEmpty()) {
                for (ApostleBossEntity apostle : apostles) {
                    apostle.getEntityData().set(ApostleBossEntity.DATA_doingAttack, false);
                    apostle.getEntityData().set(ApostleBossEntity.DATA_runGrab, false);
                    apostle.getEntityData().set(ApostleBossEntity.DATA_grabbedPlayer, false);
                    apostle.getEntityData().set(ApostleBossEntity.DATA_jumpGrab, false);
                    apostle.getEntityData().set(ApostleBossEntity.DATA_upMotion, false);
                    apostle.getEntityData().set(ApostleBossEntity.DATA_downMotion, false);
                    apostle.getEntityData().set(ApostleBossEntity.DATA_canDoGrab, false);
                    apostle.getEntityData().set(ApostleBossEntity.DATA_spinning, false);
                    apostle.getEntityData().set(ApostleBossEntity.DATA_throwPlayer, false);
                    apostle.getEntityData().set(ApostleBossEntity.DATA_piercedPlayer, false);
                }
                entity.getPersistentData().putBoolean("grabbedByApostle", false);
                entity.getPersistentData().putBoolean("piercedByApostle", false);
                if (entity instanceof LivingEntity living) {
                    living.removeEffect(TheDeepVoidModMobEffects.CHAINED.get());
                }
            }

            List<FleshWormEntity> worms = world.getEntitiesOfClass(FleshWormEntity.class, range, Entity::isAlive);
            List<ExecutionerEntity> executioners = world.getEntitiesOfClass(ExecutionerEntity.class, range, Entity::isAlive);
            if (!worms.isEmpty() || !executioners.isEmpty()) {
                for (FleshWormEntity worm : worms) {
                    worm.getEntityData().set(FleshWormEntity.DATA_attacking, false);
                    worm.getEntityData().set(FleshWormEntity.DATA_spit, false);
                }
                for (ExecutionerEntity exec : executioners) {
                    exec.getEntityData().set(ExecutionerEntity.DATA_attacking, false);
                }
                entity.getPersistentData().putBoolean("grabbedByExecutioner", false);
            }
        }
    }

    @Mixin(FalseHydraThrowBoulderProcedure.class)
    public static abstract class FalseHydraThrowBoulderMixin {

        @Inject(
                method = "execute(Lnet/minecraft/world/level/LevelAccessor;DDDLnet/minecraft/world/entity/Entity;)V",
                at = @At("HEAD"),
                cancellable = true,
                remap = false
        )
        private static void tdvbugfix$fixHydraThrowBoulder(LevelAccessor world, double x, double y, double z, Entity entity, CallbackInfo ci) {
            if (!TdvBugFixConfig.isCombatEffectsAndProceduresEnabled()) {
                return;
            }
            ci.cancel();
            if (world == null || world.isClientSide() || entity == null) {
                return;
            }

            if (entity instanceof FalseHydraEntity hydra) {
                hydra.setAnimation("empty");
                hydra.setAnimation("animation.falseHydra_shoot");
            }
            if (world instanceof Level level) {
                SoundEvent prep = ForgeRegistries.SOUND_EVENTS.getValue(new ResourceLocation("the_deep_void:false_hydra_prepare_slash"));
                if (prep != null) {
                    float pitch = (float) Mth.nextDouble(level.getRandom(), 0.9, 1.1);
                    level.playSound(null, BlockPos.containing(x, y, z), prep, SoundSource.HOSTILE, 3.0F, pitch);
                }
            }

            TheDeepVoidMod.queueServerWork(15, () -> {
                if (!entity.isAlive()) {
                    return;
                }
                LivingEntity target = entity instanceof Mob mob ? mob.getTarget() : null;
                if (target != null) {
                    entity.getPersistentData().putDouble("playerX", target.getX());
                    entity.getPersistentData().putDouble("playerY", target.getY() + 1.6);
                    entity.getPersistentData().putDouble("playerZ", target.getZ());
                    entity.lookAt(EntityAnchorArgument.Anchor.EYES, new Vec3(target.getX(), y, target.getZ()));
                }
            });

            TheDeepVoidMod.queueServerWork(25, () -> {
                if (!entity.isAlive()) {
                    return;
                }
                entity.lookAt(EntityAnchorArgument.Anchor.EYES, new Vec3(
                        entity.getPersistentData().getDouble("playerX"), y, entity.getPersistentData().getDouble("playerZ")));
                if (world instanceof Level level) {
                    SoundEvent swing = ForgeRegistries.SOUND_EVENTS.getValue(new ResourceLocation("the_deep_void:rot_knight_swing_strong"));
                    if (swing != null) {
                        level.playSound(null, BlockPos.containing(entity.getX(), entity.getY(), entity.getZ()), swing, SoundSource.HOSTILE, 3.0F, 0.6F);
                    }
                }
            });

            TheDeepVoidMod.queueServerWork(28, () -> {
                if (!entity.isAlive()) {
                    return;
                }
                entity.lookAt(EntityAnchorArgument.Anchor.EYES, new Vec3(
                        entity.getPersistentData().getDouble("playerX"),
                        entity.getPersistentData().getDouble("playerY"),
                        entity.getPersistentData().getDouble("playerZ")));

                Level entityLevel = entity.level();
                if (!entityLevel.isClientSide()) {
                    BoneBoulderEntity boulder = new BoneBoulderEntity(TheDeepVoidModEntities.BONE_BOULDER.get(), entityLevel);
                    boulder.setOwner(entity);
                    boulder.setBaseDamage(DeepVoidConfigConfiguration.HYDRABOULDER.get());
                    boulder.setKnockback(0);
                    boulder.setSilent(true);
                    boulder.setPos(entity.getX(), entity.getEyeY() - 0.1, entity.getZ());
                    boulder.shoot(entity.getLookAngle().x, entity.getLookAngle().y, entity.getLookAngle().z, 2.0F, 4.0F);
                    entityLevel.addFreshEntity(boulder);

                    SoundEvent throwSound = ForgeRegistries.SOUND_EVENTS.getValue(new ResourceLocation("entity.snowball.throw"));
                    if (throwSound != null) {
                        entityLevel.playSound(null, BlockPos.containing(entity.getX(), entity.getY(), entity.getZ()), throwSound, SoundSource.HOSTILE, 3.0F, 0.5F);
                    }
                }

                if (world instanceof ServerLevel serverLevel) {
                    int count = Mth.nextInt(serverLevel.getRandom(), 4, 8);
                    Vec3 look = entity.getLookAngle();
                    for (int i = 0; i < count; i++) {
                        // 修复原版重复叠加 2*X 与 2*Z 导致同步加载千里外区块的严重错误
                        double spawnX = entity.getX() + Mth.nextInt(serverLevel.getRandom(), -3, 3) + look.x;
                        double spawnY = entity.getY() + 1.0;
                        double spawnZ = entity.getZ() + Mth.nextInt(serverLevel.getRandom(), -3, 3) + look.z;
                        Entity corpse = TheDeepVoidModEntities.FALLING_CORPSE.get()
                                .spawn(serverLevel, BlockPos.containing(spawnX, spawnY, spawnZ), MobSpawnType.MOB_SUMMONED);
                        if (corpse != null) {
                            float randRot = serverLevel.getRandom().nextFloat() * 360.0F;
                            corpse.setYRot(randRot);
                            corpse.setYBodyRot(randRot);
                            corpse.setYHeadRot(randRot);
                            corpse.setXRot(0.0F);
                            corpse.setDeltaMovement(
                                    Math.sin(Math.toRadians(entity.getYRot() + 180.0F)) * 0.25,
                                    0.2,
                                    Math.cos(Math.toRadians(entity.getYRot())) * 0.25
                            );
                        }
                    }
                }
            });
        }
    }

    @Mixin(FalseHydraOnEntityTickUpdateProcedure.class)
    public static abstract class FalseHydraTickUpdateMixin {

        @Inject(
                method = "execute(Lnet/minecraft/world/level/LevelAccessor;DDDLnet/minecraft/world/entity/Entity;)V",
                at = @At("HEAD"),
                cancellable = true,
                remap = false
        )
        private static void tdvbugfix$fixHydraTick(LevelAccessor world, double x, double y, double z, Entity entity, CallbackInfo ci) {
            if (!TdvBugFixConfig.isCombatEffectsAndProceduresEnabled()) {
                return;
            }
            ci.cancel();
            if (world == null || entity == null) {
                return;
            }

            if (!(entity instanceof FalseHydraEntity hydra && hydra.getEntityData().get(FalseHydraEntity.DATA_volley))) {
                entity.setDeltaMovement(new Vec3(0.0, entity.getDeltaMovement().y(), 0.0));
            }

            boolean isAliveBoss = entity instanceof LivingEntity lv && lv.isAlive() && lv.getHealth() > 0.0F;
            LivingEntity target = entity instanceof Mob mob ? mob.getTarget() : null;
            if (target != null && isAliveBoss && entity instanceof FalseHydraEntity hydra) {
                int chance = hydra.getEntityData().get(FalseHydraEntity.DATA_attackChance);
                hydra.getEntityData().set(FalseHydraEntity.DATA_attackChance, chance + 1);
                entity.lookAt(EntityAnchorArgument.Anchor.EYES, new Vec3(target.getX(), target.getY(), target.getZ()));
            }

            if (entity instanceof FalseHydraEntity hydra && isAliveBoss) {
                int chance = hydra.getEntityData().get(FalseHydraEntity.DATA_attackChance);
                if (chance == 60) {
                    hydra.getEntityData().set(FalseHydraEntity.DATA_attackChance, 61);
                    FalseHydraApplyDebuffProcedure.execute(world, entity);
                } else if (chance == 140) {
                    hydra.getEntityData().set(FalseHydraEntity.DATA_attackChance, 141);
                    FalseHydraPokeProcedure.execute(world, entity);
                } else if (chance == 180) {
                    hydra.getEntityData().set(FalseHydraEntity.DATA_attackChance, 181);
                    FalseHydraSummonArmsProcedure.execute(world, x, y, z, entity);
                } else if (chance == 230) {
                    hydra.getEntityData().set(FalseHydraEntity.DATA_attackChance, 231);
                    BlockPos hitPos = entity.level().clip(new ClipContext(
                            entity.getEyePosition(1.0F),
                            entity.getEyePosition(1.0F).add(entity.getViewVector(1.0F).scale(4.0)),
                            ClipContext.Block.COLLIDER,
                            ClipContext.Fluid.NONE,
                            entity
                    )).getBlockPos();
                    if (world.getNearestPlayer(hitPos.getX(), entity.getY(), hitPos.getZ(), 9.0, true) != null) {
                        FalseHydraSweepProcedure.execute(world, x, z, entity);
                    } else {
                        FalseHydraThrowBoulderProcedure.execute(world, x, y, z, entity);
                    }
                } else if (chance == 295) {
                    hydra.getEntityData().set(FalseHydraEntity.DATA_attackChance, 296);
                    hydra.setAnimation("empty");
                    hydra.setAnimation("animation.falseHydra_volley");
                    if (world instanceof Level level && !level.isClientSide()) {
                        SoundEvent sound = ForgeRegistries.SOUND_EVENTS.getValue(new ResourceLocation("the_deep_void:false_hydra_prepare_bite"));
                        if (sound != null) {
                            level.playSound(null, BlockPos.containing(entity.getX(), entity.getY(), entity.getZ()), sound, SoundSource.HOSTILE, 4.0F, 0.8F);
                        }
                    }
                    if (!world.isClientSide()) {
                        TheDeepVoidMod.queueServerWork(30, () -> {
                            if (!hydra.isAlive() || hydra.getHealth() <= 0.0F) {
                                return;
                            }
                            hydra.getEntityData().set(FalseHydraEntity.DATA_volley, true);
                            if (world instanceof Level level && !level.isClientSide()) {
                                SoundEvent slide = ForgeRegistries.SOUND_EVENTS.getValue(new ResourceLocation("the_deep_void:false_hydra_slide"));
                                if (slide != null) {
                                    level.playSound(null, BlockPos.containing(hydra.getX(), hydra.getY(), hydra.getZ()), slide, SoundSource.HOSTILE, 3.0F, 1.0F);
                                }
                            }
                        });
                    }
                } else if (chance == 376) {
                    hydra.getEntityData().set(FalseHydraEntity.DATA_volley, false);
                    hydra.getEntityData().set(FalseHydraEntity.DATA_attackChance, 0);
                }
            }

            FalseHydraVolleyProcedure.execute(world, x, y, z, entity);
            FalseHydraSummonKnockbackArmProcedure.execute(world, x, y, z);
            FalseHydraLaughterProcedure.execute(world, x, y, z, entity);
            WeaverBossMusicProcedure.execute(world, x, y, z, entity);

            List<Player> nearbyPlayers = world.getEntitiesOfClass(
                    Player.class, AABB.ofSize(new Vec3(x, y, z), 64.0, 64.0, 64.0), p -> true);
            // 仅在 Boss 存活且血量 > 0 时回血，彻底防止死亡动画期间复活已死 Boss
            if (nearbyPlayers.isEmpty()) {
                if (entity instanceof LivingEntity lv && lv.isAlive() && lv.getHealth() > 0.0F && lv.getHealth() < lv.getMaxHealth()) {
                    lv.heal(1.0F);
                }
            } else if (!world.isClientSide()) {
                for (Player p : nearbyPlayers) {
                    p.addEffect(new MobEffectInstance(TheDeepVoidModMobEffects.WEAVER_CURSE.get(), 5, 0, false, false));
                    if (p.hasEffect(TheDeepVoidModMobEffects.BRAIN_FOG.get())) {
                        p.removeEffect(TheDeepVoidModMobEffects.BRAIN_FOG.get());
                    }
                }
            }
        }
    }

    @Mixin(WeaverBootsBootsTickEventProcedure.class)
    public static abstract class WeaverBootsTickMixin {

        @Inject(
                method = "execute(Lnet/minecraft/world/level/LevelAccessor;DDDLnet/minecraft/world/entity/Entity;)V",
                at = @At("HEAD"),
                cancellable = true,
                remap = false
        )
        private static void tdvbugfix$fixWeaverBootsGravity(LevelAccessor world, double x, double y, double z, Entity entity, CallbackInfo ci) {
            if (!TdvBugFixConfig.isCombatEffectsAndProceduresEnabled()) {
                return;
            }
            ci.cancel();
            if (world == null || entity == null) {
                return;
            }

            boolean wantNoGravity = entity.getCapability(TheDeepVoidModVariables.PLAYER_VARIABLES_CAPABILITY, null)
                    .orElse(new TheDeepVoidModVariables.PlayerVariables()).noGravity;
            boolean inAir = !world.getBlockState(BlockPos.containing(x, y - 1.0, z)).canOcclude();

            if (inAir && wantNoGravity) {
                if (!entity.isNoGravity()) {
                    entity.setNoGravity(true);
                }
                if (!world.isClientSide()) {
                    entity.getPersistentData().putBoolean(TdvBugFixHelper.TAG_WEAVER_NO_GRAVITY, true);
                }
            } else if (entity.isNoGravity() && (!wantNoGravity || entity.getPersistentData().getBoolean(TdvBugFixHelper.TAG_WEAVER_NO_GRAVITY))) {
                entity.setNoGravity(false);
                if (!world.isClientSide()) {
                    entity.getPersistentData().remove(TdvBugFixHelper.TAG_WEAVER_NO_GRAVITY);
                }
                if (inAir && !wantNoGravity && entity instanceof LivingEntity living && !living.level().isClientSide()) {
                    living.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, 180, 0, false, false));
                }
            }
        }
    }
}
