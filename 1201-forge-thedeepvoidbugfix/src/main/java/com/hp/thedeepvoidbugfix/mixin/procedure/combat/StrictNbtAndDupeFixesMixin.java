package com.hp.thedeepvoidbugfix.mixin.procedure.combat;

import com.hp.thedeepvoidbugfix.config.TdvBugFixConfig;
import com.hp.thedeepvoidbugfix.helper.TdvBugFixHelper;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.tags.TagKey;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.eventbus.api.Event;
import net.minecraftforge.items.ItemHandlerHelper;
import net.minecraftforge.registries.ForgeRegistries;
import net.sombrius.thedeepvoid.configuration.DeepVoidConfigConfiguration;
import net.sombrius.thedeepvoid.entity.GaolerEntity;
import net.sombrius.thedeepvoid.entity.LightEntity;
import net.sombrius.thedeepvoid.entity.ManiacEntity;
import net.sombrius.thedeepvoid.entity.PrisonGuardEntity;
import net.sombrius.thedeepvoid.entity.ShadeArrowEntity;
import net.sombrius.thedeepvoid.init.TheDeepVoidModEntities;
import net.sombrius.thedeepvoid.init.TheDeepVoidModItems;
import net.sombrius.thedeepvoid.init.TheDeepVoidModMobEffects;
import net.sombrius.thedeepvoid.procedures.BismuthBottleRightClickedProcedure;
import net.sombrius.thedeepvoid.procedures.BismuthJarRightClickedProcedure;
import net.sombrius.thedeepvoid.procedures.BismuthVialRightclickedProcedure;
import net.sombrius.thedeepvoid.procedures.BloodEffigyDoubleExperienceProcedure;
import net.sombrius.thedeepvoid.procedures.BloodEffigyPlayerHurtProcedure;
import net.sombrius.thedeepvoid.procedures.EndlessQuiverItemInInventoryTickProcedure;
import net.sombrius.thedeepvoid.procedures.IncenseBurnerRightclickedProcedure;
import net.sombrius.thedeepvoid.procedures.PlagueDoctorGloveLivingEntityIsHitWithToolProcedure;
import net.sombrius.thedeepvoid.procedures.ShadestormUsedProcedure;
import net.sombrius.thedeepvoid.procedures.ShankLivingEntityIsHitWithToolProcedure;
import net.sombrius.thedeepvoid.procedures.VoidDaggerToolInHandTickProcedure;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import javax.annotation.Nullable;

/**
 * 修复 MCR-24 严格 NBT 比对刷物/失效问题与铋制经验容器按等级无限刷经验漏洞：
 * 涵盖 EndlessQuiver、PlagueDoctorGlove、Shadestorm、Shank、VoidDagger、
 * IncenseBurner、BloodEffigy（双倍经验与受击）、BismuthVial、BismuthBottle 与 BismuthJar。
 */
public final class StrictNbtAndDupeFixesMixin {

    private StrictNbtAndDupeFixesMixin() {
    }

    @Mixin(EndlessQuiverItemInInventoryTickProcedure.class)
    public static abstract class EndlessQuiverTickMixin {

        @Inject(
                method = "execute(Lnet/minecraft/world/entity/Entity;)V",
                at = @At("HEAD"),
                cancellable = true,
                remap = false
        )
        private static void tdvbugfix$fixEndlessQuiver(Entity entity, CallbackInfo ci) {
            if (!TdvBugFixConfig.isContainerAndPacketFixesEnabled()) {
                return;
            }
            ci.cancel();
            if (!(entity instanceof Player player) || player.level().isClientSide()) {
                return;
            }
            // 忽略 NBT 检测箭矢，堵死改名/附魔/带标签箭引发的 20 箭/秒无限刷箭
            if (!TdvBugFixHelper.hasItemIgnoreNbt(player, Items.ARROW)) {
                ItemHandlerHelper.giveItemToPlayer(player, new ItemStack(Items.ARROW, 1));
            }
        }
    }

    @Mixin(PlagueDoctorGloveLivingEntityIsHitWithToolProcedure.class)
    public static abstract class PlagueDoctorGloveHitMixin {

