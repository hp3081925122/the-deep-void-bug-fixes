package com.hp.thedeepvoidbugfix.mixin.procedure.combat;

import com.hp.thedeepvoidbugfix.config.TdvBugFixConfig;
import com.hp.thedeepvoidbugfix.helper.TdvBugFixHelper;
import net.minecraft.commands.arguments.EntityAnchorArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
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
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.registries.ForgeRegistries;
import net.sombrius.thedeepvoid.TheDeepVoidMod;
import net.sombrius.thedeepvoid.configuration.DeepVoidConfigConfiguration;
import net.sombrius.thedeepvoid.entity.BigOverseerEntity;
import net.sombrius.thedeepvoid.entity.DarkSteelFlailEntity;
import net.sombrius.thedeepvoid.entity.DeathMawEntity;
import net.sombrius.thedeepvoid.entity.FalseHydraEntity;
import net.sombrius.thedeepvoid.entity.MuzzledDeathVultureEntity;
import net.sombrius.thedeepvoid.entity.PerilBulletEntity;
import net.sombrius.thedeepvoid.entity.PrimordialBoneCrawlerEntity;
import net.sombrius.thedeepvoid.init.TheDeepVoidModBlocks;
import net.sombrius.thedeepvoid.init.TheDeepVoidModEnchantments;
import net.sombrius.thedeepvoid.init.TheDeepVoidModEntities;
import net.sombrius.thedeepvoid.init.TheDeepVoidModItems;
import net.sombrius.thedeepvoid.init.TheDeepVoidModMobEffects;
import net.sombrius.thedeepvoid.init.TheDeepVoidModParticleTypes;
import net.sombrius.thedeepvoid.item.PerilItem;
import net.sombrius.thedeepvoid.procedures.CrawlerTickUpdateProcedure;
import net.sombrius.thedeepvoid.procedures.DarkDaggerTickProcedure;
import net.sombrius.thedeepvoid.procedures.DarkSteelFlailOnEntityTickUpdateProcedure;
import net.sombrius.thedeepvoid.procedures.DeathMawHiddenOnEntityTickUpdateProcedure;
import net.sombrius.thedeepvoid.procedures.FalseHydraTeleportProcedure;
import net.sombrius.thedeepvoid.procedures.LivingScytheRightclickedProcedure;
import net.sombrius.thedeepvoid.procedures.LivingScytheSlashProcedure;
import net.sombrius.thedeepvoid.procedures.MuzzledDeathVultureDashProcedure;
import net.sombrius.thedeepvoid.procedures.OverseerBigPillarTickProcedure;
import net.sombrius.thedeepvoid.procedures.PerilRightClickProcedure;
import net.sombrius.thedeepvoid.procedures.PrimordialCrawlerAirSlamProcedure;
import net.sombrius.thedeepvoid.procedures.PrimordialCrawlerAirSlamTouchGroundProcedure;
import net.sombrius.thedeepvoid.procedures.PrimordialCrawlerDashProcedure;
import net.sombrius.thedeepvoid.procedures.PrimordialCrawlerDigProcedure;
import net.sombrius.thedeepvoid.procedures.PrimordialCrawlerDuringShootingProcedure;
import net.sombrius.thedeepvoid.procedures.PrimordialCrawlerIsFlyingProcedure;
import net.sombrius.thedeepvoid.procedures.PrimordialCrawlerIsStunnedProcedure;
import net.sombrius.thedeepvoid.procedures.PrimordialCrawlerJumpSlamProcedure;
import net.sombrius.thedeepvoid.procedures.PrimordialCrawlerSlamProcedure;
import net.sombrius.thedeepvoid.procedures.PrimordialCrawlerSpitProcedure;
import net.sombrius.thedeepvoid.procedures.PrimordialCrawlerWhileDiggingProcedure;
import net.sombrius.thedeepvoid.procedures.TheCatcherRightclickedProcedure;
import net.sombrius.thedeepvoid.procedures.WeaverBossMusicProcedure;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;

/**
 * 修复高频实体 NPE、NaN 速度、除零、CME 与延迟回调空指针崩服：
 * 覆盖 DarkSteelFlail、DarkDagger、OverseerBigPillar、LivingScythe、MuzzledDeathVultureDash、
 * CrawlerTickUpdate、FalseHydraTeleport、DeathMawHidden、TheCatcher 与 PerilRightClick。
 */
public final class EntityNpeAndNanFixesMixin {

    private EntityNpeAndNanFixesMixin() {
    }

    @Mixin(DarkSteelFlailOnEntityTickUpdateProcedure.class)
    public static abstract class DarkSteelFlailTickMixin {

