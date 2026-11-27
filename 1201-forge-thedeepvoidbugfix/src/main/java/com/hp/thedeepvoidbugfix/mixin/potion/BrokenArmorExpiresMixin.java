package com.hp.thedeepvoidbugfix.mixin.potion;

import com.hp.thedeepvoidbugfix.config.TdvBugFixConfig;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.sombrius.thedeepvoid.procedures.BrokenArmorEffectExpiresProcedure;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.UUID;

/**
 * 修复 MCR-26：BrokenArmorEffectExpiresProcedure 移除修饰符前判空 getAttribute(...)。
 */
@Mixin(value = BrokenArmorEffectExpiresProcedure.class, remap = false)
public abstract class BrokenArmorExpiresMixin {

    @Unique
    private static final UUID TDV_BROKEN_ARMOR_UUID = UUID.fromString("9cceef6b-390b-4032-9fad-e970a9faebbd");
    @Unique
    private static final UUID TDV_BROKEN_TOUGH_UUID = UUID.fromString("746632dc-c636-4bc1-9a2f-1c5f33da9aa1");

    @Inject(method = "execute", at = @At("HEAD"), cancellable = true)
    private static void tdvbugfix$nullSafeBrokenArmorRemove(Entity entity, CallbackInfo ci) {
        if (!TdvBugFixConfig.isCombatEffectsAndProceduresEnabled()) {
            return;
        }
        ci.cancel();
        if (!(entity instanceof LivingEntity living)) {
            return;
        }
        tdvbugfix$removeSafe(living, Attributes.ARMOR, TDV_BROKEN_ARMOR_UUID);
        tdvbugfix$removeSafe(living, Attributes.ARMOR_TOUGHNESS, TDV_BROKEN_TOUGH_UUID);
    }

    @Unique
    private static void tdvbugfix$removeSafe(LivingEntity living, Attribute attribute, UUID uuid) {
        AttributeInstance inst = living.getAttribute(attribute);
        if (inst != null && inst.getModifier(uuid) != null) {
            inst.removeModifier(uuid);
        }
    }
}
