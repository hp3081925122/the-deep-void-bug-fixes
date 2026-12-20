package com.hp.thedeepvoidbugfix.mixin.procedure.combat;

import com.hp.thedeepvoidbugfix.config.TdvBugFixConfig;
import com.hp.thedeepvoidbugfix.helper.TdvBugFixHelper;
import java.util.function.Predicate;
import net.minecraft.commands.CommandSource;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.arguments.EntityAnchorArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.TagKey;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.FishingHook;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ShieldItem;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec2;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.entity.player.ItemFishedEvent;
import net.minecraftforge.eventbus.api.Event;
import net.minecraftforge.registries.ForgeRegistries;
import net.sombrius.thedeepvoid.TheDeepVoidMod;
import net.sombrius.thedeepvoid.configuration.DeepVoidConfigConfiguration;
import net.sombrius.thedeepvoid.entity.FalseHydraArmEntity;
import net.sombrius.thedeepvoid.entity.FalseHydraEntity;
import net.sombrius.thedeepvoid.entity.HiveWatcherEntity;
import net.sombrius.thedeepvoid.entity.HookEndEntity;
import net.sombrius.thedeepvoid.entity.SkullSmasherEntity;
import net.sombrius.thedeepvoid.init.TheDeepVoidModEnchantments;
import net.sombrius.thedeepvoid.init.TheDeepVoidModEntities;
import net.sombrius.thedeepvoid.init.TheDeepVoidModItems;
import net.sombrius.thedeepvoid.init.TheDeepVoidModMobEffects;
import net.sombrius.thedeepvoid.init.TheDeepVoidModParticleTypes;
import net.sombrius.thedeepvoid.network.TheDeepVoidModVariables;
import net.sombrius.thedeepvoid.procedures.DeadInsideOnEffectActiveTickProcedure;
import net.sombrius.thedeepvoid.procedures.GoldenBloodOnEffectActiveTickProcedure;
import net.sombrius.thedeepvoid.procedures.GoldenBloodRegenerationProcedure;
import net.sombrius.thedeepvoid.procedures.GrimRottenFullArmorProcedure;
import net.sombrius.thedeepvoid.procedures.HiveWatcherRamPlayerProcedure;
import net.sombrius.thedeepvoid.procedures.HiveWatcherSpawnTeethProcedure;
import net.sombrius.thedeepvoid.procedures.PlayerFishesInLiquidVoidProcedure;
import net.sombrius.thedeepvoid.procedures.SkullSmasherTickUpdateProcedure;
import net.sombrius.thedeepvoid.procedures.SoulHookAttacksEntityProcedure;
import net.sombrius.thedeepvoid.procedures.SoulSeekerRightclickedProcedure;
import net.sombrius.thedeepvoid.procedures.SoulSeekerSlashEffectProcedure;
import net.sombrius.thedeepvoid.procedures.StickyOnEffectActiveTickProcedure;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import javax.annotation.Nullable;
import java.util.Comparator;
import java.util.List;

/**
 * 修复 10 处玩法数值与逻辑错误：
 * GoldenBloodRegeneration、GoldenBloodOnEffectActiveTick、SoulHookAttacksEntity、
 * PlayerFishesInLiquidVoid、HiveWatcherRamPlayer、GrimRottenFullArmor、
 * DeadInsideOnEffectActiveTick、StickyOnEffectActiveTick、SkullSmasherTickUpdate 与 SoulSeekerRightclicked。
 */
public final class GameplayLogicBugFixesMixin {

    private GameplayLogicBugFixesMixin() {
    }

    @Mixin(GoldenBloodRegenerationProcedure.class)
    public static abstract class GoldenBloodRegenerationMixin {

        @Inject(
                method = "execute(Lnet/minecraftforge/eventbus/api/Event;Lnet/minecraft/world/level/LevelAccessor;DDDLnet/minecraft/world/entity/Entity;D)V",
                at = @At("HEAD"),
                cancellable = true,
                remap = false
        )
        private static void tdvbugfix$fixGoldenBloodHeal(
                @Nullable Event event,
                LevelAccessor world,
                double x,
                double y,
                double z,
                Entity entity,
                double amount,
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

            if (living.hasEffect(TheDeepVoidModMobEffects.GOLDEN_BLOOD.get()) && living.isAlive() && living.getHealth() > 0.0F) {
                if (event != null && event.isCancelable()) {
                    event.setCanceled(true);
                }
                MobEffectInstance inst = living.getEffect(TheDeepVoidModMobEffects.GOLDEN_BLOOD.get());
                int amp = inst != null ? inst.getAmplifier() : 0;
                // 修正 1 级（amp=0）倍率从 0.5 改为 1.5，不再将玩家回血砍半
                float boosted = (float) (amount * (amp + 1.5));
                living.setHealth(Math.min(living.getMaxHealth(), living.getHealth() + boosted));
            }

            MobEffect debilitated = TdvBugFixHelper.legacyDebilitated();
            if (debilitated != null && living.hasEffect(debilitated)
                    && Math.random() < 0.4
                    && event != null
                    && event.isCancelable()) {
                event.setCanceled(true);
            }

            if (living.hasEffect(TheDeepVoidModMobEffects.GLUTTONY.get())) {
                Vec3 center = new Vec3(x, y, z);
                List<FalseHydraEntity> hydras = world.getEntitiesOfClass(
                        FalseHydraEntity.class, AABB.ofSize(center, 64.0, 64.0, 64.0), Entity::isAlive);
                if (!hydras.isEmpty()) {
                    for (LivingEntity bossPart : world.getEntitiesOfClass(
                            LivingEntity.class,
                            new AABB(center, center).inflate(32.0),
                            e -> (e instanceof FalseHydraEntity || e instanceof FalseHydraArmEntity) && e.isAlive() && e.getHealth() > 0.0F)) {
                        bossPart.setHealth(Math.min(bossPart.getMaxHealth(), (float) (bossPart.getHealth() + amount * 5.0)));
                    }
                }
            }
        }
    }

