package com.hp.thedeepvoidbugfix.mixin.procedure.combat;

import com.hp.thedeepvoidbugfix.config.TdvBugFixConfig;
import com.hp.thedeepvoidbugfix.helper.TdvBugFixHelper;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraftforge.eventbus.api.Event;
import net.minecraftforge.registries.ForgeRegistries;
import net.sombrius.thedeepvoid.TheDeepVoidMod;
import net.sombrius.thedeepvoid.init.TheDeepVoidModMobEffects;
import net.sombrius.thedeepvoid.procedures.AmbrosialCureFinishUsingProcedure;
import net.sombrius.thedeepvoid.procedures.BottleOfAmbrosiaPlayerFinishesUsingItemProcedure;
import net.sombrius.thedeepvoid.procedures.EntityAttackedRottenHeartProcedure;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import javax.annotation.Nullable;
import java.util.UUID;

/**
 * 修复腐心/破甲永久坏档与甘露戒断负数触发永久 Debuff / 256 级溢出：
 * 1. EntityAttackedRottenHeartProcedure：放行无敌穿透伤害、加重入保护、用带上限的临时最大生命修饰符替代永久无限扣血；
 * 2. AmbrosialCureFinishUsingProcedure & BottleOfAmbrosiaPlayerFinishesUsingItemProcedure：禁止扣出 -1 永久时长或 -1 溢出 256 级。
 */
public final class RottenHeartAndAmbrosiaFixMixin {

    private RottenHeartAndAmbrosiaFixMixin() {
    }

    @Mixin(EntityAttackedRottenHeartProcedure.class)
    public static abstract class EntityAttackedRottenHeartMixin {

        @Unique
        private static final UUID TDVBUGFIX_SUNDER_UUID = UUID.fromString("7b240ee9-8869-4278-818f-375fab73153e");
        @Unique
        private static final String TDVBUGFIX_SUNDER_TOKEN = "tdvbugfix_sunder_token";

        @Inject(
                method = "execute(Lnet/minecraftforge/eventbus/api/Event;Lnet/minecraft/world/level/LevelAccessor;DDDLnet/minecraft/world/damagesource/DamageSource;Lnet/minecraft/world/entity/Entity;Lnet/minecraft/world/entity/Entity;D)V",
                at = @At("HEAD"),
                cancellable = true,
                remap = false
        )
        private static void tdvbugfix$fixRottenHeartAndSunder(
                @Nullable Event event,
                LevelAccessor world,
                double x,
                double y,
                double z,
                DamageSource damagesource,
                Entity entity,
                Entity sourceentity,
                double amount,
                CallbackInfo ci) {
            if (!TdvBugFixConfig.isCombatEffectsAndProceduresEnabled()) {
                return;
            }
            ci.cancel();
            if (world == null || damagesource == null || entity == null || sourceentity == null) {
                return;
            }
            if ((event != null && event.isCanceled()) || damagesource.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
                return;
            }
            if (!TdvBugFixHelper.enterHurtGuard()) {
                return;
            }
            try {
                if (sourceentity instanceof LivingEntity attacker && attacker.hasEffect(TheDeepVoidModMobEffects.ROTTEN_HEART.get())) {
                    if (event != null && event.isCancelable()) {
                        event.setCanceled(true);
                    }
                    attacker.removeEffect(TheDeepVoidModMobEffects.ROTTEN_HEART.get());
                    attacker.removeEffect(MobEffects.INVISIBILITY);
                    if (entity instanceof LivingEntity victim && !victim.level().isClientSide()) {
                        victim.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 80, 0));
                    }
                    ResourceKey<net.minecraft.world.damagesource.DamageType> rottenKey = ResourceKey.create(
                            Registries.DAMAGE_TYPE, new ResourceLocation("the_deep_void:rotten"));
                    if (!damagesource.is(rottenKey)) {
                        entity.hurt(
                                new DamageSource(world.registryAccess().registryOrThrow(Registries.DAMAGE_TYPE).getHolderOrThrow(rottenKey), sourceentity),
                                (float) (amount * 1.5)
                        );
                    }
                } else if (sourceentity instanceof LivingEntity attacker && attacker.hasEffect(TheDeepVoidModMobEffects.VANISH.get())) {
                    attacker.removeEffect(TheDeepVoidModMobEffects.VANISH.get());
                    attacker.removeEffect(MobEffects.INVISIBILITY);
                }

