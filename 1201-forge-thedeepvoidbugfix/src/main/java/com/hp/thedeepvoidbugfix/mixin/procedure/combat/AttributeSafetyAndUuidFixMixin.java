package com.hp.thedeepvoidbugfix.mixin.procedure.combat;

import com.hp.thedeepvoidbugfix.config.TdvBugFixConfig;
import com.hp.thedeepvoidbugfix.helper.TdvBugFixHelper;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.AxeItem;
import net.minecraft.world.item.HoeItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.PickaxeItem;
import net.minecraft.world.item.ShovelItem;
import net.minecraft.world.item.SwordItem;
import net.minecraft.world.item.TridentItem;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.ForgeMod;
import net.minecraftforge.eventbus.api.Event;
import net.minecraftforge.registries.ForgeRegistries;
import net.sombrius.thedeepvoid.TheDeepVoidMod;
import net.sombrius.thedeepvoid.configuration.DeepVoidConfigConfiguration;
import net.sombrius.thedeepvoid.init.TheDeepVoidModEnchantments;
import net.sombrius.thedeepvoid.init.TheDeepVoidModItems;
import net.sombrius.thedeepvoid.init.TheDeepVoidModMobEffects;
import net.sombrius.thedeepvoid.network.TheDeepVoidModVariables;
import net.sombrius.thedeepvoid.procedures.BoneWalkerOnBootsProcedure;
import net.sombrius.thedeepvoid.procedures.ChainGauntletToolInHandTickProcedure;
import net.sombrius.thedeepvoid.procedures.ChainGauntletToolInInventoryTickProcedure;
import net.sombrius.thedeepvoid.procedures.CrossToolInHandTickProcedure;
import net.sombrius.thedeepvoid.procedures.HuntersHelmetTickEventProcedure;
import net.sombrius.thedeepvoid.procedures.IchorGreatswordItemInHandTickProcedure;
import net.sombrius.thedeepvoid.procedures.PlayerHasModifiedItemInHandProcedure;
import net.sombrius.thedeepvoid.procedures.RustyClawsLivingEntityIsHitWithToolProcedure;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import javax.annotation.Nullable;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;

/**
 * 修复属性修饰符 UUID 错删导致的永久残留属性与非玩家/盔甲架 getAttribute(...) NPE 崩服（MCR-26）：
 * 涵盖 IchorGreatsword、PlayerHasModifiedItemInHand、HuntersHelmet、BoneWalker、
 * ChainGauntlet（手持与背包）、PenitentCross 与 RustyClaws。
 */
public final class AttributeSafetyAndUuidFixMixin {

    private AttributeSafetyAndUuidFixMixin() {
    }

    @Mixin(IchorGreatswordItemInHandTickProcedure.class)
    public static abstract class IchorGreatswordHandTickMixin {

        @Unique
        private static final UUID TDVBUGFIX_SPEED_UUID = UUID.fromString("b1079042-106a-4a8f-b930-8ee4313ca118");
        @Unique
        private static final UUID TDVBUGFIX_LOW_HP_UUID = UUID.fromString("1d2f1ec2-2ca0-4064-8370-f6792a310918");

        @Inject(
                method = "execute(Lnet/minecraft/world/level/LevelAccessor;Lnet/minecraft/world/entity/Entity;Lnet/minecraft/world/item/ItemStack;)V",
                at = @At("HEAD"),
                cancellable = true,
                remap = false
        )
        private static void tdvbugfix$fixIchorGreatsword(LevelAccessor world, Entity entity, ItemStack itemstack, CallbackInfo ci) {
            if (!TdvBugFixConfig.isCombatEffectsAndProceduresEnabled()) {
                return;
            }
            ci.cancel();
            if (world == null || !(entity instanceof LivingEntity living)) {
                return;
            }

            AttributeInstance speedAttr = living.getAttribute(Attributes.MOVEMENT_SPEED);
            if (speedAttr != null) {
                if (itemstack.getOrCreateTag().getDouble("block") == 1.0) {
                    if (speedAttr.getModifier(TDVBUGFIX_SPEED_UUID) == null) {
                        speedAttr.addTransientModifier(new AttributeModifier(
                                TDVBUGFIX_SPEED_UUID, "ichorgreatsword_speed", -0.3, AttributeModifier.Operation.MULTIPLY_TOTAL));
                    }
                } else if (speedAttr.getModifier(TDVBUGFIX_SPEED_UUID) != null) {
                    speedAttr.removeModifier(TDVBUGFIX_SPEED_UUID);
                }
            }

            AttributeInstance atkAttr = living.getAttribute(Attributes.ATTACK_DAMAGE);
            if (atkAttr != null) {
                if (living.getHealth() <= 6.0F) {
                    if (atkAttr.getModifier(TDVBUGFIX_LOW_HP_UUID) == null) {
                        atkAttr.addTransientModifier(new AttributeModifier(
                                TDVBUGFIX_LOW_HP_UUID,
                                "ichorgreatsword_low",
                                DeepVoidConfigConfiguration.ROTTENTONGUEDAMAGE.get() * 1.2,
                                AttributeModifier.Operation.ADDITION
                        ));
                    }
                } else if (atkAttr.getModifier(TDVBUGFIX_LOW_HP_UUID) != null) {
                    atkAttr.removeModifier(TDVBUGFIX_LOW_HP_UUID);
                }
            }

            // 修复原版第 66 行误查错误 UUID 导致切换物品后修饰符永久残留的问题（同时清理减速修饰符）
            if (!world.isClientSide() && !(living instanceof Player) && living.tickCount % 10 == 0) {
                boolean hasLow = atkAttr != null && atkAttr.getModifier(TDVBUGFIX_LOW_HP_UUID) != null;
                boolean hasSpeed = speedAttr != null && speedAttr.getModifier(TDVBUGFIX_SPEED_UUID) != null;
                if (hasLow || hasSpeed) {
                    TheDeepVoidMod.queueServerWork(20, () -> {
                        if (!living.isAlive()) {
                            return;
                        }
                        if (!living.getMainHandItem().is(TheDeepVoidModItems.ICHOR_GREATSWORD.get())) {
                            AttributeInstance a = living.getAttribute(Attributes.ATTACK_DAMAGE);
                            if (a != null) {
                                a.removeModifier(TDVBUGFIX_LOW_HP_UUID);
                            }
                            AttributeInstance s = living.getAttribute(Attributes.MOVEMENT_SPEED);
                            if (s != null) {
                                s.removeModifier(TDVBUGFIX_SPEED_UUID);
                            }
                        }
                    });
                }
            }
        }
    }

