package com.hp.thedeepvoidbugfix.mixin.procedure.combat;

import com.hp.thedeepvoidbugfix.config.TdvBugFixConfig;
import com.hp.thedeepvoidbugfix.helper.TdvBugFixHelper;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.tags.TagKey;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.entity.projectile.Arrow;
import net.minecraft.world.entity.projectile.DragonFireball;
import net.minecraft.world.entity.projectile.FireworkRocketEntity;
import net.minecraft.world.entity.projectile.LargeFireball;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.entity.projectile.ShulkerBullet;
import net.minecraft.world.entity.projectile.SmallFireball;
import net.minecraft.world.entity.projectile.Snowball;
import net.minecraft.world.entity.projectile.SpectralArrow;
import net.minecraft.world.entity.projectile.ThrownEgg;
import net.minecraft.world.entity.projectile.ThrownEnderpearl;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ShieldItem;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.eventbus.api.Event;
import net.minecraftforge.registries.ForgeRegistries;
import net.sombrius.thedeepvoid.configuration.DeepVoidConfigConfiguration;
import net.sombrius.thedeepvoid.entity.BigShadeArrowEntity;
import net.sombrius.thedeepvoid.entity.BloodSpikeEntity;
import net.sombrius.thedeepvoid.entity.BoneBallProjectileEntity;
import net.sombrius.thedeepvoid.entity.FlareEntity;
import net.sombrius.thedeepvoid.entity.FleshArrowEntity;
import net.sombrius.thedeepvoid.entity.GoldenRotArrowEntity;
import net.sombrius.thedeepvoid.entity.LavenditeShardProjEntity;
import net.sombrius.thedeepvoid.entity.MimicEntity;
import net.sombrius.thedeepvoid.entity.PusBallProjectileEntity;
import net.sombrius.thedeepvoid.entity.ShadeArrowEntity;
import net.sombrius.thedeepvoid.entity.ShadowArrowEntity;
import net.sombrius.thedeepvoid.entity.SpiteArrowEntity;
import net.sombrius.thedeepvoid.entity.VoidArrowEntity;
import net.sombrius.thedeepvoid.init.TheDeepVoidModItems;
import net.sombrius.thedeepvoid.init.TheDeepVoidModMobEffects;
import net.sombrius.thedeepvoid.init.TheDeepVoidModParticleTypes;
import net.sombrius.thedeepvoid.procedures.BigShadeArrowHitProcedure;
import net.sombrius.thedeepvoid.procedures.LavenditeArmorProcedureProcedure;
import net.sombrius.thedeepvoid.procedures.PainfulSharerAttackedProcedure;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import javax.annotation.Nullable;
import java.util.Comparator;
import java.util.List;

/**
 * 修复战斗受击回调递归爆栈（StackOverflowError）与关联逻辑缺陷：
 * 1. BigShadeArrowHitProcedure：重入保护、修复 NERVES_OF_STEEL 误查受击者副手、禁止 discard 非投射物；
 * 2. PainfulSharerAttackedProcedure：重入保护并排除自身目标；
 * 3. LavenditeArmorProcedureProcedure：重入保护、修复血肉套层数判断与非投射物误删。
 */
public final class CombatRecursionGuardMixin {

    private CombatRecursionGuardMixin() {
    }

    @Mixin(BigShadeArrowHitProcedure.class)
    public static abstract class BigShadeArrowHitMixin {