        @Inject(
                method = "execute(Lnet/minecraft/world/level/LevelAccessor;DDDLnet/minecraft/world/entity/Entity;)V",
                at = @At("HEAD"),
                cancellable = true,
                remap = false
        )
        private static void tdvbugfix$fixFlailTick(LevelAccessor world, double x, double y, double z, Entity entity, CallbackInfo ci) {
            if (!TdvBugFixConfig.isCombatEffectsAndProceduresEnabled()) {
                return;
            }
            ci.cancel();
            if (world == null || entity == null) {
                return;
            }

            DarkSteelFlailEntity flail = entity instanceof DarkSteelFlailEntity f ? f : null;
            boolean retract = flail != null && flail.getEntityData().get(DarkSteelFlailEntity.DATA_retract);
            boolean hit = flail != null && flail.getEntityData().get(DarkSteelFlailEntity.DATA_hit);
            boolean tame = entity instanceof TamableAnimal tam && tam.isTame();
            LivingEntity owner = tame ? ((TamableAnimal) entity).getOwner() : null;

            double attackDamage = 4.0;
            if (entity instanceof LivingEntity lv) {
                AttributeInstance atk = lv.getAttribute(Attributes.ATTACK_DAMAGE);
                if (atk != null) {
                    attackDamage = atk.getValue();
                }
            }

            if (!retract && entity.onGround()) {
                if (flail != null) {
                    flail.getEntityData().set(DarkSteelFlailEntity.DATA_retract, true);
                }
                if (world instanceof Level level) {
                    SoundEvent sound = ForgeRegistries.SOUND_EVENTS.getValue(new ResourceLocation("the_deep_void:flail_impact"));
                    if (sound != null) {
                        float pitch = (float) Mth.nextDouble(level.getRandom(), 0.95, 1.05);
                        if (!level.isClientSide()) {
                            level.playSound(null, BlockPos.containing(x, y, z), sound, SoundSource.HOSTILE, 2.0F, pitch);
                        } else {
                            level.playLocalSound(x, y, z, sound, SoundSource.HOSTILE, 2.0F, pitch, false);
                        }
                    }
                }
                if (!world.isEmptyBlock(BlockPos.containing(x, y - 1.0, z))) {
                    for (int dy = -2; dy <= 2; dy++) {
                        for (int dx = -2; dx <= 2; dx++) {
                            for (int dz = -2; dz <= 2; dz++) {
                                BlockPos bp = BlockPos.containing(x + dx, y + dy, z + dz);
                                if (world.getBlockState(bp).canOcclude()
                                        && !world.getBlockState(BlockPos.containing(x + dx, y + dy + 1.0, z + dz)).canOcclude()) {
                                    world.levelEvent(2001, BlockPos.containing(x + dx + 0.5, y + dy + 1.0, z + dz + 0.5), Block.getId(world.getBlockState(bp)));
                                }
                            }
                        }
                    }
                }
                Vec3 center = new Vec3(x, y, z);
                for (LivingEntity victim : world.getEntitiesOfClass(LivingEntity.class, new AABB(center, center).inflate(3.0), e -> e != entity && e.onGround())) {
                    if (tame) {
                        if (victim != owner) {
                            victim.hurt(new DamageSource(world.registryAccess().registryOrThrow(Registries.DAMAGE_TYPE).getHolderOrThrow(DamageTypes.MOB_ATTACK), owner != null ? owner : entity), (float) attackDamage);
                            if (!victim.getType().is(TagKey.create(Registries.ENTITY_TYPE, new ResourceLocation("the_deep_void:boss")))) {
                                victim.setDeltaMovement(new Vec3(victim.getDeltaMovement().x(), 0.6, victim.getDeltaMovement().z()));
                            }
                        }
                    } else {
                        victim.hurt(new DamageSource(world.registryAccess().registryOrThrow(Registries.DAMAGE_TYPE).getHolderOrThrow(DamageTypes.MOB_ATTACK), entity), (float) attackDamage);
                        if (!victim.getType().is(TagKey.create(Registries.ENTITY_TYPE, new ResourceLocation("the_deep_void:boss")))) {
                            victim.setDeltaMovement(new Vec3(victim.getDeltaMovement().x(), 0.6, victim.getDeltaMovement().z()));
                        }
                    }
                }
            } else if (retract && tame) {
                if (owner != null) {
                    entity.setDeltaMovement(new Vec3(
                            (owner.getX() - entity.getX()) * 0.15,
                            (owner.getY() + owner.getEyeHeight() / 1.5 - entity.getY()) * 0.15,
                            (owner.getZ() - entity.getZ()) * 0.15
                    ));
                    Vec3 center = new Vec3(x, y, z);
                    for (Entity e : world.getEntitiesOfClass(Entity.class, new AABB(center, center).inflate(1.25), cand -> cand == owner)) {
                        if (e instanceof Player) {
                            e.getPersistentData().putDouble("flailUsed", 0.0);
                        }
                        if (!entity.level().isClientSide()) {
                            entity.discard();
                        }
                    }
                }
                if (flail != null) {
                    int despawn = flail.getEntityData().get(DarkSteelFlailEntity.DATA_despawn);
                    if (despawn >= 1200 || (owner == null && despawn >= 40)) {
                        if (owner instanceof Player) {
                            owner.getPersistentData().putDouble("flailUsed", 0.0);
                        }
                        if (!entity.level().isClientSide()) {
                            entity.discard();
                        }
                    } else {
                        flail.getEntityData().set(DarkSteelFlailEntity.DATA_despawn, despawn + 1);
                    }
                }
            }

            if (!hit || retract) {
                Vec3 center = new Vec3(x, y, z);
                for (LivingEntity victim : world.getEntitiesOfClass(LivingEntity.class, new AABB(center, center).inflate(0.75), e -> e != entity)) {
                    if (tame) {
                        if (victim != owner) {
                            victim.hurt(new DamageSource(world.registryAccess().registryOrThrow(Registries.DAMAGE_TYPE).getHolderOrThrow(DamageTypes.PLAYER_ATTACK), owner != null ? owner : entity), (float) attackDamage);
                            if (!retract) {
                                victim.setDeltaMovement(new Vec3(0.0, -1.0, 0.0));
                            }
                            if (flail != null) {
                                flail.getEntityData().set(DarkSteelFlailEntity.DATA_hit, true);
                            }
                        }
                    } else {
                        victim.hurt(new DamageSource(world.registryAccess().registryOrThrow(Registries.DAMAGE_TYPE).getHolderOrThrow(DamageTypes.MOB_ATTACK), entity), (float) attackDamage);
                        if (!retract) {
                            victim.setDeltaMovement(new Vec3(0.0, -1.0, 0.0));
                        }
                        if (flail != null) {
                            flail.getEntityData().set(DarkSteelFlailEntity.DATA_hit, true);
                        }
                    }
                }
            }

            // 链条粒子连线：判空 owner 且防零距离除零与超长距离粒子卡顿
            if (tame && owner != null) {
                double dx = owner.getX() - entity.getX();
                double dy = owner.getY() + 1.2 - entity.getY();
                double dz = owner.getZ() - entity.getZ();
                double dist = Math.sqrt(dx * dx + dy * dy + dz * dz);
                double steps = dist * 2.5;
                if (steps > 0.01) {
                    int maxSteps = Math.min((int) (steps + 1.0), 128);
                    double sx = TdvBugFixHelper.safeDiv(dx, maxSteps, 0.0);
                    double sy = TdvBugFixHelper.safeDiv(dy, maxSteps, 0.0);
                    double sz = TdvBugFixHelper.safeDiv(dz, maxSteps, 0.0);
                    double px = entity.getX();
                    double py = entity.getY();
                    double pz = entity.getZ();
                    SimpleParticleType particle = (flail != null && flail.getEntityData().get(DarkSteelFlailEntity.DATA_secret))
                            ? (SimpleParticleType) TheDeepVoidModParticleTypes.MORNINGSTAR_CHAIN.get()
                            : (SimpleParticleType) TheDeepVoidModParticleTypes.CONNECTING_DARK_STEEL_CHAIN.get();
                    for (int i = 0; i < maxSteps; i++) {
                        world.addParticle(particle, px, py, pz, 0.0, 0.0, 0.0);
                        px += sx;
                        py += sy;
                        pz += sz;
                    }
                }
            }
        }
    }

