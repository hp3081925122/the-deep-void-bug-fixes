package com.hp.thedeepvoidbugfix.mixin.potion;

import com.google.common.collect.Multimap;
import com.hp.thedeepvoidbugfix.config.TdvBugFixConfig;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.common.ForgeMod;
import net.minecraftforge.registries.ForgeRegistries;
import net.sombrius.thedeepvoid.network.TheDeepVoidModVariables;
import net.sombrius.thedeepvoid.procedures.VanishEffectStartedappliedProcedure;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.UUID;

/**
 * 修复 MCR-26 与 B11-P0-06：
 * 1. VanishEffectStartedappliedProcedure 仅服务端运行，对全部 4 个 getAttribute(...) 判空；
 * 2. 精确累计脱下护甲的护甲值、韧性、击退抗性与跨步高度写入 saveArmorPoint/Toughness/KnockbackResistance/StepHeight，
 *    彻底修复原本 3 项属性恒为 0.0 导致的隐遁吞属性，也不再把非护甲护甲值翻倍；
 * 3. 整件移出护甲槽防止堆叠物品复制，清理旧残留时不生成空 ItemEntity，并合并为单次 syncPlayerVariables。
 */
@Mixin(value = VanishEffectStartedappliedProcedure.class, remap = false)
public abstract class VanishStartedMixin {

    @Unique
    private static final UUID TDV_VANISH_ARMOR_UUID = UUID.fromString("0a6a7610-463a-4982-8c09-23fbbb6a4da7");
    @Unique
    private static final UUID TDV_VANISH_TOUGH_UUID = UUID.fromString("ce3747e9-226d-4519-840d-0a19834844da");
    @Unique
    private static final UUID TDV_VANISH_KB_UUID = UUID.fromString("dc4b4a93-4a76-44f9-8ecf-9dad1cbe411e");
    @Unique
    private static final UUID TDV_VANISH_STEP_UUID = UUID.fromString("13df1bf1-3b0d-4965-b15f-6403e84af6cf");
    @Unique
    private static final ResourceLocation TDV_SOUND_SHULKER_HIT = new ResourceLocation("entity.shulker_bullet.hit");