    @Mixin(GoldenBloodOnEffectActiveTickProcedure.class)
    public static abstract class GoldenBloodActiveTickMixin {

        @Inject(
                method = "execute(Lnet/minecraft/world/entity/Entity;)V",
                at = @At("HEAD"),
                cancellable = true,
                remap = false
        )
        private static void tdvbugfix$fixGoldenBloodCleanse(Entity entity, CallbackInfo ci) {
            if (!TdvBugFixConfig.isCombatEffectsAndProceduresEnabled()) {
                return;
            }
            ci.cancel();
            if (!(entity instanceof LivingEntity living)) {
                return;
            }
            // 移除前先判 hasEffect，消除每秒 180 次无意义的 MobEffectEvent.Remove 事件风暴
            tdvbugfix$removeIfPresent(living, MobEffects.POISON);
            tdvbugfix$removeIfPresent(living, MobEffects.CONFUSION);
            tdvbugfix$removeIfPresent(living, MobEffects.WITHER);
            tdvbugfix$removeIfPresent(living, TheDeepVoidModMobEffects.ROT.get());
            tdvbugfix$removeIfPresent(living, TheDeepVoidModMobEffects.DECOMPOSITION.get());
            tdvbugfix$removeIfPresent(living, TheDeepVoidModMobEffects.DEAD_INSIDE.get());
            tdvbugfix$removeIfPresent(living, MobEffects.HUNGER);
            tdvbugfix$removeIfPresent(living, MobEffects.DIG_SLOWDOWN);
            tdvbugfix$removeIfPresent(living, MobEffects.WEAKNESS);
        }

        @Unique
        private static void tdvbugfix$removeIfPresent(LivingEntity living, MobEffect effect) {
            if (living.hasEffect(effect)) {
                living.removeEffect(effect);
            }
        }
    }

    @Mixin(SoulHookAttacksEntityProcedure.class)
    public static abstract class SoulHookAttacksEntityMixin {

        @Inject(
                method = "execute(Lnet/minecraftforge/eventbus/api/Event;Lnet/minecraft/world/level/LevelAccessor;DDDLnet/minecraft/world/entity/Entity;)V",
                at = @At("HEAD"),
                cancellable = true,
                remap = false
        )
        private static void tdvbugfix$fixSoulHookKeys(
                @Nullable Event event,
                LevelAccessor world,
                double x,
                double y,
                double z,
                Entity sourceentity,
                CallbackInfo ci) {
            if (!TdvBugFixConfig.isCombatEffectsAndProceduresEnabled()) {
                return;
            }
            ci.cancel();
            if (world == null || !(sourceentity instanceof HookEndEntity hook)) {
                return;
            }
            var data = hook.getPersistentData();
            // 兼容生成侧写入的 "soul"/"owner"（UUID）与旧键名 "deep_void:soul"/"deep_void:owner"
            if (!data.getBoolean("soul") && !data.getBoolean("deep_void:soul")) {
                return;
            }
            String owner = data.contains("owner") ? data.getString("owner") : data.getString("deep_void:owner");
            Vec3 center = new Vec3(x, y, z);
            for (LivingEntity target : world.getEntitiesOfClass(LivingEntity.class, new AABB(center, center).inflate(7.5), e -> e != hook && e.isAlive())) {
                if (!owner.isEmpty() && (owner.equals(target.getStringUUID()) || owner.equals(target.getDisplayName().getString()))) {
                    continue;
                }
                if (!target.level().isClientSide() && !target.hasEffect(TheDeepVoidModMobEffects.HEXED.get())) {
                    target.addEffect(new MobEffectInstance(TheDeepVoidModMobEffects.HEXED.get(), 80, 0));
                }
            }
        }
    }

    @Mixin(PlayerFishesInLiquidVoidProcedure.class)
    public static abstract class PlayerFishesInLiquidVoidMixin {

        @Unique
        private static final ResourceKey<Level> TDVBUGFIX_DEEP_VOID = ResourceKey.create(
                Registries.DIMENSION, new ResourceLocation("the_deep_void:deep_void"));