                if (entity instanceof LivingEntity victim && victim.hasEffect(TheDeepVoidModMobEffects.SUNDER.get())) {
                    MobEffectInstance sunderInst = victim.getEffect(TheDeepVoidModMobEffects.SUNDER.get());
                    int amp = sunderInst != null ? sunderInst.getAmplifier() : 0;
                    victim.removeEffect(TheDeepVoidModMobEffects.SUNDER.get());

                    if (world instanceof Level level && level.isClientSide()) {
                        SoundEvent sound = ForgeRegistries.SOUND_EVENTS.getValue(new ResourceLocation("the_deep_void:soul_unleash"));
                        if (sound != null) {
                            float pitch = (float) Mth.nextDouble(level.getRandom(), 0.9, 1.1);
                            level.playLocalSound(x, y, z, sound, SoundSource.HOSTILE, 1.0F, pitch, false);
                        }
                    }

                    ResourceKey<net.minecraft.world.damagesource.DamageType> sicknessKey = ResourceKey.create(
                            Registries.DAMAGE_TYPE, new ResourceLocation("the_deep_void:void_sickness"));
                    int hits = Math.min(Math.max(amp, 0), 20);
                    for (int i = 0; i < hits && victim.isAlive(); i++) {
                        victim.hurt(
                                new DamageSource(world.registryAccess().registryOrThrow(Registries.DAMAGE_TYPE).getHolderOrThrow(sicknessKey), sourceentity),
                                (float) (0.2 + amount * 0.01)
                        );
                    }

                    // 用带上限且限时恢复的临时修饰符替代永久无限负向累积，防止存档最大生命值永久损坏
                    if (!world.isClientSide()) {
                        AttributeInstance maxHpAttr = victim.getAttribute(Attributes.MAX_HEALTH);
                        if (maxHpAttr != null) {
                            double delta = Math.floor(amp * 0.1);
                            AttributeModifier existing = maxHpAttr.getModifier(TDVBUGFIX_SUNDER_UUID);
                            double currentPenalty = existing != null ? -existing.getAmount() : 0.0;
                            double maxAllowedPenalty = Math.max(0.0, Math.min(maxHpAttr.getBaseValue() * 0.5, maxHpAttr.getBaseValue() - 2.0));
                            double newPenalty = Math.min(maxAllowedPenalty, currentPenalty + Math.max(0.0, delta));

                            maxHpAttr.removeModifier(TDVBUGFIX_SUNDER_UUID);
                            // 清除旧版可能残留的永久负向 NBT 记录
                            victim.getPersistentData().remove("sunderMaxHealth");

                            if (newPenalty > 0.0) {
                                maxHpAttr.addTransientModifier(new AttributeModifier(
                                        TDVBUGFIX_SUNDER_UUID,
                                        "sunderHealth",
                                        -newPenalty,
                                        AttributeModifier.Operation.ADDITION
                                ));
                                long token = victim.getPersistentData().getLong(TDVBUGFIX_SUNDER_TOKEN) + 1L;
                                victim.getPersistentData().putLong(TDVBUGFIX_SUNDER_TOKEN, token);
                                TheDeepVoidMod.queueServerWork(200, () -> {
                                    if (victim.isAlive() && victim.getPersistentData().getLong(TDVBUGFIX_SUNDER_TOKEN) == token) {
                                        AttributeInstance attr = victim.getAttribute(Attributes.MAX_HEALTH);
                                        if (attr != null) {
                                            attr.removeModifier(TDVBUGFIX_SUNDER_UUID);
                                        }
                                    }
                                });
                            }
                        }
                    }
                }
            } finally {
                TdvBugFixHelper.exitHurtGuard();
            }
        }
    }

    @Mixin(AmbrosialCureFinishUsingProcedure.class)
    public static abstract class AmbrosialCureFinishUsingMixin {

        @Inject(
                method = "execute(Lnet/minecraft/world/entity/Entity;)V",
                at = @At("HEAD"),
                cancellable = true,
                remap = false
        )
        private static void tdvbugfix$fixAmbrosialCure(Entity entity, CallbackInfo ci) {
            if (!TdvBugFixConfig.isCombatEffectsAndProceduresEnabled()) {
                return;
            }
            ci.cancel();
            if (!(entity instanceof LivingEntity living) || living.level().isClientSide()) {
                return;
            }
            MobEffect withdrawal = TheDeepVoidModMobEffects.AMBROSIA_WITHDRAWAL.get();
            MobEffectInstance current = living.getEffect(withdrawal);
            if (current == null) {
                return;
            }
            int newDuration = current.isInfiniteDuration() ? 0 : current.getDuration() - 250;
            int newAmplifier = current.getAmplifier() - 1;
            living.removeEffect(withdrawal);
            // 仅在剩余时长 > 0 且等级 >= 0 时重新施加，避免 -1 变成永久效果或 256 级溢出
            if (newDuration > 0 && newAmplifier >= 0) {
                living.addEffect(new MobEffectInstance(withdrawal, newDuration, newAmplifier, true, true));
            }
        }
    }

    @Mixin(BottleOfAmbrosiaPlayerFinishesUsingItemProcedure.class)
    public static abstract class BottleOfAmbrosiaFinishUsingMixin {

        @Inject(
                method = "execute(Lnet/minecraft/world/entity/Entity;)V",
                at = @At("HEAD"),
                cancellable = true,
                remap = false
        )
        private static void tdvbugfix$fixBottleOfAmbrosia(Entity entity, CallbackInfo ci) {
            if (!TdvBugFixConfig.isCombatEffectsAndProceduresEnabled()) {
                return;
            }
            ci.cancel();
            if (!(entity instanceof LivingEntity living) || living.level().isClientSide()) {
                return;
            }
            MobEffect withdrawal = TheDeepVoidModMobEffects.AMBROSIA_WITHDRAWAL.get();
            MobEffectInstance current = living.getEffect(withdrawal);
            if (current == null) {
                return;
            }
            int newDuration = current.isInfiniteDuration() ? 0 : current.getDuration() - 200;
            int amplifier = Math.max(0, current.getAmplifier());
            living.removeEffect(withdrawal);
            if (newDuration > 0) {
                living.addEffect(new MobEffectInstance(withdrawal, newDuration, amplifier, true, true));
            }
        }
    }
}
