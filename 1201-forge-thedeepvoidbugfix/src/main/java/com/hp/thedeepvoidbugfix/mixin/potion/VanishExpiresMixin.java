package com.hp.thedeepvoidbugfix.mixin.potion;

import com.hp.thedeepvoidbugfix.config.TdvBugFixConfig;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.LevelAccessor;
import net.minecraftforge.common.ForgeMod;
import net.sombrius.thedeepvoid.network.TheDeepVoidModVariables;
import net.sombrius.thedeepvoid.procedures.VanishEffectExpiresProcedure;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.UUID;

/**
 * 修复 MCR-26 与 B11-P0-06：
 * 1. VanishEffectExpiresProcedure 全部 4 个 getAttribute(...) 判空（含 ForgeMod.STEP_HEIGHT_ADDITION）；
 * 2. 仅对 Player 归还非空 saveArmor0~3，彻底杜绝非玩家 NPE 与生成永不消失的空 ItemEntity；
 * 3. 归还后统一合并为单次 syncPlayerVariables，消除连续 7 次全量同步风暴。
 */
@Mixin(value = VanishEffectExpiresProcedure.class, remap = false)
public abstract class VanishExpiresMixin {

    @Unique
    private static final UUID TDV_VANISH_ARMOR_UUID = UUID.fromString("0a6a7610-463a-4982-8c09-23fbbb6a4da7");
    @Unique
    private static final UUID TDV_VANISH_TOUGH_UUID = UUID.fromString("ce3747e9-226d-4519-840d-0a19834844da");
    @Unique
    private static final UUID TDV_VANISH_KB_UUID = UUID.fromString("dc4b4a93-4a76-44f9-8ecf-9dad1cbe411e");
    @Unique
    private static final UUID TDV_VANISH_STEP_UUID = UUID.fromString("13df1bf1-3b0d-4965-b15f-6403e84af6cf");

    @Inject(method = "execute", at = @At("HEAD"), cancellable = true)
    private static void tdvbugfix$safeRestoreVanishArmor(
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
        if (!(entity instanceof LivingEntity living) || living.level().isClientSide()) {
            return;
        }

        tdvbugfix$removeSafe(living, Attributes.ARMOR, TDV_VANISH_ARMOR_UUID);
        tdvbugfix$removeSafe(living, Attributes.ARMOR_TOUGHNESS, TDV_VANISH_TOUGH_UUID);
        tdvbugfix$removeSafe(living, Attributes.KNOCKBACK_RESISTANCE, TDV_VANISH_KB_UUID);
        tdvbugfix$removeSafe(living, ForgeMod.STEP_HEIGHT_ADDITION.get(), TDV_VANISH_STEP_UUID);

        if (!(living instanceof Player player)) {
            return;
        }
        player.getCapability(TheDeepVoidModVariables.PLAYER_VARIABLES_CAPABILITY, null).ifPresent(vars -> {
            tdvbugfix$returnSavedArmor(world, x, y, z, player, EquipmentSlot.HEAD, 3, vars.saveArmor3);
            tdvbugfix$returnSavedArmor(world, x, y, z, player, EquipmentSlot.CHEST, 2, vars.saveArmor2);
            tdvbugfix$returnSavedArmor(world, x, y, z, player, EquipmentSlot.LEGS, 1, vars.saveArmor1);
            tdvbugfix$returnSavedArmor(world, x, y, z, player, EquipmentSlot.FEET, 0, vars.saveArmor0);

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
        });
    }

    @Unique
    private static void tdvbugfix$returnSavedArmor(
            LevelAccessor world,
            double x,
            double y,
            double z,
            Player player,
            EquipmentSlot slot,
            int armorIdx,
            ItemStack saved) {
        if (saved == null || saved.isEmpty()) {
            return;
        }
        ItemStack copy = saved.copy();
        if (player.isAlive() && player.getItemBySlot(slot).isEmpty()) {
            player.getInventory().armor.set(armorIdx, copy);
        } else if (player.isAlive() && player.getInventory().add(copy)) {
            return;
        } else if (world instanceof ServerLevel serverLevel) {
            ItemEntity drop = new ItemEntity(serverLevel, x, y, z, copy);
            drop.setPickUpDelay(20);
            serverLevel.addFreshEntity(drop);
        }
    }

    @Unique
    private static void tdvbugfix$removeSafe(LivingEntity living, Attribute attribute, UUID uuid) {
        if (attribute == null) {
            return;
        }
        AttributeInstance inst = living.getAttribute(attribute);
        if (inst != null && inst.getModifier(uuid) != null) {
            inst.removeModifier(uuid);
        }
    }
}