        @Inject(
                method = "execute(Lnet/minecraftforge/eventbus/api/Event;Lnet/minecraft/world/level/LevelAccessor;DDDLnet/minecraft/world/entity/Entity;)V",
                at = @At("HEAD"),
                cancellable = true,
                remap = false
        )
        private static void tdvbugfix$fixVoidFishingMath(
                @Nullable Event event,
                LevelAccessor world,
                double x,
                double y,
                double z,
                Entity entity,
                CallbackInfo ci) {
            // 新版使用独立的各群系掉落过程，不能再用旧版三类战利品表覆盖。
            if (!TdvBugFixConfig.isCombatEffectsAndProceduresEnabled() || TdvBugFixHelper.has1996Content()) {
                return;
            }
            ci.cancel();
            if (world == null || entity == null || !entity.level().dimension().equals(TDVBUGFIX_DEEP_VOID)) {
                return;
            }
            if (event != null && event.isCancelable()) {
                event.setCanceled(true);
            }

            FishingHook hook = tdvbugfix$ownedHook(event, world, entity, x, y, z);
            if (hook == null) {
                return;
            }
            double rodX = hook.getX();
            double rodY = hook.getY();
            double rodZ = hook.getZ();
            entity.getPersistentData().putDouble("rottenRodX", rodX);
            entity.getPersistentData().putDouble("rottenRodY", rodY);
            entity.getPersistentData().putDouble("rottenRodZ", rodZ);

            ItemStack main = entity instanceof LivingEntity lv ? lv.getMainHandItem() : ItemStack.EMPTY;
            // 修复全部整数除法，改为浮点除法使附魔与药水概率真正生效
            double baitChance = 0.1 + main.getEnchantmentLevel(TheDeepVoidModEnchantments.BAIT.get()) / 10.0;
            boolean hasRepellent = entity instanceof LivingEntity lv && lv.hasEffect(TheDeepVoidModMobEffects.CREATURE_REPELLENT.get());
            double crateMagnetBonus = 0.0;
            if (entity instanceof LivingEntity lv && lv.hasEffect(TheDeepVoidModMobEffects.CRATE_MAGNET.get())) {
                MobEffectInstance inst = lv.getEffect(TheDeepVoidModMobEffects.CRATE_MAGNET.get());
                crateMagnetBonus = ((inst != null ? inst.getAmplifier() : 0) + 1) / 10.0;
            }
            double crateChance = main.getEnchantmentLevel(TheDeepVoidModEnchantments.CRATE_CATCHER.get()) / 20.0
                    + main.getOrCreateTag().getDouble("crateChance")
                    + crateMagnetBonus;

            BlockPos rodPos = BlockPos.containing(rodX, rodY, rodZ);
            boolean isFleshBiome = world.getBiome(rodPos).is(TagKey.create(Registries.BIOME, new ResourceLocation("the_deep_void:flesh_biome")));
            boolean isNestBiome = world.getBiome(rodPos).is(TagKey.create(Registries.BIOME, new ResourceLocation("the_deep_void:bone_crawler_nest")));

            if (world instanceof ServerLevel sl) {
                boolean spawnMob = !hasRepellent && Math.random() < baitChance;
                if (isFleshBiome) {
                    if (spawnMob) {
                        tdvbugfix$spawnFishedMob(sl, TheDeepVoidModEntities.FLESH_LAMPREY.get(), rodPos);
                    } else if (Math.random() < crateChance) {
                        tdvbugfix$runLootCmd(sl, rodX, rodY, rodZ, "/loot spawn ~ ~ ~ loot the_deep_void:gameplay/flesh_crate_fishing");
                        main.getOrCreateTag().putDouble("crateChance", 0.0);
                    } else {
                        tdvbugfix$runLootCmd(sl, rodX, rodY, rodZ, "/loot spawn ~ ~ ~ loot the_deep_void:gameplay/flesh_fishing");
                        main.getOrCreateTag().putDouble("crateChance", main.getOrCreateTag().getDouble("crateChance") + 0.01);
                    }
                } else if (isNestBiome) {
                    if (spawnMob) {
                        tdvbugfix$spawnFishedMob(sl, Math.random() < 0.5 ? TheDeepVoidModEntities.BLACK_FLY.get() : TheDeepVoidModEntities.MAGGOT.get(), rodPos);
                    } else if (Math.random() < crateChance) {
                        tdvbugfix$runLootCmd(sl, rodX, rodY, rodZ, "/loot spawn ~ ~ ~ loot the_deep_void:gameplay/nest_crate_fishing");
                        main.getOrCreateTag().putDouble("crateChance", 0.0);
                    } else {
                        tdvbugfix$runLootCmd(sl, rodX, rodY, rodZ, "/loot spawn ~ ~ ~ loot the_deep_void:gameplay/nest_fishing");
                        main.getOrCreateTag().putDouble("crateChance", main.getOrCreateTag().getDouble("crateChance") + 0.01);
                    }
                } else {
                    if (spawnMob) {
                        tdvbugfix$spawnFishedMob(sl, TheDeepVoidModEntities.SEEKER.get(), rodPos);
                    } else if (Math.random() < crateChance) {
                        tdvbugfix$runLootCmd(sl, rodX, rodY, rodZ, "/loot spawn ~ ~ ~ loot the_deep_void:gameplay/void_crate_fishing");
                        main.getOrCreateTag().putDouble("crateChance", 0.0);
                    } else {
                        if (Math.random() < 0.002) {
                            ItemEntity knightfish = new ItemEntity(sl, rodX, rodY, rodZ, new ItemStack(TheDeepVoidModItems.KNIGHTFISH.get()));
                            knightfish.setPickUpDelay(10);
                            sl.addFreshEntity(knightfish);
                        } else {
                            tdvbugfix$runLootCmd(sl, rodX, rodY, rodZ, "/loot spawn ~ ~ ~ loot the_deep_void:gameplay/void_fishing");
                        }
                        main.getOrCreateTag().putDouble("crateChance", main.getOrCreateTag().getDouble("crateChance") + 0.01);
                    }
                }
            }

            Vec3 pullCenter = new Vec3(rodX, rodY, rodZ);
            var fishableTag = TagKey.create(Registries.ENTITY_TYPE, new ResourceLocation("the_deep_void:can_be_fished"));
            for (Entity caught : world.getEntitiesOfClass(Entity.class, new AABB(pullCenter, pullCenter).inflate(0.5),
                    e -> e instanceof ItemEntity || e.getType().is(fishableTag))) {
                caught.setDeltaMovement(new Vec3(
                        (entity.getX() - caught.getX()) * 0.15,
                        (entity.getY() + 1.0 - caught.getY()) * 0.15,
                        (entity.getZ() - caught.getZ()) * 0.15
                ));
            }
        }

