package com.hp.thedeepvoidbugfix.mixin.potion;

import com.hp.thedeepvoidbugfix.config.TdvBugFixConfig;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.sombrius.thedeepvoid.procedures.AdaptedEffectExpiresProcedure;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.UUID;

/**
 * 修复 MCR-26：AdaptedEffectExpiresProcedure 移除修饰符前判空 getAttribute(...)，
 * 根治非玩家生物无 ATTACK_SPEED 属性导致的 100% NPE 崩服。
 */
@Mixin(value = AdaptedEffectExpiresProcedure.class, remap = false)
public abstract class AdaptedEffectExpiresMixin {

    @Unique
    private static final UUID TDV_ADAPTED_ATTACK_UUID = UUID.fromString("1391819b-b9bf-4411-962d-6467ffc0d952");
    @Unique
    private static final UUID TDV_ADAPTED_ATTACK_SPEED_UUID = UUID.fromString("04216f37-84d0-49cb-8a00-a6449067cbe4");
    @Unique
    private static final UUID TDV_ADAPTED_SPEED_UUID = UUID.fromString("3ba7ef6a-16bb-4071-8921-925675742209");

    @Inject(method = "execute", at = @At("HEAD"), cancellable = true)
    private static void tdvbugfix$nullSafeAdaptedRemove(Entity entity, CallbackInfo ci) {
        if (!TdvBugFixConfig.isCombatEffectsAndProceduresEnabled()) {
            return;
        }
        ci.cancel();
        if (!(entity instanceof LivingEntity living)) {
            return;
        }
        tdvbugfix$removeSafe(living, Attributes.ATTACK_DAMAGE, TDV_ADAPTED_ATTACK_UUID);
        tdvbugfix$removeSafe(living, Attributes.ATTACK_SPEED, TDV_ADAPTED_ATTACK_SPEED_UUID);
        tdvbugfix$removeSafe(living, Attributes.MOVEMENT_SPEED, TDV_ADAPTED_SPEED_UUID);
    }

    @Unique
    private static void tdvbugfix$removeSafe(LivingEntity living, Attribute attribute, UUID uuid) {
        AttributeInstance inst = living.getAttribute(attribute);
        if (inst != null && inst.getModifier(uuid) != null) {
            inst.removeModifier(uuid);
        }
    }
}