    @Mixin(PlayerHasModifiedItemInHandProcedure.class)
    public static abstract class PlayerHasModifiedItemInHandMixin {

        @Unique
        private static final UUID TDVBUGFIX_LAV_DMG = UUID.fromString("bd693a85-8070-460a-99c7-a3e4335c7106");
        @Unique
        private static final UUID TDVBUGFIX_LAV_SPD = UUID.fromString("fc2b6742-191e-4c45-9dfd-d3a22493c141");
        @Unique
        private static final UUID TDVBUGFIX_ROT_SPD = UUID.fromString("3b71bdcc-6ddf-4b2c-a521-b67097a89ee4");
        @Unique
        private static final UUID TDVBUGFIX_DS_SPD = UUID.fromString("740510ec-164b-4253-b513-3367bc1740af");
        @Unique
        private static final UUID TDVBUGFIX_DS_DMG = UUID.fromString("24ab05c9-3824-49f6-adf3-029fa9b4194b");
        @Unique
        private static final UUID TDVBUGFIX_BLOODSTONE_CLAWS = UUID.fromString("0947265b-4005-4a6c-83e1-2c0f2b7390ac");
        @Unique
        private static final UUID TDVBUGFIX_HUNTER_CLAWS = UUID.fromString("7083dbd7-ae8b-4ba4-b931-f8ad37579ee7");
        @Unique
        private static final UUID TDVBUGFIX_PLAGUE_SCYTHES = UUID.fromString("8c4ddbf6-9dca-4e0f-824d-bfec53b34b53");
        @Unique
        private static final UUID TDVBUGFIX_GRIM_SCYTHES = UUID.fromString("2580eb30-85a0-4616-88dc-f9a0c7e9d71e");