        @Inject(
                method = "execute(Lnet/minecraftforge/eventbus/api/Event;Lnet/minecraft/world/level/LevelAccessor;Lnet/minecraft/world/damagesource/DamageSource;Lnet/minecraft/world/entity/Entity;Lnet/minecraft/world/entity/Entity;Lnet/minecraft/world/entity/Entity;D)V",
                at = @At("HEAD"),
                cancellable = true,
                remap = false
        )
        private static void tdvbugfix$fixBigShadeArrowHit(
                @Nullable Event event,
                LevelAccessor world,
                DamageSource damagesource,
                Entity entity,
                Entity immediatesourceentity,
                Entity sourceentity,
                double amount,
                CallbackInfo ci) {
            if (!TdvBugFixConfig.isCombatEffectsAndProceduresEnabled()) {
                return;
            }
            ci.cancel();
            if (world == null || damagesource == null || entity == null || immediatesourceentity == null || sourceentity == null) {
                return;
            }
            if ((event != null && event.isCanceled()) || damagesource.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
                return;
            }
            if (!TdvBugFixHelper.enterHurtGuard()) {
                return;
            }
            try {
                boolean victimUsingShield = entity instanceof LivingEntity lv && lv.getUseItem().getItem() instanceof ShieldItem;
                ResourceKey<net.minecraft.world.damagesource.DamageType> voidEnergyKey = ResourceKey.create(
                        Registries.DAMAGE_TYPE, new ResourceLocation("the_deep_void:void_energy"));

                // 1. 大暗影箭引爆连击效果
                if (immediatesourceentity instanceof BigShadeArrowEntity
                        && entity instanceof LivingEntity victim
                        && victim.hasEffect(TheDeepVoidModMobEffects.COMBO.get())
                        && !victimUsingShield) {
                    if (event != null && event.isCancelable()) {
                        event.setCanceled(true);
                    }
                    victim.removeEffect(TheDeepVoidModMobEffects.COMBO.get());
                    int powerLevel = sourceentity instanceof LivingEntity attacker
                            ? attacker.getMainHandItem().getEnchantmentLevel(Enchantments.POWER_ARROWS)
                            : 0;
                    entity.hurt(
                            new DamageSource(world.registryAccess().registryOrThrow(Registries.DAMAGE_TYPE).getHolderOrThrow(voidEnergyKey), sourceentity),
                            (float) (amount + DeepVoidConfigConfiguration.SHADESTORMBIGARROW.get() + powerLevel + 1.0)
                    );
                    if (!victim.level().isClientSide()) {
                        victim.addEffect(new MobEffectInstance(TheDeepVoidModMobEffects.ROT.get(), 120, 0));
                    }
                    if (sourceentity instanceof LivingEntity attacker && attacker.isAlive() && attacker.getHealth() > 0.0F) {
                        attacker.heal(0.25F);
                    }
                    tdvbugfix$playSound(world, immediatesourceentity.getX(), immediatesourceentity.getY(), immediatesourceentity.getZ(),
                            "entity.ender_dragon.hurt", SoundSource.PLAYERS, 0.8F);

                    Vec3 center = immediatesourceentity.position();
                    List<LivingEntity> splashTargets = world.getEntitiesOfClass(
                            LivingEntity.class,
                            new AABB(center, center).inflate(2.5),
                            t -> t != sourceentity && t != entity && t.isAlive()
                    );
                    splashTargets.sort(Comparator.comparingDouble(t -> t.distanceToSqr(center)));
                    for (LivingEntity splash : splashTargets) {
                        splash.hurt(
                                new DamageSource(world.registryAccess().registryOrThrow(Registries.DAMAGE_TYPE).getHolderOrThrow(voidEnergyKey), sourceentity),
                                (float) (amount + DeepVoidConfigConfiguration.SHADESTORMBIGARROW.get())
                        );
                        if (!splash.level().isClientSide()) {
                            splash.addEffect(new MobEffectInstance(TheDeepVoidModMobEffects.ROT.get(), 120, 0));
                        }
                        if (sourceentity instanceof LivingEntity attacker && attacker.isAlive() && attacker.getHealth() > 0.0F) {
                            attacker.heal(0.1F);
                        }
                    }
                    if (!immediatesourceentity.level().isClientSide()) {
                        immediatesourceentity.discard();
                    }
                }

                // 2. 血肉箭 + 强力射击（修复原版错误检查受击者副手而非攻击者副手的缺陷）
                if (immediatesourceentity instanceof FleshArrowEntity
                        && sourceentity instanceof LivingEntity attacker
                        && attacker.hasEffect(TheDeepVoidModMobEffects.POWERFUL_SHOT.get())
                        && !victimUsingShield) {
                    if (event != null && event.isCancelable()) {
                        event.setCanceled(true);
                    }
                    ItemStack mainHand = attacker.getMainHandItem();
                    ItemStack offHand = attacker.getOffhandItem();
                    double baseCrit = DeepVoidConfigConfiguration.NERVESOFSTEELCRIT.get();
                    double finalDamage = baseCrit;
                    if (mainHand.is(TheDeepVoidModItems.NERVES_OF_STEEL.get())
                            && EnchantmentHelper.getItemEnchantmentLevel(Enchantments.POWER_ARROWS, mainHand) > 0) {
                        finalDamage = baseCrit + mainHand.getEnchantmentLevel(Enchantments.POWER_ARROWS) + 1.0;
                    } else if (offHand.is(TheDeepVoidModItems.NERVES_OF_STEEL.get())
                            && EnchantmentHelper.getItemEnchantmentLevel(Enchantments.POWER_ARROWS, offHand) > 0) {
                        finalDamage = baseCrit + offHand.getEnchantmentLevel(Enchantments.POWER_ARROWS) + 1.0;
                    }
                    entity.hurt(
                            new DamageSource(world.registryAccess().registryOrThrow(Registries.DAMAGE_TYPE).getHolderOrThrow(DamageTypes.PLAYER_ATTACK), sourceentity),
                            (float) finalDamage
                    );
                    attacker.removeEffect(TheDeepVoidModMobEffects.POWERFUL_SHOT.get());
                    if (!immediatesourceentity.level().isClientSide()) {
                        immediatesourceentity.discard();
                    }
                }

                // 3. 黄金腐败箭距离增伤
                if (immediatesourceentity instanceof GoldenRotArrowEntity
                        && !damagesource.is(voidEnergyKey)
                        && !victimUsingShield) {
                    double dx = entity.getX() - sourceentity.getX();
                    double dy = entity.getY() - sourceentity.getY();
                    double dz = entity.getZ() - sourceentity.getZ();
                    double dist = Math.sqrt(dx * dx + dy * dy + dz * dz);
                    if (event != null && event.isCancelable()) {
                        event.setCanceled(true);
                    }
                    double mult = dist * DeepVoidConfigConfiguration.SHARPSHOOTER.get();
                    if (sourceentity instanceof LivingEntity attacker) {
                        ItemStack mainHand = attacker.getMainHandItem();
                        ItemStack offHand = attacker.getOffhandItem();
                        if (mainHand.is(TheDeepVoidModItems.SHARPSHOOTER.get())
                                && EnchantmentHelper.getItemEnchantmentLevel(Enchantments.POWER_ARROWS, mainHand) > 0) {
                            mult += mainHand.getEnchantmentLevel(Enchantments.POWER_ARROWS) * 0.04;
                        } else if (offHand.is(TheDeepVoidModItems.SHARPSHOOTER.get())
                                && EnchantmentHelper.getItemEnchantmentLevel(Enchantments.POWER_ARROWS, offHand) > 0) {
                            mult += offHand.getEnchantmentLevel(Enchantments.POWER_ARROWS) * 0.04;
                        }
                    }
                    entity.hurt(
                            new DamageSource(world.registryAccess().registryOrThrow(Registries.DAMAGE_TYPE).getHolderOrThrow(voidEnergyKey), sourceentity),
                            (float) (amount * mult)
                    );
                    if (!immediatesourceentity.level().isClientSide()) {
                        immediatesourceentity.discard();
                    }
                }

                // 4. 鲜血尖刺力量附魔加成
                if (immediatesourceentity instanceof BloodSpikeEntity && !damagesource.is(voidEnergyKey) && sourceentity instanceof LivingEntity attacker) {
                    int power = tdvbugfix$getBowPower(attacker, TheDeepVoidModItems.BLOOD_BOW.get());
                    if (power > 0) {
                        if (event != null && event.isCancelable()) {
                            event.setCanceled(true);
                        }
                        entity.hurt(
                                new DamageSource(world.registryAccess().registryOrThrow(Registries.DAMAGE_TYPE).getHolderOrThrow(voidEnergyKey), sourceentity),
                                (float) (amount + power + 1.0)
                        );
                    }
                }

                // 5. 虚空箭力量附魔加成
                if (immediatesourceentity instanceof VoidArrowEntity && !damagesource.is(voidEnergyKey) && sourceentity instanceof LivingEntity attacker) {
                    int power = tdvbugfix$getBowPower(attacker, TheDeepVoidModItems.VOID_BOW.get());
                    if (power > 0) {
                        if (event != null && event.isCancelable()) {
                            event.setCanceled(true);
                        }
                        entity.hurt(
                                new DamageSource(world.registryAccess().registryOrThrow(Registries.DAMAGE_TYPE).getHolderOrThrow(voidEnergyKey), sourceentity),
                                (float) (amount + power + 1.0)
                        );
                    }
                }

                // 6. 秃鹫套远程增伤（仅移除真正的投射物，不误删生物或非投射物实体）
                if (immediatesourceentity != sourceentity
                        && !immediatesourceentity.getType().is(TagKey.create(Registries.ENTITY_TYPE, new ResourceLocation("the_deep_void:bullet")))
                        && !immediatesourceentity.getType().is(TagKey.create(Registries.ENTITY_TYPE, new ResourceLocation("the_deep_void:nocooldown_bullet")))
                        && !victimUsingShield
                        && sourceentity instanceof LivingEntity attacker
                        && attacker.getItemBySlot(EquipmentSlot.HEAD).is(TheDeepVoidModItems.VULTURE_HELMET.get())
                        && attacker.getItemBySlot(EquipmentSlot.CHEST).is(TheDeepVoidModItems.VULTURE_CHESTPLATE.get())
                        && attacker.getItemBySlot(EquipmentSlot.LEGS).is(TheDeepVoidModItems.VULTURE_LEGGINGS.get())
                        && attacker.getItemBySlot(EquipmentSlot.FEET).is(TheDeepVoidModItems.VULTURE_BOOTS.get())) {
                    boolean ready = !(attacker instanceof Player p)
                            || p.getCooldowns().getCooldownPercent(attacker.getItemBySlot(EquipmentSlot.CHEST).getItem(), 0.0F) <= 0.0F;
                    if (ready) {
                        if (event != null && event.isCancelable()) {
                            event.setCanceled(true);
                        }
                        if (attacker instanceof Player p) {
                            p.getCooldowns().addCooldown(attacker.getItemBySlot(EquipmentSlot.CHEST).getItem(), 5);
                        }
                        entity.hurt(damagesource, (float) (amount * 1.2));
                        if (immediatesourceentity instanceof Projectile
                                && (immediatesourceentity instanceof AbstractArrow arrow ? arrow.getPierceLevel() : 0) <= 0
                                && !immediatesourceentity.level().isClientSide()) {
                            immediatesourceentity.discard();
                        }
                        if (immediatesourceentity instanceof Arrow
                                || immediatesourceentity instanceof SpectralArrow
                                || immediatesourceentity instanceof BigShadeArrowEntity
                                || immediatesourceentity instanceof FleshArrowEntity
                                || immediatesourceentity instanceof GoldenRotArrowEntity
                                || immediatesourceentity instanceof ShadeArrowEntity
                                || immediatesourceentity instanceof ShadowArrowEntity
                                || immediatesourceentity instanceof SpiteArrowEntity
                                || immediatesourceentity instanceof VoidArrowEntity) {
                            tdvbugfix$playSound(world, entity.getX(), entity.getY(), entity.getZ(),
                                    "entity.arrow.hit", SoundSource.NEUTRAL, 1.0F);
                            if (entity instanceof Player victimPlayer) {
                                victimPlayer.setArrowCount(victimPlayer.getArrowCount() + 1);
                            }
                        }
                    }
                }
            } finally {
                TdvBugFixHelper.exitHurtGuard();
            }
        }

