package com.hp.thedeepvoidbugfix.mixin.procedure.perf;

import com.hp.thedeepvoidbugfix.config.TdvBugFixConfig;
import com.hp.thedeepvoidbugfix.helper.TdvBugFixHelper;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.MobType;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.registries.ForgeRegistries;
import net.sombrius.thedeepvoid.TheDeepVoidMod;
import net.sombrius.thedeepvoid.configuration.DeepVoidConfigConfiguration;
import net.sombrius.thedeepvoid.entity.DoomingCoffinEntity;
import net.sombrius.thedeepvoid.entity.DoomingTombstoneEntity;
import net.sombrius.thedeepvoid.init.TheDeepVoidModEntities;
import net.sombrius.thedeepvoid.init.TheDeepVoidModItems;
import net.sombrius.thedeepvoid.init.TheDeepVoidModMobEffects;
import net.sombrius.thedeepvoid.procedures.DoomEffectStartedappliedProcedure;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 修复 DoomEffectStartedappliedProcedure 的 MCR-54 动态随机循环边界、无上限生成墓碑/棺材（MCR-15）、
 * 进度判空缺失（MCR-31）与延迟回调存活校验（MCR-01）。
 */
@Mixin(DoomEffectStartedappliedProcedure.class)
public abstract class DoomEffectMcr54FixMixin {

    @Unique
    private static final ResourceLocation TDV_SOUND_SOUL_ESCAPE = new ResourceLocation("particle.soul_escape");
    @Unique
    private static final ResourceLocation TDV_SOUND_BREAK_DOOR = new ResourceLocation("entity.zombie.break_wooden_door");
    @Unique
    private static final ResourceLocation TDV_SOUND_TOMBSTONE_HIT = new ResourceLocation("the_deep_void", "tombstone_mobhit3");
    @Unique
    private static final ResourceLocation TDV_ADV_DESECRATING = new ResourceLocation("the_deep_void", "desecrating_the_dead");

    @Unique
    private static final int TDV_MAX_NEARBY_TOMBSTONES = 12;

    @Inject(method = "execute", at = @At("HEAD"), cancellable = true, remap = false)
    private static void tdvbugfix$fixDoomStarted(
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
        if (!(world instanceof ServerLevel serverLevel) || !(entity instanceof LivingEntity living) || !living.isAlive()) {
            return;
        }

        RandomSource random = serverLevel.getRandom();
        living.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 23, 99, false, false));

        MobEffect doomEffect = TheDeepVoidModMobEffects.DOOM.get();
        MobEffectInstance doomInst = living.getEffect(doomEffect);
        int doomLevel = doomInst != null ? doomInst.getAmplifier() : 0;
        living.getPersistentData().putDouble("doomLevel", doomLevel);

        Vec3 entityPos = living.position();
        AABB capBox = new AABB(entityPos, entityPos).inflate(16.0);
        int nearbyTombs = serverLevel.getEntitiesOfClass(DoomingTombstoneEntity.class, capBox, Entity::isAlive).size()
                + serverLevel.getEntitiesOfClass(DoomingCoffinEntity.class, capBox, Entity::isAlive).size();

        if (doomLevel == 1) {
            if (nearbyTombs < TDV_MAX_NEARBY_TOMBSTONES) {
                Entity coffin = TheDeepVoidModEntities.DOOMING_COFFIN.get().spawn(
                        serverLevel, living.blockPosition(), MobSpawnType.MOB_SUMMONED);
                if (coffin != null) {
                    coffin.setYRot(random.nextFloat() * 360.0F);
                }
            }
        } else {
            if (nearbyTombs < TDV_MAX_NEARBY_TOMBSTONES) {
                Entity tombstone = TheDeepVoidModEntities.DOOMING_TOMBSTONE.get().spawn(
                        serverLevel, living.blockPosition(), MobSpawnType.MOB_SUMMONED);
                if (tombstone != null) {
                    tombstone.setYRot(random.nextFloat() * 360.0F);
                }
            }

            // 连锁传染 6 格内尚未受 DOOM 影响的生物
            var tombstoneItem = TheDeepVoidModItems.TOMBSTONE.get();
            for (LivingEntity nearby : serverLevel.getEntitiesOfClass(
                    LivingEntity.class,
                    new AABB(entityPos, entityPos).inflate(6.0),
                    e -> e != living
                            && e.isAlive()
                            && !(e instanceof DoomingTombstoneEntity)
                            && !(e instanceof DoomingCoffinEntity)
                            && e.getMainHandItem().getItem() != tombstoneItem
                            && !e.hasEffect(doomEffect))) {
                nearby.addEffect(new MobEffectInstance(doomEffect, 20, 0));
            }
        }

        // 前置求值随机次数，彻底修复 MCR-54 动态随机循环边界
        SoundEvent soulSound = ForgeRegistries.SOUND_EVENTS.getValue(TDV_SOUND_SOUL_ESCAPE);
        if (soulSound != null) {
            int soundCount = Mth.nextInt(random, 1, 10);
            BlockPos soundPos = living.blockPosition();
            for (int i = 0; i < soundCount; i++) {
                serverLevel.playSound(null, soundPos, soulSound, SoundSource.PLAYERS, 1.0F, (float) Mth.nextDouble(random, 0.8, 1.2));
            }
        }

        TheDeepVoidMod.queueServerWork(18, () -> {
            if (!living.isAlive() || living.isRemoved()) {
                return;
            }
            RandomSource r = serverLevel.getRandom();
            if (living.getPersistentData().getDouble("doomLevel") == 1.0) {
                SoundEvent sound = ForgeRegistries.SOUND_EVENTS.getValue(TDV_SOUND_BREAK_DOOR);
                if (sound != null) {
                    serverLevel.playSound(null, living.blockPosition(), sound, SoundSource.PLAYERS, 1.0F, (float) Mth.nextDouble(r, 0.8, 1.0));
                }
            } else {
                SoundEvent sound = ForgeRegistries.SOUND_EVENTS.getValue(TDV_SOUND_TOMBSTONE_HIT);
                if (sound != null) {
                    serverLevel.playSound(null, living.blockPosition(), sound, SoundSource.PLAYERS, 1.0F, (float) Mth.nextDouble(r, 0.8, 1.2));
                }
            }
        });

        TheDeepVoidMod.queueServerWork(23, () -> {
            if (!living.isAlive() || living.isRemoved()) {
                return;
            }
            DamageSource magic = new DamageSource(
                    serverLevel.registryAccess().registryOrThrow(Registries.DAMAGE_TYPE).getHolderOrThrow(DamageTypes.MAGIC)
            );
            float damage = living.getPersistentData().getDouble("doomLevel") == 1.0
                    ? DeepVoidConfigConfiguration.COFFINDOOM.get().floatValue()
                    : DeepVoidConfigConfiguration.TOMBSTONEDOOM.get().floatValue();
            living.hurt(magic, damage);

            if (living.getMobType() == MobType.UNDEAD) {
                var tombstoneItem = TheDeepVoidModItems.TOMBSTONE.get();
                double maxDistSq = 20.0 * 20.0;
                for (ServerPlayer sp : serverLevel.players()) {
                    if (sp.distanceToSqr(x, y, z) <= maxDistSq && sp.getMainHandItem().getItem() == tombstoneItem) {
                        TdvBugFixHelper.grantAdvancementSafely(sp, TDV_ADV_DESECRATING);
                    }
                }
            }
        });
    }
}
