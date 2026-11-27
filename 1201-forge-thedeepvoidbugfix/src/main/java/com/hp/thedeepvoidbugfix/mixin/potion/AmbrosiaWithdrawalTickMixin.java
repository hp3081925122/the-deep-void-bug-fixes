package com.hp.thedeepvoidbugfix.mixin.potion;

import com.hp.thedeepvoidbugfix.config.TdvBugFixConfig;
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
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.LevelAccessor;
import net.minecraftforge.registries.ForgeRegistries;
import net.sombrius.thedeepvoid.TheDeepVoidMod;
import net.sombrius.thedeepvoid.init.TheDeepVoidModItems;
import net.sombrius.thedeepvoid.init.TheDeepVoidModMobEffects;
import net.sombrius.thedeepvoid.procedures.AmbrosiaWithdrawalOnEffectActiveTickProcedure;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.UUID;

/**
 * 修复 MCR-26、MCR-35 与 ConcurrentModificationException：
 * 1. AmbrosiaWithdrawalOnEffectActiveTickProcedure 仅在服务端运行，缓存 4 个 UUID 零分配检测并全部判空 getAttribute；
 * 2. 禁止在 applyEffectTick 遍历 activeEffects 期间直接调用 removeEffect（改由 queueServerWork(1) 安全延迟移除）彻底消除 CME。
 */
@Mixin(value = AmbrosiaWithdrawalOnEffectActiveTickProcedure.class, remap = false)
public abstract class AmbrosiaWithdrawalTickMixin {

    @Unique
    private static final UUID TDV_AW_SPEED_UUID = UUID.fromString("fb0a5016-7909-4a90-a092-c4cc69350155");
    @Unique
    private static final UUID TDV_AW_ATTACK_UUID = UUID.fromString("c14bf296-7ab7-4d26-aa52-4ceae6e86e90");
    @Unique
    private static final UUID TDV_AW_ASPEED_UUID = UUID.fromString("bdb91cf0-2749-4b02-89af-16ecea159b2c");
    @Unique
    private static final UUID TDV_AW_HEALTH_UUID = UUID.fromString("384de875-3d99-4f37-821c-471252ee626d");
    @Unique
    private static final ResourceLocation TDV_SOUND_CHORUS_DEATH = new ResourceLocation("block.chorus_flower.death");

    @Inject(method = "execute", at = @At("HEAD"), cancellable = true)
    private static void tdvbugfix$safeAmbrosiaWithdrawalTick(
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
        if (!(entity instanceof LivingEntity living) || !(world instanceof ServerLevel serverLevel)) {
            return;
        }

        if (living instanceof Player player) {
            boolean fullPlagueSet = player.getItemBySlot(EquipmentSlot.HEAD).is(TheDeepVoidModItems.PLAGUE_DOCTOR_HELMET.get())
                    && player.getItemBySlot(EquipmentSlot.CHEST).is(TheDeepVoidModItems.PLAGUE_DOCTOR_CHESTPLATE.get())
                    && player.getItemBySlot(EquipmentSlot.LEGS).is(TheDeepVoidModItems.PLAGUE_DOCTOR_LEGGINGS.get())
                    && player.getItemBySlot(EquipmentSlot.FEET).is(TheDeepVoidModItems.PLAGUE_DOCTOR_BOOTS.get());

            MobEffectInstance current = player.getEffect(TheDeepVoidModMobEffects.AMBROSIA_WITHDRAWAL.get());
            int amp = current != null ? current.getAmplifier() : 0;

            double worse = player.getPersistentData().getDouble("ambrosiaWithdrawalWorse");
            if (worse < 1000.0) {
                player.getPersistentData().putDouble("ambrosiaWithdrawalWorse", worse + 1.0);
            } else {
                player.getPersistentData().putDouble("ambrosiaWithdrawalWorse", 0.0);
                int nextAmp = amp + 1;
                player.addEffect(new MobEffectInstance(
                        TheDeepVoidModMobEffects.AMBROSIA_WITHDRAWAL.get(),
                        1200,
                        nextAmp,
                        true,
                        true
                ));
                amp = nextAmp;

                float dmg = fullPlagueSet ? Math.max(0.0F, nextAmp - 1) : nextAmp;
                if (dmg > 0.0F) {
                    player.hurt(
                            new DamageSource(serverLevel.registryAccess().registryOrThrow(Registries.DAMAGE_TYPE).getHolderOrThrow(DamageTypes.MAGIC)),
                            dmg
                    );
                }
                SoundEvent sound = ForgeRegistries.SOUND_EVENTS.getValue(TDV_SOUND_CHORUS_DEATH);
                if (sound != null) {
                    float pitch = (float) Mth.nextDouble(serverLevel.getRandom(), 0.8, 1.0);
                    serverLevel.playSound(null, BlockPos.containing(x, y, z), sound, SoundSource.NEUTRAL, 0.4F, pitch);
                }
            }

            if (amp >= 1) {
                tdvbugfix$ensureModifier(player, Attributes.MOVEMENT_SPEED, TDV_AW_SPEED_UUID, "ambrosiaWithdrawal_speed", fullPlagueSet ? -0.015 : -0.025);
            }
            if (amp >= 2) {
                tdvbugfix$ensureModifier(player, Attributes.ATTACK_DAMAGE, TDV_AW_ATTACK_UUID, "ambrosiaWithdrawal_attack", fullPlagueSet ? -1.5 : -2.5);
            }
            if (amp >= 3) {
                tdvbugfix$ensureModifier(player, Attributes.ATTACK_SPEED, TDV_AW_ASPEED_UUID, "ambrosiaWithdrawal_attackspeed", fullPlagueSet ? -0.5 : -1.0);
            }
            if (amp >= 4) {
                tdvbugfix$ensureModifier(player, Attributes.MAX_HEALTH, TDV_AW_HEALTH_UUID, "ambrosiaWithdrawal_health", fullPlagueSet ? -5.0 : -8.0);
            }
        }

        // 禁止在 tickEffects 遍历 activeEffects 期间直接 removeEffect，延迟 1 tick 安全移除防 CME
        if (living.hasEffect(MobEffects.HEAL)) {
            TheDeepVoidMod.queueServerWork(1, () -> {
                if (living.isAlive() && !living.isRemoved()) {
                    living.removeEffect(TheDeepVoidModMobEffects.AMBROSIA_WITHDRAWAL.get());
                }
            });
        }
    }

    @Unique
    private static void tdvbugfix$ensureModifier(Player player, Attribute attribute, UUID uuid, String name, double amount) {
        AttributeInstance inst = player.getAttribute(attribute);
        if (inst != null && inst.getModifier(uuid) == null) {
            inst.addTransientModifier(new AttributeModifier(uuid, name, amount, AttributeModifier.Operation.ADDITION));
        }
    }
}
