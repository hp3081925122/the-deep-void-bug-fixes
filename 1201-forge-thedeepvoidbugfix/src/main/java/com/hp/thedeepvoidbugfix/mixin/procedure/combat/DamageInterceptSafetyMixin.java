package com.hp.thedeepvoidbugfix.mixin.procedure.combat;

import com.hp.thedeepvoidbugfix.config.TdvBugFixConfig;
import com.hp.thedeepvoidbugfix.helper.TdvBugFixHelper;
import net.minecraft.commands.arguments.EntityAnchorArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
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
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.player.Player;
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
import net.minecraft.world.entity.projectile.ThrownTrident;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.eventbus.api.Event;
import net.minecraftforge.registries.ForgeRegistries;
import net.sombrius.thedeepvoid.TheDeepVoidMod;
import net.sombrius.thedeepvoid.entity.AcidSpitEntity;
import net.sombrius.thedeepvoid.entity.BigShadeArrowEntity;
import net.sombrius.thedeepvoid.entity.BoneBallProjectileEntity;
import net.sombrius.thedeepvoid.entity.FlareEntity;
import net.sombrius.thedeepvoid.entity.ForsakenEntity;
import net.sombrius.thedeepvoid.entity.HivemindTentaclesEntity;
import net.sombrius.thedeepvoid.entity.LavenditeShardProjEntity;
import net.sombrius.thedeepvoid.entity.MimicEntity;
import net.sombrius.thedeepvoid.entity.MisanthropicHivemindEntity;
import net.sombrius.thedeepvoid.entity.PusBallProjectileEntity;
import net.sombrius.thedeepvoid.entity.ShadeArrowEntity;
import net.sombrius.thedeepvoid.init.TheDeepVoidModEntities;
import net.sombrius.thedeepvoid.init.TheDeepVoidModItems;
import net.sombrius.thedeepvoid.init.TheDeepVoidModMobEffects;
import net.sombrius.thedeepvoid.init.TheDeepVoidModParticleTypes;
import net.sombrius.thedeepvoid.network.TheDeepVoidModVariables;
import net.sombrius.thedeepvoid.procedures.EntityEntityHurtWithArmorProcedure;
import net.sombrius.thedeepvoid.procedures.ForsakenBlockAttackProcedure;
import net.sombrius.thedeepvoid.procedures.HarvesterMaskKillProcedure;
import net.sombrius.thedeepvoid.procedures.HivemindIsHurtProcedure;
import net.sombrius.thedeepvoid.procedures.VoidBlessingFallDamageProcedure;
import net.sombrius.thedeepvoid.procedures.VoidriumSwordHitProcedure;
import net.sombrius.thedeepvoid.procedures.VulnerableEntityTakesDamageProcedure;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import javax.annotation.Nullable;
import java.util.Comparator;
import java.util.List;

/**
 * 修复战斗伤害拦截类过程的无敌穿透绕过（/kill 杀不死）、除零 Infinity/NaN、
 * 误删忠诚三叉戟与非投射物、以及死亡复活/取消事件未尊重等问题：
 * 涵盖 VoidriumSwordHit、VulnerableEntityTakesDamage、VoidBlessingFallDamage、
 * EntityEntityHurtWithArmor、HarvesterMaskKill、ForsakenBlockAttack 与 HivemindIsHurt。
 */
public final class DamageInterceptSafetyMixin {

    private DamageInterceptSafetyMixin() {
    }

    @Mixin(VoidriumSwordHitProcedure.class)
    public static abstract class VoidriumSwordHitMixin {