    @Mixin(DarkDaggerTickProcedure.class)
    public static abstract class DarkDaggerTickMixin {

        @Inject(
                method = "execute(Lnet/minecraft/world/level/LevelAccessor;DDDLnet/minecraft/world/entity/Entity;)V",
                at = @At("HEAD"),
                cancellable = true,
                remap = false
        )
        private static void tdvbugfix$fixDarkDaggerTick(LevelAccessor world, double x, double y, double z, Entity entity, CallbackInfo ci) {
            if (!TdvBugFixConfig.isCombatEffectsAndProceduresEnabled()) {
                return;
            }
            ci.cancel();
            if (world == null || entity == null) {
                return;
            }

            if (world instanceof ServerLevel serverLevel) {
                serverLevel.sendParticles((SimpleParticleType) TheDeepVoidModParticleTypes.DARK_TEAR.get(), x, y, z, 1, 0.0, -0.1, 0.0, 0.1);
            }
            entity.setNoGravity(true);

            // 使用实体 tickCount 替代每 tick 塞入两条 workQueue 任务，彻底消除队列风暴
            if (world.isClientSide()) {
                return;
            }
            if (entity.tickCount >= 240) {
                entity.discard();
                return;
            }
            if (entity.tickCount < 20) {
                return;
            }
            if (!entity.getPersistentData().getBoolean("deep_void_played")) {
                entity.getPersistentData().putBoolean("deep_void_played", true);
                if (world instanceof Level level) {
                    SoundEvent sound = ForgeRegistries.SOUND_EVENTS.getValue(new ResourceLocation("item.trident.throw"));
                    if (sound != null) {
                        level.playSound(null, BlockPos.containing(x, y, z), sound, SoundSource.HOSTILE, 1.0F, 1.6F);
                    }
                }
            }

            Vec3 center = new Vec3(x, y, z);
            List<Player> players = world.getEntitiesOfClass(Player.class, new AABB(center, center).inflate(15.0), Player::isAlive);
            if (!players.isEmpty()) {
                players.sort(Comparator.comparingDouble(p -> p.distanceToSqr(center)));
                Player target = players.get(0);
                double dx = target.getX() - entity.getX();
                double dy = target.getY() - entity.getY();
                double dz = target.getZ() - entity.getZ();
                // 使用 signum(d) * |d|^0.8 防止负底数触发 NaN 速度破坏实体物理状态
                double sx = Math.signum(dx) * Math.pow(Math.abs(dx), 0.8);
                double sy = Math.signum(dy) * Math.pow(Math.abs(dy), 0.8);
                double sz = Math.signum(dz) * Math.pow(Math.abs(dz), 0.8);
                double norm = Math.sqrt(sx * sx + sy * sy + sz * sz);
                entity.getPersistentData().putDouble("deep_void_dis", norm);
                if (norm > 1.0E-4) {
                    entity.setDeltaMovement(new Vec3(
                            TdvBugFixHelper.safeDiv(sx, norm, 0.0),
                            TdvBugFixHelper.safeDiv(sy, norm, 0.0),
                            TdvBugFixHelper.safeDiv(sz, norm, 0.0)
                    ));
                }
            }
        }
    }

    @Mixin(OverseerBigPillarTickProcedure.class)
    public static abstract class OverseerBigPillarTickMixin {

        @Inject(
                method = "execute(Lnet/minecraft/world/level/LevelAccessor;DDDLnet/minecraft/world/entity/Entity;)V",
                at = @At("HEAD"),
                cancellable = true,
                remap = false
        )
        private static void tdvbugfix$fixOverseerBigPillar(LevelAccessor world, double x, double y, double z, Entity entity, CallbackInfo ci) {
            if (!TdvBugFixConfig.isCombatEffectsAndProceduresEnabled()) {
                return;
            }
            ci.cancel();
            if (world == null || entity == null) {
                return;
            }
            entity.lookAt(EntityAnchorArgument.Anchor.EYES, new Vec3(x + 1.0, y, z));
            entity.setDeltaMovement(Vec3.ZERO);

            LivingEntity target = entity instanceof Mob mob ? mob.getTarget() : null;
            if (target == null || target.hasEffect(TheDeepVoidModMobEffects.LOOKING.get())) {
                return;
            }
            if (world instanceof ServerLevel serverLevel) {
                BigOverseerEntity spawned = TheDeepVoidModEntities.BIG_OVERSEER.get()
                        .spawn(serverLevel, BlockPos.containing(x, y, z), MobSpawnType.MOB_SUMMONED);
                if (spawned != null) {
                    spawned.setYRot(serverLevel.getRandom().nextFloat() * 360.0F);
                    spawned.setTarget(target);
                    if (entity.getPersistentData().getBoolean("deep_void:bigPillarType")) {
                        spawned.getPersistentData().putBoolean("deep_void:bigPillarType", true);
                    }
                }
                entity.discard();
            }
        }
    }

    @Mixin(LivingScytheRightclickedProcedure.class)
    public static abstract class LivingScytheRightclickedMixin {