        @Inject(
                method = "execute(Lnet/minecraft/world/level/LevelAccessor;Lnet/minecraft/world/entity/Entity;Lnet/minecraft/world/entity/Entity;)V",
                at = @At("HEAD"),
                cancellable = true,
                remap = false
        )
        private static void tdvbugfix$fixPlagueDoctorGlove(LevelAccessor world, Entity victimEntity, Entity attackerEntity, CallbackInfo ci) {
            if (!TdvBugFixConfig.isContainerAndPacketFixesEnabled()) {
                return;
            }
            ci.cancel();
            if (world == null || world.isClientSide() || !(victimEntity instanceof LivingEntity victim) || !(attackerEntity instanceof Player player)) {
                return;
            }
            boolean creative = player.isCreative();

            tdvbugfix$tryNeedle(player, victim, TheDeepVoidModItems.GLOWING_NEEDLE.get(), MobEffects.GLOWING, 1800, creative);
            tdvbugfix$tryNeedle(player, victim, TheDeepVoidModItems.ROT_NEEDLE.get(), TheDeepVoidModMobEffects.ROT.get(), 200, creative);
            tdvbugfix$tryNeedle(player, victim, TheDeepVoidModItems.HEXED_NEEDLE.get(), TheDeepVoidModMobEffects.HEXED.get(), 600, creative);
            tdvbugfix$tryNeedle(player, victim, TheDeepVoidModItems.POISON_NEEDLE.get(), MobEffects.POISON, 200, creative);
            tdvbugfix$tryNeedle(player, victim, TheDeepVoidModItems.WITHER_NEEDLE.get(), MobEffects.WITHER, 200, creative);
            tdvbugfix$tryNeedle(player, victim, TheDeepVoidModItems.INSTANT_DAMAGE_NEEDLE.get(), MobEffects.HARM, 5, creative);
            tdvbugfix$tryNeedle(player, victim, TheDeepVoidModItems.WEAKNESS_NEEDLE.get(), MobEffects.WEAKNESS, 400, creative);
            tdvbugfix$tryNeedle(player, victim, TheDeepVoidModItems.SLOWNESS_NEEDLE.get(), MobEffects.MOVEMENT_SLOWDOWN, 1200, creative);
        }

        @Unique
        private static void tdvbugfix$tryNeedle(
                Player attacker,
                LivingEntity victim,
                Item needleItem,
                net.minecraft.world.effect.MobEffect effect,
                int duration,
                boolean creative) {
            if (!TdvBugFixHelper.hasItemIgnoreNbt(attacker, needleItem)) {
                return;
            }
            if (creative || TdvBugFixHelper.consumeItemIgnoreNbt(attacker, needleItem, 1)) {
                victim.addEffect(new MobEffectInstance(effect, duration, 0));
            }
        }
    }

    @Mixin(ShadestormUsedProcedure.class)
    public static abstract class ShadestormUsedMixin {

        @Inject(
                method = "execute(Lnet/minecraft/world/level/LevelAccessor;Lnet/minecraft/world/entity/Entity;Lnet/minecraft/world/item/ItemStack;)V",
                at = @At("HEAD"),
                cancellable = true,
                remap = false
        )
        private static void tdvbugfix$fixShadestorm(LevelAccessor world, Entity entity, ItemStack itemstack, CallbackInfo ci) {
            if (!TdvBugFixConfig.isCombatEffectsAndProceduresEnabled()) {
                return;
            }
            ci.cancel();
            if (world == null || !(entity instanceof LivingEntity user)) {
                return;
            }
            var tag = itemstack.getOrCreateTag();
            boolean usingThis = user.getUseItem().is(itemstack.getItem())
                    && (user.getMainHandItem().is(itemstack.getItem()) || user.getOffhandItem().is(itemstack.getItem()));
            if (!usingThis) {
                if (tag.getDouble("state") == 1.0) {
                    tag.putDouble("state", 0.0);
                }
                return;
            }
            if (tag.getDouble("state") == 0.0) {
                tag.putDouble("state", 1.0);
            }
            boolean hasAmmo = user instanceof Player p && (p.isCreative() || TdvBugFixHelper.hasItemIgnoreNbt(p, Items.ARROW));
            if (!hasAmmo) {
                return;
            }
            if (tag.getDouble("cooldown") >= 2.0) {
                tag.putDouble("cooldown", 0.0);
                Level level = user.level();
                if (!level.isClientSide()) {
                    int pierce = EnchantmentHelper.getItemEnchantmentLevel(Enchantments.PIERCING, itemstack);
                    ShadeArrowEntity arrow = new ShadeArrowEntity(TheDeepVoidModEntities.SHADE_ARROW.get(), level);
                    arrow.setOwner(user);
                    arrow.setBaseDamage(DeepVoidConfigConfiguration.SHADESTORMSHADEARROW.get());
                    arrow.setKnockback(0);
                    arrow.setSilent(true);
                    arrow.setPierceLevel((byte) (pierce > 0 ? pierce + 1 : 1));
                    arrow.setPos(user.getX(), user.getEyeY() - 0.1, user.getZ());
                    arrow.shoot(user.getLookAngle().x, user.getLookAngle().y, user.getLookAngle().z, 1.6F, 5.0F);
                    level.addFreshEntity(arrow);
                }
                if (world instanceof Level lv) {
                    SoundEvent sound = ForgeRegistries.SOUND_EVENTS.getValue(new ResourceLocation("entity.arrow.shoot"));
                    if (sound != null) {
                        if (!lv.isClientSide()) {
                            lv.playSound(null, BlockPos.containing(user.getX(), user.getY(), user.getZ()), sound, SoundSource.PLAYERS, 1.0F, 1.4F);
                        } else {
                            lv.playLocalSound(user.getX(), user.getY(), user.getZ(), sound, SoundSource.PLAYERS, 1.0F, 1.4F, false);
                        }
                    }
                }
            } else {
                tag.putDouble("cooldown", tag.getDouble("cooldown") + 1.0);
            }
        }
    }

