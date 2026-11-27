package com.hp.thedeepvoidbugfix.mixin.potion;

import com.hp.thedeepvoidbugfix.config.TdvBugFixConfig;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeMap;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.common.ForgeMod;
import net.sombrius.thedeepvoid.network.TheDeepVoidModVariables;
import net.sombrius.thedeepvoid.potion.AbyssalMarkMobEffect;
import net.sombrius.thedeepvoid.potion.AmbrosiaWithdrawalMobEffect;
import net.sombrius.thedeepvoid.potion.BloodBoilMobEffect;
import net.sombrius.thedeepvoid.potion.CallOfTheVoidMobEffect;
import net.sombrius.thedeepvoid.potion.HexedMobEffect;
import net.sombrius.thedeepvoid.potion.LacerationMobEffect;
import net.sombrius.thedeepvoid.potion.ParasitizedMobEffect;
import net.sombrius.thedeepvoid.potion.RootBlindMobEffect;
import net.sombrius.thedeepvoid.potion.VanishMobEffect;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.Map;
import java.util.UUID;

/**
 * 修复 MCR-25 与 Vanish 死亡吞甲：
 * 1. 精确区分 onEffectUpdated（续期/升阶）、onEffectRemoved 提前净化（牛奶/指令）与 tickEffects 自然到期；
 * 2. 续期更新时阻断 8 个爆发/惩罚/状态型药水与 Vanish、AmbrosiaWithdrawal 的误删误触；
 * 3. 喝牛奶提前净化时阻断 7 个惩罚/爆发型药水反手引爆，仅清理内部累计 NBT，同时保证 Vanish 始终归还护甲；
 * 4. 玩家死亡 dropEquipment 前先行归还 Vanish 隐藏的 saveArmor0~3，彻底杜绝死亡吞甲与重生幽灵残留。
 */
@Mixin(LivingEntity.class)
public abstract class MobEffectsExpiryGuardMixin {

    @Unique
    private static final ThreadLocal<Boolean> TDV_NATURAL_EXPIRY = ThreadLocal.withInitial(() -> Boolean.FALSE);

    @Unique
    private static final UUID TDV_VANISH_ARMOR_UUID = UUID.fromString("0a6a7610-463a-4982-8c09-23fbbb6a4da7");
    @Unique
    private static final UUID TDV_VANISH_TOUGH_UUID = UUID.fromString("ce3747e9-226d-4519-840d-0a19834844da");
    @Unique
    private static final UUID TDV_VANISH_KB_UUID = UUID.fromString("dc4b4a93-4a76-44f9-8ecf-9dad1cbe411e");
    @Unique
    private static final UUID TDV_VANISH_STEP_UUID = UUID.fromString("13df1bf1-3b0d-4965-b15f-6403e84af6cf");

    @Redirect(
            method = "tickEffects",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/LivingEntity;onEffectRemoved(Lnet/minecraft/world/effect/MobEffectInstance;)V")
    )
    private void tdvbugfix$markNaturalExpiry(LivingEntity self, MobEffectInstance instance) {
        if (!TdvBugFixConfig.isCombatEffectsAndProceduresEnabled()) {
            tdvbugfix$invokeOnEffectRemoved(self, instance);
            return;
        }
        Boolean prev = TDV_NATURAL_EXPIRY.get();
        TDV_NATURAL_EXPIRY.set(Boolean.TRUE);
        try {
            tdvbugfix$invokeOnEffectRemoved(self, instance);
        } finally {
            if (Boolean.TRUE.equals(prev)) {
                TDV_NATURAL_EXPIRY.set(Boolean.TRUE);
            } else {
                TDV_NATURAL_EXPIRY.remove();
            }
        }
    }

    @Unique
    private static void tdvbugfix$invokeOnEffectRemoved(LivingEntity self, MobEffectInstance instance) {
        ((MobEffectsExpiryGuardMixin) (Object) self).tdvbugfix$callOnEffectRemoved(instance);
    }

    @org.spongepowered.asm.mixin.Shadow
    protected abstract void onEffectRemoved(MobEffectInstance effectInstance);

    @Unique
    private void tdvbugfix$callOnEffectRemoved(MobEffectInstance effectInstance) {
        this.onEffectRemoved(effectInstance);
    }