        @Inject(
                method = "execute(Lnet/minecraftforge/eventbus/api/Event;Lnet/minecraft/world/entity/Entity;)V",
                at = @At("HEAD"),
                cancellable = true,
                remap = false
        )
        private static void tdvbugfix$fixModifiedItemAttributes(@Nullable Event event, Entity entity, CallbackInfo ci) {
            if (!TdvBugFixConfig.isCombatEffectsAndProceduresEnabled()) {
                return;
            }
            ci.cancel();
            if (!(entity instanceof LivingEntity living)) {
                return;
            }

            AttributeInstance atkAttr = living.getAttribute(Attributes.ATTACK_DAMAGE);
            AttributeInstance spdAttr = living.getAttribute(Attributes.ATTACK_SPEED);
            ItemStack main = living.getMainHandItem();

            boolean isWeaponOrTool = main.getItem() instanceof SwordItem
                    || main.getItem() instanceof PickaxeItem
                    || main.getItem() instanceof AxeItem
                    || main.getItem() instanceof ShovelItem
                    || main.getItem() instanceof HoeItem
                    || main.getItem() instanceof TridentItem
                    || main.is(ItemTags.create(new ResourceLocation("the_deep_void:weapons")));

            if (!isWeaponOrTool || !main.hasTag() || !main.getTag().getBoolean("modification")) {
                tdvbugfix$removeModificationAttrs(atkAttr, spdAttr);
            } else {
                var tag = main.getTag();
                if (tag.getDouble("lavenditeSpeed") > 0.0 && tag.getDouble("lavenditeDamage") > 0.0) {
                    tdvbugfix$ensureModifier(atkAttr, TDVBUGFIX_LAV_DMG, "lavenditeDamage", -tag.getDouble("lavenditeDamageLoss"));
                    tdvbugfix$ensureModifier(spdAttr, TDVBUGFIX_LAV_SPD, "lavenditeSpeed", tag.getDouble("lavenditeSpeed"));
                } else {
                    tdvbugfix$removeModifier(atkAttr, TDVBUGFIX_LAV_DMG);
                    tdvbugfix$removeModifier(spdAttr, TDVBUGFIX_LAV_SPD);
                }
                if (tag.getDouble("rotSpeed") > 0.0) {
                    tdvbugfix$ensureModifier(spdAttr, TDVBUGFIX_ROT_SPD, "rotSpeed", -tag.getDouble("rotSpeed"));
                } else {
                    tdvbugfix$removeModifier(spdAttr, TDVBUGFIX_ROT_SPD);
                }
                if (tag.getDouble("darksteelSpeed") > 0.0 && tag.getDouble("darksteelDamage") > 0.0) {
                    tdvbugfix$ensureModifier(spdAttr, TDVBUGFIX_DS_SPD, "darksteelSpeed", -tag.getDouble("darksteelSpeed"));
                    tdvbugfix$ensureModifier(atkAttr, TDVBUGFIX_DS_DMG, "darksteelDamage", tag.getDouble("darksteelDamage"));
                } else {
                    tdvbugfix$removeModifier(spdAttr, TDVBUGFIX_DS_SPD);
                    tdvbugfix$removeModifier(atkAttr, TDVBUGFIX_DS_DMG);
                }
            }

            boolean holdingClaws = main.is(ItemTags.create(new ResourceLocation("the_deep_void:claws")));
            if (holdingClaws
                    && living.getItemBySlot(EquipmentSlot.HEAD).is(TheDeepVoidModItems.BLOODSTONE_ARMOR_HELMET.get())
                    && living.getItemBySlot(EquipmentSlot.CHEST).is(TheDeepVoidModItems.BLOODSTONE_ARMOR_CHESTPLATE.get())
                    && living.getItemBySlot(EquipmentSlot.LEGS).is(TheDeepVoidModItems.BLOODSTONE_ARMOR_LEGGINGS.get())
                    && living.getItemBySlot(EquipmentSlot.FEET).is(TheDeepVoidModItems.BLOODSTONE_ARMOR_BOOTS.get())) {
                tdvbugfix$armorBonus(atkAttr, TDVBUGFIX_BLOODSTONE_CLAWS, "bloodstoneClawsAttack", DeepVoidConfigConfiguration.BLOODSTONEARMORBONUS.get());
            } else {
                tdvbugfix$removeModifier(atkAttr, TDVBUGFIX_BLOODSTONE_CLAWS);
            }

            // 修复原版第 263 行卸爪后删错血石 UUID 导致猎人套攻击加成永久残留的问题
            if (holdingClaws
                    && living.getItemBySlot(EquipmentSlot.HEAD).is(TheDeepVoidModItems.HUNTERS_HELMET.get())
                    && living.getItemBySlot(EquipmentSlot.CHEST).is(TheDeepVoidModItems.HUNTERS_CHESTPLATE.get())
                    && living.getItemBySlot(EquipmentSlot.LEGS).is(TheDeepVoidModItems.HUNTERS_LEGGINGS.get())
                    && living.getItemBySlot(EquipmentSlot.FEET).is(TheDeepVoidModItems.HUNTERS_BOOTS.get())) {
                tdvbugfix$armorBonus(atkAttr, TDVBUGFIX_HUNTER_CLAWS, "hunterClawsAttack", DeepVoidConfigConfiguration.HUNTERARMORBONUS.get());
            } else {
                tdvbugfix$removeModifier(atkAttr, TDVBUGFIX_HUNTER_CLAWS);
            }

            boolean holdingScythes = main.is(ItemTags.create(new ResourceLocation("the_deep_void:scythes")));
            if (holdingScythes
                    && living.getItemBySlot(EquipmentSlot.HEAD).is(TheDeepVoidModItems.PLAGUE_DOCTOR_HELMET.get())
                    && living.getItemBySlot(EquipmentSlot.CHEST).is(TheDeepVoidModItems.PLAGUE_DOCTOR_CHESTPLATE.get())
                    && living.getItemBySlot(EquipmentSlot.LEGS).is(TheDeepVoidModItems.PLAGUE_DOCTOR_LEGGINGS.get())
                    && living.getItemBySlot(EquipmentSlot.FEET).is(TheDeepVoidModItems.PLAGUE_DOCTOR_BOOTS.get())) {
                tdvbugfix$armorBonus(atkAttr, TDVBUGFIX_PLAGUE_SCYTHES, "plagueScythesAttack", DeepVoidConfigConfiguration.PLAGUEARMORBONUS.get());
            } else {
                tdvbugfix$removeModifier(atkAttr, TDVBUGFIX_PLAGUE_SCYTHES);
            }

            if (holdingScythes
                    && living.getItemBySlot(EquipmentSlot.HEAD).is(TheDeepVoidModItems.GRIM_ROTTEN_BONE_HELMET.get())
                    && living.getItemBySlot(EquipmentSlot.CHEST).is(TheDeepVoidModItems.GRIM_ROTTEN_BONE_CHESTPLATE.get())
                    && living.getItemBySlot(EquipmentSlot.LEGS).is(TheDeepVoidModItems.GRIM_ROTTEN_BONE_LEGGINGS.get())
                    && living.getItemBySlot(EquipmentSlot.FEET).is(TheDeepVoidModItems.GRIM_ROTTEN_BONE_BOOTS.get())) {
                tdvbugfix$armorBonus(atkAttr, TDVBUGFIX_GRIM_SCYTHES, "grimrottenScythesAttack", DeepVoidConfigConfiguration.GRIMROTTENARMORBONUS.get());
            } else {
                tdvbugfix$removeModifier(atkAttr, TDVBUGFIX_GRIM_SCYTHES);
            }
        }