    @Mixin(ShankLivingEntityIsHitWithToolProcedure.class)
    public static abstract class ShankHitMixin {

        @Inject(
                method = "execute(Lnet/minecraft/world/level/LevelAccessor;DDDLnet/minecraft/world/entity/Entity;Lnet/minecraft/world/entity/Entity;Lnet/minecraft/world/item/ItemStack;)V",
                at = @At("HEAD"),
                cancellable = true,
                remap = false
        )
        private static void tdvbugfix$fixShankSteal(
                LevelAccessor world,
                double x,
                double y,
                double z,
                Entity victim,
                Entity attacker,
                ItemStack itemstack,
                CallbackInfo ci) {
            if (!TdvBugFixConfig.isContainerAndPacketFixesEnabled()) {
                return;
            }
            ci.cancel();
            if (world == null || world.isClientSide() || victim == null || !(attacker instanceof Player)) {
                return;
            }
            Item coinItem = TheDeepVoidModItems.DARK_STEEL_COIN.get();
            int stolen = 0;
            if (victim instanceof Player victimPlayer) {
                int owned = TdvBugFixHelper.countItemIgnoreNbt(victimPlayer, coinItem);
                if (owned <= 0) {
                    return;
                }
                int maxSteal = Math.min(16, owned);
                int roll = Mth.nextInt(victimPlayer.getRandom(), 0, maxSteal);
                if (roll > 0 && TdvBugFixHelper.consumeItemIgnoreNbt(victimPlayer, coinItem, roll)) {
                    stolen = roll;
                }
            } else if (TdvBugFixHelper.has1996Content()
                    ? ((Player) attacker).getAttackStrengthScale(0.0F) >= 0.848
                        && victim.getType().is(TagKey.create(Registries.ENTITY_TYPE, new ResourceLocation("the_deep_void:drops_coins_from_shank")))
                    : victim instanceof PrisonGuardEntity || victim instanceof GaolerEntity || victim instanceof ManiacEntity) {
                stolen = Mth.nextInt(world.getRandom(), 0, 2);
            }

            itemstack.getOrCreateTag().putDouble("coin", stolen);
            if (stolen > 0 && world instanceof ServerLevel serverLevel) {
                for (int i = 0; i < stolen; i++) {
                    ItemEntity drop = new ItemEntity(serverLevel, x, y, z, new ItemStack(coinItem));
                    drop.setPickUpDelay(10);
                    drop.setDeltaMovement(new Vec3(
                            Mth.nextDouble(serverLevel.getRandom(), -0.1, 0.1),
                            0.1,
                            Mth.nextDouble(serverLevel.getRandom(), -0.1, 0.1)
                    ));
                    serverLevel.addFreshEntity(drop);
                }
                SoundEvent sound = ForgeRegistries.SOUND_EVENTS.getValue(new ResourceLocation("the_deep_void:shank_steal_coins"));
                if (sound != null) {
                    float pitch = (float) Mth.nextDouble(serverLevel.getRandom(), 1.0, 1.06);
                    serverLevel.playSound(null, BlockPos.containing(x, y, z), sound, SoundSource.PLAYERS, 0.7F, pitch);
                }
            }
        }
    }