        @Unique
        private static int tdvbugfix$getBowPower(LivingEntity attacker, net.minecraft.world.item.Item bowItem) {
            ItemStack main = attacker.getMainHandItem();
            if (main.is(bowItem)) {
                int lv = EnchantmentHelper.getItemEnchantmentLevel(Enchantments.POWER_ARROWS, main);
                if (lv > 0) {
                    return lv;
                }
            }
            ItemStack off = attacker.getOffhandItem();
            if (off.is(bowItem)) {
                return EnchantmentHelper.getItemEnchantmentLevel(Enchantments.POWER_ARROWS, off);
            }
            return 0;
        }

        @Unique
        private static void tdvbugfix$playSound(LevelAccessor world, double x, double y, double z, String id, SoundSource source, float pitch) {
            if (world instanceof Level level) {
                SoundEvent sound = ForgeRegistries.SOUND_EVENTS.getValue(new ResourceLocation(id));
                if (sound == null) {
                    return;
                }
                if (!level.isClientSide()) {
                    level.playSound(null, BlockPos.containing(x, y, z), sound, source, 1.0F, pitch);
                } else {
                    level.playLocalSound(x, y, z, sound, source, 1.0F, pitch, false);
                }
            }
        }
    }

    @Mixin(PainfulSharerAttackedProcedure.class)
    public static abstract class PainfulSharerAttackedMixin {

