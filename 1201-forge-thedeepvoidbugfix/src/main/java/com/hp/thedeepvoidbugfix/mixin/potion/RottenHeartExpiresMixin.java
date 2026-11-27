package com.hp.thedeepvoidbugfix.mixin.potion;

import com.hp.thedeepvoidbugfix.config.TdvBugFixConfig;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.sombrius.thedeepvoid.procedures.RottenHeartEffectExpiresProcedure;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.UUID;

/**
 * 修复 MCR-26：RottenHeartEffectExpiresProcedure 移除修饰符前判空 getAttribute(MOVEMENT_SPEED)。
 */
@Mixin(value = RottenHeartEffectExpiresProcedure.class, remap = false)
public abstract class RottenHeartExpiresMixin {

    @Unique
    private static final UUID TDV_ROTTEN_HEART_SPEED_UUID = UUID.fromString("92b763d9-4eaf-423a-b147-1f7ea4ce6867");

    @Inject(method = "execute", at = @At("HEAD"), cancellable = true)
    private static void tdvbugfix$nullSafeRottenHeartRemove(Entity entity, CallbackInfo ci) {
        if (!TdvBugFixConfig.isCombatEffectsAndProceduresEnabled()) {
            return;
        }
        ci.cancel();
        if (!(entity instanceof LivingEntity living)) {
            return;
        }
        AttributeInstance inst = living.getAttribute(Attributes.MOVEMENT_SPEED);
        if (inst != null && inst.getModifier(TDV_ROTTEN_HEART_SPEED_UUID) != null) {
            inst.removeModifier(TDV_ROTTEN_HEART_SPEED_UUID);
        }
    }
}