    @Mixin(VoidDaggerToolInHandTickProcedure.class)
    public static abstract class VoidDaggerHandTickMixin {

        @Inject(
                method = "execute(Lnet/minecraft/world/entity/Entity;)V",
                at = @At("HEAD"),
                cancellable = true,
                remap = false
        )
        private static void tdvbugfix$fixVoidDaggerOffhand(Entity entity, CallbackInfo ci) {
            if (!TdvBugFixConfig.isContainerAndPacketFixesEnabled()) {
                return;
            }
            ci.cancel();
            if (!(entity instanceof LivingEntity living) || living.level().isClientSide()) {
                return;
            }
            if (!living.getOffhandItem().isEmpty()) {
                return;
            }
            Item offhandDagger = TheDeepVoidModItems.OFF_HAND_VOID_DAGGER.get();
            if (living instanceof Player player && TdvBugFixHelper.hasItemIgnoreNbt(player, offhandDagger)) {
                return;
            }
            ItemStack spawned = new ItemStack(offhandDagger, 1);
            CompoundTag mainTag = living.getMainHandItem().getTag();
            if (mainTag != null) {
                spawned.setTag(mainTag.copy());
            }
            living.setItemInHand(InteractionHand.OFF_HAND, spawned);
            if (living instanceof Player player) {
                player.getInventory().setChanged();
            }
        }
    }

    @Mixin(IncenseBurnerRightclickedProcedure.class)
    public static abstract class IncenseBurnerRightclickedMixin {

        @Inject(
                method = "execute(Lnet/minecraft/world/level/LevelAccessor;DDDLnet/minecraft/world/entity/Entity;Lnet/minecraft/world/item/ItemStack;)V",
                at = @At("HEAD"),
                cancellable = true,
                remap = false
        )
        private static void tdvbugfix$fixIncenseBurner(LevelAccessor world, double x, double y, double z, Entity entity, ItemStack itemstack, CallbackInfo ci) {
            if (!TdvBugFixConfig.isContainerAndPacketFixesEnabled()) {
                return;
            }
            ci.cancel();
            if (world == null || !(entity instanceof Player player)) {
                return;
            }
            Item voidMatter = TheDeepVoidModItems.VOID_MATTER.get();
            boolean creative = player.isCreative();
            if (!creative && !TdvBugFixHelper.hasItemIgnoreNbt(player, voidMatter)) {
                return;
            }
            player.getCooldowns().addCooldown(itemstack.getItem(), 10);
            if (world.isClientSide()) {
                return;
            }
            if (!creative && !TdvBugFixHelper.consumeItemIgnoreNbt(player, voidMatter, 1)) {
                return;
            }
            if (world instanceof Level level) {
                SoundEvent sound = ForgeRegistries.SOUND_EVENTS.getValue(new ResourceLocation("block.fire.ambient"));
                if (sound != null) {
                    level.playSound(null, BlockPos.containing(x, y, z), sound, SoundSource.PLAYERS, 0.7F, 0.8F);
                }
            }
            Vec3 center = new Vec3(x, y, z);
            for (LightEntity light : world.getEntitiesOfClass(LightEntity.class, new AABB(center, center).inflate(9.0), Entity::isAlive)) {
                if (world instanceof ServerLevel sl) {
                    sl.sendParticles(ParticleTypes.SMOKE, light.getX(), light.getY(), light.getZ(), 8, 0.0, 1.0, 0.0, 0.5);
                }
                light.discard();
            }
        }
    }

    @Mixin(BloodEffigyDoubleExperienceProcedure.class)
    public static abstract class BloodEffigyDoubleXpMixin {

        @Inject(
                method = "execute(Lnet/minecraftforge/eventbus/api/Event;Lnet/minecraft/world/level/LevelAccessor;DDDLnet/minecraft/world/entity/Entity;D)V",
                at = @At("HEAD"),
                cancellable = true,
                remap = false
        )
        private static void tdvbugfix$fixBloodEffigyXp(
                @Nullable Event event,
                LevelAccessor world,
                double x,
                double y,
                double z,
                Entity attacker,
                double droppedXp,
                CallbackInfo ci) {
            if (!TdvBugFixConfig.isCombatEffectsAndProceduresEnabled()) {
                return;
            }
            ci.cancel();
            if (attacker instanceof Player player
                    && world instanceof ServerLevel serverLevel
                    && droppedXp > 0.0
                    && TdvBugFixHelper.hasItemIgnoreNbt(player, TheDeepVoidModItems.BLOOD_EFFIGY.get())) {
                int bonus = (int) (droppedXp * 1.5);
                if (bonus > 0) {
                    serverLevel.addFreshEntity(new ExperienceOrb(serverLevel, x, y, z, bonus));
                }
            }
        }
    }

