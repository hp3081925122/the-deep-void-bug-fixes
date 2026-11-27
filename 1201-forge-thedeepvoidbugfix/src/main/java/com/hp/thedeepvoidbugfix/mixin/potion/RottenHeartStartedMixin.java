package com.hp.thedeepvoidbugfix.mixin.potion;

import com.hp.thedeepvoidbugfix.config.TdvBugFixConfig;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.sombrius.thedeepvoid.init.TheDeepVoidModMobEffects;
import net.sombrius.thedeepvoid.procedures.RottenHeartEffectStartedappliedProcedure;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.UUID;

/**
 * 修复 MCR-26 与 1 级失效 Bug：
 * RottenHeartEffectStartedappliedProcedure 判空 getAttribute(MOVEMENT_SPEED)，
 * 并将移速倍率由 0.2 * amplifier 修正为 0.2 * (amplifier + 1) 使 1 级效果生效。
 */
@Mixin(value = RottenHeartEffectStartedappliedProcedure.class, remap = false)
public abstract class RottenHeartStartedMixin {

    @Unique
    private static final UUID TDV_ROTTEN_HEART_SPEED_UUID = UUID.fromString("92b763d9-4eaf-423a-b147-1f7ea4ce6867");

    @Inject(method = "execute", at = @At("HEAD"), cancellable = true)
    private static void tdvbugfix$safeRottenHeartSpeed(Entity entity, CallbackInfo ci) {
        if (!TdvBugFixConfig.isCombatEffectsAndProceduresEnabled()) {
            return;
        }
        ci.cancel();
        if (!(entity instanceof LivingEntity living) || living.level().isClientSide()) {
            return;
        }
        AttributeInstance inst = living.getAttribute(Attributes.MOVEMENT_SPEED);
        if (inst == null) {
            return;
        }
        MobEffectInstance effect = living.getEffect(TheDeepVoidModMobEffects.ROTTEN_HEART.get());
        int level = effect != null ? effect.getAmplifier() + 1 : 1;
        if (inst.getModifier(TDV_ROTTEN_HEART_SPEED_UUID) != null) {
            inst.removeModifier(TDV_ROTTEN_HEART_SPEED_UUID);
        }
        inst.addTransientModifier(new AttributeModifier(
                TDV_ROTTEN_HEART_SPEED_UUID,
                "rottenHeartSpeed",
                0.2 * level,
                AttributeModifier.Operation.MULTIPLY_TOTAL
        ));
    }
}
