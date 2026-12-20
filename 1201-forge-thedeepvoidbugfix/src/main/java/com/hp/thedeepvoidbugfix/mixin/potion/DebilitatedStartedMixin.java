package com.hp.thedeepvoidbugfix.mixin.potion;

import com.hp.thedeepvoidbugfix.config.TdvBugFixConfig;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.sombrius.thedeepvoid.procedures.DebilitatedEffectStartedappliedProcedure;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.UUID;

/**
 * 修复 MCR-26 与热路径分配：DebilitatedEffectStartedappliedProcedure 判空 getAttribute(...)，
 * 使用静态 UUID 零分配检测修饰符，仅服务端调整饱食度并钳位饱和度防止负数。
 */
@Pseudo
@Mixin(value = DebilitatedEffectStartedappliedProcedure.class, remap = false)
public abstract class DebilitatedStartedMixin {

    @Unique
    private static final UUID TDV_DEBILITATED_ARMOR_UUID = UUID.fromString("b62dcadb-d9b4-46da-b37c-6378ea720d21");
    @Unique
    private static final UUID TDV_DEBILITATED_TOUGH_UUID = UUID.fromString("d747b3a8-1b6a-48bb-a3fe-d9de22cb7fc8");

    @Inject(method = "execute", at = @At("HEAD"), cancellable = true)
    private static void tdvbugfix$nullSafeDebilitatedTick(Entity entity, CallbackInfo ci) {
        if (!TdvBugFixConfig.isCombatEffectsAndProceduresEnabled()) {
            return;
        }
        ci.cancel();
        if (!(entity instanceof LivingEntity living) || living.level().isClientSide()) {
            return;
        }
        tdvbugfix$ensureModifier(living, Attributes.ARMOR, TDV_DEBILITATED_ARMOR_UUID, "debilitatedArmor", -0.6);
        tdvbugfix$ensureModifier(living, Attributes.ARMOR_TOUGHNESS, TDV_DEBILITATED_TOUGH_UUID, "debilitatedArmorTough", -0.6);

        if (living instanceof Player player && player.getFoodData().getFoodLevel() <= 6) {
            player.getFoodData().setFoodLevel(7);
            float sat = player.getFoodData().getSaturationLevel();
            if (sat > 1.0F) {
                player.getFoodData().setSaturation(Math.max(0.0F, sat - 2.0F));
            }
        }
    }

    @Unique
    private static void tdvbugfix$ensureModifier(LivingEntity living, Attribute attribute, UUID uuid, String name, double amount) {
        AttributeInstance inst = living.getAttribute(attribute);
        if (inst != null && inst.getModifier(uuid) == null) {
            inst.addTransientModifier(new AttributeModifier(uuid, name, amount, AttributeModifier.Operation.MULTIPLY_TOTAL));
        }
    }
}