        @Inject(
                method = "execute(Lnet/minecraft/world/level/LevelAccessor;DDDLnet/minecraft/world/entity/Entity;Lnet/minecraft/world/item/ItemStack;)V",
                at = @At("HEAD"),
                cancellable = true,
                remap = false
        )
        private static void tdvbugfix$fixLivingScythe(LevelAccessor world, double x, double y, double z, Entity entity, ItemStack itemstack, CallbackInfo ci) {
            if (!TdvBugFixConfig.isCombatEffectsAndProceduresEnabled()) {
                return;
            }
            ci.cancel();
            if (world == null || entity == null || !entity.onGround()) {
                return;
            }
            if (entity instanceof Player player) {
                player.getCooldowns().addCooldown(itemstack.getItem(), 140);
            }
            LivingScytheSlashProcedure.execute(world, x, y, z, entity);

            BlockPos hitPos = entity.level().clip(new ClipContext(
                    entity.getEyePosition(1.0F),
                    entity.getEyePosition(1.0F).add(entity.getViewVector(1.0F).scale(1.0)),
                    ClipContext.Block.COLLIDER,
                    ClipContext.Fluid.NONE,
                    entity
            )).getBlockPos();
            Vec3 center = new Vec3(hitPos.getX(), entity.getY(), hitPos.getZ());

            double baseAttack = 1.0;
            if (entity instanceof LivingEntity attacker) {
                AttributeInstance atk = attacker.getAttribute(Attributes.ATTACK_DAMAGE);
                if (atk != null) {
                    baseAttack = atk.getValue();
                }
            }
            ResourceKey<net.minecraft.world.damagesource.DamageType> sicknessKey = ResourceKey.create(
                    Registries.DAMAGE_TYPE, new ResourceLocation("the_deep_void:void_sickness"));

            List<LivingEntity> victims = world.getEntitiesOfClass(
                    LivingEntity.class,
                    new AABB(center, center).inflate(2.5),
                    t -> t != entity
                            && t != entity.getVehicle()
                            && !(t instanceof TamableAnimal tam && entity instanceof LivingEntity lv && tam.isOwnedBy(lv))
            );
            victims.sort(Comparator.comparingDouble(t -> t.distanceToSqr(center)));

            for (LivingEntity victim : victims) {
                // 复制活跃药水列表快照，防止 hurt 触发药水变化抛出 ConcurrentModificationException
                List<MobEffectInstance> snapshot = new ArrayList<>(victim.getActiveEffects());
                for (int i = 0; i < snapshot.size() && victim.isAlive(); i++) {
                    victim.hurt(
                            new DamageSource(world.registryAccess().registryOrThrow(Registries.DAMAGE_TYPE).getHolderOrThrow(sicknessKey), entity),
                            (float) (baseAttack * 0.8)
                    );
                    if (entity instanceof LivingEntity attacker && attacker.isAlive() && attacker.getHealth() > 0.0F) {
                        attacker.heal(0.5F);
                    }
                }
                victim.removeAllEffects();
            }
        }
    }

    @Mixin(MuzzledDeathVultureDashProcedure.class)
    public static abstract class MuzzledDeathVultureDashMixin {

        @Inject(
                method = "execute(Lnet/minecraft/world/level/LevelAccessor;Lnet/minecraft/world/entity/Entity;Lnet/minecraft/world/item/ItemStack;)V",
                at = @At("HEAD"),
                cancellable = true,
                remap = false
        )
        private static void tdvbugfix$fixVultureDash(LevelAccessor world, Entity entity, ItemStack itemstack, CallbackInfo ci) {
            if (!TdvBugFixConfig.isCombatEffectsAndProceduresEnabled()) {
                return;
            }
            ci.cancel();
            if (world == null || entity == null) {
                return;
            }
            Entity vehicle = entity.getVehicle();
            if (!(vehicle instanceof MuzzledDeathVultureEntity vulture) || !vulture.onGround()) {
                return;
            }
            if (entity instanceof Player player) {
                player.getCooldowns().addCooldown(itemstack.getItem(), 45);
            }
            if (world instanceof Level level) {
                SoundEvent hit = ForgeRegistries.SOUND_EVENTS.getValue(new ResourceLocation("the_deep_void:riding_crop_hit"));
                if (hit != null) {
                    float pitch = (float) Mth.nextDouble(level.getRandom(), 0.9, 1.1);
                    if (!level.isClientSide()) {
                        level.playSound(null, BlockPos.containing(vulture.getX(), vulture.getY(), vulture.getZ()), hit, SoundSource.PLAYERS, 1.0F, pitch);
                    } else {
                        level.playLocalSound(vulture.getX(), vulture.getY(), vulture.getZ(), hit, SoundSource.PLAYERS, 1.0F, pitch, false);
                    }
                }
            }
            vulture.setAnimation("animation.vulture_dash");

            if (!world.isClientSide()) {
                TheDeepVoidMod.queueServerWork(6, () -> {
                    Entity curVehicle = entity.getVehicle();
                    if (!entity.isAlive() || curVehicle == null || !curVehicle.isAlive()) {
                        return;
                    }
                    if (world instanceof Level level) {
                        SoundEvent ambient = ForgeRegistries.SOUND_EVENTS.getValue(new ResourceLocation("the_deep_void:death_vulture_ambient"));
                        if (ambient != null) {
                            float pitch = (float) Mth.nextDouble(level.getRandom(), 1.3, 1.7);
                            level.playSound(null, BlockPos.containing(curVehicle.getX(), curVehicle.getY(), curVehicle.getZ()), ambient, SoundSource.HOSTILE, 1.2F, pitch);
                        }
                    }
                    curVehicle.setDeltaMovement(new Vec3(
                            Math.sin(Math.toRadians(entity.getYRot() + 180.0F)) * 2.4,
                            Math.sin(Math.toRadians(-entity.getXRot())) * 2.4,
                            Math.cos(Math.toRadians(entity.getYRot())) * 2.4
                    ));
                });
            }
        }
    }

    @Mixin(CrawlerTickUpdateProcedure.class)
    public static abstract class CrawlerTickUpdateMixin {