    @Inject(method = "execute", at = @At("HEAD"), cancellable = true)
    private static void tdvbugfix$safeStartVanish(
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
        if (!(entity instanceof LivingEntity living) || !(world instanceof ServerLevel serverLevel)) {
            return;
        }

        if (living instanceof Player player) {
            player.getCapability(TheDeepVoidModVariables.PLAYER_VARIABLES_CAPABILITY, null).ifPresent(vars -> {
                double[] bonuses = new double[4]; // 0: 护甲, 1: 韧性, 2: 击退抗性, 3: 步高
                Attribute stepAttr = ForgeMod.STEP_HEIGHT_ADDITION.get();

                vars.saveArmor3 = tdvbugfix$stashArmorSlot(serverLevel, x, y, z, player, EquipmentSlot.HEAD, vars.saveArmor3, bonuses, stepAttr);
                vars.saveArmor2 = tdvbugfix$stashArmorSlot(serverLevel, x, y, z, player, EquipmentSlot.CHEST, vars.saveArmor2, bonuses, stepAttr);
                vars.saveArmor1 = tdvbugfix$stashArmorSlot(serverLevel, x, y, z, player, EquipmentSlot.LEGS, vars.saveArmor1, bonuses, stepAttr);
                vars.saveArmor0 = tdvbugfix$stashArmorSlot(serverLevel, x, y, z, player, EquipmentSlot.FEET, vars.saveArmor0, bonuses, stepAttr);

                vars.saveArmorPoint = bonuses[0];
                vars.saveArmorToughness = bonuses[1];
                vars.saveKnockbackResistance = bonuses[2];
                vars.saveStepHeight = bonuses[3];

                tdvbugfix$applyAdditive(player, Attributes.ARMOR, TDV_VANISH_ARMOR_UUID, "vanishArmorPoints", vars.saveArmorPoint);
                tdvbugfix$applyAdditive(player, Attributes.ARMOR_TOUGHNESS, TDV_VANISH_TOUGH_UUID, "vanishArmorToughness", vars.saveArmorToughness);
                tdvbugfix$applyAdditive(player, Attributes.KNOCKBACK_RESISTANCE, TDV_VANISH_KB_UUID, "vanishKnockback", vars.saveKnockbackResistance);
                if (stepAttr != null) {
                    tdvbugfix$applyAdditive(player, stepAttr, TDV_VANISH_STEP_UUID, "vanishStep", vars.saveStepHeight);
                }

                player.getInventory().setChanged();
                vars.syncPlayerVariables(player);
            });
        }

        serverLevel.sendParticles(ParticleTypes.POOF, x, y + 0.5, z, 40, 0.1, 0.1, 0.1, 0.1);
        AABB box = living.getBoundingBox().inflate(7.5);
        for (LivingEntity target : serverLevel.getEntitiesOfClass(LivingEntity.class, box, e -> e != living)) {
            target.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 80, 0));
            if (target instanceof Mob mob && mob.getTarget() == living) {
                mob.setTarget(null);
            }
        }
        SoundEvent sound = ForgeRegistries.SOUND_EVENTS.getValue(TDV_SOUND_SHULKER_HIT);
        if (sound != null) {
            serverLevel.playSound(null, BlockPos.containing(x, y, z), sound, SoundSource.PLAYERS, 1.0F, 0.8F);
        }
    }

    @Unique
    private static ItemStack tdvbugfix$stashArmorSlot(
            ServerLevel level,
            double x,
            double y,
            double z,
            Player player,
            EquipmentSlot slot,
            ItemStack existingSaved,
            double[] bonuses,
            Attribute stepAttr) {
        ItemStack equipped = player.getItemBySlot(slot);
        if (equipped.isEmpty()) {
            // 若未穿新甲但已有旧存甲，保留旧存甲并累加其属性
            if (existingSaved != null && !existingSaved.isEmpty()) {
                tdvbugfix$accumulateArmorAttributes(existingSaved, slot, bonuses, stepAttr);
                return existingSaved;
            }
            return ItemStack.EMPTY;
        }

        // 若已有旧存甲残留且非空，先安全返还背包或掉落，避免覆盖吞甲或生成空掉落物
        if (existingSaved != null && !existingSaved.isEmpty()) {
            ItemStack oldCopy = existingSaved.copy();
            if (!player.getInventory().add(oldCopy)) {
                ItemEntity drop = new ItemEntity(level, x, y, z, oldCopy);
                drop.setPickUpDelay(20);
                level.addFreshEntity(drop);
            }
        }

        ItemStack saved = equipped.copy();
        player.setItemSlot(slot, ItemStack.EMPTY);
        tdvbugfix$accumulateArmorAttributes(saved, slot, bonuses, stepAttr);
        return saved;
    }

    @Unique
    private static void tdvbugfix$accumulateArmorAttributes(ItemStack stack, EquipmentSlot slot, double[] bonuses, Attribute stepAttr) {
        Multimap<Attribute, AttributeModifier> map = stack.getAttributeModifiers(slot);
        for (AttributeModifier mod : map.get(Attributes.ARMOR)) {
            if (mod.getOperation() == AttributeModifier.Operation.ADDITION) {
                bonuses[0] += mod.getAmount();
            }
        }
        for (AttributeModifier mod : map.get(Attributes.ARMOR_TOUGHNESS)) {
            if (mod.getOperation() == AttributeModifier.Operation.ADDITION) {
                bonuses[1] += mod.getAmount();
            }
        }
        for (AttributeModifier mod : map.get(Attributes.KNOCKBACK_RESISTANCE)) {
            if (mod.getOperation() == AttributeModifier.Operation.ADDITION) {
                bonuses[2] += mod.getAmount();
            }
        }
        if (stepAttr != null) {
            for (AttributeModifier mod : map.get(stepAttr)) {
                if (mod.getOperation() == AttributeModifier.Operation.ADDITION) {
                    bonuses[3] += mod.getAmount();
                }
            }
        }
    }

    @Unique
    private static void tdvbugfix$applyAdditive(LivingEntity entity, Attribute attribute, UUID uuid, String name, double amount) {
        AttributeInstance inst = entity.getAttribute(attribute);
        if (inst == null) {
            return;
        }
        if (inst.getModifier(uuid) != null) {
            inst.removeModifier(uuid);
        }
        if (amount != 0.0) {
            inst.addTransientModifier(new AttributeModifier(uuid, name, amount, AttributeModifier.Operation.ADDITION));
        }
    }
}