        // 只替换第一次寻找浮漂的查询，保留随后收取附近掉落物的查询。
        @Redirect(method = "execute(Lnet/minecraftforge/eventbus/api/Event;Lnet/minecraft/world/level/LevelAccessor;DDDLnet/minecraft/world/entity/Entity;)V",
                at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/LevelAccessor;getEntitiesOfClass(Ljava/lang/Class;Lnet/minecraft/world/phys/AABB;Ljava/util/function/Predicate;)Ljava/util/List;", ordinal = 0, remap = true),
                remap = false)
        private static List<Entity> tdvbugfix$selectOwnHook(LevelAccessor level, Class<Entity> type, AABB box,
                Predicate<Entity> filter, @Nullable Event event, LevelAccessor world, double x, double y, double z, Entity entity) {
            if (!TdvBugFixConfig.isCombatEffectsAndProceduresEnabled()) {
                return level.getEntitiesOfClass(type, box, filter);
            }
            FishingHook hook = tdvbugfix$ownedHook(event, world, entity, x, y, z);
            return hook == null ? List.of() : List.of(hook);
        }

        @Unique
        private static FishingHook tdvbugfix$ownedHook(@Nullable Event event, LevelAccessor world, Entity owner,
                                                       double x, double y, double z) {
            if (event instanceof ItemFishedEvent catchEvent) {
                FishingHook hook = catchEvent.getHookEntity();
                return hook.getOwner() == owner ? hook : null;
            }
            Vec3 center = new Vec3(x, y, z);
            return world.getEntitiesOfClass(FishingHook.class, new AABB(center, center).inflate(20.0), h -> h.getOwner() == owner)
                    .stream().min(Comparator.comparingDouble(h -> h.distanceToSqr(center))).orElse(null);
        }

        @Unique
        private static void tdvbugfix$spawnFishedMob(ServerLevel sl, net.minecraft.world.entity.EntityType<?> type, BlockPos pos) {
            Entity spawned = type.spawn(sl, pos, MobSpawnType.MOB_SUMMONED);
            if (spawned != null) {
                spawned.setYRot(sl.getRandom().nextFloat() * 360.0F);
            }
        }

        @Unique
        private static void tdvbugfix$runLootCmd(ServerLevel sl, double x, double y, double z, String cmd) {
            sl.getServer().getCommands().performPrefixedCommand(
                    new CommandSourceStack(CommandSource.NULL, new Vec3(x, y, z), Vec2.ZERO, sl, 4, "", Component.literal(""), sl.getServer(), null).withSuppressedOutput(),
                    cmd
            );
        }
    }

    @Mixin(HiveWatcherRamPlayerProcedure.class)
    public static abstract class HiveWatcherRamPlayerMixin {

        @Inject(
                method = "execute(Lnet/minecraft/world/level/LevelAccessor;DDDLnet/minecraft/world/entity/Entity;)V",
                at = @At("HEAD"),
                cancellable = true,
                remap = false
        )
        private static void tdvbugfix$fixHiveWatcherThresholds(LevelAccessor world, double x, double y, double z, Entity entity, CallbackInfo ci) {
            if (!TdvBugFixConfig.isCombatEffectsAndProceduresEnabled()) {
                return;
            }
            ci.cancel();
            if (world == null || !(entity instanceof LivingEntity living)) {
                return;
            }
            if (entity instanceof HiveWatcherEntity watcher && !watcher.getEntityData().get(HiveWatcherEntity.DATA_changeTexture)) {
                watcher.getEntityData().set(HiveWatcherEntity.DATA_changeTexture, true);
                watcher.setTexture("hivewatcher");
            }

            float hp = living.getHealth();
            float maxHp = living.getMaxHealth();
            // 按由低到高血量阈值判定，解锁原本被 <= maxHp/1.4 遮蔽的半血与 1/4 血加速阶段
            if (hp <= maxHp / 4.0F) {
                entity.getPersistentData().putDouble("setRamSpeed", 0.5);
            } else if (hp <= maxHp / 2.0F) {
                entity.getPersistentData().putDouble("setRamSpeed", 0.035);
            } else if (hp <= maxHp / 1.4F) {
                entity.getPersistentData().putDouble("setRamSpeed", 0.025);
            } else {
                entity.getPersistentData().putDouble("setRamSpeed", 0.015);
            }

            double buildUp = entity.getPersistentData().getDouble("speedBuildUpTarget") + entity.getPersistentData().getDouble("setRamSpeed");
            entity.getPersistentData().putDouble("speedBuildUpTarget", buildUp);
            double stopRam = entity.getPersistentData().getDouble("stopRamming") + 1.0;
            entity.getPersistentData().putDouble("stopRamming", stopRam);

            double dir = entity.getPersistentData().getDouble("playerIsIn");
            if (dir == 1.0) {
                entity.setDeltaMovement(new Vec3(buildUp, -1.0, 0.0));
            } else if (dir == 2.0) {
                entity.setDeltaMovement(new Vec3(-buildUp, -1.0, 0.0));
            } else if (dir == 3.0) {
                entity.setDeltaMovement(new Vec3(0.0, -1.0, buildUp));
            } else if (dir == 4.0) {
                entity.setDeltaMovement(new Vec3(0.0, -1.0, -buildUp));
            }

            boolean hitWall = (world.getBlockFloorHeight(BlockPos.containing(entity.getX() + 3.0, entity.getY(), entity.getZ())) > 0.0
                    || world.getBlockFloorHeight(BlockPos.containing(entity.getX() - 3.0, entity.getY(), entity.getZ())) > 0.0
                    || world.getBlockFloorHeight(BlockPos.containing(entity.getX(), entity.getY(), entity.getZ() + 3.0)) > 0.0
                    || world.getBlockFloorHeight(BlockPos.containing(entity.getX(), entity.getY(), entity.getZ() - 3.0)) > 0.0)
                    && buildUp >= 0.5;
            if (hitWall || stopRam >= 60.0) {
                entity.getPersistentData().putBoolean("foundPlayer", false);
                entity.getPersistentData().putDouble("playerIsIn", 0.0);
                // 同样按由低到高判定冷却阈值，解锁 1/4 血 5 tick 狂暴冷却
                if (hp <= maxHp / 4.0F) {
                    entity.getPersistentData().putDouble("findPlayerCooldown", 5.0);
                } else if (hp <= maxHp / 2.0F) {
                    entity.getPersistentData().putDouble("findPlayerCooldown", 40.0);
                } else {
                    entity.getPersistentData().putDouble("findPlayerCooldown", 60.0);
                }
                entity.getPersistentData().putDouble("speedBuildUpTarget", 0.0);
                entity.getPersistentData().putDouble("stopRamming", 0.0);

                if (world instanceof Level level) {
                    SoundEvent sound = ForgeRegistries.SOUND_EVENTS.getValue(new ResourceLocation("the_deep_void:primordial_crawler_impact"));
                    if (sound != null) {
                        if (!level.isClientSide()) {
                            level.playSound(null, BlockPos.containing(entity.getX(), entity.getY(), entity.getZ()), sound, SoundSource.HOSTILE, 4.0F, 0.9F);
                        } else {
                            level.playLocalSound(entity.getX(), entity.getY(), entity.getZ(), sound, SoundSource.HOSTILE, 4.0F, 0.9F, false);
                        }
                    }
                }

                Vec3 center = new Vec3(x, y, z);
                for (Player p : world.getEntitiesOfClass(Player.class, new AABB(center, center).inflate(20.0), Player::isAlive)) {
                    if (!p.level().isClientSide()) {
                        p.addEffect(new MobEffectInstance(TheDeepVoidModMobEffects.TREMBLE.get(), 20, 1, false, false));
                    }
                }
                if (hp > maxHp / 4.0F && hp <= maxHp / 1.2F) {
                    HiveWatcherSpawnTeethProcedure.execute(world, x, y, z, entity);
                }
                if (entity instanceof HiveWatcherEntity watcher && watcher.getEntityData().get(HiveWatcherEntity.DATA_changeTexture)) {
                    watcher.getEntityData().set(HiveWatcherEntity.DATA_changeTexture, false);
                    watcher.setTexture("hivewatchernoeyes");
                }
            }
        }
    }