    @Redirect(
            method = "onEffectUpdated",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/world/effect/MobEffect;removeAttributeModifiers(Lnet/minecraft/world/entity/LivingEntity;Lnet/minecraft/world/entity/ai/attributes/AttributeMap;I)V"
            )
    )
    private void tdvbugfix$skipRemoveCallbacksOnRefresh(MobEffect effect, LivingEntity entity, AttributeMap attributes, int amplifier) {
        if (!TdvBugFixConfig.isCombatEffectsAndProceduresEnabled()) {
            effect.removeAttributeModifiers(entity, attributes, amplifier);
            return;
        }
        if (tdvbugfix$isGuardedRefreshEffect(effect)) {
            tdvbugfix$removeVanillaAttributeModifiersOnly(effect, attributes);
            return;
        }
        effect.removeAttributeModifiers(entity, attributes, amplifier);
    }

    @Redirect(
            method = "onEffectUpdated",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/world/effect/MobEffect;addAttributeModifiers(Lnet/minecraft/world/entity/LivingEntity;Lnet/minecraft/world/entity/ai/attributes/AttributeMap;I)V"
            )
    )
    private void tdvbugfix$skipVanishRedressOnRefresh(MobEffect effect, LivingEntity entity, AttributeMap attributes, int amplifier) {
        if (TdvBugFixConfig.isCombatEffectsAndProceduresEnabled() && effect instanceof VanishMobEffect) {
            // 续期隐遁时不再重复执行脱甲逻辑，保留已脱护甲与属性补偿
            tdvbugfix$addVanillaAttributeModifiersOnly(effect, attributes, amplifier);
            return;
        }
        effect.addAttributeModifiers(entity, attributes, amplifier);
    }

    @Redirect(
            method = "onEffectRemoved",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/world/effect/MobEffect;removeAttributeModifiers(Lnet/minecraft/world/entity/LivingEntity;Lnet/minecraft/world/entity/ai/attributes/AttributeMap;I)V"
            )
    )
    private void tdvbugfix$guardNonNaturalExpiryPenalty(MobEffect effect, LivingEntity entity, AttributeMap attributes, int amplifier) {
        if (!TdvBugFixConfig.isCombatEffectsAndProceduresEnabled()) {
            effect.removeAttributeModifiers(entity, attributes, amplifier);
            return;
        }
        boolean naturalExpiry = Boolean.TRUE.equals(TDV_NATURAL_EXPIRY.get());
        if (tdvbugfix$isPenaltyBurstEffect(effect)) {
            if (!naturalExpiry || !entity.isAlive()) {
                tdvbugfix$removeVanillaAttributeModifiersOnly(effect, attributes);
                tdvbugfix$clearPenaltyProgressNbt(effect, entity);
                return;
            }
        }
        effect.removeAttributeModifiers(entity, attributes, amplifier);
    }

    @Inject(method = "dropEquipment", at = @At("HEAD"))
    private void tdvbugfix$restoreVanishArmorBeforeDeathDrop(CallbackInfo ci) {
        if (!TdvBugFixConfig.isCombatEffectsAndProceduresEnabled()) {
            return;
        }
        LivingEntity self = (LivingEntity) (Object) this;
        if (!(self instanceof ServerPlayer player)) {
            return;
        }
        TheDeepVoidModVariables.PlayerVariables vars =
                player.getCapability(TheDeepVoidModVariables.PLAYER_VARIABLES_CAPABILITY, null).orElse(null);
        if (vars == null) {
            return;
        }
        boolean hasSaved = !vars.saveArmor0.isEmpty()
                || !vars.saveArmor1.isEmpty()
                || !vars.saveArmor2.isEmpty()
                || !vars.saveArmor3.isEmpty();
        if (!hasSaved) {
            return;
        }

        tdvbugfix$removeModifierSafely(player, Attributes.ARMOR, TDV_VANISH_ARMOR_UUID);
        tdvbugfix$removeModifierSafely(player, Attributes.ARMOR_TOUGHNESS, TDV_VANISH_TOUGH_UUID);
        tdvbugfix$removeModifierSafely(player, Attributes.KNOCKBACK_RESISTANCE, TDV_VANISH_KB_UUID);
        tdvbugfix$removeModifierSafely(player, ForgeMod.STEP_HEIGHT_ADDITION.get(), TDV_VANISH_STEP_UUID);

        tdvbugfix$restoreSlotForDeath(player, EquipmentSlot.HEAD, 3, vars.saveArmor3);
        tdvbugfix$restoreSlotForDeath(player, EquipmentSlot.CHEST, 2, vars.saveArmor2);
        tdvbugfix$restoreSlotForDeath(player, EquipmentSlot.LEGS, 1, vars.saveArmor1);
        tdvbugfix$restoreSlotForDeath(player, EquipmentSlot.FEET, 0, vars.saveArmor0);

        vars.saveArmor3 = ItemStack.EMPTY;
        vars.saveArmor2 = ItemStack.EMPTY;
        vars.saveArmor1 = ItemStack.EMPTY;
        vars.saveArmor0 = ItemStack.EMPTY;
        vars.saveArmorPoint = 0.0;
        vars.saveArmorToughness = 0.0;
        vars.saveKnockbackResistance = 0.0;
        vars.saveStepHeight = 0.0;
        player.getInventory().setChanged();
        vars.syncPlayerVariables(player);
    }

    @Unique
    private static void tdvbugfix$restoreSlotForDeath(ServerPlayer player, EquipmentSlot slot, int armorIdx, ItemStack saved) {
        if (saved == null || saved.isEmpty()) {
            return;
        }
        ItemStack copy = saved.copy();
        if (player.getItemBySlot(slot).isEmpty()) {
            player.getInventory().armor.set(armorIdx, copy);
        } else if (!player.getInventory().add(copy)) {
            player.drop(copy, true, false);
        }
    }

    @Unique
    private static void tdvbugfix$removeModifierSafely(LivingEntity entity, Attribute attribute, UUID uuid) {
        if (attribute == null) {
            return;
        }
        AttributeInstance inst = entity.getAttribute(attribute);
        if (inst != null && inst.getModifier(uuid) != null) {
            inst.removeModifier(uuid);
        }
    }

    @Unique
    private static boolean tdvbugfix$isGuardedRefreshEffect(MobEffect effect) {
        return effect instanceof AbyssalMarkMobEffect
                || effect instanceof ParasitizedMobEffect
                || effect instanceof HexedMobEffect
                || effect instanceof CallOfTheVoidMobEffect
                || effect instanceof BloodBoilMobEffect
                || effect instanceof LacerationMobEffect
                || effect instanceof RootBlindMobEffect
                || effect instanceof VanishMobEffect
                || effect instanceof AmbrosiaWithdrawalMobEffect;
    }

    @Unique
    private static boolean tdvbugfix$isPenaltyBurstEffect(MobEffect effect) {
        return effect instanceof AbyssalMarkMobEffect
                || effect instanceof ParasitizedMobEffect
                || effect instanceof HexedMobEffect
                || effect instanceof CallOfTheVoidMobEffect
                || effect instanceof BloodBoilMobEffect
                || effect instanceof RootBlindMobEffect;
    }

    @Unique
    private static void tdvbugfix$clearPenaltyProgressNbt(MobEffect effect, LivingEntity entity) {
        CompoundTag data = entity.getPersistentData();
        if (effect instanceof AbyssalMarkMobEffect) {
            data.putDouble("abyssalMarkLevel", 0.0);
        } else if (effect instanceof HexedMobEffect) {
            data.putDouble("deep_void:hexedBuildUp", 0.0);
        } else if (effect instanceof ParasitizedMobEffect) {
            data.putBoolean("voidFlyParasitized", false);
        }
    }

    @Unique
    private static void tdvbugfix$removeVanillaAttributeModifiersOnly(MobEffect effect, AttributeMap attributes) {
        for (Map.Entry<Attribute, AttributeModifier> entry : effect.getAttributeModifiers().entrySet()) {
            AttributeInstance inst = attributes.getInstance(entry.getKey());
            if (inst != null) {
                inst.removeModifier(entry.getValue());
            }
        }
    }

    @Unique
    private static void tdvbugfix$addVanillaAttributeModifiersOnly(MobEffect effect, AttributeMap attributes, int amplifier) {
        for (Map.Entry<Attribute, AttributeModifier> entry : effect.getAttributeModifiers().entrySet()) {
            AttributeInstance inst = attributes.getInstance(entry.getKey());
            if (inst != null) {
                AttributeModifier base = entry.getValue();
                inst.removeModifier(base);
                inst.addPermanentModifier(new AttributeModifier(
                        base.getId(),
                        effect.getDescriptionId() + " " + amplifier,
                        effect.getAttributeModifierValue(amplifier, base),
                        base.getOperation()
                ));
            }
        }
    }
}
