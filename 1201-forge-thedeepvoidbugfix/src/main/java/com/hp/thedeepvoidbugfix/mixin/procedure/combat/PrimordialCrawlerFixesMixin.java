package com.hp.thedeepvoidbugfix.mixin.procedure.combat;

import com.hp.thedeepvoidbugfix.config.TdvBugFixConfig;
import net.minecraft.commands.arguments.EntityAnchorArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.registries.ForgeRegistries;
import net.sombrius.thedeepvoid.TheDeepVoidMod;
import net.sombrius.thedeepvoid.configuration.DeepVoidConfigConfiguration;
import net.sombrius.thedeepvoid.entity.GooBlockEntity;
import net.sombrius.thedeepvoid.entity.PrimordialBoneCrawlerEntity;
import net.sombrius.thedeepvoid.init.TheDeepVoidModBlocks;
import net.sombrius.thedeepvoid.init.TheDeepVoidModEntities;
import net.sombrius.thedeepvoid.init.TheDeepVoidModMobEffects;
import net.sombrius.thedeepvoid.procedures.PrimordialCrawlerAirSlamProcedure;
import net.sombrius.thedeepvoid.procedures.PrimordialCrawlerDigProcedure;
import net.sombrius.thedeepvoid.procedures.PrimordialCrawlerIsStunnedProcedure;
import net.sombrius.thedeepvoid.procedures.PrimordialCrawlerWhileDiggingProcedure;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.List;

/**
 * 修复原始骨爬者（Primordial Bone Crawler）Boss 软锁缺陷（MCMOD #21）：
 * 1. 全部状态流转与 queueServerWork 补齐 !world.isClientSide() 防止双端竞态；
 * 2. 钻出时立即清除抗性 VI（120% 免伤）与隐身，防止钻地免疫永久卡死；
 * 3. 将眩晕 Integer.MAX_VALUE 缓慢/虚弱改为有界时长，并为 DATA_fly / DATA_airSlam / 卡死抗性补充超时自恢复。
 */
public final class PrimordialCrawlerFixesMixin {

    private PrimordialCrawlerFixesMixin() {
    }

    @Mixin(PrimordialCrawlerWhileDiggingProcedure.class)
    public static abstract class WhileDiggingMixin {