    @Mixin(GrimRottenFullArmorProcedure.class)
    public static abstract class GrimRottenFullArmorMixin {

        @Inject(
                method = "execute(Lnet/minecraft/world/level/LevelAccessor;DDDLnet/minecraft/world/entity/Entity;)V",
                at = @At("HEAD"),
                cancellable = true,
                remap = false
        )
        private static void tdvbugfix$fixGrimRottenResistanceOrder(LevelAccessor world, double x, double y, double z, Entity entity, CallbackInfo ci) {
            if (!TdvBugFixConfig.isCombatEffectsAndProceduresEnabled()) {
                return;
            }
            ci.cancel();
            if (world == null || !(entity instanceof LivingEntity living)) {
                return;
            }
            if (!living.getItemBySlot(EquipmentSlot.HEAD).is(TheDeepVoidModItems.GRIM_ROTTEN_BONE_HELMET.get())
                    || !living.getItemBySlot(EquipmentSlot.CHEST).is(TheDeepVoidModItems.GRIM_ROTTEN_BONE_CHESTPLATE.get())
                    || !living.getItemBySlot(EquipmentSlot.LEGS).is(TheDeepVoidModItems.GRIM_ROTTEN_BONE_LEGGINGS.get())
                    || !living.getItemBySlot(EquipmentSlot.FEET).is(TheDeepVoidModItems.GRIM_ROTTEN_BONE_BOOTS.get())) {
                return;
            }

            if (world.getMaxLocalRawBrightness(BlockPos.containing(x, y, z)) < 3
                    || living.hasEffect(TheDeepVoidModMobEffects.ROTTEN_HEART.get())) {
                double current = living.getCapability(TheDeepVoidModVariables.PLAYER_VARIABLES_CAPABILITY, null)
                        .orElse(new TheDeepVoidModVariables.PlayerVariables()).darkness_absorption;
                if (current < 200.0) {
                    double next = Math.min(200.0, current + 1.0);
                    living.getCapability(TheDeepVoidModVariables.PLAYER_VARIABLES_CAPABILITY, null).ifPresent(v -> {
                        v.darkness_absorption = next;
                        v.syncPlayerVariables(living);
                    });
                    current = next;
                }
                // 先判 >= 200 再判 >= 100，解锁原本死代码的抗性提升 II
                if (!living.level().isClientSide()) {
                    if (current >= 200.0) {
                        living.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 5, 1));
                    } else if (current >= 100.0) {
                        living.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 5, 0));
                    }
                }
            } else {
                double current = living.getCapability(TheDeepVoidModVariables.PLAYER_VARIABLES_CAPABILITY, null)
                        .orElse(new TheDeepVoidModVariables.PlayerVariables()).darkness_absorption;
                if (current != 0.0) {
                    living.getCapability(TheDeepVoidModVariables.PLAYER_VARIABLES_CAPABILITY, null).ifPresent(v -> {
                        v.darkness_absorption = 0.0;
                        v.syncPlayerVariables(living);
                    });
                }
            }
        }
    }

    @Mixin(DeadInsideOnEffectActiveTickProcedure.class)
    public static abstract class DeadInsideActiveTickMixin {

        @Inject(
                method = "execute(Lnet/minecraft/world/level/LevelAccessor;DDDLnet/minecraft/world/entity/Entity;)V",
                at = @At("HEAD"),
                cancellable = true,
                remap = false
        )
        private static void tdvbugfix$fixDeadInsideThreshold(LevelAccessor world, double x, double y, double z, Entity entity, CallbackInfo ci) {
            if (!TdvBugFixConfig.isCombatEffectsAndProceduresEnabled()) {
                return;
            }
            ci.cancel();
            if (world == null || world.isClientSide() || entity == null) {
                return;
            }
            if (entity instanceof Player player) {
                TheDeepVoidModVariables.PlayerVariables vars = player
                        .getCapability(TheDeepVoidModVariables.PLAYER_VARIABLES_CAPABILITY, null)
                        .orElse(new TheDeepVoidModVariables.PlayerVariables());
                // 使用 < 300.0 并截断上限 300.0，防止奇数计数 +2 跳过 300 无限增长
                if (vars.StalkerCount < 300.0 && !vars.StalkerCountFinish) {
                    double next = Math.min(300.0, vars.StalkerCount + 2.0);
                    player.getCapability(TheDeepVoidModVariables.PLAYER_VARIABLES_CAPABILITY, null).ifPresent(v -> {
                        v.StalkerCount = next;
                        v.syncPlayerVariables(player);
                    });
                }
            }
            BlockPos pos = BlockPos.containing(x, y, z);
            BlockState state = world.getBlockState(pos);
            if (state.getLightEmission(world, pos) > 0
                    && !state.hasBlockEntity()
                    && (!(world instanceof Level level) || state.getDestroySpeed(level, pos) >= 0.0F)) {
                world.destroyBlock(pos, false);
            }
        }
    }

    @Mixin(StickyOnEffectActiveTickProcedure.class)
    public static abstract class StickyActiveTickMixin {

        @Inject(
                method = "execute(Lnet/minecraft/world/entity/Entity;)V",
                at = @At("HEAD"),
                cancellable = true,
                remap = false
        )
        private static void tdvbugfix$fixStickyDivision(Entity entity, CallbackInfo ci) {
            if (!TdvBugFixConfig.isCombatEffectsAndProceduresEnabled()) {
                return;
            }
            ci.cancel();
            if (entity == null || entity.isPassenger()) {
                return;
            }
            int amp = 0;
            if (entity instanceof LivingEntity lv && lv.hasEffect(TheDeepVoidModMobEffects.STICKY.get())) {
                MobEffectInstance inst = lv.getEffect(TheDeepVoidModMobEffects.STICKY.get());
                if (inst != null) {
                    amp = inst.getAmplifier();
                }
            }
            // 使用浮点除法 / 60.0 并下限钳位到 0.0，避免高等级反向弹射
            double factor = Math.max(0.0, 0.1 - amp / 60.0);
            Vec3 vel = entity.getDeltaMovement();
            entity.setDeltaMovement(new Vec3(vel.x * factor, vel.y * factor, vel.z * factor));
        }
    }

    @Mixin(SkullSmasherTickUpdateProcedure.class)
    public static abstract class SkullSmasherTickUpdateMixin {

        @Inject(
                method = "execute(Lnet/minecraft/world/level/LevelAccessor;DDDLnet/minecraft/world/entity/Entity;)V",
                at = @At("HEAD"),
                cancellable = true,
                remap = false
        )
        private static void tdvbugfix$fixSkullSmasherIntervals(LevelAccessor world, double x, double y, double z, Entity entity, CallbackInfo ci) {
            if (!TdvBugFixConfig.isCombatEffectsAndProceduresEnabled()) {
                return;
            }
            ci.cancel();
            if (world == null || !(entity instanceof SkullSmasherEntity smasher)) {
                return;
            }
            if (world.isClientSide()) {
                return;
            }

            LivingEntity target = smasher.getTarget();
            int chance = smasher.getEntityData().get(SkullSmasherEntity.DATA_attackChance);
            if (target != null && smasher.getHealth() > 0.0F) {
                int step = smasher.getHealth() <= smasher.getMaxHealth() / 1.6F ? 2 : 1;
                chance += step;
                smasher.getEntityData().set(SkullSmasherEntity.DATA_attackChance, chance);
            }

            // 改用区间判定（[80,81] / [106,107] / [200,201]），彻底防止低血量 +2 奇数跳过技能阈值
            if (chance >= 80 && chance <= 81) {
                smasher.getEntityData().set(SkullSmasherEntity.DATA_attackChance, 82);
                smasher.setAnimation("animation.skullSmasher_dash");
                TheDeepVoidMod.queueServerWork(14, () -> {
                    if (!smasher.isAlive()) {
                        return;
                    }
                    if (world instanceof Level level) {
                        SoundEvent sound = ForgeRegistries.SOUND_EVENTS.getValue(new ResourceLocation("entity.witch.throw"));
                        if (sound != null) {
                            level.playSound(null, smasher.blockPosition(), sound, SoundSource.HOSTILE, 1.0F, 0.4F);
                        }
                    }
                    LivingEntity curTarget = smasher.getTarget();
                    if (curTarget != null) {
                        smasher.lookAt(EntityAnchorArgument.Anchor.EYES, new Vec3(curTarget.getX(), curTarget.getY(), curTarget.getZ()));
                    }
                    smasher.setDeltaMovement(new Vec3(
                            Math.sin(Math.toRadians(smasher.getYRot() + 180.0F)) * 1.5,
                            0.25,
                            Math.cos(Math.toRadians(smasher.getYRot())) * 1.5
                    ));
                });
            } else if (chance >= 106 && chance <= 107) {
                smasher.getEntityData().set(SkullSmasherEntity.DATA_attackChance, 108);
                smasher.setAnimation("animation.skullSmasher_slash");
                TheDeepVoidMod.queueServerWork(10, () -> {
                    if (!smasher.isAlive() || smasher.getHealth() <= 0.0F) {
                        return;
                    }
                    LivingEntity curTarget = smasher.getTarget();
                    if (curTarget != null) {
                        smasher.lookAt(EntityAnchorArgument.Anchor.EYES, new Vec3(curTarget.getX(), curTarget.getY(), curTarget.getZ()));
                    }
                    BlockPos hitPos = smasher.level().clip(new ClipContext(
                            smasher.getEyePosition(1.0F),
                            smasher.getEyePosition(1.0F).add(smasher.getViewVector(1.0F).scale(1.0)),
                            ClipContext.Block.OUTLINE,
                            ClipContext.Fluid.NONE,
                            smasher
                    )).getBlockPos();
                    Vec3 center = new Vec3(hitPos.getX(), smasher.getY(), hitPos.getZ());
                    float slashDmg = DeepVoidConfigConfiguration.SMASHERSLASH.get().floatValue();
                    for (Player p : world.getEntitiesOfClass(Player.class, new AABB(center, center).inflate(2.0), Player::isAlive)) {
                        ItemStack useItem = p.getUseItem();
                        if (useItem.getItem() instanceof ShieldItem) {
                            p.getCooldowns().addCooldown(useItem.getItem(), 100);
                            TdvBugFixHelper.safeHurtAndBreak(useItem, 15, p);
                            tdvbugfix$playSmasherSound(world, p, "item.shield.break", 1.0F);
                        } else {
                            p.hurt(new DamageSource(world.registryAccess().registryOrThrow(Registries.DAMAGE_TYPE).getHolderOrThrow(DamageTypes.MOB_ATTACK), smasher), slashDmg);
                            tdvbugfix$playSmasherSound(world, p, "block.anvil.land", 0.8F);
                            p.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 40, 2));
                            p.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 40, 1));
                        }
                    }
                });
            } else if (chance >= 200 && chance <= 201) {
                smasher.getEntityData().set(SkullSmasherEntity.DATA_attackChance, 202);
                smasher.setAnimation("animation.skullSmasher_attack");
                if (target != null) {
                    smasher.lookAt(EntityAnchorArgument.Anchor.EYES, new Vec3(target.getX(), target.getY(), target.getZ()));
                }
                TheDeepVoidMod.queueServerWork(20, () -> {
                    if (!smasher.isAlive() || smasher.getHealth() <= 0.0F) {
                        return;
                    }
                    BlockPos expPos = smasher.level().clip(new ClipContext(
                            smasher.getEyePosition(1.0F),
                            smasher.getEyePosition(1.0F).add(smasher.getViewVector(1.0F).scale(2.0)),
                            ClipContext.Block.OUTLINE,
                            ClipContext.Fluid.NONE,
                            smasher
                    )).getBlockPos();
                    if (world instanceof Level level) {
                        level.explode(null, expPos.getX(), smasher.getY(), expPos.getZ(), 0.0F, Level.ExplosionInteraction.MOB);
                    }
                    BlockPos hitPos = smasher.level().clip(new ClipContext(
                            smasher.getEyePosition(1.0F),
                            smasher.getEyePosition(1.0F).add(smasher.getViewVector(1.0F).scale(1.0)),
                            ClipContext.Block.OUTLINE,
                            ClipContext.Fluid.NONE,
                            smasher
                    )).getBlockPos();
                    Vec3 center = new Vec3(hitPos.getX(), smasher.getY(), hitPos.getZ());
                    float overheadDmg = DeepVoidConfigConfiguration.SMASHEROVERHEAD.get().floatValue();
                    for (Player p : world.getEntitiesOfClass(Player.class, new AABB(center, center).inflate(2.0), Player::isAlive)) {
                        p.hurt(new DamageSource(world.registryAccess().registryOrThrow(Registries.DAMAGE_TYPE).getHolderOrThrow(DamageTypes.MOB_ATTACK), smasher), overheadDmg);
                        tdvbugfix$playSmasherSound(world, p, "block.anvil.land", 0.8F);
                        p.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 60, 2));
                        p.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 60, 1));
                    }
                });
            } else if (chance >= 270) {
                smasher.getEntityData().set(SkullSmasherEntity.DATA_attackChance, 0);
            }
        }

        @Unique
        private static void tdvbugfix$playSmasherSound(LevelAccessor world, Entity target, String id, float pitch) {
            if (world instanceof Level level) {
                SoundEvent sound = ForgeRegistries.SOUND_EVENTS.getValue(new ResourceLocation(id));
                if (sound != null) {
                    level.playSound(null, target.blockPosition(), sound, SoundSource.PLAYERS, 1.0F, pitch);
                }
            }
        }
    }

    @Mixin(SoulSeekerRightclickedProcedure.class)
    public static abstract class SoulSeekerRightclickedMixin {

        @Inject(
                method = "execute(Lnet/minecraft/world/level/LevelAccessor;DDDLnet/minecraft/world/entity/Entity;Lnet/minecraft/world/item/ItemStack;)V",
                at = @At("HEAD"),
                cancellable = true,
                remap = false
        )
        private static void tdvbugfix$fixSoulSeeker(
                LevelAccessor world,
                double x,
                double y,
                double z,
                Entity entity,
                ItemStack itemstack,
                CallbackInfo ci) {
            if (!TdvBugFixConfig.isCombatEffectsAndProceduresEnabled()) {
                return;
            }
            ci.cancel();
            if (world == null || !(entity instanceof LivingEntity user)) {
                return;
            }

            var tag = itemstack.getOrCreateTag();
            BlockPos hitPos = user.level().clip(new ClipContext(
                    user.getEyePosition(1.0F),
                    user.getEyePosition(1.0F).add(user.getViewVector(1.0F).scale(1.3)),
                    ClipContext.Block.COLLIDER,
                    ClipContext.Fluid.NONE,
                    user
            )).getBlockPos();
            Vec3 center = new Vec3(hitPos.getX(), user.getY(), hitPos.getZ());

            List<LivingEntity> targets = world.getEntitiesOfClass(
                    LivingEntity.class,
                    new AABB(center, center).inflate(2.5),
                    t -> t != user
                            && t != user.getVehicle()
                            && !(t instanceof TamableAnimal tam && tam.isOwnedBy(user))
                            && t.isAlive()
            );
            targets.sort(Comparator.comparingDouble(t -> t.distanceToSqr(center)));

            ResourceKey<net.minecraft.world.damagesource.DamageType> voidEnergyKey = ResourceKey.create(
                    Registries.DAMAGE_TYPE, new ResourceLocation("the_deep_void:void_energy"));

            if (tag.getDouble("soul") >= 5.0) {
                double cachedValue = tag.getDouble("value");
                tag.putDouble("soul", 0.0);
                tag.putDouble("temp", cachedValue);
                tag.putDouble("value", 0.0);
                if (user instanceof Player player) {
                    player.getCooldowns().addCooldown(itemstack.getItem(), 160);
                }
                if (world instanceof ServerLevel sl) {
                    sl.sendParticles(
                            (SimpleParticleType) TheDeepVoidModParticleTypes.DARK_SWEEP.get(),
                            user.getX() + user.getLookAngle().x * 2.4,
                            user.getY() + 0.9,
                            user.getZ() + user.getLookAngle().z * 2.4,
                            1, 0.0, 0.0, 0.0, 0.0
                    );
                }
                if (world instanceof Level level) {
                    SoundEvent slash = ForgeRegistries.SOUND_EVENTS.getValue(new ResourceLocation("the_deep_void:the_harvest_soul_slash"));
                    if (slash != null) {
                        float pitch = (float) Mth.nextDouble(level.getRandom(), 0.95, 1.05);
                        if (!level.isClientSide()) {
                            level.playSound(null, BlockPos.containing(x, y, z), slash, SoundSource.PLAYERS, 1.0F, pitch);
                        } else {
                            level.playLocalSound(x, y, z, slash, SoundSource.PLAYERS, 1.0F, pitch, false);
                        }
                    }
                }
                if (!world.isClientSide()) {
                    for (LivingEntity target : targets) {
                        int delay = Mth.nextInt(world.getRandom(), 5, 10);
                        TheDeepVoidMod.queueServerWork(delay, () -> {
                            if (!target.isAlive() || !user.isAlive()) {
                                return;
                            }
                            if (world instanceof ServerLevel sl) {
                                sl.sendParticles((SimpleParticleType) TheDeepVoidModParticleTypes.BITE.get(),
                                        target.getX(), target.getY() + 1.0, target.getZ(), 1, 0.0, 0.0, 0.0, 0.0);
                            }
                            TheDeepVoidMod.queueServerWork(12, () -> {
                                if (!target.isAlive() || !user.isAlive()) {
                                    return;
                                }
                                double baseAtk = 1.0;
                                AttributeInstance atkAttr = user.getAttribute(Attributes.ATTACK_DAMAGE);
                                if (atkAttr != null) {
                                    baseAtk = atkAttr.getValue();
                                }
                                target.hurt(
                                        new DamageSource(world.registryAccess().registryOrThrow(Registries.DAMAGE_TYPE).getHolderOrThrow(voidEnergyKey), user),
                                        (float) (baseAtk * (1.0 + cachedValue))
                                );
                                if (world instanceof Level level) {
                                    SoundEvent bite = ForgeRegistries.SOUND_EVENTS.getValue(new ResourceLocation("entity.phantom.bite"));
                                    if (bite != null) {
                                        float pitch = (float) Mth.nextDouble(level.getRandom(), 0.95, 1.05);
                                        level.playSound(null, target.blockPosition(), bite, SoundSource.HOSTILE, 1.0F, pitch);
                                    }
                                }
                                if (user.getHealth() > 0.0F) {
                                    user.heal(DeepVoidConfigConfiguration.SOULREAPERLIFESTEAL.get().floatValue());
                                }
                            });
                        });
                    }
                }
            } else {
                if (tag.getDouble("soul") < 4.0 && user instanceof Player player) {
                    player.getCooldowns().addCooldown(itemstack.getItem(), 80);
                }
                SoulSeekerSlashEffectProcedure.execute(world, x, y, z, user);
                double baseAtk = 1.0;
                AttributeInstance atkAttr = user.getAttribute(Attributes.ATTACK_DAMAGE);
                if (atkAttr != null) {
                    baseAtk = atkAttr.getValue();
                }
                for (LivingEntity target : targets) {
                    target.hurt(
                            new DamageSource(world.registryAccess().registryOrThrow(Registries.DAMAGE_TYPE).getHolderOrThrow(voidEnergyKey), user),
                            (float) (baseAtk * 1.2)
                    );
                    if (tag.getDouble("soul") < 10.0) {
                        tag.putDouble("soul", tag.getDouble("soul") + 1.0);
                    }
                    if (world instanceof ServerLevel sl) {
                        sl.sendParticles(
                                ParticleTypes.SCULK_SOUL,
                                target.getX(), target.getY() + 1.0, target.getZ(),
                                Mth.nextInt(sl.getRandom(), 1, 3),
                                0.0, 0.3, 0.0, 0.1
                        );
                    }
                }
            }
        }
    }
}
