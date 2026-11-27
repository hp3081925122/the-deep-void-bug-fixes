package com.hp.thedeepvoidbugfix.mixin.procedure.perf;

import com.hp.thedeepvoidbugfix.config.TdvBugFixConfig;
import com.hp.thedeepvoidbugfix.helper.TdvBugFixHelper;
import net.minecraft.commands.arguments.EntityAnchorArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.registries.ForgeRegistries;
import net.sombrius.thedeepvoid.TheDeepVoidMod;
import net.sombrius.thedeepvoid.configuration.DeepVoidConfigConfiguration;
import net.sombrius.thedeepvoid.entity.FalseHydraSingingEntity;
import net.sombrius.thedeepvoid.init.TheDeepVoidModEntities;
import net.sombrius.thedeepvoid.network.TheDeepVoidModVariables;
import net.sombrius.thedeepvoid.procedures.FalseHydraSingingOnEntityTickUpdateProcedure;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 修复 FalseHydraSingingOnEntityTickUpdateProcedure 在 60 tick 内连发 120 次 /stopsound @a、无幂等锁与重复扫描的问题（MCR-34/MCR-16）。
 */
@Mixin(FalseHydraSingingOnEntityTickUpdateProcedure.class)
public abstract class FalseHydraSingingStopSoundFixMixin {

    @Unique
    private static final ResourceLocation TDV_SOUND_SING = new ResourceLocation("the_deep_void", "false_hydra_sing");
    @Unique
    private static final ResourceLocation TDV_SOUND_SING_DISTORTED = new ResourceLocation("the_deep_void", "false_hydra_sing_distorted");
    @Unique
    private static final ResourceLocation TDV_SOUND_SLIDE = new ResourceLocation("the_deep_void", "false_hydra_slide");
    @Unique
    private static final ResourceKey<Level> TDV_DIM_DEEP_VOID = ResourceKey.create(Registries.DIMENSION, new ResourceLocation("the_deep_void", "deep_void"));
    @Unique
    private static final String TDV_TAG_SOUND_STOPPED = "tdvbugfix_sing_stopped";