    @Mixin(BloodEffigyPlayerHurtProcedure.class)
    public static abstract class BloodEffigyPlayerHurtMixin {

        @Inject(
                method = "execute(Lnet/minecraftforge/eventbus/api/Event;Lnet/minecraft/world/level/LevelAccessor;Lnet/minecraft/world/damagesource/DamageSource;Lnet/minecraft/world/entity/Entity;)V",
                at = @At("HEAD"),
                cancellable = true,
                remap = false
        )
        private static void tdvbugfix$fixBloodEffigyHurt(
                @Nullable Event event,
                LevelAccessor world,
                DamageSource damagesource,
                Entity entity,
                CallbackInfo ci) {
            if (!TdvBugFixConfig.isCombatEffectsAndProceduresEnabled()) {
                return;
            }
            ci.cancel();
            if (world == null || damagesource == null || !(entity instanceof Player player)) {
                return;
            }
            if ((event != null && event.isCanceled()) || damagesource.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
                return;
            }
            if (player.isCreative() || player.isSpectator()) {
                return;
            }
            ResourceKey<net.minecraft.world.damagesource.DamageType> effigyKey = ResourceKey.create(
                    Registries.DAMAGE_TYPE, new ResourceLocation("the_deep_void:effigy"));
            if (!damagesource.is(effigyKey) && TdvBugFixHelper.hasItemIgnoreNbt(player, TheDeepVoidModItems.BLOOD_EFFIGY.get())) {
                player.hurt(new DamageSource(world.registryAccess().registryOrThrow(Registries.DAMAGE_TYPE).getHolderOrThrow(effigyKey)), 999.0F);
            }
        }
    }

    @Mixin(BismuthVialRightclickedProcedure.class)
    public static abstract class BismuthVialRightclickedMixin {

        @Inject(
                method = "execute(Lnet/minecraft/world/level/LevelAccessor;Lnet/minecraft/world/entity/Entity;Lnet/minecraft/world/item/ItemStack;)V",
                at = @At("HEAD"),
                cancellable = true,
                remap = false
        )
        private static void tdvbugfix$fixBismuthVial(LevelAccessor world, Entity entity, ItemStack itemstack, CallbackInfo ci) {
            if (!TdvBugFixConfig.isContainerAndPacketFixesEnabled()) {
                return;
            }
            ci.cancel();
            tdvbugfix$handleXpContainer(world, entity, itemstack, 5, 55);
        }

        @Unique
        private static void tdvbugfix$handleXpContainer(LevelAccessor world, Entity entity, ItemStack stack, int maxDisplayLevels, int maxPoints) {
            if (world == null || world.isClientSide() || !(entity instanceof Player player)) {
                return;
            }
            CompoundTag tag = stack.getOrCreateTag();
            int storedPoints = tag.contains("tdv_xp_points")
                    ? Math.max(0, tag.getInt("tdv_xp_points"))
                    : tdvbugfix$xpForLevel((int) Math.min(maxDisplayLevels, Math.max(0.0, tag.getDouble("xp"))));

            if (storedPoints <= 0) {
                int playerXp = tdvbugfix$getPlayerTotalXp(player);
                if (playerXp <= 0) {
                    return;
                }
                int take = Math.min(maxPoints, playerXp);
                player.giveExperiencePoints(-take);
                player.getCooldowns().addCooldown(stack.getItem(), 20);
                tag.putInt("tdv_xp_points", take);
                double display = Math.max(1.0, Math.round((take * (double) maxDisplayLevels / maxPoints) * 10.0) / 10.0);
                tag.putDouble("xp", Math.min(maxDisplayLevels, display));
                tdvbugfix$playXpSound(world, player, "item.bottle.fill_dragonbreath");
            } else {
                player.getCooldowns().addCooldown(stack.getItem(), 20);
                player.giveExperiencePoints(storedPoints);
                tag.putInt("tdv_xp_points", 0);
                tag.putDouble("xp", 0.0);
                tdvbugfix$playXpSound(world, player, "entity.player.levelup");
            }
        }