        @Unique
        private static void tdvbugfix$removeModificationAttrs(@Nullable AttributeInstance atk, @Nullable AttributeInstance spd) {
            tdvbugfix$removeModifier(atk, TDVBUGFIX_LAV_DMG);
            tdvbugfix$removeModifier(spd, TDVBUGFIX_LAV_SPD);
            tdvbugfix$removeModifier(spd, TDVBUGFIX_ROT_SPD);
            tdvbugfix$removeModifier(spd, TDVBUGFIX_DS_SPD);
            tdvbugfix$removeModifier(atk, TDVBUGFIX_DS_DMG);
        }

        @Unique
        private static void tdvbugfix$armorBonus(@Nullable AttributeInstance attr, UUID uuid, String name, double value) {
            if (TdvBugFixHelper.has1996Content()) {
                tdvbugfix$setModifier(attr, uuid, name, value / 100.0, AttributeModifier.Operation.MULTIPLY_TOTAL);
            } else {
                tdvbugfix$ensureModifier(attr, uuid, name, value);
            }
        }

        @Unique
        private static void tdvbugfix$ensureModifier(@Nullable AttributeInstance attr, UUID uuid, String name, double value) {
            tdvbugfix$setModifier(attr, uuid, name, value, AttributeModifier.Operation.ADDITION);
        }

        @Unique
        private static void tdvbugfix$setModifier(@Nullable AttributeInstance attr, UUID uuid, String name,
                                                 double value, AttributeModifier.Operation operation) {
            if (attr == null || !Double.isFinite(value)) {
                return;
            }
            AttributeModifier existing = attr.getModifier(uuid);
            if (existing != null) {
                if (existing.getOperation() == operation && existing.getAmount() == value) {
                    return;
                }
                attr.removeModifier(uuid);
            }
            attr.addTransientModifier(new AttributeModifier(uuid, name, value, operation));
        }

        @Unique
        private static void tdvbugfix$removeModifier(@Nullable AttributeInstance attr, UUID uuid) {
            if (attr != null && attr.getModifier(uuid) != null) {
                attr.removeModifier(uuid);
            }
        }
    }

    @Mixin(HuntersHelmetTickEventProcedure.class)
    public static abstract class HuntersHelmetTickEventMixin {

        @Unique
        private static final UUID TDVBUGFIX_HUNTER_SPEED_UUID = UUID.fromString("7b6cd0e5-5944-438f-8d85-b74e6b98f8d8");

        @Inject(
                method = "execute(Lnet/minecraft/world/level/LevelAccessor;Lnet/minecraft/world/entity/Entity;Lnet/minecraft/world/item/ItemStack;)V",
                at = @At("HEAD"),
                cancellable = true,
                remap = false
        )
        private static void tdvbugfix$fixHuntersHelmet(LevelAccessor world, Entity entity, ItemStack itemstack, CallbackInfo ci) {
            if (!TdvBugFixConfig.isCombatEffectsAndProceduresEnabled()) {
                return;
            }
            ci.cancel();
            if (world == null || !(entity instanceof LivingEntity living)) {
                return;
            }

            AttributeInstance speedAttr = living.getAttribute(Attributes.MOVEMENT_SPEED);
            if (living.isSprinting()) {
                boolean armorToggle = living.getCapability(TheDeepVoidModVariables.PLAYER_VARIABLES_CAPABILITY, null)
                        .orElse(new TheDeepVoidModVariables.PlayerVariables()).armorToggle;
                if (!armorToggle && itemstack.getOrCreateTag().getDouble("cooldownMask") <= 0.0) {
                    Vec3 center = living.position();
                    List<LivingEntity> victims = world.getEntitiesOfClass(
                            LivingEntity.class,
                            new AABB(center, center).inflate(2.0),
                            t -> t != living
                                    && t != living.getVehicle()
                                    && !(t instanceof TamableAnimal tam && tam.isOwnedBy(living))
                                    && !t.getType().is(TagKey.create(Registries.ENTITY_TYPE, new ResourceLocation("the_deep_void:hunter_helmet_unaffected")))
                    );
                    victims.sort(Comparator.comparingDouble(t -> t.distanceToSqr(center)));
                    ResourceKey<net.minecraft.world.damagesource.DamageType> voidEnergyKey = ResourceKey.create(
                            Registries.DAMAGE_TYPE, new ResourceLocation("the_deep_void:void_energy"));
                    for (LivingEntity victim : victims) {
                        victim.hurt(
                                new DamageSource(world.registryAccess().registryOrThrow(Registries.DAMAGE_TYPE).getHolderOrThrow(voidEnergyKey), living),
                                5.0F
                        );
                        if (!victim.getType().is(TagKey.create(Registries.ENTITY_TYPE, new ResourceLocation("the_deep_void:boss")))) {
                            victim.setDeltaMovement(new Vec3(
                                    Math.sin(Math.toRadians(living.getYRot() + 180.0F)),
                                    0.2,
                                    Math.cos(Math.toRadians(living.getYRot()))
                            ));
                        }
                        if (!living.level().isClientSide()) {
                            living.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 10, 4, false, false));
                        }
                        if (!victim.level().isClientSide()) {
                            victim.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 20, 2, false, false));
                        }
                        itemstack.getOrCreateTag().putBoolean("playsound", true);
                        itemstack.getOrCreateTag().putDouble("cooldownMask", 40.0);
                    }