        @Inject(
                method = "execute(Lnet/minecraftforge/eventbus/api/Event;Lnet/minecraft/world/level/LevelAccessor;DDDLnet/minecraft/world/entity/Entity;Lnet/minecraft/world/entity/Entity;D)V",
                at = @At("HEAD"),
                cancellable = true,
                remap = false
        )
        private static void tdvbugfix$fixPainfulSharer(
                @Nullable Event event,
                LevelAccessor world,
                double x,
                double y,
                double z,
                Entity entity,
                Entity sourceentity,
                double amount,
                CallbackInfo ci) {
            if (!TdvBugFixConfig.isCombatEffectsAndProceduresEnabled()) {
                return;
            }
            ci.cancel();
            if (world == null || entity == null || sourceentity == null) {
                return;
            }
            if (event != null && event.isCanceled()) {
                return;
            }
            if (!TdvBugFixHelper.enterHurtGuard()) {
                return;
            }
            try {
                String sharerName = entity.getDisplayName().getString();
                Vec3 center = new Vec3(x, y, z);
                List<LivingEntity> candidates = world.getEntitiesOfClass(
                        LivingEntity.class,
                        new AABB(center, center).inflate(20.0),
                        // 排除自身，防止自共享触发无限递归
                        target -> target != entity
                                && target.isAlive()
                                && target.hasEffect(TheDeepVoidModMobEffects.PAINFUL.get())
                                && target.getPersistentData().getString("deep_void:painfulSharer").equals(sharerName)
                );
                candidates.sort(Comparator.comparingDouble(t -> t.distanceToSqr(center)));

                ResourceKey<net.minecraft.world.damagesource.DamageType> voidEnergyKey = ResourceKey.create(
                        Registries.DAMAGE_TYPE, new ResourceLocation("the_deep_void:void_energy"));
                for (LivingEntity target : candidates) {
                    MobEffectInstance inst = target.getEffect(TheDeepVoidModMobEffects.PAINFUL.get());
                    int amp = inst != null ? inst.getAmplifier() : 0;
                    if (event != null && event.isCancelable()) {
                        event.setCanceled(true);
                    }
                    float finalDmg = amp > 1 ? (float) (amount + amp) : (float) amount;
                    target.hurt(
                            new DamageSource(world.registryAccess().registryOrThrow(Registries.DAMAGE_TYPE).getHolderOrThrow(voidEnergyKey), sourceentity),
                            finalDmg
                    );
                    if (world instanceof Level level) {
                        SoundEvent sound = ForgeRegistries.SOUND_EVENTS.getValue(new ResourceLocation("particle.soul_escape"));
                        if (sound != null) {
                            float pitch = (float) Mth.nextDouble(level.getRandom(), 0.8, 1.4);
                            if (!level.isClientSide()) {
                                level.playSound(null, BlockPos.containing(target.getX(), target.getY(), target.getZ()), sound, SoundSource.HOSTILE, 1.0F, pitch);
                            } else {
                                level.playLocalSound(target.getX(), target.getY(), target.getZ(), sound, SoundSource.HOSTILE, 1.0F, pitch, false);
                            }
                        }
                    }
                }
            } finally {
                TdvBugFixHelper.exitHurtGuard();
            }
        }
    }