        @Inject(
                method = "execute(Lnet/minecraftforge/eventbus/api/Event;Lnet/minecraft/world/level/LevelAccessor;DDDLnet/minecraft/world/damagesource/DamageSource;Lnet/minecraft/world/entity/Entity;Lnet/minecraft/world/entity/Entity;Lnet/minecraft/world/entity/Entity;D)V",
                at = @At("HEAD"),
                cancellable = true,
                remap = false
        )
        private static void tdvbugfix$fixVoidriumSwordHit(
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
            if (!TdvBugFixHelper.enterHurtGuard()) {
                return;
            }
            try {
                ItemStack attackerMain = sourceentity instanceof LivingEntity lv ? lv.getMainHandItem() : ItemStack.EMPTY;
                ResourceKey<net.minecraft.world.damagesource.DamageType> rottenKey = ResourceKey.create(
                        Registries.DAMAGE_TYPE, new ResourceLocation("the_deep_void:rotten"));
                ResourceKey<net.minecraft.world.damagesource.DamageType> voidEnergyKey = ResourceKey.create(
                        Registries.DAMAGE_TYPE, new ResourceLocation("the_deep_void:void_energy"));
                ResourceKey<net.minecraft.world.damagesource.DamageType> absorbedKey = ResourceKey.create(
                        Registries.DAMAGE_TYPE, new ResourceLocation("the_deep_void:absorbed_melee"));

                boolean isVoidriumTool = attackerMain.is(TheDeepVoidModItems.VOIDRIUM_SWORD.get())
                        || attackerMain.is(TheDeepVoidModItems.VOIDRIUM_PICKAXE.get())
                        || attackerMain.is(TheDeepVoidModItems.VOIDRIUM_AXE.get())
                        || attackerMain.is(TheDeepVoidModItems.VOIDRIUM_SHOVEL.get())
                        || attackerMain.is(TheDeepVoidModItems.VOIDRIUM_HOE.get());

                if (isVoidriumTool) {
                    if (attackerMain.getOrCreateTag().getDouble("voidHits") >= 3.0) {
                        attackerMain.getOrCreateTag().putDouble("voidHits", 0.0);
                        if (event != null && event.isCancelable()) {
                            event.setCanceled(true);
                        }
                        entity.hurt(new DamageSource(world.registryAccess().registryOrThrow(Registries.DAMAGE_TYPE).getHolderOrThrow(DamageTypes.PLAYER_ATTACK), sourceentity),
                                (float) (amount * 1.4));
                        if (entity instanceof LivingEntity victim && !victim.level().isClientSide()) {
                            victim.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 100, 0));
                            victim.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 100, 0));
                        }
                        tdvbugfix$playSound(world, x, y, z, "entity.enderman.teleport", SoundSource.PLAYERS, 0.7F);
                    } else {
                        attackerMain.getOrCreateTag().putDouble("voidHits", attackerMain.getOrCreateTag().getDouble("voidHits") + 1.0);
                    }
                } else if (attackerMain.is(TheDeepVoidModItems.HARD_FLESH_SWORD.get())) {
                    // 仅在攻击者存活时吸血，防止无敌帧或反伤死亡后复活死尸
                    if (sourceentity instanceof LivingEntity attacker && attacker.isAlive() && attacker.getHealth() > 0.0F) {
                        float healAmt = (float) Math.floor(amount / 6.5);
                        if (healAmt > 0.0F) {
                            attacker.heal(healAmt);
                        }
                    }
                } else if (attackerMain.is(TheDeepVoidModItems.BLOODTHIRSTY_CLAWS.get())
                        && !damagesource.is(rottenKey)
                        && immediatesourceentity == sourceentity
                        && entity instanceof LivingEntity victim) {
                    if (event != null && event.isCancelable()) {
                        event.setCanceled(true);
                    }
                    // 防除零 Infinity / NaN（受害者血量 <= 0 时按安全下界 1.0 计算）
                    double ratio = TdvBugFixHelper.safeDiv(victim.getMaxHealth(), Math.max(1.0, victim.getHealth()), 1.0);
                    double dmg = amount <= 2.0 ? ratio * (amount / 10.0) : amount / 2.0 + ratio;
                    victim.hurt(new DamageSource(world.registryAccess().registryOrThrow(Registries.DAMAGE_TYPE).getHolderOrThrow(rottenKey), sourceentity),
                            (float) Math.min(dmg, 1000.0));
                    if (sourceentity instanceof Player p && p.getAttackStrengthScale(0.0F) >= 0.848F) {
                        if (!p.onGround()) {
                            tdvbugfix$playSound(world, victim.getX(), victim.getY(), victim.getZ(), "entity.player.attack.crit", SoundSource.PLAYERS, 1.0F);
                        } else {
                            float pitch = world instanceof Level l ? (float) Mth.nextDouble(l.getRandom(), 0.9, 1.1) : 1.0F;
                            tdvbugfix$playSound(world, victim.getX(), victim.getY(), victim.getZ(), "the_deep_void:claws_slash", SoundSource.PLAYERS, pitch);
                        }
                    }
                } else if (attackerMain.is(TheDeepVoidModItems.VOID_MATTER_GREATSWORD.get())
                        && entity instanceof LivingEntity victim
                        && amount > victim.getHealth()
                        && !damagesource.is(voidEnergyKey)) {
                    float overflow = (float) (amount - Math.max(0.0F, victim.getHealth()));
                    if (overflow > 0.0F) {
                        Vec3 center = victim.position();
                        for (LivingEntity splash : world.getEntitiesOfClass(
                                LivingEntity.class,
                                new AABB(center, center).inflate(3.0),
                                t -> t != victim && t != sourceentity && t != sourceentity.getVehicle()
                                        && !(t instanceof TamableAnimal tam && sourceentity instanceof LivingEntity lv && tam.isOwnedBy(lv))
                        )) {
                            splash.hurt(
                                    new DamageSource(world.registryAccess().registryOrThrow(Registries.DAMAGE_TYPE).getHolderOrThrow(voidEnergyKey), sourceentity),
                                    overflow
                            );
                        }
                    }
                }

                ItemStack victimMain = entity instanceof LivingEntity lv ? lv.getMainHandItem() : ItemStack.EMPTY;
                if (victimMain.is(TheDeepVoidModItems.ROT_TONGUE.get())
                        && victimMain.getOrCreateTag().getDouble("block") == 1.0
                        && !damagesource.is(absorbedKey)
                        && sourceentity instanceof LivingEntity) {
                    if (event != null && event.isCancelable()) {
                        event.setCanceled(true);
                    }
                    tdvbugfix$playSound(world, entity.getX(), entity.getY(), entity.getZ(), "item.shield.block", SoundSource.PLAYERS, 1.0F);
                    ((LivingEntity) entity).releaseUsingItem();
                } else if (victimMain.is(TheDeepVoidModItems.ICHOR_GREATSWORD.get())
                        && victimMain.getOrCreateTag().getDouble("block") == 1.0
                        && !damagesource.is(absorbedKey)
                        && sourceentity instanceof LivingEntity attacker) {
                    if (event != null && event.isCancelable()) {
                        event.setCanceled(true);
                    }
                    tdvbugfix$playSound(world, entity.getX(), entity.getY(), entity.getZ(), "item.shield.block", SoundSource.PLAYERS, 1.0F);
                    if (!attacker.level().isClientSide() && !attacker.hasEffect(TheDeepVoidModMobEffects.ICHOR_BURN.get())) {
                        attacker.addEffect(new MobEffectInstance(TheDeepVoidModMobEffects.ICHOR_BURN.get(), 100, 0));
                    }
                    ((LivingEntity) entity).releaseUsingItem();
                }

                if (attackerMain.is(TheDeepVoidModItems.PLAGUE_DOCTOR_GLOVE.get())
                        && immediatesourceentity == sourceentity
                        && !damagesource.is(voidEnergyKey)
                        && entity instanceof LivingEntity victim
                        && victim.hasEffect(TheDeepVoidModMobEffects.PLAGUE.get())) {
                    if (event != null && event.isCancelable()) {
                        event.setCanceled(true);
                    }
                    victim.removeEffect(TheDeepVoidModMobEffects.PLAGUE.get());
                    victim.hurt(new DamageSource(world.registryAccess().registryOrThrow(Registries.DAMAGE_TYPE).getHolderOrThrow(voidEnergyKey), sourceentity),
                            (float) (amount * 2.0));
                    if (world instanceof ServerLevel sl) {
                        sl.sendParticles(ParticleTypes.LAVA, victim.getX(), victim.getY() + 0.5, victim.getZ(), 16, 0.1, 1.0, 0.1, 0.1);
                    }
                    float pitch = world instanceof Level l ? (float) Mth.nextDouble(l.getRandom(), 0.9, 1.0) : 0.95F;
                    tdvbugfix$playSound(world, victim.getX(), victim.getY(), victim.getZ(), "entity.generic.explode", SoundSource.HOSTILE, pitch);
                }
            } finally {
                TdvBugFixHelper.exitHurtGuard();
            }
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

    @Mixin(VulnerableEntityTakesDamageProcedure.class)
    public static abstract class VulnerableEntityTakesDamageMixin {

        @Inject(
                method = "execute(Lnet/minecraftforge/eventbus/api/Event;Lnet/minecraft/world/level/LevelAccessor;Lnet/minecraft/world/damagesource/DamageSource;Lnet/minecraft/world/entity/Entity;Lnet/minecraft/world/entity/Entity;Lnet/minecraft/world/entity/Entity;D)V",
                at = @At("HEAD"),
                cancellable = true,
                remap = false
        )
        private static void tdvbugfix$fixVulnerableDamage(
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
            if (!(entity instanceof LivingEntity victim) || !victim.hasEffect(TheDeepVoidModMobEffects.VULNERABLE.get())) {
                return;
            }
            ResourceKey<net.minecraft.world.damagesource.DamageType> vulnKey = ResourceKey.create(
                    Registries.DAMAGE_TYPE, new ResourceLocation("the_deep_void:vulnerable_attack"));
            ResourceKey<net.minecraft.world.damagesource.DamageType> backstabKey = ResourceKey.create(
                    Registries.DAMAGE_TYPE, new ResourceLocation("the_deep_void:backstab"));
            ResourceKey<net.minecraft.world.damagesource.DamageType> bloodLossKey = ResourceKey.create(
                    Registries.DAMAGE_TYPE, new ResourceLocation("the_deep_void:blood_loss"));
            if (damagesource.is(vulnKey) || damagesource.is(backstabKey) || damagesource.is(bloodLossKey)) {
                return;
            }
            if (!TdvBugFixHelper.enterHurtGuard()) {
                return;
            }
            try {
                if (event != null && event.isCancelable()) {
                    event.setCanceled(true);
                }
                MobEffectInstance inst = victim.getEffect(TheDeepVoidModMobEffects.VULNERABLE.get());
                int amp = inst != null ? inst.getAmplifier() : 0;
                victim.hurt(
                        new DamageSource(world.registryAccess().registryOrThrow(Registries.DAMAGE_TYPE).getHolderOrThrow(vulnKey), sourceentity),
                        (float) (amount * (1.0 + 0.25 * (amp + 1)))
                );
                // 禁止 discard 投出的三叉戟，彻底防止永久吞掉玩家的忠诚三叉戟
                if (immediatesourceentity instanceof Projectile
                        && !(immediatesourceentity instanceof ThrownTrident)
                        && !immediatesourceentity.level().isClientSide()) {
                    immediatesourceentity.discard();
                }
            } finally {
                TdvBugFixHelper.exitHurtGuard();
            }
        }
    }

    @Mixin(VoidBlessingFallDamageProcedure.class)
    public static abstract class VoidBlessingFallDamageMixin {

        @Inject(
                method = "execute(Lnet/minecraftforge/eventbus/api/Event;Lnet/minecraft/world/level/LevelAccessor;DDDLnet/minecraft/world/entity/Entity;D)V",
                at = @At("HEAD"),
                cancellable = true,
                remap = false
        )
        private static void tdvbugfix$fixVoidBlessingFall(
                @Nullable Event event,
                LevelAccessor world,
                double x,
                double y,
                double z,
                Entity entity,
                double distance,
                CallbackInfo ci) {
            if (!TdvBugFixConfig.isCombatEffectsAndProceduresEnabled()) {
                return;
            }
            ci.cancel();
            if (world == null || !(entity instanceof LivingEntity living)) {
                return;
            }
            if (event != null && event.isCanceled()) {
                return;
            }

            boolean canceled = false;
            if (living.hasEffect(TheDeepVoidModMobEffects.VOID_BLESSING.get())) {
                if (event != null && event.isCancelable()) {
                    event.setCanceled(true);
                    canceled = true;
                }
                boolean fallSound = living.getCapability(TheDeepVoidModVariables.PLAYER_VARIABLES_CAPABILITY, null)
                        .orElse(new TheDeepVoidModVariables.PlayerVariables()).FallSound;
                ResourceKey<Level> deepVoidDim = ResourceKey.create(Registries.DIMENSION, new ResourceLocation("the_deep_void:deep_void"));
                if (fallSound && living.level().dimension().equals(deepVoidDim)) {
                    living.getCapability(TheDeepVoidModVariables.PLAYER_VARIABLES_CAPABILITY, null).ifPresent(v -> {
                        v.FallSound = false;
                        v.syncPlayerVariables(living);
                    });
                    tdvbugfix$playFallSound(world, x, y, z, "entity.generic.big_fall", 1.2F, 1.0F);
                    tdvbugfix$playFallSound(world, x, y, z, "the_deep_void:bone_crack", 1.2F, 0.8F);
                    tdvbugfix$playFallSound(world, x, y, z, "entity.generic.small_fall", 1.2F, 0.8F);
                    if (world instanceof ServerLevel sl) {
                        sl.sendParticles((SimpleParticleType) TheDeepVoidModParticleTypes.BROKEN_BONE.get(), x, y, z, 12, 0.1, 0.1, 0.1, 0.1);
                        sl.sendParticles(ParticleTypes.CRIT, x, y, z, 12, 0.1, 0.1, 0.1, 0.1);
                    }
                }
            }

            ItemStack chest = living.getItemBySlot(EquipmentSlot.CHEST);
            if ((chest.is(TheDeepVoidModItems.SOUL_WINGS_CHESTPLATE.get()) || chest.is(TheDeepVoidModItems.SOUL_WINGS_FLY_CHESTPLATE.get()))
                    && event != null && event.isCancelable()) {
                event.setCanceled(true);
                canceled = true;
            }

            if (living.getItemBySlot(EquipmentSlot.HEAD).is(TheDeepVoidModItems.HUNTERS_HELMET.get())
                    && chest.is(TheDeepVoidModItems.HUNTERS_CHESTPLATE.get())
                    && living.getItemBySlot(EquipmentSlot.LEGS).is(TheDeepVoidModItems.HUNTERS_LEGGINGS.get())
                    && living.getItemBySlot(EquipmentSlot.FEET).is(TheDeepVoidModItems.HUNTERS_BOOTS.get())
                    && event != null && event.isCancelable()) {
                event.setCanceled(true);
                canceled = true;
            }

            // 尊重取消事件与创造/旁观模式，禁止摔死创造玩家或免疫摔落的玩家
            if (canceled || (living instanceof Player p && (p.isCreative() || p.isSpectator()))) {
                return;
            }

            boolean debilitated = living.hasEffect(TheDeepVoidModMobEffects.DEBILITATED.get());
            boolean trapVulnerableInPit = living.getType().is(TagKey.create(Registries.ENTITY_TYPE, new ResourceLocation("the_deep_void:trap_vulnerable")))
                    && living.level().dimension().equals(ResourceKey.create(Registries.DIMENSION, new ResourceLocation("the_deep_void:the_pit")));
            if ((debilitated || trapVulnerableInPit) && distance >= 8.0) {
                float pitch = world instanceof Level l ? (float) Mth.nextDouble(l.getRandom(), 0.9, 1.0) : 0.95F;
                tdvbugfix$playFallSound(world, x, y, z, "the_deep_void:debilitated_fall", 1.0F, pitch);
                living.setHealth(1.0F);
                living.hurt(new DamageSource(world.registryAccess().registryOrThrow(Registries.DAMAGE_TYPE).getHolderOrThrow(DamageTypes.FALL)), 40.0F);
            } else if (debilitated && distance > 3.0 && distance < 8.0) {
                float pitch = world instanceof Level l ? (float) Mth.nextDouble(l.getRandom(), 0.9, 1.0) : 0.95F;
                tdvbugfix$playFallSound(world, x, y, z, "entity.generic.big_fall", 1.0F, pitch);
            }
        }

        @Unique
        private static void tdvbugfix$playFallSound(LevelAccessor world, double x, double y, double z, String id, float vol, float pitch) {
            if (world instanceof Level level) {
                SoundEvent sound = ForgeRegistries.SOUND_EVENTS.getValue(new ResourceLocation(id));
                if (sound == null) {
                    return;
                }
                if (!level.isClientSide()) {
                    level.playSound(null, BlockPos.containing(x, y, z), sound, SoundSource.PLAYERS, vol, pitch);
                } else {
                    level.playLocalSound(x, y, z, sound, SoundSource.PLAYERS, vol, pitch, false);
                }
            }
        }
    }

    @Mixin(EntityEntityHurtWithArmorProcedure.class)
    public static abstract class EntityEntityHurtWithArmorMixin {

        @Inject(
                method = "execute(Lnet/minecraftforge/eventbus/api/Event;Lnet/minecraft/world/level/LevelAccessor;DDDLnet/minecraft/world/damagesource/DamageSource;Lnet/minecraft/world/entity/Entity;Lnet/minecraft/world/entity/Entity;Lnet/minecraft/world/entity/Entity;D)V",
                at = @At("HEAD"),
                cancellable = true,
                remap = false
        )
        private static void tdvbugfix$fixEntityHurtWithArmor(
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
            if (!TdvBugFixHelper.enterHurtGuard()) {
                return;
            }
            try {
                ResourceKey<net.minecraft.world.damagesource.DamageType> voidEnergyKey = ResourceKey.create(
                        Registries.DAMAGE_TYPE, new ResourceLocation("the_deep_void:void_energy"));
                ResourceKey<net.minecraft.world.damagesource.DamageType> absorbedKey = ResourceKey.create(
                        Registries.DAMAGE_TYPE, new ResourceLocation("the_deep_void:absorbed_melee"));

                boolean onyxOrDarkOnyx = sourceentity instanceof LivingEntity att && (
                        tdvbugfix$hasFullSet(att, TheDeepVoidModItems.ONYX_ARMOR_HELMET.get(), TheDeepVoidModItems.ONYX_ARMOR_CHESTPLATE.get(),
                                TheDeepVoidModItems.ONYX_ARMOR_LEGGINGS.get(), TheDeepVoidModItems.ONYX_ARMOR_BOOTS.get())
                                || tdvbugfix$hasFullSet(att, TheDeepVoidModItems.DARK_STEEL_ONYX_HELMET.get(), TheDeepVoidModItems.DARK_STEEL_ONYX_CHESTPLATE.get(),
                                TheDeepVoidModItems.DARK_STEEL_ONYX_LEGGINGS.get(), TheDeepVoidModItems.DARK_STEEL_ONYX_BOOTS.get()));

                if (onyxOrDarkOnyx) {
                    if (!world.isClientSide() && world.getMaxLocalRawBrightness(BlockPos.containing(x, y, z)) < 4 && !damagesource.is(voidEnergyKey)) {
                        TheDeepVoidMod.queueServerWork(10, () -> {
                            if (entity.isAlive()) {
                                entity.hurt(new DamageSource(world.registryAccess().registryOrThrow(Registries.DAMAGE_TYPE).getHolderOrThrow(voidEnergyKey), sourceentity), (float) (amount / 2.0));
                            }
                        });
                    }
                } else if (sourceentity instanceof LivingEntity att && tdvbugfix$hasFullSet(att,
                        TheDeepVoidModItems.VOIDRIUM_HELMET.get(), TheDeepVoidModItems.VOIDRIUM_CHESTPLATE.get(),
                        TheDeepVoidModItems.VOIDRIUM_LEGGINGS.get(), TheDeepVoidModItems.VOIDRIUM_BOOTS.get())) {
                    if (!world.isClientSide() && world.getMaxLocalRawBrightness(BlockPos.containing(x, y, z)) < 4 && !damagesource.is(voidEnergyKey)) {
                        TheDeepVoidMod.queueServerWork(10, () -> {
                            if (entity.isAlive()) {
                                entity.hurt(new DamageSource(world.registryAccess().registryOrThrow(Registries.DAMAGE_TYPE).getHolderOrThrow(voidEnergyKey), sourceentity), (float) (amount / 2.0));
                            }
                        });
                    }
                } else if (sourceentity instanceof LivingEntity att && tdvbugfix$hasFullSet(att,
                        TheDeepVoidModItems.SACRED_VOIDRIUM_HELMET.get(), TheDeepVoidModItems.SACRED_VOIDRIUM_CHESTPLATE.get(),
                        TheDeepVoidModItems.SACRED_VOIDRIUM_LEGGINGS.get(), TheDeepVoidModItems.SACRED_VOIDRIUM_BOOTS.get())) {
                    if (!world.isClientSide() && world.getMaxLocalRawBrightness(BlockPos.containing(x, y, z)) < 4 && !damagesource.is(voidEnergyKey)) {
                        TheDeepVoidMod.queueServerWork(10, () -> {
                            if (entity.isAlive()) {
                                entity.hurt(new DamageSource(world.registryAccess().registryOrThrow(Registries.DAMAGE_TYPE).getHolderOrThrow(voidEnergyKey), sourceentity), (float) (amount / 1.5));
                            }
                        });
                    }
                } else if (entity instanceof LivingEntity victim
                        && !(victim instanceof MimicEntity)
                        && !damagesource.is(absorbedKey)
                        && tdvbugfix$hasFullSet(victim,
                        TheDeepVoidModItems.DARK_STEEL_CHAINMAIL_ARMOR_HELMET.get(), TheDeepVoidModItems.DARK_STEEL_CHAINMAIL_ARMOR_CHESTPLATE.get(),
                        TheDeepVoidModItems.DARK_STEEL_CHAINMAIL_ARMOR_LEGGINGS.get(), TheDeepVoidModItems.DARK_STEEL_CHAINMAIL_ARMOR_BOOTS.get())) {
                    if (event != null && event.isCancelable()) {
                        event.setCanceled(true);
                    }
                    if (immediatesourceentity == sourceentity) {
                        victim.hurt(new DamageSource(world.registryAccess().registryOrThrow(Registries.DAMAGE_TYPE).getHolderOrThrow(absorbedKey)), (float) (amount * 0.66));
                    } else {
                        victim.hurt(new DamageSource(world.registryAccess().registryOrThrow(Registries.DAMAGE_TYPE).getHolderOrThrow(absorbedKey)), (float) (amount * 1.75));
                        // 仅移除投射物（且保护三叉戟），严禁误删生物/闪电等非投射物实体
                        if (immediatesourceentity instanceof Projectile
                                && !(immediatesourceentity instanceof ThrownTrident)
                                && !immediatesourceentity.level().isClientSide()) {
                            immediatesourceentity.discard();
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
    }

    @Mixin(HarvesterMaskKillProcedure.class)
    public static abstract class HarvesterMaskKillMixin {

        @Inject(
                method = "execute(Lnet/minecraftforge/eventbus/api/Event;Lnet/minecraft/world/level/LevelAccessor;Lnet/minecraft/world/entity/Entity;Lnet/minecraft/world/entity/Entity;)V",
                at = @At("HEAD"),
                cancellable = true,
                remap = false
        )
        private static void tdvbugfix$fixHarvesterMaskKill(
                @Nullable Event event,
                LevelAccessor world,
                Entity victimEntity,
                Entity killerEntity,
                CallbackInfo ci) {
            if (!TdvBugFixConfig.isCombatEffectsAndProceduresEnabled()) {
                return;
            }
            ci.cancel();
            if (world == null || victimEntity == null || killerEntity == null) {
                return;
            }
            if (event != null && event.isCanceled()) {
                return;
            }
            DamageSource source = event instanceof LivingDeathEvent lde ? lde.getSource() : null;

            if (killerEntity instanceof LivingEntity killer
                    && killer.getItemBySlot(EquipmentSlot.HEAD).is(TheDeepVoidModItems.HARVESTER_MASK_HELMET.get())) {
                if (world instanceof ServerLevel sl) {
                    sl.sendParticles(ParticleTypes.SCULK_SOUL, victimEntity.getX(), victimEntity.getY() + 2.0, victimEntity.getZ(), 12, 0.1, 0.1, 0.1, 0.1);
                }
                Vec3 center = victimEntity.position();
                BlockPos clipPos = victimEntity.level().clip(new ClipContext(
                        victimEntity.getEyePosition(1.0F),
                        victimEntity.getEyePosition(1.0F).add(victimEntity.getViewVector(1.0F).scale(8.0)),
                        ClipContext.Block.OUTLINE,
                        ClipContext.Fluid.NONE,
                        victimEntity
                )).getBlockPos();
                ResourceKey<net.minecraft.world.damagesource.DamageType> voidEnergyKey = ResourceKey.create(
                        Registries.DAMAGE_TYPE, new ResourceLocation("the_deep_void:void_energy"));
                for (LivingEntity splash : world.getEntitiesOfClass(
                        LivingEntity.class,
                        new AABB(center, center).inflate(4.0),
                        t -> t != victimEntity && t != killerEntity && t.isAlive())) {
                    if (!splash.level().isClientSide()) {
                        splash.addEffect(new MobEffectInstance(TheDeepVoidModMobEffects.HEXED.get(), 200, 2));
                    }
                    splash.hurt(new DamageSource(world.registryAccess().registryOrThrow(Registries.DAMAGE_TYPE).getHolderOrThrow(voidEnergyKey), killerEntity), 4.0F);
                    if (world instanceof ServerLevel sl) {
                        for (int step = 1; step <= 8; step++) {
                            double frac = step / 8.0;
                            double px = splash.getX() - (splash.getX() - clipPos.getX()) * frac;
                            double py = splash.getY() - (splash.getY() - clipPos.getY()) * frac + 3.0;
                            double pz = splash.getZ() - (splash.getZ() - clipPos.getZ()) * frac;
                            sl.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, px, py, pz, 1, 0.1, 0.1, 0.1, 0.0);
                        }
                    }
                }
            }

            // 瘟疫医生免死逻辑必须放行 BYPASSES_INVULNERABILITY（如 /kill、虚空）
            if (source != null && source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
                return;
            }
            if (victimEntity instanceof LivingEntity victim
                    && victim.getItemBySlot(EquipmentSlot.HEAD).is(TheDeepVoidModItems.PLAGUE_DOCTOR_HELMET.get())
                    && victim.getItemBySlot(EquipmentSlot.CHEST).is(TheDeepVoidModItems.PLAGUE_DOCTOR_CHESTPLATE.get())
                    && victim.getItemBySlot(EquipmentSlot.LEGS).is(TheDeepVoidModItems.PLAGUE_DOCTOR_LEGGINGS.get())
                    && victim.getItemBySlot(EquipmentSlot.FEET).is(TheDeepVoidModItems.PLAGUE_DOCTOR_BOOTS.get())
                    && Math.random() < 0.2
                    && !victim.hasEffect(TheDeepVoidModMobEffects.PLAGUE.get())) {
                if (event != null && event.isCancelable()) {
                    event.setCanceled(true);
                }
                if (world instanceof Level level) {
                    SoundEvent sound = ForgeRegistries.SOUND_EVENTS.getValue(new ResourceLocation("the_deep_void:plague_doctor_mask_cheatdeath"));
                    if (sound != null) {
                        float pitch = (float) Mth.nextDouble(level.getRandom(), 0.9, 1.0);
                        if (!level.isClientSide()) {
                            level.playSound(null, BlockPos.containing(victim.getX(), victim.getY(), victim.getZ()), sound, SoundSource.PLAYERS, 1.0F, pitch);
                        } else {
                            level.playLocalSound(victim.getX(), victim.getY(), victim.getZ(), sound, SoundSource.PLAYERS, 1.0F, pitch, false);
                        }
                    }
                }
                victim.setHealth(4.0F);
                if (!victim.level().isClientSide()) {
                    victim.addEffect(new MobEffectInstance(TheDeepVoidModMobEffects.PLAGUE.get(), 100, 0));
                    victim.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 100, 1));
                }
                TdvBugFixHelper.safeHurtAndBreak(victim.getItemBySlot(EquipmentSlot.HEAD), 50, victim);
                TdvBugFixHelper.safeHurtAndBreak(victim.getItemBySlot(EquipmentSlot.CHEST), 50, victim);
                TdvBugFixHelper.safeHurtAndBreak(victim.getItemBySlot(EquipmentSlot.LEGS), 50, victim);
                TdvBugFixHelper.safeHurtAndBreak(victim.getItemBySlot(EquipmentSlot.FEET), 50, victim);
            }
        }
    }

    @Mixin(ForsakenBlockAttackProcedure.class)
    public static abstract class ForsakenBlockAttackMixin {

        @Inject(
                method = "execute(Lnet/minecraftforge/eventbus/api/Event;Lnet/minecraft/world/level/LevelAccessor;DDDLnet/minecraft/world/entity/Entity;Lnet/minecraft/world/entity/Entity;Lnet/minecraft/world/entity/Entity;)V",
                at = @At("HEAD"),
                cancellable = true,
                remap = false
        )
        private static void tdvbugfix$fixForsakenBlock(
                @Nullable Event event,
                LevelAccessor world,
                double x,
                double y,
                double z,
                Entity entity,
                Entity immediatesourceentity,
                Entity sourceentity,
                CallbackInfo ci) {
            if (!TdvBugFixConfig.isCombatEffectsAndProceduresEnabled()) {
                return;
            }
            ci.cancel();
            if (world == null || !(entity instanceof ForsakenEntity forsaken) || immediatesourceentity == null || !(sourceentity instanceof LivingEntity attacker)) {
                return;
            }
            if (event != null && event.isCanceled()) {
                return;
            }
            if (event instanceof LivingAttackEvent lae && lae.getSource().is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
                return;
            }

            if (!forsaken.getPersistentData().getBoolean("deep_void:hide") && Math.random() < 0.25) {
                if (world instanceof Level level) {
                    SoundEvent sound = ForgeRegistries.SOUND_EVENTS.getValue(new ResourceLocation("item.shield.block"));
                    if (sound != null) {
                        if (!level.isClientSide()) {
                            level.playSound(null, BlockPos.containing(forsaken.getX(), forsaken.getY(), forsaken.getZ()), sound, SoundSource.HOSTILE, 1.0F, 0.8F);
                        } else {
                            level.playLocalSound(forsaken.getX(), forsaken.getY(), forsaken.getZ(), sound, SoundSource.HOSTILE, 1.0F, 0.8F, false);
                        }
                    }
                }
                forsaken.setAnimation("animation.forsaken_block");

                if (Math.random() < 0.3) {
                    List<Player> players = world.getEntitiesOfClass(Player.class, AABB.ofSize(new Vec3(x, y, z), 15.0, 15.0, 15.0), p -> true);
                    if (!players.isEmpty()) {
                        players.sort(Comparator.comparingDouble(p -> p.distanceToSqr(x, y, z)));
                        if (players.get(0) == attacker) {
                            forsaken.setDeltaMovement(new Vec3(
                                    Math.sin(Math.toRadians(attacker.getYRot() + 180.0F)) * -1.6,
                                    0.3,
                                    Math.cos(Math.toRadians(attacker.getYRot())) * -1.6
                            ));
                        }
                    }
                } else {
                    forsaken.setDeltaMovement(new Vec3(
                            Math.sin(Math.toRadians(forsaken.getYRot() + 180.0F)) * -1.6,
                            0.3,
                            Math.cos(Math.toRadians(forsaken.getYRot())) * -1.6
                    ));
                }

                if (event != null && event.isCancelable()) {
                    event.setCanceled(true);
                }

                if (!world.isClientSide() && Math.random() < 0.4) {
                    TheDeepVoidMod.queueServerWork(10, () -> {
                        if (!forsaken.isAlive()) {
                            return;
                        }
                        LivingEntity t = forsaken.getTarget();
                        if (t != null) {
                            forsaken.lookAt(EntityAnchorArgument.Anchor.EYES, new Vec3(t.getX(), t.getY() + 1.4, t.getZ()));
                        }
                        Level level = forsaken.level();
                        if (!level.isClientSide()) {
                            AcidSpitEntity spit = new AcidSpitEntity(TheDeepVoidModEntities.ACID_SPIT.get(), level);
                            spit.setOwner(forsaken);
                            spit.setBaseDamage(2.0);
                            spit.setKnockback(0);
                            spit.setSilent(true);
                            spit.setPos(forsaken.getX(), forsaken.getEyeY() - 0.1, forsaken.getZ());
                            spit.shoot(forsaken.getLookAngle().x, forsaken.getLookAngle().y, forsaken.getLookAngle().z, 1.4F, 0.0F);
                            level.addFreshEntity(spit);
                        }
                    });
                }

                if (immediatesourceentity instanceof Arrow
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
                        || immediatesourceentity instanceof LavenditeShardProjEntity
                        || immediatesourceentity instanceof ShadeArrowEntity
                        || immediatesourceentity instanceof BigShadeArrowEntity) {
                    immediatesourceentity.setDeltaMovement(new Vec3(
                            (immediatesourceentity.getX() - attacker.getX()) * 2.0,
                            (immediatesourceentity.getY() - (attacker.getY() + 2.0)) * 2.0,
                            (immediatesourceentity.getZ() - attacker.getZ()) * 2.0
                    ));
                }
            }

            if (forsaken.getTarget() == null && !(attacker instanceof Player p && p.isCreative())) {
                forsaken.setTarget(attacker);
                forsaken.getPersistentData().putBoolean("deep_void:hide", false);
            }
        }
    }

    @Mixin(HivemindIsHurtProcedure.class)
    public static abstract class HivemindIsHurtMixin {

        @Inject(
                method = "execute(Lnet/minecraftforge/eventbus/api/Event;Lnet/minecraft/world/level/LevelAccessor;DDDLnet/minecraft/world/damagesource/DamageSource;Lnet/minecraft/world/entity/Entity;Lnet/minecraft/world/entity/Entity;Lnet/minecraft/world/entity/Entity;D)V",
                at = @At("HEAD"),
                cancellable = true,
                remap = false
        )
        private static void tdvbugfix$fixHivemindBypass(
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
            if ((event != null && event.isCanceled())
                    || (damagesource != null && damagesource.is(DamageTypeTags.BYPASSES_INVULNERABILITY))) {
                // 放行 /kill 与虚空伤害，防止蜂巢意志及触手免疫管理员击杀
                ci.cancel();
            }
        }
    }
}
