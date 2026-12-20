package com.hp.thedeepvoidbugfix.mixin.procedure.combat;

import com.hp.thedeepvoidbugfix.config.TdvBugFixConfig;
import com.hp.thedeepvoidbugfix.helper.TdvBugFixHelper;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.tags.TagKey;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.event.entity.living.LivingChangeTargetEvent;
import net.minecraftforge.eventbus.api.Event;
import net.minecraftforge.registries.ForgeRegistries;
import net.sombrius.thedeepvoid.TheDeepVoidMod;
import net.sombrius.thedeepvoid.entity.HollowedEntity;
import net.sombrius.thedeepvoid.entity.StalkerEntity;
import net.sombrius.thedeepvoid.init.TheDeepVoidModMobEffects;
import net.sombrius.thedeepvoid.network.TheDeepVoidModVariables;
import net.sombrius.thedeepvoid.procedures.HollowedSetsAttackTargetProcedure;
import net.sombrius.thedeepvoid.procedures.RideableEyekinEntityDiesProcedure;
import net.sombrius.thedeepvoid.procedures.StalkerEntityDiesProcedure;
import net.sombrius.thedeepvoid.procedures.StalkerEntityIsHurtProcedure;
import net.sombrius.thedeepvoid.procedures.StalkerSetsTargetProcedure;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import javax.annotation.Nullable;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;

/**
 * 修复潜行者（Stalker）、空洞者（Hollowed）与坐骑眼魔（Rideable Eyekin）系列缺陷（GitHub #18）：
 * 1. StalkerEntityDiesProcedure：解除 if(var7 != null) 锁死的空击杀者死代码分支，坠虚空死亡也能重置玩家状态；
 * 2. StalkerSetsTargetProcedure & HollowedSetsAttackTargetProcedure：改用 event.setNewTarget(null) 正确取消索敌；
 * 3. StalkerEntityIsHurtProcedure：放行创造/旁观/无敌帧/举盾格挡/已取消事件；
 * 4. RideableEyekinEntityDiesProcedure：消除 2000³ 扫描，只清理主人背包内绑定的眼魔鞍。
 */
public final class StalkerFixesMixin {

    private StalkerFixesMixin() {
    }

    @Mixin(StalkerEntityDiesProcedure.class)
    public static abstract class StalkerEntityDiesMixin {

        @Inject(
                method = "execute(Lnet/minecraft/world/level/LevelAccessor;DDDLnet/minecraft/world/entity/Entity;)V",
                at = @At("HEAD"),
                cancellable = true,
                remap = false
        )
        private static void tdvbugfix$fixStalkerDies(LevelAccessor world, double x, double y, double z, Entity sourceentity, CallbackInfo ci) {
            if (!TdvBugFixConfig.isCombatEffectsAndProceduresEnabled()) {
                return;
            }
            ci.cancel();
            if (world == null || world.isClientSide()) {
                return;
            }

            Player targetPlayer = null;
            if (sourceentity instanceof Player p) {
                targetPlayer = p;
            } else {
                // 击杀者为空或非玩家（如坠入虚空、摔落、环境致死）时，从维度玩家列表中查找 350 格内最近玩家
                double bestDistSq = 350.0 * 350.0;
                for (Player candidate : world.players()) {
                    double dSq = candidate.distanceToSqr(x, y, z);
                    if (dSq <= bestDistSq) {
                        bestDistSq = dSq;
                        targetPlayer = candidate;
                    }
                }
            }

            if (targetPlayer != null) {
                Player resolved = targetPlayer;
                resolved.getCapability(TheDeepVoidModVariables.PLAYER_VARIABLES_CAPABILITY, null).ifPresent(v -> {
                    v.StalkerSpawn = false;
                    v.StalkerCountFinish = false;
                    v.StalkerCount = 0.0;
                    v.syncPlayerVariables(resolved);
                });
                resolved.removeEffect(TheDeepVoidModMobEffects.CALL_OF_THE_VOID.get());
                resolved.getPersistentData().putBoolean("stalkingSpawned", false);
            } else if (sourceentity instanceof LivingEntity living) {
                living.removeEffect(TheDeepVoidModMobEffects.CALL_OF_THE_VOID.get());
            }

            if (world instanceof ServerLevel serverLevel) {
                serverLevel.sendParticles(ParticleTypes.SCULK_SOUL, x, y + 1.0, z, 35, 0.6, 0.5, 0.6, 0.3);
            }
            if (world instanceof Level level) {
                BlockPos pos = BlockPos.containing(x, y, z);
                SoundEvent bloom = ForgeRegistries.SOUND_EVENTS.getValue(new ResourceLocation("block.sculk_catalyst.bloom"));
                if (bloom != null) {
                    level.playSound(null, pos, bloom, SoundSource.HOSTILE, 2.0F, 1.0F);
                }
                SoundEvent escape = ForgeRegistries.SOUND_EVENTS.getValue(new ResourceLocation("particle.soul_escape"));
                if (escape != null) {
                    level.playSound(null, pos, escape, SoundSource.HOSTILE, 2.0F, 1.0F);
                }
            }
        }
    }