                    if (living.hasEffect(MobEffects.MOVEMENT_SLOWDOWN)) {
                        living.setSprinting(false);
                        if (itemstack.getOrCreateTag().getBoolean("playsound")) {
                            if (world instanceof Level level) {
                                SoundEvent sound = ForgeRegistries.SOUND_EVENTS.getValue(new ResourceLocation("block.anvil.place"));
                                if (sound != null) {
                                    if (!level.isClientSide()) {
                                        level.playSound(null, BlockPos.containing(living.getX(), living.getY(), living.getZ()), sound, SoundSource.PLAYERS, 1.0F, 1.1F);
                                    } else {
                                        level.playLocalSound(living.getX(), living.getY(), living.getZ(), sound, SoundSource.PLAYERS, 1.0F, 1.1F, false);
                                    }
                                }
                            }
                            itemstack.getOrCreateTag().putBoolean("playsound", false);
                        }
                    }
                }

                if (speedAttr != null && speedAttr.getModifier(TDVBUGFIX_HUNTER_SPEED_UUID) == null) {
                    speedAttr.addTransientModifier(new AttributeModifier(
                            TDVBUGFIX_HUNTER_SPEED_UUID,
                            "hunterSpeed",
                            speedAttr.getValue() * 0.4,
                            AttributeModifier.Operation.ADDITION
                    ));
                }
            } else if (speedAttr != null && speedAttr.getModifier(TDVBUGFIX_HUNTER_SPEED_UUID) != null) {
                speedAttr.removeModifier(TDVBUGFIX_HUNTER_SPEED_UUID);
            }

            if (itemstack.getOrCreateTag().getDouble("cooldownMask") > 0.0) {
                itemstack.getOrCreateTag().putDouble("cooldownMask", itemstack.getOrCreateTag().getDouble("cooldownMask") - 1.0);
            }
        }
    }

    @Mixin(BoneWalkerOnBootsProcedure.class)
    public static abstract class BoneWalkerOnBootsMixin {

        @Unique
        private static final UUID TDVBUGFIX_BONE_WALKER_UUID = UUID.fromString("9618d7a9-fb3b-497d-8faa-4e8aee6459ae");
        @Unique
        private static final UUID TDVBUGFIX_ICHOR_BOOTS_UUID = UUID.fromString("17f680a8-8450-45e4-9ec0-26712e00f05c");

        @Inject(
                method = "execute(Lnet/minecraftforge/eventbus/api/Event;Lnet/minecraft/world/level/LevelAccessor;Lnet/minecraft/world/entity/Entity;)V",
                at = @At("HEAD"),
                cancellable = true,
                remap = false
        )
        private static void tdvbugfix$fixBoneWalkerBoots(@Nullable Event event, LevelAccessor world, Entity entity, CallbackInfo ci) {
            if (!TdvBugFixConfig.isCombatEffectsAndProceduresEnabled()) {
                return;
            }
            ci.cancel();
            if (world == null || !(entity instanceof LivingEntity living)) {
                return;
            }

            ItemStack head = living.getItemBySlot(EquipmentSlot.HEAD);
            ItemStack chest = living.getItemBySlot(EquipmentSlot.CHEST);
            ItemStack legs = living.getItemBySlot(EquipmentSlot.LEGS);
            ItemStack feet = living.getItemBySlot(EquipmentSlot.FEET);

            if (!living.level().isClientSide()) {
                var curseSorrow = TheDeepVoidModEnchantments.CURSE_OF_SORROW.get();
                if (EnchantmentHelper.getItemEnchantmentLevel(curseSorrow, head) > 0
                        || EnchantmentHelper.getItemEnchantmentLevel(curseSorrow, chest) > 0
                        || EnchantmentHelper.getItemEnchantmentLevel(curseSorrow, legs) > 0
                        || EnchantmentHelper.getItemEnchantmentLevel(curseSorrow, feet) > 0) {
                    living.addEffect(new MobEffectInstance(TheDeepVoidModMobEffects.DEAD_INSIDE.get(), 20, 0, false, false));
                }

                var curseGodsBlood = TheDeepVoidModEnchantments.CURSE_OF_GODS_BLOOD.get();
                if ((EnchantmentHelper.getItemEnchantmentLevel(curseGodsBlood, head) > 0
                        || EnchantmentHelper.getItemEnchantmentLevel(curseGodsBlood, chest) > 0
                        || EnchantmentHelper.getItemEnchantmentLevel(curseGodsBlood, legs) > 0
                        || EnchantmentHelper.getItemEnchantmentLevel(curseGodsBlood, feet) > 0)
                        && !living.hasEffect(TheDeepVoidModMobEffects.AMBROSIA_WITHDRAWAL.get())) {
                    living.addEffect(new MobEffectInstance(TheDeepVoidModMobEffects.AMBROSIA_WITHDRAWAL.get(), 1200, 0, false, false));
                }
            }

            AttributeInstance speedAttr = living.getAttribute(Attributes.MOVEMENT_SPEED);
            BlockPos belowPos = BlockPos.containing(living.getX(), living.getY() - 1.0, living.getZ());
            int boneWalkerLv = EnchantmentHelper.getItemEnchantmentLevel(TheDeepVoidModEnchantments.BONE_WALKER.get(), feet);
            boolean onNaturalBone = world.getBlockState(belowPos).is(BlockTags.create(new ResourceLocation("the_deep_void:natural_bone_block")));

            if (boneWalkerLv > 0 && onNaturalBone) {
                if (speedAttr != null && speedAttr.getModifier(TDVBUGFIX_BONE_WALKER_UUID) == null) {
                    speedAttr.addTransientModifier(new AttributeModifier(
                            TDVBUGFIX_BONE_WALKER_UUID,
                            "boneWalkerSpeed",
                            boneWalkerLv * 0.105 + 1.18,
                            AttributeModifier.Operation.MULTIPLY_TOTAL
                    ));
                }
                boolean bypassWear = living instanceof Player p && (p.isCreative() || p.isSpectator());
                if (!world.isClientSide() && !bypassWear && Math.random() < 0.01) {
                    TheDeepVoidMod.queueServerWork(5, () -> {
                        if (!living.isAlive()) {
                            return;
                        }
                        if (living.getX() != living.getPersistentData().getDouble("boneWalkerPlayerX")
                                || living.getZ() != living.getPersistentData().getDouble("boneWalkerPlayerZ")) {
                            TdvBugFixHelper.safeHurtAndBreak(living.getItemBySlot(EquipmentSlot.FEET), 1, living);
                        }
                        living.getPersistentData().putDouble("boneWalkerPlayerX", living.getX());
                        living.getPersistentData().putDouble("boneWalkerPlayerZ", living.getZ());
                    });
                }
            } else if (speedAttr != null && speedAttr.getModifier(TDVBUGFIX_BONE_WALKER_UUID) != null && !world.isClientSide()) {
                TheDeepVoidMod.queueServerWork(15, () -> {
                    if (!living.isAlive()) {
                        return;
                    }
                    ItemStack curFeet = living.getItemBySlot(EquipmentSlot.FEET);
                    int curLv = EnchantmentHelper.getItemEnchantmentLevel(TheDeepVoidModEnchantments.BONE_WALKER.get(), curFeet);
                    boolean curOnBone = living.level().getBlockState(BlockPos.containing(living.getX(), living.getY() - 1.0, living.getZ()))
                            .is(BlockTags.create(new ResourceLocation("the_deep_void:natural_bone_block")));
                    if (curLv == 0 || !curOnBone) {
                        AttributeInstance s = living.getAttribute(Attributes.MOVEMENT_SPEED);
                        if (s != null) {
                            s.removeModifier(TDVBUGFIX_BONE_WALKER_UUID);
                        }
                    }
                });
            }

            boolean onFlesh = world.getBlockState(belowPos).is(BlockTags.create(new ResourceLocation("the_deep_void:flesh_blocks")));
            if (feet.is(TheDeepVoidModItems.ICHOR_STRIDER_BOOTS.get()) && onFlesh) {
                if (speedAttr != null && speedAttr.getModifier(TDVBUGFIX_ICHOR_BOOTS_UUID) == null) {
                    speedAttr.addTransientModifier(new AttributeModifier(
                            TDVBUGFIX_ICHOR_BOOTS_UUID, "ichorBootsSpeed", 1.35, AttributeModifier.Operation.MULTIPLY_TOTAL));
                }
            } else if (speedAttr != null && speedAttr.getModifier(TDVBUGFIX_ICHOR_BOOTS_UUID) != null && !world.isClientSide()) {
                TheDeepVoidMod.queueServerWork(15, () -> {
                    if (!living.isAlive()) {
                        return;
                    }
                    ItemStack curFeet = living.getItemBySlot(EquipmentSlot.FEET);
                    boolean curOnFlesh = living.level().getBlockState(BlockPos.containing(living.getX(), living.getY() - 1.0, living.getZ()))
                            .is(BlockTags.create(new ResourceLocation("the_deep_void:flesh_blocks")));
                    if (!curFeet.is(TheDeepVoidModItems.ICHOR_STRIDER_BOOTS.get()) || !curOnFlesh) {
                        AttributeInstance s = living.getAttribute(Attributes.MOVEMENT_SPEED);
                        if (s != null) {
                            s.removeModifier(TDVBUGFIX_ICHOR_BOOTS_UUID);
                        }
                    }
                });
            }
        }
    }

    @Mixin(ChainGauntletToolInHandTickProcedure.class)
    public static abstract class ChainGauntletHandTickMixin {

        @Unique
        private static final UUID TDVBUGFIX_CHAIN_REACH_UUID = UUID.fromString("01387b5f-4dbd-4d94-b869-7f35d57d896e");

        @Inject(
                method = "execute(Lnet/minecraft/world/entity/Entity;Lnet/minecraft/world/item/ItemStack;)V",
                at = @At("HEAD"),
                cancellable = true,
                remap = false
        )
        private static void tdvbugfix$fixChainGauntletHand(Entity entity, ItemStack itemstack, CallbackInfo ci) {
            if (!TdvBugFixConfig.isCombatEffectsAndProceduresEnabled()) {
                return;
            }
            ci.cancel();
            if (!(entity instanceof LivingEntity living)) {
                return;
            }
            AttributeInstance reachAttr = living.getAttribute(ForgeMod.ENTITY_REACH.get());
            if (reachAttr == null) {
                return;
            }
            boolean onCooldown = living instanceof Player p && p.getCooldowns().getCooldownPercent(itemstack.getItem(), 0.0F) > 0.0F;
            if (!onCooldown) {
                if (reachAttr.getModifier(TDVBUGFIX_CHAIN_REACH_UUID) == null) {
                    reachAttr.addTransientModifier(new AttributeModifier(
                            TDVBUGFIX_CHAIN_REACH_UUID, "chainReach", 12.0, AttributeModifier.Operation.ADDITION));
                }
            } else if (reachAttr.getModifier(TDVBUGFIX_CHAIN_REACH_UUID) != null) {
                reachAttr.removeModifier(TDVBUGFIX_CHAIN_REACH_UUID);
            }
        }
    }

    @Mixin(ChainGauntletToolInInventoryTickProcedure.class)
    public static abstract class ChainGauntletInventoryTickMixin {

        @Unique
        private static final UUID TDVBUGFIX_CHAIN_REACH_UUID = UUID.fromString("01387b5f-4dbd-4d94-b869-7f35d57d896e");
        @Unique
        private static final UUID TDVBUGFIX_ICHOR_SPEED_UUID = UUID.fromString("b1079042-106a-4a8f-b930-8ee4313ca118");
        @Unique
        private static final UUID TDVBUGFIX_ICHOR_LOW_UUID = UUID.fromString("1d2f1ec2-2ca0-4064-8370-f6792a310918");
        @Unique
        private static final UUID TDVBUGFIX_CROSS_REACH_UUID = UUID.fromString("25077204-40c9-4acd-ae7d-9f396bbbd614");
        @Unique
        private static final UUID TDVBUGFIX_CROSS_KB_UUID = UUID.fromString("cd21e4b9-a572-464f-b715-eb4e5081851a");
        @Unique
        private static final UUID TDVBUGFIX_HUNTER_SPEED_UUID = UUID.fromString("7b6cd0e5-5944-438f-8d85-b74e6b98f8d8");

        @Inject(
                method = "execute(Lnet/minecraftforge/eventbus/api/Event;Lnet/minecraft/world/entity/Entity;)V",
                at = @At("HEAD"),
                cancellable = true,
                remap = false
        )
        private static void tdvbugfix$fixInventoryAttributeCleanup(@Nullable Event event, Entity entity, CallbackInfo ci) {
            if (!TdvBugFixConfig.isCombatEffectsAndProceduresEnabled()) {
                return;
            }
            ci.cancel();
            if (!(entity instanceof LivingEntity living)) {
                return;
            }
            ItemStack main = living.getMainHandItem();

            AttributeInstance reachAttr = living.getAttribute(ForgeMod.ENTITY_REACH.get());
            if (reachAttr != null) {
                if (!main.is(TheDeepVoidModItems.CHAIN_GAUNTLET.get())) {
                    reachAttr.removeModifier(TDVBUGFIX_CHAIN_REACH_UUID);
                }
                if (!main.is(TheDeepVoidModItems.PENITENT_CROSS.get())) {
                    reachAttr.removeModifier(TDVBUGFIX_CROSS_REACH_UUID);
                }
            }

            if (!main.is(TheDeepVoidModItems.PENITENT_CROSS.get())) {
                AttributeInstance kbAttr = living.getAttribute(Attributes.ATTACK_KNOCKBACK);
                if (kbAttr != null) {
                    kbAttr.removeModifier(TDVBUGFIX_CROSS_KB_UUID);
                }
            }

            if (!main.is(TheDeepVoidModItems.ICHOR_GREATSWORD.get())) {
                AttributeInstance atkAttr = living.getAttribute(Attributes.ATTACK_DAMAGE);
                if (atkAttr != null) {
                    atkAttr.removeModifier(TDVBUGFIX_ICHOR_LOW_UUID);
                }
                AttributeInstance speedAttr = living.getAttribute(Attributes.MOVEMENT_SPEED);
                if (speedAttr != null) {
                    speedAttr.removeModifier(TDVBUGFIX_ICHOR_SPEED_UUID);
                }
            }

            if (!living.getItemBySlot(EquipmentSlot.HEAD).is(TheDeepVoidModItems.HUNTERS_HELMET.get())) {
                AttributeInstance speedAttr = living.getAttribute(Attributes.MOVEMENT_SPEED);
                if (speedAttr != null) {
                    speedAttr.removeModifier(TDVBUGFIX_HUNTER_SPEED_UUID);
                }
            }

            // 脱下织魂靴时立即安全恢复重力，防止永久失重软锁
            if (!living.level().isClientSide()
                    && living.getPersistentData().getBoolean(TdvBugFixHelper.TAG_WEAVER_NO_GRAVITY)
                    && !living.getItemBySlot(EquipmentSlot.FEET).is(TheDeepVoidModItems.WEAVER_BOOTS_BOOTS.get())) {
                living.setNoGravity(false);
                living.getPersistentData().remove(TdvBugFixHelper.TAG_WEAVER_NO_GRAVITY);
            }
        }
    }

    @Mixin(CrossToolInHandTickProcedure.class)
    public static abstract class CrossToolInHandTickMixin {

        @Unique
        private static final UUID TDVBUGFIX_CROSS_REACH_UUID = UUID.fromString("25077204-40c9-4acd-ae7d-9f396bbbd614");
        @Unique
        private static final UUID TDVBUGFIX_CROSS_KB_UUID = UUID.fromString("cd21e4b9-a572-464f-b715-eb4e5081851a");

        @Inject(
                method = "execute(Lnet/minecraft/world/level/LevelAccessor;Lnet/minecraft/world/entity/Entity;)V",
                at = @At("HEAD"),
                cancellable = true,
                remap = false
        )
        private static void tdvbugfix$fixPenitentCross(LevelAccessor world, Entity entity, CallbackInfo ci) {
            if (!TdvBugFixConfig.isCombatEffectsAndProceduresEnabled()) {
                return;
            }
            ci.cancel();
            if (world == null || !(entity instanceof LivingEntity living)) {
                return;
            }

            AttributeInstance reachAttr = living.getAttribute(ForgeMod.ENTITY_REACH.get());
            if (reachAttr != null && reachAttr.getModifier(TDVBUGFIX_CROSS_REACH_UUID) == null) {
                reachAttr.addTransientModifier(new AttributeModifier(
                        TDVBUGFIX_CROSS_REACH_UUID,
                        "penitentCross_reach",
                        DeepVoidConfigConfiguration.PENITENTCROSSREACHADDITION.get(),
                        AttributeModifier.Operation.ADDITION
                ));
            }

            AttributeInstance kbAttr = living.getAttribute(Attributes.ATTACK_KNOCKBACK);
            if (kbAttr != null && kbAttr.getModifier(TDVBUGFIX_CROSS_KB_UUID) == null) {
                kbAttr.addTransientModifier(new AttributeModifier(
                        TDVBUGFIX_CROSS_KB_UUID, "penitentCross_knockback", 1.3, AttributeModifier.Operation.ADDITION));
            }

            // 玩家已由 PlayerTickEvent 即时清理，仅对非玩家生物按节流周期安排延迟回收
            if (!world.isClientSide() && !(living instanceof Player) && living.tickCount % 10 == 0) {
                TheDeepVoidMod.queueServerWork(20, () -> {
                    if (!living.isAlive()) {
                        return;
                    }
                    if (!living.getMainHandItem().is(TheDeepVoidModItems.PENITENT_CROSS.get())) {
                        AttributeInstance r = living.getAttribute(ForgeMod.ENTITY_REACH.get());
                        if (r != null) {
                            r.removeModifier(TDVBUGFIX_CROSS_REACH_UUID);
                        }
                        AttributeInstance k = living.getAttribute(Attributes.ATTACK_KNOCKBACK);
                        if (k != null) {
                            k.removeModifier(TDVBUGFIX_CROSS_KB_UUID);
                        }
                    }
                });
            }
        }
    }

    @Mixin(RustyClawsLivingEntityIsHitWithToolProcedure.class)
    public static abstract class RustyClawsHitMixin {

        @Inject(
                method = "execute(Lnet/minecraft/world/level/LevelAccessor;Lnet/minecraft/world/entity/Entity;Lnet/minecraft/world/entity/Entity;)V",
                at = @At("HEAD"),
                cancellable = true,
                remap = false
        )
        private static void tdvbugfix$fixRustyClawsHit(LevelAccessor world, Entity entity, Entity sourceentity, CallbackInfo ci) {
            if (!TdvBugFixConfig.isCombatEffectsAndProceduresEnabled()) {
                return;
            }
            ci.cancel();
            if (world == null || entity == null || sourceentity == null) {
                return;
            }
            if (!(entity instanceof LivingEntity victim && victim.hasEffect(TheDeepVoidModMobEffects.BROKEN_ARMOR.get()))) {
                double baseAttack = 1.0;
                if (sourceentity instanceof LivingEntity attacker) {
                    AttributeInstance atk = attacker.getAttribute(Attributes.ATTACK_DAMAGE);
                    if (atk != null) {
                        baseAttack = atk.getValue();
                    }
                }
                ResourceKey<net.minecraft.world.damagesource.DamageType> rottenKey = ResourceKey.create(
                        Registries.DAMAGE_TYPE, new ResourceLocation("the_deep_void:rotten"));
                entity.hurt(
                        new DamageSource(world.registryAccess().registryOrThrow(Registries.DAMAGE_TYPE).getHolderOrThrow(rottenKey), sourceentity),
                        (float) (baseAttack * 1.1)
                );
                if (entity instanceof LivingEntity targetLiving && !targetLiving.level().isClientSide()) {
                    targetLiving.addEffect(new MobEffectInstance(TheDeepVoidModMobEffects.BROKEN_ARMOR.get(), 60, 0));
                }
            }
        }
    }
}