        @Inject(
                method = "execute(Lnet/minecraft/world/level/LevelAccessor;DDDLnet/minecraft/world/entity/Entity;)V",
                at = @At("HEAD"),
                cancellable = true,
                remap = false
        )
        private static void tdvbugfix$fixCrawlerTick(LevelAccessor world, double x, double y, double z, Entity entity, CallbackInfo ci) {
            if (!TdvBugFixConfig.isCombatEffectsAndProceduresEnabled()) {
                return;
            }
            ci.cancel();
            if (world == null || !(entity instanceof PrimordialBoneCrawlerEntity crawler)) {
                return;
            }

            LivingEntity target = crawler.getTarget();
            if (target != null
                    && crawler.getHealth() > 0.0F
                    && !crawler.getEntityData().get(PrimordialBoneCrawlerEntity.DATA_digging)
                    && crawler.getEntityData().get(PrimordialBoneCrawlerEntity.DATA_stun) <= 0) {
                int next = crawler.getEntityData().get(PrimordialBoneCrawlerEntity.DATA_attackChance) + 1;
                crawler.getEntityData().set(PrimordialBoneCrawlerEntity.DATA_attackChance, next);
            }

            int chance = crawler.getEntityData().get(PrimordialBoneCrawlerEntity.DATA_attackChance);
            if (chance == 60) {
                crawler.setAnimation("empty");
                if (crawler.getHealth() <= crawler.getMaxHealth() / 1.8 && Math.random() < 0.4) {
                    PrimordialCrawlerJumpSlamProcedure.execute(world, crawler);
                } else {
                    PrimordialCrawlerSlamProcedure.execute(world, crawler);
                }
            } else if (chance == 180) {
                crawler.setAnimation("empty");
                PrimordialCrawlerSpitProcedure.execute(world, crawler);
            } else if (chance == 260) {
                crawler.setAnimation("empty");
                PrimordialCrawlerDigProcedure.execute(world, x, y, z, crawler);
            } else if (chance == 330) {
                crawler.setAnimation("empty");
                PrimordialCrawlerDashProcedure.execute(world, x, y, z, crawler);
            } else if (chance == 393) {
                if (crawler.getHealth() <= crawler.getMaxHealth() / 1.8
                        && Math.random() < DeepVoidConfigConfiguration.PRIMORDIALCRAWLERAIRSLAMCHANCE.get()) {
                    crawler.setAnimation("empty");
                    PrimordialCrawlerAirSlamProcedure.execute(world, crawler);
                } else {
                    crawler.getEntityData().set(PrimordialBoneCrawlerEntity.DATA_attackChance, 468);
                }
            } else if (chance >= 468) {
                crawler.getEntityData().set(PrimordialBoneCrawlerEntity.DATA_attackChance, 0);
            }

            PrimordialCrawlerIsFlyingProcedure.execute(world, x, y, z, crawler);
            PrimordialCrawlerIsStunnedProcedure.execute(crawler);
            PrimordialCrawlerAirSlamTouchGroundProcedure.execute(world, x, y, z, crawler);
            if (crawler.getEntityData().get(PrimordialBoneCrawlerEntity.DATA_digging)) {
                PrimordialCrawlerWhileDiggingProcedure.execute(world, x, y, z, crawler);
            }

            if (target != null) {
                if (target.getY() < crawler.getY() && target.getX() == crawler.getX() && target.getZ() == crawler.getZ()) {
                    if (world instanceof Level level && !level.isClientSide()) {
                        SoundEvent sound = ForgeRegistries.SOUND_EVENTS.getValue(new ResourceLocation("the_deep_void:mother_crawler_ambient"));
                        if (sound != null) {
                            level.playSound(null, BlockPos.containing(crawler.getX(), crawler.getY(), crawler.getZ()), sound, SoundSource.HOSTILE, 2.0F, 0.4F);
                        }
                    }
                    world.levelEvent(2001, BlockPos.containing(target.getX(), target.getY(), target.getZ()),
                            Block.getId(TheDeepVoidModBlocks.BLOCK_OF_GOO.get().defaultBlockState()));
                    if (!world.isClientSide()) {
                        TheDeepVoidMod.queueServerWork(10, () -> {
                            LivingEntity curTarget = crawler.getTarget();
                            if (!crawler.isAlive() || curTarget == null || !curTarget.isAlive()) {
                                return;
                            }
                            curTarget.teleportTo(crawler.getX(), crawler.getY(), crawler.getZ());
                            if (curTarget instanceof ServerPlayer sp) {
                                sp.connection.teleport(sp.getX(), sp.getY(), sp.getZ(), sp.getYRot(), sp.getXRot());
                            }
                        });
                    }
                }

                int shooting = crawler.getEntityData().get(PrimordialBoneCrawlerEntity.DATA_shooting);
                if (shooting > 0) {
                    PrimordialCrawlerDuringShootingProcedure.execute(world, crawler);
                    crawler.getEntityData().set(PrimordialBoneCrawlerEntity.DATA_shooting, shooting - 1);
                }
            }

            WeaverBossMusicProcedure.execute(world, x, y, z, crawler);

            if (!world.isClientSide()) {
                if (world.getEntitiesOfClass(Player.class, AABB.ofSize(new Vec3(x, y, z), 80.0, 80.0, 80.0), p -> true).isEmpty()
                        && DeepVoidConfigConfiguration.BOSSIDLES.get()) {
                    if (world instanceof ServerLevel serverLevel) {
                        Entity sleeping = TheDeepVoidModEntities.SLEEPING_PRIMORDIAL_CRAWLER.get()
                                .spawn(serverLevel, BlockPos.containing(x, y, z), MobSpawnType.MOB_SUMMONED);
                        if (sleeping != null) {
                            sleeping.setYRot(serverLevel.getRandom().nextFloat() * 360.0F);
                        }
                        ResourceLocation haunt = new ResourceLocation("the_deep_void:the_haunt");
                        TdvBugFixHelper.stopSoundForNearbyPlayers(serverLevel, x, y, z, 96.0, haunt, SoundSource.RECORDS);
                        TheDeepVoidMod.queueServerWork(20, () -> TdvBugFixHelper.stopSoundForNearbyPlayers(serverLevel, x, y, z, 96.0, haunt, SoundSource.RECORDS));
                    }
                    crawler.discard();
                    return;
                }

                for (Player p : world.getEntitiesOfClass(Player.class, AABB.ofSize(new Vec3(x, y, z), 50.0, 50.0, 50.0), Player::isAlive)) {
                    p.addEffect(new MobEffectInstance(TheDeepVoidModMobEffects.WEAVER_CURSE.get(), 5, 0, false, false));
                }
            }
        }
    }