    @Mixin(StalkerSetsTargetProcedure.class)
    public static abstract class StalkerSetsTargetMixin {

        @Inject(
                method = "execute(Lnet/minecraftforge/eventbus/api/Event;Lnet/minecraft/world/entity/Entity;Lnet/minecraft/world/entity/Entity;)V",
                at = @At("HEAD"),
                cancellable = true,
                remap = false
        )
        private static void tdvbugfix$fixStalkerTarget(@Nullable Event event, Entity target, Entity mobEntity, CallbackInfo ci) {
            if (!TdvBugFixConfig.isCombatEffectsAndProceduresEnabled()) {
                return;
            }
            ci.cancel();
            if (target == null || !(mobEntity instanceof StalkerEntity)) {
                return;
            }
            if (target == mobEntity
                    || target.getType().is(TagKey.create(Registries.ENTITY_TYPE, new ResourceLocation("the_deep_void:stalker_cannot_target")))) {
                if (event instanceof LivingChangeTargetEvent changeEvent) {
                    changeEvent.setNewTarget(null);
                } else if (mobEntity instanceof Mob mob) {
                    mob.setTarget(null);
                }
            }
        }
    }

    @Mixin(HollowedSetsAttackTargetProcedure.class)
    public static abstract class HollowedSetsAttackTargetMixin {