        @Unique
        private static int tdvbugfix$getPlayerTotalXp(Player player) {
            int base = tdvbugfix$xpForLevel(Math.max(0, player.experienceLevel));
            int progress = Math.round(Mth.clamp(player.experienceProgress, 0.0F, 1.0F) * player.getXpNeededForNextLevel());
            return Math.max(0, base + progress);
        }

        @Unique
        private static int tdvbugfix$xpForLevel(int level) {
            if (level <= 0) {
                return 0;
            }
            if (level <= 16) {
                return level * level + 6 * level;
            }
            if (level <= 31) {
                return (int) Math.round(2.5 * level * level - 40.5 * level + 360.0);
            }
            return (int) Math.round(4.5 * level * level - 162.5 * level + 2220.0);
        }

        @Unique
        private static void tdvbugfix$playXpSound(LevelAccessor world, Player player, String id) {
            if (world instanceof Level level) {
                SoundEvent sound = ForgeRegistries.SOUND_EVENTS.getValue(new ResourceLocation(id));
                if (sound != null) {
                    float pitch = (float) Mth.nextDouble(level.getRandom(), 0.9, 1.1);
                    level.playSound(null, player.blockPosition(), sound, SoundSource.PLAYERS, 0.4F, pitch);
                }
            }
        }
    }

    @Mixin(BismuthBottleRightClickedProcedure.class)
    public static abstract class BismuthBottleRightClickedMixin {

        @Inject(
                method = "execute(Lnet/minecraft/world/level/LevelAccessor;Lnet/minecraft/world/entity/Entity;Lnet/minecraft/world/item/ItemStack;)V",
                at = @At("HEAD"),
                cancellable = true,
                remap = false
        )
        private static void tdvbugfix$fixBismuthBottle(LevelAccessor world, Entity entity, ItemStack itemstack, CallbackInfo ci) {
            if (!TdvBugFixConfig.isContainerAndPacketFixesEnabled()) {
                return;
            }
            ci.cancel();
            tdvbugfix$handleXpContainer(world, entity, itemstack, 15, 315);
        }

        @Unique
        private static void tdvbugfix$handleXpContainer(LevelAccessor world, Entity entity, ItemStack stack, int maxDisplayLevels, int maxPoints) {
            if (world == null || world.isClientSide() || !(entity instanceof Player player)) {
                return;
            }
            CompoundTag tag = stack.getOrCreateTag();
            int storedPoints = tag.contains("tdv_xp_points")
                    ? Math.max(0, tag.getInt("tdv_xp_points"))
                    : tdvbugfix$xpForLevel((int) Math.min(maxDisplayLevels, Math.max(0.0, tag.getDouble("xp"))));

            if (storedPoints <= 0) {
                int playerXp = tdvbugfix$getPlayerTotalXp(player);
                if (playerXp <= 0) {
                    return;
                }
                int take = Math.min(maxPoints, playerXp);
                player.giveExperiencePoints(-take);
                player.getCooldowns().addCooldown(stack.getItem(), 20);
                tag.putInt("tdv_xp_points", take);
                double display = Math.max(1.0, Math.round((take * (double) maxDisplayLevels / maxPoints) * 10.0) / 10.0);
                tag.putDouble("xp", Math.min(maxDisplayLevels, display));
                tdvbugfix$playXpSound(world, player, "item.bottle.fill_dragonbreath");
            } else {
                player.getCooldowns().addCooldown(stack.getItem(), 20);
                player.giveExperiencePoints(storedPoints);
                tag.putInt("tdv_xp_points", 0);
                tag.putDouble("xp", 0.0);
                tdvbugfix$playXpSound(world, player, "entity.player.levelup");
            }
        }

        @Unique
        private static int tdvbugfix$getPlayerTotalXp(Player player) {
            int base = tdvbugfix$xpForLevel(Math.max(0, player.experienceLevel));
            int progress = Math.round(Mth.clamp(player.experienceProgress, 0.0F, 1.0F) * player.getXpNeededForNextLevel());
            return Math.max(0, base + progress);
        }

        @Unique
        private static int tdvbugfix$xpForLevel(int level) {
            if (level <= 0) {
                return 0;
            }
            if (level <= 16) {
                return level * level + 6 * level;
            }
            if (level <= 31) {
                return (int) Math.round(2.5 * level * level - 40.5 * level + 360.0);
            }
            return (int) Math.round(4.5 * level * level - 162.5 * level + 2220.0);
        }