    @Mixin(FalseHydraTeleportProcedure.class)
    public static abstract class FalseHydraTeleportMixin {

        @Inject(
                method = "execute(Lnet/minecraft/world/level/LevelAccessor;Lnet/minecraft/world/entity/Entity;)V",
                at = @At("HEAD"),
                cancellable = true,
                remap = false
        )
        private static void tdvbugfix$fixHydraTeleport(LevelAccessor world, Entity entity, CallbackInfo ci) {
            if (!TdvBugFixConfig.isCombatEffectsAndProceduresEnabled()) {
                return;
            }
            ci.cancel();
            if (world == null || world.isClientSide() || !(entity instanceof Mob mob) || mob.getTarget() == null) {
                return;
            }
            if (entity instanceof FalseHydraEntity hydra) {
                hydra.setAnimation("empty");
                hydra.setAnimation("animation.falseHydra_dig");
            }
            TheDeepVoidMod.queueServerWork(40, () -> {
                if (!mob.isAlive()) {
                    return;
                }
                LivingEntity curTarget = mob.getTarget();
                if (curTarget == null || !curTarget.isAlive()) {
                    return;
                }
                BlockPos dest = curTarget.level().clip(new ClipContext(
                        curTarget.getEyePosition(1.0F),
                        curTarget.getEyePosition(1.0F).add(curTarget.getViewVector(1.0F).scale(-10.0)),
                        ClipContext.Block.COLLIDER,
                        ClipContext.Fluid.NONE,
                        curTarget
                )).getBlockPos();
                mob.teleportTo(dest.getX(), curTarget.getY(), dest.getZ());
                if (mob instanceof FalseHydraEntity hydra) {
                    hydra.setAnimation("animation.falseHydra_out");
                }
            });
        }
    }

    @Mixin(DeathMawHiddenOnEntityTickUpdateProcedure.class)
    public static abstract class DeathMawHiddenTickMixin {