        @Inject(
                method = "execute(Lnet/minecraftforge/eventbus/api/Event;Lnet/minecraft/world/level/LevelAccessor;Lnet/minecraft/world/entity/Entity;Lnet/minecraft/world/entity/Entity;)V",
                at = @At("HEAD"),
                cancellable = true,
                remap = false
        )
        private static void tdvbugfix$fixHollowedTarget(
                @Nullable Event event,
                LevelAccessor world,
                Entity target,
                Entity mobEntity,
                CallbackInfo ci) {
            if (!TdvBugFixConfig.isCombatEffectsAndProceduresEnabled()) {
                return;
            }
            ci.cancel();
            if (world == null || target == null || !(mobEntity instanceof HollowedEntity hollowed)) {
                return;
            }

            int callCooldown = hollowed.getEntityData().get(HollowedEntity.DATA_call);
            if (target.isShiftKeyDown() && callCooldown <= 0) {
                if (event instanceof LivingChangeTargetEvent changeEvent) {
                    changeEvent.setNewTarget(null);
                } else {
                    hollowed.setTarget(null);
                }
                return;
            }

            if (world.isClientSide()) {
                return;
            }

            if (callCooldown <= 0) {
                hollowed.getEntityData().set(HollowedEntity.DATA_call, 800);
                if (!hollowed.getEntityData().get(HollowedEntity.DATA_called)) {
                    hollowed.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 60, 99, false, false));
                    hollowed.setAnimation("animation.hollowed_scream");
                    TheDeepVoidMod.queueServerWork(25, () -> {
                        if (hollowed.isAlive()) {
                            tdvbugfix$playHostileSound(world, hollowed, "the_deep_void:hollowed_scream");
                        }
                    });

                    Vec3 center = hollowed.position();
                    List<HollowedEntity> allies = world.getEntitiesOfClass(
                            HollowedEntity.class,
                            new AABB(center, center).inflate(50.0),
                            e -> e != hollowed && e.isAlive()
                    );
                    allies.sort(Comparator.comparingDouble(e -> e.distanceToSqr(center)));
                    for (HollowedEntity ally : allies) {
                        ally.setAnimation("animation.hollowed_scream");
                        ally.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 60, 99, false, false));
                        ally.getEntityData().set(HollowedEntity.DATA_called, true);
                        TheDeepVoidMod.queueServerWork(45, () -> {
                            if (ally.isAlive()) {
                                tdvbugfix$playHostileSound(world, ally, "the_deep_void:hollowed_responds");
                            }
                        });
                        TheDeepVoidMod.queueServerWork(60, () -> {
                            if (ally.isAlive() && target instanceof LivingEntity livingTarget && livingTarget.isAlive()) {
                                ally.setTarget(livingTarget);
                            }
                        });
                    }
                }
            } else {
                if (callCooldown == 800) {
                    hollowed.getEntityData().set(HollowedEntity.DATA_called, false);
                }
                hollowed.getEntityData().set(HollowedEntity.DATA_call, callCooldown - 1);
            }
        }

        @Unique
        private static void tdvbugfix$playHostileSound(LevelAccessor world, Entity source, String id) {
            if (world instanceof Level level && !level.isClientSide()) {
                SoundEvent sound = ForgeRegistries.SOUND_EVENTS.getValue(new ResourceLocation(id));
                if (sound != null) {
                    float pitch = (float) Mth.nextDouble(level.getRandom(), 0.89, 1.0);
                    level.playSound(null, BlockPos.containing(source.getX(), source.getY(), source.getZ()), sound, SoundSource.HOSTILE, 8.0F, pitch);
                }
            }
        }
    }

    @Mixin(StalkerEntityIsHurtProcedure.class)
    public static abstract class StalkerEntityIsHurtMixin {

        @Inject(
                method = "execute(Lnet/minecraftforge/eventbus/api/Event;Lnet/minecraft/world/entity/Entity;Lnet/minecraft/world/entity/Entity;)V",
                at = @At("HEAD"),
                cancellable = true,
                remap = false
        )
        private static void tdvbugfix$fixStalkerHurt(@Nullable Event event, Entity victim, Entity attacker, CallbackInfo ci) {
            if (!TdvBugFixConfig.isCombatEffectsAndProceduresEnabled()) {
                return;
            }
            ci.cancel();
            if (victim == null || attacker == null) {
                return;
            }
            if (event != null && event.isCanceled()) {
                return;
            }
            DamageSource source = event instanceof LivingAttackEvent lae ? lae.getSource() : null;
            if (source != null && source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
                return;
            }

            if (victim instanceof StalkerEntity stalker) {
                if (attacker instanceof LivingEntity livingAttacker
                        && !livingAttacker.level().isClientSide()
                        && !livingAttacker.hasEffect(TheDeepVoidModMobEffects.CALL_OF_THE_VOID.get())) {
                    livingAttacker.addEffect(new MobEffectInstance(TheDeepVoidModMobEffects.CALL_OF_THE_VOID.get(), 420, 0));
                }
                LivingEntity target = stalker.getTarget();
                if (target != null
                        && target.getY() > stalker.getY() + 2.0
                        && target.getY() < stalker.getY() + 6.0
                        && Math.random() < 0.5) {
                    stalker.setDeltaMovement(new Vec3(
                            (target.getX() - stalker.getX()) * 0.15,
                            (target.getY() - stalker.getY()) * 0.15,
                            (target.getZ() - stalker.getZ()) * 0.15
                    ));
                }
            }

            // 放行创造/旁观玩家、无敌帧与举盾格挡，禁止绕过原版无敌保护直接扣血
            if (attacker instanceof StalkerEntity && victim instanceof LivingEntity livingVictim) {
                if (livingVictim instanceof Player player && (player.isCreative() || player.isSpectator())) {
                    return;
                }
                if (livingVictim.invulnerableTime > livingVictim.invulnerableDuration / 2) {
                    return;
                }
                if (source != null && livingVictim.isDamageSourceBlocked(source)) {
                    return;
                }
                if (livingVictim.getHealth() > 3.0F) {
                    livingVictim.setHealth(livingVictim.getHealth() - 2.0F);
                }
            }
        }
    }

    @Mixin(RideableEyekinEntityDiesProcedure.class)
    public static abstract class RideableEyekinEntityDiesMixin {

        @Inject(
                method = "execute(Lnet/minecraft/world/level/LevelAccessor;DDDLnet/minecraft/world/entity/Entity;)V",
                at = @At("HEAD"),
                cancellable = true,
                remap = false
        )
        private static void tdvbugfix$fixRideableEyekinDies(LevelAccessor world, double x, double y, double z, Entity entity, CallbackInfo ci) {
            if (!TdvBugFixConfig.isCombatEffectsAndProceduresEnabled()) {
                return;
            }
            ci.cancel();
            if (world == null || world.isClientSide() || !(entity instanceof TamableAnimal tamable)) {
                return;
            }
            // 直接 O(1) 获取主人并写回主人玩家 NBT，彻底消除 2000³ 实体扫描与写错实体缺陷
            LivingEntity owner = tamable.getOwner();
            if (owner == null) {
                UUID ownerUuid = tamable.getOwnerUUID();
                if (ownerUuid != null && world.getServer() != null) {
                    ServerPlayer sp = world.getServer().getPlayerList().getPlayer(ownerUuid);
                    if (sp != null) {
                        owner = sp;
                    }
                }
            }
            if (owner instanceof Player player) {
                TdvBugFixHelper.clearEyekinSaddle(player, entity.getUUID());
            }
        }
    }
}
