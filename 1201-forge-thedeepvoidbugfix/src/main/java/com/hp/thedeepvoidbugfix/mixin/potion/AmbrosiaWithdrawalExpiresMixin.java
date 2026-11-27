package com.hp.thedeepvoidbugfix.mixin.potion;

import com.hp.thedeepvoidbugfix.config.TdvBugFixConfig;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.sombrius.thedeepvoid.procedures.AmbrosiaWithdrawalEffectExpiresProcedure;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.UUID;

/**
 * 修复 MCR-26：AmbrosiaWithdrawalEffectExpiresProcedure 移除全部 4 项修饰符前判空 getAttribute(...)。
 */
@Mixin(value = AmbrosiaWithdrawalEffectExpiresProcedure.class, remap = false)
public abstract class AmbrosiaWithdrawalExpiresMixin {

    @Unique
    private static final UUID TDV_AW_SPEED_UUID = UUID.fromString("fb0a5016-7909-4a90-a092-c4cc69350155");
    @Unique
    private static final UUID TDV_AW_ATTACK_UUID = UUID.fromString("c14bf296-7ab7-4d26-aa52-4ceae6e86e90");
    @Unique
    private static final UUID TDV_AW_ASPEED_UUID = UUID.fromString("bdb91cf0-2749-4b02-89af-16ecea159b2c");
    @Unique
    private static final UUID TDV_AW_HEALTH_UUID = UUID.fromString("384de875-3d99-4f37-821c-471252ee626d");

    @Inject(method = "execute", at = @At("HEAD"), cancellable = true)
    private static void tdvbugfix$nullSafeAmbrosiaRemove(Entity entity, CallbackInfo ci) {
        if (!TdvBugFixConfig.isCombatEffectsAndProceduresEnabled()) {
            return;
        }
        ci.cancel();
        if (!(entity instanceof Player player)) {
            return;
        }
        tdvbugfix$removeSafe(player, Attributes.MOVEMENT_SPEED, TDV_AW_SPEED_UUID);
        tdvbugfix$removeSafe(player, Attributes.ATTACK_DAMAGE, TDV_AW_ATTACK_UUID);
        tdvbugfix$removeSafe(player, Attributes.ATTACK_SPEED, TDV_AW_ASPEED_UUID);
        tdvbugfix$removeSafe(player, Attributes.MAX_HEALTH, TDV_AW_HEALTH_UUID);
    }

    @Unique
    private static void tdvbugfix$removeSafe(LivingEntity living, Attribute attribute, UUID uuid) {
        AttributeInstance inst = living.getAttribute(attribute);
        if (inst != null && inst.getModifier(uuid) != null) {
            inst.removeModifier(uuid);
        }
    }
}