    @Mixin(LavenditeArmorProcedureProcedure.class)
    public static abstract class LavenditeArmorProcedureMixin {

        @Inject(
                method = "execute(Lnet/minecraftforge/eventbus/api/Event;Lnet/minecraft/world/level/LevelAccessor;DDDLnet/minecraft/world/damagesource/DamageSource;Lnet/minecraft/world/entity/Entity;Lnet/minecraft/world/entity/Entity;Lnet/minecraft/world/entity/Entity;D)V",
                at = @At("HEAD"),
                cancellable = true,
                remap = false
        )
        private static void tdvbugfix$fixLavenditeArmor(
                @Nullable Event event,
                LevelAccessor world,
                double x,
                double y,
                double z,
                DamageSource damagesource,
                Entity entity,
                Entity immediatesourceentity,
                Entity sourceentity,
                double amount,
                CallbackInfo ci) {
            if (!TdvBugFixConfig.isCombatEffectsAndProceduresEnabled()) {
                return;
            }
            ci.cancel();
            if (world == null || damagesource == null || entity == null || immediatesourceentity == null || sourceentity == null) {
                return;
            }
            if ((event != null && event.isCanceled()) || damagesource.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
                return;
            }
            if (!(entity instanceof LivingEntity victim)) {
                return;
            }
            if (!TdvBugFixHelper.enterHurtGuard()) {
                return;
            }
            try {
                boolean isDeflectableProjectile = immediatesourceentity instanceof Arrow
                        || immediatesourceentity instanceof SpectralArrow
                        || immediatesourceentity instanceof DragonFireball
                        || immediatesourceentity instanceof LargeFireball
                        || immediatesourceentity instanceof FireworkRocketEntity
                        || immediatesourceentity instanceof SmallFireball
                        || immediatesourceentity instanceof FlareEntity
                        || immediatesourceentity instanceof PusBallProjectileEntity
                        || immediatesourceentity instanceof ThrownEgg
                        || immediatesourceentity instanceof Snowball
                        || immediatesourceentity instanceof ShulkerBullet
                        || immediatesourceentity instanceof ThrownEnderpearl
                        || immediatesourceentity instanceof BoneBallProjectileEntity
                        || immediatesourceentity instanceof LavenditeShardProjEntity;

                // 1. 薰衣草石套免疫弹射物
                if (tdvbugfix$hasFullSet(victim,
                        TheDeepVoidModItems.LAVENDITE_ARMOR_HELMET.get(),
                        TheDeepVoidModItems.LAVENDITE_ARMOR_CHESTPLATE.get(),
                        TheDeepVoidModItems.LAVENDITE_ARMOR_LEGGINGS.get(),
                        TheDeepVoidModItems.LAVENDITE_ARMOR_BOOTS.get()) && isDeflectableProjectile) {
                    if (event != null && event.isCancelable()) {
                        event.setCanceled(true);
                    }
                    tdvbugfix$playSound(world, x, y, z, "block.anvil.place", 2.0F);
                }

                // 2. 暗淡薰衣草石套反弹弹射物
                if (tdvbugfix$hasFullSet(victim,
                        TheDeepVoidModItems.GRIM_LAVENDITE_HELMET.get(),
                        TheDeepVoidModItems.GRIM_LAVENDITE_CHESTPLATE.get(),
                        TheDeepVoidModItems.GRIM_LAVENDITE_LEGGINGS.get(),
                        TheDeepVoidModItems.GRIM_LAVENDITE_BOOTS.get()) && isDeflectableProjectile) {
                    if (event != null && event.isCancelable()) {
                        event.setCanceled(true);
                    }
                    tdvbugfix$playSound(world, x, y, z, "block.anvil.place", 2.0F);
                    immediatesourceentity.setDeltaMovement(new Vec3(
                            (immediatesourceentity.getX() - sourceentity.getX()) * 2.0,
                            (immediatesourceentity.getY() - (sourceentity.getY() + 2.0)) * 2.0,
                            (immediatesourceentity.getZ() - sourceentity.getZ()) * 2.0
                    ));
                }

                // 3. 枪手套远程减伤（仅移除非穿透投射物）
                if (tdvbugfix$hasFullSet(victim,
                        TheDeepVoidModItems.GUNSLINGER_HELMET.get(),
                        TheDeepVoidModItems.GUNSLINGER_CHESTPLATE.get(),
                        TheDeepVoidModItems.GUNSLINGER_LEGGINGS.get(),
                        TheDeepVoidModItems.GUNSLINGER_BOOTS.get())
                        && immediatesourceentity != sourceentity
                        && !(victim instanceof MimicEntity)) {
                    boolean ready = !(victim instanceof Player p)
                            || p.getCooldowns().getCooldownPercent(victim.getItemBySlot(EquipmentSlot.CHEST).getItem(), 0.0F) <= 0.0F;
                    if (ready) {
                        if (event != null && event.isCancelable()) {
                            event.setCanceled(true);
                        }
                        if (victim instanceof Player p) {
                            p.getCooldowns().addCooldown(victim.getItemBySlot(EquipmentSlot.CHEST).getItem(), 5);
                        }
                        victim.hurt(damagesource, (float) (amount * 0.8));
                        if (immediatesourceentity instanceof Arrow && victim instanceof Player p) {
                            p.setArrowCount(p.getArrowCount() + 1);
                        }
                        if (immediatesourceentity instanceof Projectile
                                && (immediatesourceentity instanceof AbstractArrow arrow ? arrow.getPierceLevel() : 0) <= 0
                                && !immediatesourceentity.level().isClientSide()) {
                            immediatesourceentity.discard();
                        }
                    }
                }

                if (sourceentity instanceof LivingEntity attacker && attacker != victim) {
                    // 4. 虚空锭套荆棘反伤
                    if (tdvbugfix$hasFullSet(victim,
                            TheDeepVoidModItems.VOIDRIUM_HELMET.get(),
                            TheDeepVoidModItems.VOIDRIUM_CHESTPLATE.get(),
                            TheDeepVoidModItems.VOIDRIUM_LEGGINGS.get(),
                            TheDeepVoidModItems.VOIDRIUM_BOOTS.get())
                            && Math.random() < 0.8
                            && !damagesource.is(DamageTypes.THORNS)) {
                        attacker.hurt(
                                new DamageSource(world.registryAccess().registryOrThrow(Registries.DAMAGE_TYPE).getHolderOrThrow(DamageTypes.THORNS), victim),
                                (float) Math.ceil(amount / 5.0)
                        );
                        world.addParticle((SimpleParticleType) TheDeepVoidModParticleTypes.PENTAGRAM.get(),
                                attacker.getX(), attacker.getY() + 1.0, attacker.getZ(), 0.0, 0.0, 0.0);
                    }

                    // 5. 神圣虚空锭套荆棘反伤
                    if (tdvbugfix$hasFullSet(victim,
                            TheDeepVoidModItems.SACRED_VOIDRIUM_HELMET.get(),
                            TheDeepVoidModItems.SACRED_VOIDRIUM_CHESTPLATE.get(),
                            TheDeepVoidModItems.SACRED_VOIDRIUM_LEGGINGS.get(),
                            TheDeepVoidModItems.SACRED_VOIDRIUM_BOOTS.get())
                            && Math.random() < 0.8
                            && !damagesource.is(DamageTypes.THORNS)) {
                        attacker.hurt(
                                new DamageSource(world.registryAccess().registryOrThrow(Registries.DAMAGE_TYPE).getHolderOrThrow(DamageTypes.THORNS), victim),
                                (float) Math.ceil(amount / 4.0)
                        );
                        world.addParticle((SimpleParticleType) TheDeepVoidModParticleTypes.PENTAGRAM.get(),
                                attacker.getX(), attacker.getY() + 1.0, attacker.getZ(), 0.0, 0.0, 0.0);
                    }

                    // 6. 血肉套抗性叠层与碎盾反伤（已受 enterHurtGuard 保护，绝不互弹爆栈）
                    if (tdvbugfix$hasFullSet(victim,
                            TheDeepVoidModItems.FLESH_ARMOR_HELMET.get(),
                            TheDeepVoidModItems.FLESH_ARMOR_CHESTPLATE.get(),
                            TheDeepVoidModItems.FLESH_ARMOR_LEGGINGS.get(),
                            TheDeepVoidModItems.FLESH_ARMOR_BOOTS.get())) {
                        if (world instanceof ServerLevel serverLevel) {
                            serverLevel.sendParticles((SimpleParticleType) TheDeepVoidModParticleTypes.LICKER_TONGUE.get(),
                                    victim.getX(), victim.getY() + 1.0, victim.getZ(), 12, 0.4, 0.4, 0.4, 0.1);
                        }

                        int resAmp = victim.hasEffect(MobEffects.DAMAGE_RESISTANCE) ? victim.getEffect(MobEffects.DAMAGE_RESISTANCE).getAmplifier() : -1;
                        int slowAmp = victim.hasEffect(MobEffects.MOVEMENT_SLOWDOWN) ? victim.getEffect(MobEffects.MOVEMENT_SLOWDOWN).getAmplifier() : -1;
                        int digAmp = victim.hasEffect(MobEffects.DIG_SLOWDOWN) ? victim.getEffect(MobEffects.DIG_SLOWDOWN).getAmplifier() : -1;

                        int nextRes = resAmp + 1;
                        if (!victim.level().isClientSide()) {
                            if (nextRes >= 5) {
                                tdvbugfix$playSound(world, victim.getX(), victim.getY(), victim.getZ(), "item.shield.break", 0.8F);
                                victim.removeEffect(MobEffects.DAMAGE_RESISTANCE);
                                attacker.hurt(
                                        new DamageSource(world.registryAccess().registryOrThrow(Registries.DAMAGE_TYPE).getHolderOrThrow(DamageTypes.MAGIC), victim),
                                        (float) (amount / 4.0)
                                );
                            } else {
                                victim.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 40, nextRes, false, false));
                            }
                            if (slowAmp < 4) {
                                victim.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 40, slowAmp + 1, false, false));
                            }
                            if (digAmp < 3) {
                                victim.addEffect(new MobEffectInstance(MobEffects.DIG_SLOWDOWN, 40, digAmp + 1, false, false));
                            }
                        }
                    }
                }
            } finally {
                TdvBugFixHelper.exitHurtGuard();
            }
        }

        @Unique
        private static boolean tdvbugfix$hasFullSet(
                LivingEntity entity,
                net.minecraft.world.item.Item head,
                net.minecraft.world.item.Item chest,
                net.minecraft.world.item.Item legs,
                net.minecraft.world.item.Item feet) {
            return entity.getItemBySlot(EquipmentSlot.HEAD).is(head)
                    && entity.getItemBySlot(EquipmentSlot.CHEST).is(chest)
                    && entity.getItemBySlot(EquipmentSlot.LEGS).is(legs)
                    && entity.getItemBySlot(EquipmentSlot.FEET).is(feet);
        }

        @Unique
        private static void tdvbugfix$playSound(LevelAccessor world, double x, double y, double z, String id, float pitch) {
            if (world instanceof Level level) {
                SoundEvent sound = ForgeRegistries.SOUND_EVENTS.getValue(new ResourceLocation(id));
                if (sound == null) {
                    return;
                }
                if (!level.isClientSide()) {
                    level.playSound(null, BlockPos.containing(x, y, z), sound, SoundSource.PLAYERS, 1.0F, pitch);
                } else {
                    level.playLocalSound(x, y, z, sound, SoundSource.PLAYERS, 1.0F, pitch, false);
                }
            }
        }
    }
}