    @Inject(method = "execute", at = @At("HEAD"), cancellable = true, remap = false)
    private static void tdvbugfix$fixFalseHydraSingingTick(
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
        if (world == null || entity == null || entity.isRemoved()) {
            return;
        }

        // 客户端仅维持退场滑行表现，所有状态变更与音频广播归服务端权威控制
        if (!(world instanceof ServerLevel serverLevel)) {
            if (entity instanceof FalseHydraSingingEntity singing && singing.getEntityData().get(FalseHydraSingingEntity.DATA_despawn)) {
                entity.setDeltaMovement(new Vec3(
                        Math.sin(Math.toRadians(entity.getYRot() + 180.0F)) * -2.0,
                        -1.0,
                        Math.cos(Math.toRadians(entity.getYRot())) * -2.0
                ));
            }
            return;
        }

        if (entity.isInWall()) {
            entity.teleportTo(x, y + 1.0, z);
        }

        if (entity instanceof FalseHydraSingingEntity singing) {
            int timer = singing.getEntityData().get(FalseHydraSingingEntity.DATA_timer);
            if (timer >= DeepVoidConfigConfiguration.HYDRASINGINGDESPAWNTIMER.get()) {
                tdvbugfix$stopSingingOnce(serverLevel, entity, x, y, z);
                entity.discard();
                return;
            }
            singing.getEntityData().set(FalseHydraSingingEntity.DATA_timer, timer + 1);
        }

        Player closePlayer = serverLevel.getNearestPlayer(entity, 30.0);
        if (closePlayer == null) {
            if (entity instanceof FalseHydraSingingEntity singing) {
                int singCooldown = singing.getEntityData().get(FalseHydraSingingEntity.DATA_sing);
                if (singCooldown <= 0) {
                    boolean mediumRange = serverLevel.getNearestPlayer(entity, 50.0) != null;
                    singing.getEntityData().set(FalseHydraSingingEntity.DATA_sing, mediumRange ? 720 : 820);
                    entity.getPersistentData().putBoolean(TDV_TAG_SOUND_STOPPED, false);
                    SoundEvent sound = ForgeRegistries.SOUND_EVENTS.getValue(mediumRange ? TDV_SOUND_SING_DISTORTED : TDV_SOUND_SING);
                    if (sound != null) {
                        serverLevel.playSound(null, entity.blockPosition(), sound, SoundSource.HOSTILE, 4.0F, 1.0F);
                    }
                } else {
                    singing.getEntityData().set(FalseHydraSingingEntity.DATA_sing, singCooldown - 1);
                }
            }
        } else {
            // 仅在首次打断吟唱时向附近 96 格玩家发送原生停音包，彻底消除 60 tick 内 120 次 /stopsound @a 风暴
            tdvbugfix$stopSingingOnce(serverLevel, entity, x, y, z);

            TheDeepVoidModVariables.MapVariables mapVars = TheDeepVoidModVariables.MapVariables.get(serverLevel);
            if (mapVars.spawnHydra >= DeepVoidConfigConfiguration.SPAWNHYDRAREQUIREDENCOUNTER.get()) {
                if (!entity.isRemoved()) {
                    mapVars.spawnHydra = 0.0;
                    mapVars.syncData(serverLevel);
                    Entity boss = TheDeepVoidModEntities.FALSE_HYDRA.get().spawn(
                            serverLevel,
                            BlockPos.containing(x, y, z),
                            MobSpawnType.MOB_SUMMONED
                    );
                    if (boss != null) {
                        boss.setYRot(serverLevel.getRandom().nextFloat() * 360.0F);
                    }
                    entity.discard();
                }
                return;
            }

            entity.lookAt(EntityAnchorArgument.Anchor.EYES, new Vec3(closePlayer.getX(), closePlayer.getY(), closePlayer.getZ()));
            if (entity instanceof FalseHydraSingingEntity singing && !singing.getEntityData().get(FalseHydraSingingEntity.DATA_despawn)) {
                singing.getEntityData().set(FalseHydraSingingEntity.DATA_despawn, true);
                if (serverLevel.dimension().equals(TDV_DIM_DEEP_VOID)) {
                    mapVars.spawnHydra++;
                    mapVars.syncData(serverLevel);
                }

                TheDeepVoidMod.queueServerWork(1, () -> {
                    if (entity.isAlive() && !entity.isRemoved()) {
                        SoundEvent slide = ForgeRegistries.SOUND_EVENTS.getValue(TDV_SOUND_SLIDE);
                        if (slide != null) {
                            serverLevel.playSound(null, entity.blockPosition(), slide, SoundSource.HOSTILE, 3.0F, 1.0F);
                        }
                    }
                });
                TheDeepVoidMod.queueServerWork(20, () -> {
                    if (entity.isAlive() && !entity.isRemoved()) {
                        singing.setAnimation("animation.falseHydra_dig");
                    }
                });
                TheDeepVoidMod.queueServerWork(60, () -> {
                    if (!entity.isRemoved()) {
                        entity.discard();
                    }
                });
            }
        }

        if (entity instanceof FalseHydraSingingEntity singing && singing.getEntityData().get(FalseHydraSingingEntity.DATA_despawn)) {
            entity.setDeltaMovement(new Vec3(
                    Math.sin(Math.toRadians(entity.getYRot() + 180.0F)) * -2.0,
                    -1.0,
                    Math.cos(Math.toRadians(entity.getYRot())) * -2.0
            ));
        }
    }

    @Unique
    private static void tdvbugfix$stopSingingOnce(ServerLevel level, Entity entity, double x, double y, double z) {
        if (entity.getPersistentData().getBoolean(TDV_TAG_SOUND_STOPPED)) {
            return;
        }
        entity.getPersistentData().putBoolean(TDV_TAG_SOUND_STOPPED, true);
        TdvBugFixHelper.stopSoundForNearbyPlayers(level, x, y, z, 96.0, TDV_SOUND_SING, SoundSource.HOSTILE);
        TdvBugFixHelper.stopSoundForNearbyPlayers(level, x, y, z, 96.0, TDV_SOUND_SING_DISTORTED, SoundSource.HOSTILE);
    }
}