        @Unique
        private static void tdvbugfix$playXpSound(LevelAccessor world, Player player, String id) {
            if (world instanceof Level level) {
                SoundEvent sound = ForgeRegistries.SOUND_EVENTS.getValue(new ResourceLocation(id));
                if (sound != null) {
                    float pitch = (float) Mth.nextDouble(level.getRandom(), 0.9, 1.1);
                    level.playSound(null, player.blockPosition(), sound, SoundSource.PLAYERS, 0.4F, pitch);
                }
            }
        }
    }

    @Mixin(BismuthJarRightClickedProcedure.class)
    public static abstract class BismuthJarRightClickedMixin {

        @Inject(
                method = "execute(Lnet/minecraft/world/level/LevelAccessor;Lnet/minecraft/world/entity/Entity;Lnet/minecraft/world/item/ItemStack;)V",
                at = @At("HEAD"),
                cancellable = true,
                remap = false
        )
        private static void tdvbugfix$fixBismuthJar(LevelAccessor world, Entity entity, ItemStack itemstack, CallbackInfo ci) {
            if (!TdvBugFixConfig.isContainerAndPacketFixesEnabled()) {
                return;
            }
            ci.cancel();
            tdvbugfix$handleXpContainer(world, entity, itemstack, 25, 910);
        }

        @Unique
        private static void tdvbugfix$handleXpContainer(LevelAccessor world, Entity entity, ItemStack stack, int maxDisplayLevels, int maxPoints) {
            if (world == null || world.isClientSide() || !(entity instanceof Player player)) {
                return;
            }
            CompoundTag tag = stack.getOrCreateTag();
            int storedPoints = tag.contains("tdv_xp_points")
                    ? Math.max(0, tag.getInt("tdv_xp_points"))
                    : tdvbugfix$xpForLevel((int) Math.min(maxDisplayLevels, Math.max(0.0, tag.getDouble("xp"))));

            if (storedPoints <= 0) {
                int playerXp = tdvbugfix$getPlayerTotalXp(player);
                if (playerXp <= 0) {
                    return;
                }
                int take = Math.min(maxPoints, playerXp);
                player.giveExperiencePoints(-take);
                player.getCooldowns().addCooldown(stack.getItem(), 20);
                tag.putInt("tdv_xp_points", take);
                double display = Math.max(1.0, Math.round((take * (double) maxDisplayLevels / maxPoints) * 10.0) / 10.0);
                tag.putDouble("xp", Math.min(maxDisplayLevels, display));
                tdvbugfix$playXpSound(world, player, "item.bottle.fill_dragonbreath");
            } else {
                player.getCooldowns().addCooldown(stack.getItem(), 20);
                player.giveExperiencePoints(storedPoints);
                tag.putInt("tdv_xp_points", 0);
                tag.putDouble("xp", 0.0);
                tdvbugfix$playXpSound(world, player, "entity.player.levelup");
            }
        }

        @Unique
        private static int tdvbugfix$getPlayerTotalXp(Player player) {
            int base = tdvbugfix$xpForLevel(Math.max(0, player.experienceLevel));
            int progress = Math.round(Mth.clamp(player.experienceProgress, 0.0F, 1.0F) * player.getXpNeededForNextLevel());
            return Math.max(0, base + progress);
        }

        @Unique
        private static int tdvbugfix$xpForLevel(int level) {
            if (level <= 0) {
                return 0;
            }
            if (level <= 16) {
                return level * level + 6 * level;
            }
            if (level <= 31) {
                return (int) Math.round(2.5 * level * level - 40.5 * level + 360.0);
            }
            return (int) Math.round(4.5 * level * level - 162.5 * level + 2220.0);
        }

        @Unique
        private static void tdvbugfix$playXpSound(LevelAccessor world, Player player, String id) {
            if (world instanceof Level level) {
                SoundEvent sound = ForgeRegistries.SOUND_EVENTS.getValue(new ResourceLocation(id));
                if (sound != null) {
                    float pitch = (float) Mth.nextDouble(level.getRandom(), 0.9, 1.1);
                    level.playSound(null, player.blockPosition(), sound, SoundSource.PLAYERS, 0.4F, pitch);
                }
            }
        }
    }
}