        @Inject(
                method = "execute(Lnet/minecraft/world/level/LevelAccessor;DDDLnet/minecraft/world/entity/Entity;)V",
                at = @At("HEAD"),
                cancellable = true,
                remap = false
        )
        private static void tdvbugfix$fixDeathMawHidden(LevelAccessor world, double x, double y, double z, Entity entity, CallbackInfo ci) {
            if (!TdvBugFixConfig.isCombatEffectsAndProceduresEnabled()) {
                return;
            }
            ci.cancel();
            if (world == null || world.isClientSide() || entity == null || !entity.isAlive()) {
                return;
            }

            List<Player> players = world.getEntitiesOfClass(
                    Player.class, AABB.ofSize(new Vec3(x, y, z), 4.0, 4.0, 4.0), p -> p.isAlive() && p.getHealth() > 0.0F);
            if (players.isEmpty()) {
                return;
            }
            players.sort(Comparator.comparingDouble(p -> p.distanceToSqr(x, y, z)));
            Player nearest = players.get(0);

            nearest.hurt(new DamageSource(world.registryAccess().registryOrThrow(Registries.DAMAGE_TYPE).getHolderOrThrow(DamageTypes.MOB_ATTACK), entity), 4.0F);
            nearest.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 35, 4, false, false));
            nearest.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 35, 0, false, false));

            if (world instanceof Level level) {
                SoundEvent sound = ForgeRegistries.SOUND_EVENTS.getValue(new ResourceLocation("the_deep_void:death_maw_bite"));
                if (sound != null) {
                    level.playSound(null, BlockPos.containing(x, y, z), sound, SoundSource.HOSTILE, 1.2F, 0.9F);
                }
            }

            entity.discard();
            DeathMawEntity spawned = null;
            if (world instanceof ServerLevel serverLevel) {
                spawned = TheDeepVoidModEntities.DEATH_MAW.get().spawn(serverLevel, BlockPos.containing(x, y, z), MobSpawnType.MOB_SUMMONED);
                if (spawned != null) {
                    spawned.setYRot(serverLevel.getRandom().nextFloat() * 360.0F);
                }
            }
            world.levelEvent(2001, BlockPos.containing(x, y, z), Block.getId(TheDeepVoidModBlocks.ASH_BLOCK.get().defaultBlockState()));
            if (spawned != null && spawned.isAlive() && nearest.isAlive()) {
                nearest.startRiding(spawned);
            }
        }
    }

    @Mixin(TheCatcherRightclickedProcedure.class)
    public static abstract class TheCatcherRightclickedMixin {

        @Unique
        private static final UUID TDVBUGFIX_CATCHER_ATK_UUID = UUID.fromString("681aea3b-26bb-484f-8f6a-fa1c1fac1fa7");

        @Inject(
                method = "execute(Lnet/minecraft/world/level/LevelAccessor;Lnet/minecraft/world/entity/Entity;Lnet/minecraft/world/item/ItemStack;)V",
                at = @At("HEAD"),
                cancellable = true,
                remap = false
        )
        private static void tdvbugfix$fixTheCatcher(LevelAccessor world, Entity entity, ItemStack itemstack, CallbackInfo ci) {
            if (!TdvBugFixConfig.isCombatEffectsAndProceduresEnabled()) {
                return;
            }
            ci.cancel();
            if (world == null || !(entity instanceof LivingEntity user)) {
                return;
            }

            BlockPos hitPos = user.level().clip(new ClipContext(
                    user.getEyePosition(1.0F),
                    user.getEyePosition(1.0F).add(user.getViewVector(1.0F).scale(4.0)),
                    ClipContext.Block.COLLIDER,
                    ClipContext.Fluid.NONE,
                    user
            )).getBlockPos();
            Vec3 center = new Vec3(hitPos.getX(), user.getY(), hitPos.getZ());

            List<LivingEntity> targets = world.getEntitiesOfClass(
                    LivingEntity.class, AABB.ofSize(center, 4.0, 4.0, 4.0), t -> t != user && t.isAlive());
            if (targets.isEmpty()) {
                return;
            }
            targets.sort(Comparator.comparingDouble(t -> t.distanceToSqr(center)));
            LivingEntity target = targets.get(0);

            if (user instanceof Player player) {
                player.getCooldowns().addCooldown(itemstack.getItem(), 20);
            }
            if (world instanceof Level level) {
                SoundEvent sound = ForgeRegistries.SOUND_EVENTS.getValue(new ResourceLocation("entity.fox.bite"));
                if (sound != null) {
                    if (!level.isClientSide()) {
                        level.playSound(null, BlockPos.containing(user.getX(), user.getY(), user.getZ()), sound, SoundSource.PLAYERS, 1.0F, 1.4F);
                    } else {
                        level.playLocalSound(user.getX(), user.getY(), user.getZ(), sound, SoundSource.PLAYERS, 1.0F, 1.4F, false);
                    }
                }
            }

            target.hurt(
                    new DamageSource(world.registryAccess().registryOrThrow(Registries.DAMAGE_TYPE).getHolderOrThrow(DamageTypes.PLAYER_ATTACK), user),
                    DeepVoidConfigConfiguration.THECATCHERINITIALDAMAGE.get().floatValue()
            );
            user.setDeltaMovement(new Vec3((target.getX() - user.getX()) * 0.2, 0.225, (target.getZ() - user.getZ()) * 0.2));

            itemstack.getOrCreateTag().putDouble("state", 1.0);
            AttributeInstance atk = user.getAttribute(Attributes.ATTACK_DAMAGE);
            if (atk != null && atk.getModifier(TDVBUGFIX_CATCHER_ATK_UUID) == null) {
                atk.addTransientModifier(new AttributeModifier(
                        TDVBUGFIX_CATCHER_ATK_UUID,
                        "catcher_attack",
                        DeepVoidConfigConfiguration.THECATCHEREXTRADAMAGE.get(),
                        AttributeModifier.Operation.ADDITION
                ));
            }
            if (!world.isClientSide()) {
                TheDeepVoidMod.queueServerWork(10, () -> {
                    itemstack.getOrCreateTag().putDouble("state", 0.0);
                    AttributeInstance a = user.getAttribute(Attributes.ATTACK_DAMAGE);
                    if (a != null) {
                        a.removeModifier(TDVBUGFIX_CATCHER_ATK_UUID);
                    }
                });
            }
        }
    }

    @Mixin(PerilRightClickProcedure.class)
    public static abstract class PerilRightClickMixin {

        @Inject(
                method = "execute(Lnet/minecraft/world/level/LevelAccessor;Lnet/minecraft/world/entity/Entity;Lnet/minecraft/world/item/ItemStack;)V",
                at = @At("HEAD"),
                cancellable = true,
                remap = false
        )
        private static void tdvbugfix$fixPerilRightClick(LevelAccessor world, Entity entity, ItemStack itemstack, CallbackInfo ci) {
            if (!TdvBugFixConfig.isCombatEffectsAndProceduresEnabled()) {
                return;
            }
            ci.cancel();
            if (world == null || !(entity instanceof LivingEntity user)) {
                return;
            }
            if (!user.getMainHandItem().is(itemstack.getItem())
                    || EnchantmentHelper.getItemEnchantmentLevel(TheDeepVoidModEnchantments.AKIMBO.get(), itemstack) != 0) {
                return;
            }

            var tag = itemstack.getOrCreateTag();
            double shot = tag.getDouble("shot");
            boolean ready = !(user instanceof Player p) || p.getCooldowns().getCooldownPercent(itemstack.getItem(), 0.0F) <= 0.0F;

            if (shot > 0.0 && ready) {
                if (user.isShiftKeyDown()) {
                    if (user instanceof Player p) {
                        p.getCooldowns().addCooldown(itemstack.getItem(), 60);
                    }
                    // 修复首次未初始化 selfShot==0 导致 1.0/0.0==Infinity 必现首枪自毙的漏洞
                    double selfShot = tag.getDouble("selfShot");
                    if (selfShot <= 0.0) {
                        selfShot = 6.0;
                        tag.putDouble("selfShot", selfShot);
                    }
                    if (!world.isClientSide()) {
                        boolean hitSelf = Math.random() < TdvBugFixHelper.safeDiv(1.0, selfShot, 1.0 / 6.0);
                        tag.putBoolean("shootSelf", hitSelf);
                        if (hitSelf) {
                            if (itemstack.getItem() instanceof PerilItem) {
                                tag.putString("geckoAnim", user.getOffhandItem().is(itemstack.getItem()) ? "animation.peril_shootSelfLeft" : "animation.peril_shootSelf");
                            }
                        } else {
                            if (itemstack.getItem() instanceof PerilItem) {
                                tag.putString("geckoAnim", user.getOffhandItem().is(itemstack.getItem()) ? "animation.peril_shootSelfFailLeft" : "animation.peril_shootSelfFail");
                            }
                            tag.putDouble("selfShot", Math.max(1.0, selfShot - 1.0));
                        }
                        tdvbugfix$playPlayerSound(world, user, "the_deep_void:peril_cylinder", 1.0F);

                        TheDeepVoidMod.queueServerWork(45, () -> {
                            if (!user.isAlive()) {
                                return;
                            }
                            if (tag.getBoolean("shootSelf")) {
                                tag.putBoolean("shootSelf", false);
                                tag.putDouble("adrenaline", 0.0);
                                tag.putDouble("selfShot", 6.0);
                                ResourceKey<net.minecraft.world.damagesource.DamageType> suicideKey = ResourceKey.create(
                                        Registries.DAMAGE_TYPE, new ResourceLocation("the_deep_void:suicide"));
                                user.hurt(
                                        new DamageSource(world.registryAccess().registryOrThrow(Registries.DAMAGE_TYPE).getHolderOrThrow(suicideKey)),
                                        DeepVoidConfigConfiguration.PERILSELFDAMAGE.get().floatValue()
                                );
                                tdvbugfix$playPlayerSound(world, user, "the_deep_void:peril_hammer_hit", 1.0F);
                                tdvbugfix$playPlayerSound(world, user, "the_deep_void:peril_shoot_new", 1.0F);
                                tag.putDouble("shot", Math.max(0.0, tag.getDouble("shot") - 1.0));
                                if (user.getHealth() <= 0.0F) {
                                    tdvbugfix$playPlayerSound(world, user, "the_deep_void:fleshy_explosion", 1.0F);
                                    if (world instanceof ServerLevel sl) {
                                        sl.sendParticles((SimpleParticleType) TheDeepVoidModParticleTypes.LASTING_BLOOD.get(),
                                                user.getX(), user.getY() + user.getEyeHeight(), user.getZ(), 24, 0.5, 0.5, 0.5, 0.25);
                                        sl.sendParticles((SimpleParticleType) TheDeepVoidModParticleTypes.BRAIN_PIECE.get(),
                                                user.getX(), user.getY() + user.getEyeHeight(), user.getZ(), 24, 0.5, 0.1, 0.5, 0.25);
                                    }
                                }
                            } else {
                                tdvbugfix$playPlayerSound(world, user, "the_deep_void:peril_hammer_hit", 1.0F);
                                double adrenaline = tag.getDouble("adrenaline") + 1.0;
                                tag.putDouble("adrenaline", adrenaline);
                                if (adrenaline >= 5.0 && user instanceof ServerPlayer sp) {
                                    TdvBugFixHelper.grantAdvancementSafely(sp, new ResourceLocation("the_deep_void:i_cant_stop_winning"));
                                }
                            }
                        });
                    }
                } else {
                    if (user instanceof Player p) {
                        p.getCooldowns().addCooldown(itemstack.getItem(), 25);
                    }
                    tag.putDouble("shot", shot - 1.0);
                    if (itemstack.getItem() instanceof PerilItem) {
                        tag.putString("geckoAnim", "animation.peril_shoot");
                    }
                    Level level = user.level();
                    if (!level.isClientSide()) {
                        PerilBulletEntity bullet = new PerilBulletEntity(TheDeepVoidModEntities.PERIL_BULLET.get(), level);
                        bullet.setOwner(user);
                        bullet.setBaseDamage(DeepVoidConfigConfiguration.PERIL.get()
                                * TdvBugFixHelper.firstShotMultiplier(itemstack, shot, 6)
                                * (1.0 + tag.getDouble("adrenaline") * DeepVoidConfigConfiguration.PERILDAMAGEMULTIPLIER.get()));
                        bullet.setKnockback(0);
                        bullet.setSilent(true);
                        bullet.setPierceLevel((byte) 5);
                        bullet.setPos(user.getX(), user.getEyeY() - 0.1, user.getZ());
                        bullet.shoot(user.getLookAngle().x, user.getLookAngle().y, user.getLookAngle().z, 3.0F, 0.0F);
                        level.addFreshEntity(bullet);

                        tag.putDouble("adrenaline", 0.0);
                        tag.putDouble("selfShot", 6.0);
                        tdvbugfix$playPlayerSound(world, user, "the_deep_void:peril_hammer_hit", 1.0F);
                        tdvbugfix$playPlayerSound(world, user, "the_deep_void:peril_shoot_new", 1.0F);
                        TheDeepVoidMod.queueServerWork(17, () -> {
                            if (user.isAlive()) {
                                tdvbugfix$playPlayerSound(world, user, "the_deep_void:peril_cocking", 1.0F);
                            }
                        });
                    }
                }
            } else if (shot <= 0.0) {
                if (user instanceof Player p) {
                    p.getCooldowns().addCooldown(itemstack.getItem(), 50);
                }
                tag.putDouble("shot", 6.0);
                tag.putDouble("selfShot", 6.0);
                tag.putDouble("adrenaline", 0.0);
                tag.putBoolean("shootSelf", false);
                if (itemstack.getItem() instanceof PerilItem) {
                    tag.putString("geckoAnim", user.getOffhandItem().is(itemstack.getItem()) ? "animation.peril_reloadLeft" : "animation.peril_reload");
                }
                if (!world.isClientSide()) {
                    user.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 50, 4, false, false));
                    TheDeepVoidMod.queueServerWork(10, () -> {
                        if (user.isAlive()) {
                            tdvbugfix$playPlayerSound(world, user, "the_deep_void:peril_cylinder", 1.0F);
                        }
                    });
                    TheDeepVoidMod.queueServerWork(25, () -> {
                        if (!user.isAlive()) {
                            return;
                        }
                        tdvbugfix$playPlayerSound(world, user, "entity.fox.bite", 0.85F);
                        tdvbugfix$playPlayerSound(world, user, "the_deep_void:flesh", 0.95F);
                        boolean fullGunslinger = user.getItemBySlot(EquipmentSlot.HEAD).is(TheDeepVoidModItems.GUNSLINGER_HELMET.get())
                                && user.getItemBySlot(EquipmentSlot.CHEST).is(TheDeepVoidModItems.GUNSLINGER_CHESTPLATE.get())
                                && user.getItemBySlot(EquipmentSlot.LEGS).is(TheDeepVoidModItems.GUNSLINGER_LEGGINGS.get())
                                && user.getItemBySlot(EquipmentSlot.FEET).is(TheDeepVoidModItems.GUNSLINGER_BOOTS.get());
                        user.hurt(
                                new DamageSource(world.registryAccess().registryOrThrow(Registries.DAMAGE_TYPE).getHolderOrThrow(DamageTypes.MAGIC)),
                                fullGunslinger ? 2.0F : 4.0F
                        );
                    });
                    TheDeepVoidMod.queueServerWork(38, () -> {
                        if (user.isAlive()) {
                            tdvbugfix$playPlayerSound(world, user, "the_deep_void:peril_cylinder", 0.8F);
                        }
                    });
                    TheDeepVoidMod.queueServerWork(45, () -> {
                        if (user.isAlive()) {
                            tdvbugfix$playPlayerSound(world, user, "the_deep_void:peril_cocking", 1.0F);
                        }
                    });
                }
            }
        }

        @Unique
        private static void tdvbugfix$playPlayerSound(LevelAccessor world, Entity entity, String id, float pitch) {
            if (world instanceof Level level && !level.isClientSide()) {
                SoundEvent sound = ForgeRegistries.SOUND_EVENTS.getValue(new ResourceLocation(id));
                if (sound != null) {
                    level.playSound(null, BlockPos.containing(entity.getX(), entity.getY(), entity.getZ()), sound, SoundSource.PLAYERS, 1.0F, pitch);
                }
            }
        }
    }
}
