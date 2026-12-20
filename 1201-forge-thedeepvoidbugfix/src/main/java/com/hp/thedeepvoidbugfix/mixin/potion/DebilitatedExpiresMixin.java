package com.hp.thedeepvoidbugfix.mixin.potion;

import com.hp.thedeepvoidbugfix.config.TdvBugFixConfig;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.sombrius.thedeepvoid.procedures.DebilitatedEffectExpiresProcedure;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.UUID;

/**
 * 修复 MCR-26：DebilitatedEffectExpiresProcedure 移除修饰符前判空 getAttribute(...)。
 */
@Pseudo
@Mixin(value = DebilitatedEffectExpiresProcedure.class, remap = false)
public abstract class DebilitatedExpiresMixin {

    @Unique
    private static final UUID TDV_DEBILITATED_ARMOR_UUID = UUID.fromString("b62dcadb-d9b4-46da-b37c-6378ea720d21");
    @Unique
    private static final UUID TDV_DEBILITATED_TOUGH_UUID = UUID.fromString("d747b3a8-1b6a-48bb-a3fe-d9de22cb7fc8");

    @Inject(method = "execute", at = @At("HEAD"), cancellable = true)
    private static void tdvbugfix$nullSafeDebilitatedRemove(Entity entity, CallbackInfo ci) {
        if (!TdvBugFixConfig.isCombatEffectsAndProceduresEnabled()) {
            return;
        }
        ci.cancel();
        if (!(entity instanceof LivingEntity living)) {
            return;
        }
        tdvbugfix$removeSafe(living, Attributes.ARMOR, TDV_DEBILITATED_ARMOR_UUID);
        tdvbugfix$removeSafe(living, Attributes.ARMOR_TOUGHNESS, TDV_DEBILITATED_TOUGH_UUID);
    }

    @Unique
    private static void tdvbugfix$removeSafe(LivingEntity living, Attribute attribute, UUID uuid) {
        AttributeInstance inst = living.getAttribute(attribute);
        if (inst != null && inst.getModifier(uuid) != null) {
            inst.removeModifier(uuid);
        }
    }
}