        @Inject(
                method = "execute(Lnet/minecraft/world/level/LevelAccessor;DDDLnet/minecraft/world/entity/Entity;)V",
                at = @At("HEAD"),
                cancellable = true,
                remap = false
        )
        private static void tdvbugfix$fixWhileDigging(LevelAccessor world, double x, double y, double z, Entity entity, CallbackInfo ci) {
            if (!TdvBugFixConfig.isCombatEffectsAndProceduresEnabled()) {
                return;
            }
            ci.cancel();
            if (world == null || world.isClientSide() || !(entity instanceof PrimordialBoneCrawlerEntity crawler)) {
                return;
            }

            world.levelEvent(2001, BlockPos.containing(x, y, z), Block.getId(TheDeepVoidModBlocks.BLOCK_OF_GOO.get().defaultBlockState()));
            crawler.addEffect(new MobEffectInstance(MobEffects.INVISIBILITY, 5, 0, false, false));
            crawler.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 5, 1, false, false));
            crawler.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 5, 99, false, false));
            crawler.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 5, 5, false, false));

            int digCount = crawler.getEntityData().get(PrimordialBoneCrawlerEntity.DATA_diggingCount);
            if (digCount >= 70) {
                crawler.getEntityData().set(PrimordialBoneCrawlerEntity.DATA_digging, false);
                crawler.getEntityData().set(PrimordialBoneCrawlerEntity.DATA_diggingCount, 0);
                // 钻出时主动清除 120% 免疫与隐身，避免残留导致无敌软锁
                crawler.removeEffect(MobEffects.DAMAGE_RESISTANCE);
                crawler.removeEffect(MobEffects.INVISIBILITY);
                crawler.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 20, 99, false, false));
                crawler.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 20, 99, false, false));
                crawler.setAnimation("animation.primordialCrawler_out");

                TheDeepVoidMod.queueServerWork(10, () -> {
                    if (!crawler.isAlive()) {
                        return;
                    }
                    crawler.removeEffect(MobEffects.DAMAGE_RESISTANCE);
                    crawler.removeEffect(MobEffects.INVISIBILITY);
                    double cx = crawler.getX();
                    double cy = crawler.getY();
                    double cz = crawler.getZ();

                    if (world instanceof Level level) {
                        SoundEvent sound = ForgeRegistries.SOUND_EVENTS.getValue(new ResourceLocation("the_deep_void:primordial_crawler_impact"));
                        if (sound != null) {
                            level.playSound(null, BlockPos.containing(cx, cy, cz), sound, SoundSource.HOSTILE, 4.0F, 1.0F);
                        }
                    }

                    Vec3 center = new Vec3(cx, cy, cz);
                    for (Player p : world.getEntitiesOfClass(Player.class, new AABB(center, center).inflate(20.0), Player::isAlive)) {
                        p.addEffect(new MobEffectInstance(TheDeepVoidModMobEffects.TREMBLE.get(), 20, 1, false, false));
                    }

                    boolean halfHp = crawler.getHealth() <= crawler.getMaxHealth() / 2.0F;
                    int gooCount = halfHp ? 10 : 5;
                    if (world instanceof ServerLevel serverLevel) {
                        for (int i = 0; i < gooCount; i++) {
                            GooBlockEntity goo = new GooBlockEntity(TheDeepVoidModEntities.GOO_BLOCK.get(), serverLevel);
                            goo.setOwner(crawler);
                            goo.setBaseDamage(6.0);
                            goo.setKnockback(4);
                            goo.setSilent(true);
                            goo.setPos(cx, cy + 3.0, cz);
                            goo.shoot(
                                    Mth.nextDouble(serverLevel.getRandom(), -0.6, 0.6),
                                    Mth.nextDouble(serverLevel.getRandom(), 0.5, 1.0),
                                    Mth.nextDouble(serverLevel.getRandom(), -0.6, 0.6),
                                    1.0F,
                                    8.0F
                            );
                            serverLevel.addFreshEntity(goo);
                        }
                    }

                    float digDamage = DeepVoidConfigConfiguration.PRIMORDIALCRAWLERDIGPLAYERCLOSE.get().floatValue();
                    for (Player p : world.getEntitiesOfClass(Player.class, new AABB(center, center).inflate(4.0), Player::isAlive)) {
                        p.hurt(new DamageSource(world.registryAccess().registryOrThrow(Registries.DAMAGE_TYPE).getHolderOrThrow(DamageTypes.MOB_ATTACK), crawler), digDamage);
                        p.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 100, 1));
                    }

                    if (halfHp) {
                        LivingEntity target = crawler.getTarget();
                        if (target != null) {
                            crawler.lookAt(EntityAnchorArgument.Anchor.EYES, new Vec3(target.getX(), target.getY() + 1.5, target.getZ()));
                        }
                        if (world instanceof Level level) {
                            SoundEvent throwSound = ForgeRegistries.SOUND_EVENTS.getValue(new ResourceLocation("entity.snowball.throw"));
                            if (throwSound != null) {
                                level.playSound(null, BlockPos.containing(cx, cy, cz), throwSound, SoundSource.HOSTILE, 2.0F, 0.8F);
                            }
                        }
                        crawler.setDeltaMovement(new Vec3(
                                Math.sin(Math.toRadians(crawler.getYRot() + 180.0F)) * 1.0,
                                0.9,
                                Math.cos(Math.toRadians(crawler.getYRot())) * 1.0
                        ));
                        crawler.getEntityData().set(PrimordialBoneCrawlerEntity.DATA_primordialCrawlerFall, true);
                    }
                });
            } else {
                crawler.getEntityData().set(PrimordialBoneCrawlerEntity.DATA_diggingCount, digCount + 1);
            }
        }
    }

    @Mixin(PrimordialCrawlerDigProcedure.class)
    public static abstract class DigMixin {

        @Inject(
                method = "execute(Lnet/minecraft/world/level/LevelAccessor;DDDLnet/minecraft/world/entity/Entity;)V",
                at = @At("HEAD"),
                cancellable = true,
                remap = false
        )
        private static void tdvbugfix$fixDig(LevelAccessor world, double x, double y, double z, Entity entity, CallbackInfo ci) {
            if (!TdvBugFixConfig.isCombatEffectsAndProceduresEnabled()) {
                return;
            }
            ci.cancel();
            if (world == null || world.isClientSide() || !(entity instanceof PrimordialBoneCrawlerEntity crawler)) {
                return;
            }

            crawler.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 30, 99, false, false));
            crawler.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 30, 99, false, false));
            crawler.setAnimation("animation.primordialCrawler_dig");

            TheDeepVoidMod.queueServerWork(15, () -> {
                if (!crawler.isAlive()) {
                    return;
                }
                if (world instanceof Level level) {
                    SoundEvent sound = ForgeRegistries.SOUND_EVENTS.getValue(new ResourceLocation("the_deep_void:primordial_crawler_impact"));
                    if (sound != null) {
                        level.playSound(null, BlockPos.containing(crawler.getX(), crawler.getY(), crawler.getZ()), sound, SoundSource.HOSTILE, 4.0F, 1.0F);
                    }
                }
                Vec3 center = new Vec3(x, y, z);
                for (Player p : world.getEntitiesOfClass(Player.class, new AABB(center, center).inflate(20.0), Player::isAlive)) {
                    p.addEffect(new MobEffectInstance(TheDeepVoidModMobEffects.TREMBLE.get(), 20, 1, false, false));
                }
                int gooCount = crawler.getHealth() <= crawler.getMaxHealth() / 2.0F ? 10 : 5;
                if (world instanceof ServerLevel serverLevel) {
                    for (int i = 0; i < gooCount; i++) {
                        GooBlockEntity goo = new GooBlockEntity(TheDeepVoidModEntities.GOO_BLOCK.get(), serverLevel);
                        goo.setOwner(crawler);
                        goo.setBaseDamage(6.0);
                        goo.setKnockback(4);
                        goo.setSilent(true);
                        goo.setPos(x, y + 3.0, z);
                        goo.shoot(
                                Mth.nextDouble(serverLevel.getRandom(), -0.6, 0.6),
                                Mth.nextDouble(serverLevel.getRandom(), 0.5, 1.0),
                                Mth.nextDouble(serverLevel.getRandom(), -0.6, 0.6),
                                1.0F,
                                8.0F
                        );
                        serverLevel.addFreshEntity(goo);
                    }
                }
                float digDamage = DeepVoidConfigConfiguration.PRIMORDIALCRAWLERDIGPLAYERCLOSE.get().floatValue();
                for (Player p : world.getEntitiesOfClass(Player.class, new AABB(center, center).inflate(4.0), Player::isAlive)) {
                    p.hurt(new DamageSource(world.registryAccess().registryOrThrow(Registries.DAMAGE_TYPE).getHolderOrThrow(DamageTypes.MOB_ATTACK), crawler), digDamage);
                    p.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 100, 1));
                }
            });

            TheDeepVoidMod.queueServerWork(30, () -> {
                // 若在延迟期间已死亡、眩晕或处于飞行状态，禁止再切入钻地状态造成软锁
                if (!crawler.isAlive()) {
                    return;
                }
                if (crawler.getEntityData().get(PrimordialBoneCrawlerEntity.DATA_stun) <= 0
                        && !crawler.getEntityData().get(PrimordialBoneCrawlerEntity.DATA_fly)) {
                    crawler.getEntityData().set(PrimordialBoneCrawlerEntity.DATA_diggingCount, 0);
                    crawler.getEntityData().set(PrimordialBoneCrawlerEntity.DATA_digging, true);
                }
            });

            if (Math.random() < 0.1) {
                crawler.getEntityData().set(PrimordialBoneCrawlerEntity.DATA_attackChance, 0);
            }
        }
    }

    @Mixin(PrimordialCrawlerAirSlamProcedure.class)
    public static abstract class AirSlamMixin {

        @Inject(
                method = "execute(Lnet/minecraft/world/level/LevelAccessor;Lnet/minecraft/world/entity/Entity;)V",
                at = @At("HEAD"),
                cancellable = true,
                remap = false
        )
        private static void tdvbugfix$fixAirSlam(LevelAccessor world, Entity entity, CallbackInfo ci) {
            if (!TdvBugFixConfig.isCombatEffectsAndProceduresEnabled()) {
                return;
            }
            ci.cancel();
            if (world == null || world.isClientSide() || !(entity instanceof PrimordialBoneCrawlerEntity crawler)) {
                return;
            }

            crawler.setAnimation("animation.primordialCrawler_fly");

            TheDeepVoidMod.queueServerWork(18, () -> {
                if (!crawler.isAlive()) {
                    return;
                }
                crawler.getEntityData().set(PrimordialBoneCrawlerEntity.DATA_fly, true);
                if (world instanceof Level level) {
                    SoundEvent sound = ForgeRegistries.SOUND_EVENTS.getValue(new ResourceLocation("the_deep_void:primordial_crawler_flying"));
                    if (sound != null) {
                        level.playSound(null, BlockPos.containing(crawler.getX(), crawler.getY(), crawler.getZ()), sound, SoundSource.HOSTILE, 2.0F, 1.0F);
                    }
                }
            });

            TheDeepVoidMod.queueServerWork(54, () -> {
                if (!crawler.isAlive()) {
                    return;
                }
                LivingEntity target = crawler.getTarget();
                if (target != null) {
                    crawler.getPersistentData().putDouble("airX", target.getX());
                    crawler.getPersistentData().putDouble("airY", target.getY());
                    crawler.getPersistentData().putDouble("airZ", target.getZ());
                } else {
                    crawler.getPersistentData().putDouble("airX", crawler.getX());
                    crawler.getPersistentData().putDouble("airY", crawler.getY() - 5.0);
                    crawler.getPersistentData().putDouble("airZ", crawler.getZ());
                }
            });

            TheDeepVoidMod.queueServerWork(68, () -> {
                if (!crawler.isAlive()) {
                    return;
                }
                if (world instanceof Level level) {
                    SoundEvent sound = ForgeRegistries.SOUND_EVENTS.getValue(new ResourceLocation("the_deep_void:mother_crawler_ambient"));
                    if (sound != null) {
                        level.playSound(null, BlockPos.containing(crawler.getX(), crawler.getY(), crawler.getZ()), sound, SoundSource.HOSTILE, 2.0F, 0.4F);
                    }
                }
            });

            TheDeepVoidMod.queueServerWork(71, () -> {
                if (!crawler.isAlive()) {
                    return;
                }
                crawler.getEntityData().set(PrimordialBoneCrawlerEntity.DATA_airSlam, true);
                crawler.getEntityData().set(PrimordialBoneCrawlerEntity.DATA_fly, false);
                double ax = crawler.getPersistentData().getDouble("airX");
                double ay = crawler.getPersistentData().getDouble("airY");
                double az = crawler.getPersistentData().getDouble("airZ");
                crawler.lookAt(EntityAnchorArgument.Anchor.EYES, new Vec3(ax, ay, az));
                crawler.setDeltaMovement(new Vec3((ax - crawler.getX()) * 0.4, (ay - crawler.getY()) * 0.4, (az - crawler.getZ()) * 0.4));
            });
        }
    }

    @Mixin(PrimordialCrawlerIsStunnedProcedure.class)
    public static abstract class IsStunnedMixin {

        @Unique
        private static final String TDVBUGFIX_FLY_TICKS = "tdvbugfix_crawler_fly_ticks";
        @Unique
        private static final String TDVBUGFIX_SLAM_TICKS = "tdvbugfix_crawler_slam_ticks";

        @Inject(
                method = "execute(Lnet/minecraft/world/entity/Entity;)V",
                at = @At("HEAD"),
                cancellable = true,
                remap = false
        )
        private static void tdvbugfix$fixStunAndSoftlockWatchdog(Entity entity, CallbackInfo ci) {
            if (!TdvBugFixConfig.isCombatEffectsAndProceduresEnabled()) {
                return;
            }
            ci.cancel();
            if (!(entity instanceof PrimordialBoneCrawlerEntity crawler) || crawler.level().isClientSide()) {
                return;
            }

            // 1. 眩晕状态改用有界时长，彻底避免 Integer.MAX_VALUE 永久定身/虚弱
            int stun = crawler.getEntityData().get(PrimordialBoneCrawlerEntity.DATA_stun);
            int configuredStun = DeepVoidConfigConfiguration.PRIMORDIALCRAWLERSTUNDURATION.get().intValue();
            if (stun > 0) {
                if (stun >= configuredStun) {
                    crawler.setAnimation("empty");
                    crawler.setAnimation("animation.primordialCrawler_stun");
                    int boundedDuration = Math.max(20, stun + 10);
                    crawler.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, boundedDuration, 99, false, false));
                    crawler.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, boundedDuration, 99, false, false));
                }
                if (stun <= 1) {
                    crawler.setAnimation("empty");
                    crawler.removeEffect(MobEffects.MOVEMENT_SLOWDOWN);
                    crawler.removeEffect(MobEffects.WEAKNESS);
                    crawler.getEntityData().set(PrimordialBoneCrawlerEntity.DATA_stun, 0);
                } else {
                    crawler.getEntityData().set(PrimordialBoneCrawlerEntity.DATA_stun, stun - 1);
                }
            } else {
                // 自动修复旧存档中残留的 Integer.MAX_VALUE 眩晕缓慢/虚弱
                MobEffectInstance slow = crawler.getEffect(MobEffects.MOVEMENT_SLOWDOWN);
                if (slow != null && slow.getAmplifier() >= 90 && slow.getDuration() > 400) {
                    crawler.removeEffect(MobEffects.MOVEMENT_SLOWDOWN);
                }
                MobEffectInstance weak = crawler.getEffect(MobEffects.WEAKNESS);
                if (weak != null && weak.getAmplifier() >= 90 && weak.getDuration() > 400) {
                    crawler.removeEffect(MobEffects.WEAKNESS);
                }
            }

            // 2. 非钻地状态若仍挂有 120% 免疫抗性则强制清理
            if (!crawler.getEntityData().get(PrimordialBoneCrawlerEntity.DATA_digging)) {
                MobEffectInstance res = crawler.getEffect(MobEffects.DAMAGE_RESISTANCE);
                if (res != null && res.getAmplifier() >= 5) {
                    crawler.removeEffect(MobEffects.DAMAGE_RESISTANCE);
                    crawler.removeEffect(MobEffects.INVISIBILITY);
                }
            }

            // 3. DATA_fly 与 DATA_airSlam 超时看门狗，防止卡在半空/天花板/水体永久软锁
            var tag = crawler.getPersistentData();
            if (crawler.getEntityData().get(PrimordialBoneCrawlerEntity.DATA_fly)) {
                int flyTicks = tag.getInt(TDVBUGFIX_FLY_TICKS) + 1;
                if (flyTicks > 80) {
                    crawler.getEntityData().set(PrimordialBoneCrawlerEntity.DATA_fly, false);
                    tag.putInt(TDVBUGFIX_FLY_TICKS, 0);
                } else {
                    tag.putInt(TDVBUGFIX_FLY_TICKS, flyTicks);
                }
            } else if (tag.getInt(TDVBUGFIX_FLY_TICKS) != 0) {
                tag.putInt(TDVBUGFIX_FLY_TICKS, 0);
            }

            if (crawler.getEntityData().get(PrimordialBoneCrawlerEntity.DATA_airSlam)) {
                int slamTicks = tag.getInt(TDVBUGFIX_SLAM_TICKS) + 1;
                if (slamTicks > 100) {
                    crawler.getEntityData().set(PrimordialBoneCrawlerEntity.DATA_airSlam, false);
                    tag.putInt(TDVBUGFIX_SLAM_TICKS, 0);
                } else {
                    tag.putInt(TDVBUGFIX_SLAM_TICKS, slamTicks);
                }
            } else if (tag.getInt(TDVBUGFIX_SLAM_TICKS) != 0) {
                tag.putInt(TDVBUGFIX_SLAM_TICKS, 0);
            }
        }
    }
}
