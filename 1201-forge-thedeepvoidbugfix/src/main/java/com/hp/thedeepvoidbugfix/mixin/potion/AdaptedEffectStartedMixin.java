package com.hp.thedeepvoidbugfix.mixin.potion;

import com.hp.thedeepvoidbugfix.config.TdvBugFixConfig;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.sombrius.thedeepvoid.init.TheDeepVoidModMobEffects;
import net.sombrius.thedeepvoid.procedures.AdaptedEffectStartedappliedProcedure;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.UUID;

/**
 * 修复 MCR-26 与整数除法截断 Bug：
 * 1. AdaptedEffectStartedappliedProcedure 为全部 3 个 getAttribute 补齐判空；
 * 2. 将 amplifier / 2、amplifier / 10、amplifier / 5 的整数除法修正为浮点 (amp + 1) / 2.0、/ 10.0、/ 5.0，
 *    使低等级效果正确生效，并在升阶刷新时先移除旧修饰符再施加新数值。
 */
@Mixin(value = AdaptedEffectStartedappliedProcedure.class, remap = false)
public abstract class AdaptedEffectStartedMixin {

    @Unique
    private static final UUID TDV_ADAPTED_ATTACK_UUID = UUID.fromString("1391819b-b9bf-4411-962d-6467ffc0d952");
    @Unique
    private static final UUID TDV_ADAPTED_ATTACK_SPEED_UUID = UUID.fromString("04216f37-84d0-49cb-8a00-a6449067cbe4");
    @Unique
    private static final UUID TDV_ADAPTED_SPEED_UUID = UUID.fromString("3ba7ef6a-16bb-4071-8921-925675742209");

    @Inject(method = "execute", at = @At("HEAD"), cancellable = true)
    private static void tdvbugfix$safeFloatAdaptedModifiers(Entity entity, CallbackInfo ci) {
        if (!TdvBugFixConfig.isCombatEffectsAndProceduresEnabled()) {
            return;
        }
        ci.cancel();
        if (!(entity instanceof Player player) || player.level().isClientSide()) {
            return;
        }
        MobEffectInstance effect = player.getEffect(TheDeepVoidModMobEffects.ADAPTED.get());
        int level = effect != null ? effect.getAmplifier() + 1 : 1;

        tdvbugfix$applyModifier(player, Attributes.ATTACK_DAMAGE, TDV_ADAPTED_ATTACK_UUID, "adaptedAttack", level / 2.0, AttributeModifier.Operation.ADDITION);
        tdvbugfix$applyModifier(player, Attributes.ATTACK_SPEED, TDV_ADAPTED_ATTACK_SPEED_UUID, "adaptedAttackSpeed", level / 10.0, AttributeModifier.Operation.ADDITION);
        tdvbugfix$applyModifier(player, Attributes.MOVEMENT_SPEED, TDV_ADAPTED_SPEED_UUID, "adaptedSpeed", level / 5.0, AttributeModifier.Operation.MULTIPLY_TOTAL);
    }

    @Unique
    private static void tdvbugfix$applyModifier(
            Player player,
            Attribute attribute,
            UUID uuid,
            String name,
            double amount,
            AttributeModifier.Operation operation) {
        AttributeInstance inst = player.getAttribute(attribute);
        if (inst == null) {
            return;
        }
        if (inst.getModifier(uuid) != null) {
            inst.removeModifier(uuid);
        }
        inst.addTransientModifier(new AttributeModifier(uuid, name, amount, operation));
    }
}
