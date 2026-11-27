package com.hp.thedeepvoidbugfix.mixin.procedure.combat;

import com.hp.thedeepvoidbugfix.config.TdvBugFixConfig;
import com.hp.thedeepvoidbugfix.helper.TdvBugFixHelper;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ShieldItem;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.eventbus.api.Event;
import net.minecraftforge.registries.ForgeRegistries;
import net.sombrius.thedeepvoid.entity.GiantShadowHandEntity;
import net.sombrius.thedeepvoid.entity.LastingShadowHandEntity;
import net.sombrius.thedeepvoid.entity.ShadowHandEntity;
import net.sombrius.thedeepvoid.entity.SoulOrbEntity;
import net.sombrius.thedeepvoid.entity.WeaverOfSoulsBossEntity;
import net.sombrius.thedeepvoid.init.TheDeepVoidModMobEffects;
import net.sombrius.thedeepvoid.procedures.LightAttackedProcedure;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import javax.annotation.Nullable;
import java.util.Comparator;
import java.util.List;

/**
 * 修复灵魂织者 Boss 战灵魂球受击误删软锁（GitHub #21）：
 * 1. 放行无敌穿透伤害、忽略已取消事件与盾牌成功格挡；
 * 2. 将 8×8×8 范围误删全部 SoulOrbEntity 精准收窄为仅销毁当前骑乘/附着于受击玩家自身的那颗灵魂球。
 */
@Mixin(LightAttackedProcedure.class)
public abstract class LightAttackedSoulOrbFixMixin {

    @Inject(
            method = "execute(Lnet/minecraftforge/eventbus/api/Event;Lnet/minecraft/world/level/LevelAccessor;DDDLnet/minecraft/world/entity/Entity;Lnet/minecraft/world/entity/Entity;D)V",
            at = @At("HEAD"),
            cancellable = true,
            remap = false
    )
    private static void tdvbugfix$fixLightAttacked(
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
        DamageSource source = event instanceof LivingAttackEvent lae ? lae.getSource() : null;
        if (source != null && source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
            return;
        }

        if (entity.getType().is(TagKey.create(Registries.ENTITY_TYPE, new ResourceLocation("the_deep_void:invulnerable")))) {
            if (event != null && event.isCancelable()) {
                event.setCanceled(true);
            }
            return;
        }

        if (entity instanceof SoulOrbEntity) {
            if (sourceentity instanceof Player player) {
                if (event != null && event.isCancelable()) {
                    event.setCanceled(true);
                }
                if (!player.level().isClientSide()) {
                    player.displayClientMessage(Component.literal("\u00a7b\u00a7l\u00a7kSOUL \u00a7b\u00a7lTake me. \u00a7b\u00a7l\u00a7kSOUL"), true);
                }
            } else {
                if (!entity.level().isClientSide()) {
                    entity.discard();
                }
                world.levelEvent(2001, BlockPos.containing(x, y, z), Block.getId(Blocks.BLUE_ICE.defaultBlockState()));
            }
            return;
        }

        if ((sourceentity instanceof ShadowHandEntity || sourceentity instanceof LastingShadowHandEntity) && entity instanceof Player player) {
            List<WeaverOfSoulsBossEntity> bosses = world.getEntitiesOfClass(
                    WeaverOfSoulsBossEntity.class,
                    AABB.ofSize(new Vec3(x, y, z), 80.0, 80.0, 80.0),
                    Entity::isAlive
            );
            if (!bosses.isEmpty()) {
                bosses.sort(Comparator.comparingDouble(b -> b.distanceToSqr(x, y, z)));
                Mob nearestBoss = bosses.get(0);
                nearestBoss.getNavigation().moveTo(player.getX(), player.getY(), player.getZ(), 1.2);
            }

            ItemStack useItem = player.getUseItem();
            if (useItem.getItem() instanceof ShieldItem) {
                player.getCooldowns().addCooldown(useItem.getItem(), 180);
                TdvBugFixHelper.safeHurtAndBreak(useItem, 4, player);
                tdvbugfix$playShieldBreak(world, x, y, z, 0.9F);
                if (sourceentity instanceof LivingEntity attacker && !attacker.level().isClientSide()) {
                    attacker.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 100, 99, false, false));
                }
            }
        }

        if (sourceentity instanceof GiantShadowHandEntity && entity instanceof Player player && amount > 1.0) {
            ItemStack useItem = player.getUseItem();
            if (useItem.getItem() instanceof ShieldItem) {
                player.getCooldowns().addCooldown(useItem.getItem(), 240);
                TdvBugFixHelper.safeHurtAndBreak(useItem, 25, player);
                tdvbugfix$playShieldBreak(world, x, y, z, 0.8F);
                player.setDeltaMovement(new Vec3(
                        Math.sin(Math.toRadians(player.getYRot() + 180.0F)) * -1.2,
                        0.5,
                        Math.cos(Math.toRadians(player.getYRot())) * -1.2
                ));
                if (sourceentity instanceof LivingEntity attacker && !attacker.level().isClientSide()) {
                    attacker.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 180, 99, false, false));
                }
            } else if (!player.level().isClientSide()) {
                player.addEffect(new MobEffectInstance(TheDeepVoidModMobEffects.HEAVY.get(), 140, 0));
            }
        }

        // 仅当玩家未成功举盾格挡且确实携带灵魂球时，销毁其自身携带的灵魂球
        if (entity instanceof Player player) {
            boolean blockedByShield = source != null && player.isDamageSourceBlocked(source);
            if (blockedByShield) {
                return;
            }
            String playerName = player.getDisplayName().getString();
            Vec3 center = player.position();
            List<SoulOrbEntity> orbs = world.getEntitiesOfClass(
                    SoulOrbEntity.class,
                    new AABB(center, center).inflate(4.0),
                    orb -> orb.isAlive() && tdvbugfix$isOrbCarriedByPlayer(orb, player, playerName)
            );
            for (SoulOrbEntity orb : orbs) {
                world.levelEvent(2001, BlockPos.containing(orb.getX(), orb.getY(), orb.getZ()), Block.getId(Blocks.BLUE_ICE.defaultBlockState()));
                if (!orb.level().isClientSide()) {
                    orb.discard();
                }
            }
        }
    }

    @Unique
    private static boolean tdvbugfix$isOrbCarriedByPlayer(SoulOrbEntity orb, Player player, String playerName) {
        if (orb.getVehicle() == player) {
            return true;
        }
        return orb.getPersistentData().getBoolean("deep_void:pickedUp")
                && orb.getPersistentData().getString("deep_void:owner").equals(playerName)
                && orb.distanceToSqr(player) <= 9.0;
    }

    @Unique
    private static void tdvbugfix$playShieldBreak(LevelAccessor world, double x, double y, double z, float pitch) {
        if (world instanceof Level level) {
            SoundEvent sound = ForgeRegistries.SOUND_EVENTS.getValue(new ResourceLocation("item.shield.break"));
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
