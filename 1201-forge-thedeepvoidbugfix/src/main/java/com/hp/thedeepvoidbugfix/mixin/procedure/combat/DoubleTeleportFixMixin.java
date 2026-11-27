package com.hp.thedeepvoidbugfix.mixin.procedure.combat;

import com.hp.thedeepvoidbugfix.config.TdvBugFixConfig;
import net.minecraft.commands.arguments.EntityAnchorArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.registries.ForgeRegistries;
import net.sombrius.thedeepvoid.init.TheDeepVoidModMobEffects;
import net.sombrius.thedeepvoid.procedures.ArmorAbilitySoulFusedVoidriumArmorProcedure;
import net.sombrius.thedeepvoid.procedures.ArmorAbilityVoidriumArmorProcedure;
import net.sombrius.thedeepvoid.procedures.HandsOfTheAberrationOnEffectActiveTickProcedure;
import net.sombrius.thedeepvoid.procedures.HunterClawsRightclickedProcedure;
import net.sombrius.thedeepvoid.procedures.JudgementRightclickedProcedure;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.Comparator;
import java.util.List;

/**
 * 修复 MCreator 双倍传送（MCR-53）：
 * 1. RedirectTeleportMixin：将 Judgement、Voidrium 套、SoulFusedVoidrium 套与 HandsOfTheAberration
 *    中紧跟 teleportTo 的二次射线/偏移 connection.teleport 重定向为同步服务端落点精确坐标，杜绝双倍穿墙与双倍沉降；
 * 2. HunterClawsRightclickedMixin：彻底重写 2568 行重复二次射线过程，消除 11 处二次射线 NPE 与双倍瞬移。
 */
public final class DoubleTeleportFixMixin {

    private DoubleTeleportFixMixin() {
    }

    @Mixin({
            JudgementRightclickedProcedure.class,
            ArmorAbilityVoidriumArmorProcedure.class,
            ArmorAbilitySoulFusedVoidriumArmorProcedure.class,
            HandsOfTheAberrationOnEffectActiveTickProcedure.class
    })
    public static abstract class RedirectTeleportMixin {

        /**
         * 同步刚刚由 teleportTo 落定的精确服务端坐标，防止重算相对偏移造成二次瞬移。
         */
        @Redirect(
                method = "execute",
                at = @At(value = "INVOKE", target = "Lnet/minecraft/server/network/ServerGamePacketListenerImpl;teleport(DDDFF)V")
        )
        private static void tdvbugfix$syncExactServerPos(
                ServerGamePacketListenerImpl connection,
                double x,
                double y,
                double z,
                float yRot,
                float xRot) {
            if (TdvBugFixConfig.isCombatEffectsAndProceduresEnabled() && connection.player != null) {
                connection.teleport(connection.player.getX(), connection.player.getY(), connection.player.getZ(), yRot, xRot);
            } else {
                connection.teleport(x, y, z, yRot, xRot);
            }
        }
    }

    @Mixin(HunterClawsRightclickedProcedure.class)
    public static abstract class HunterClawsRightclickedMixin {

        @Inject(
                method = "execute(Lnet/minecraft/world/level/LevelAccessor;DDDLnet/minecraft/world/entity/Entity;Lnet/minecraft/world/item/ItemStack;)V",
                at = @At("HEAD"),
                cancellable = true,
                remap = false
        )
        private static void tdvbugfix$fixHunterClawsBlink(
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
            if (world == null || entity == null) {
                return;
            }
            if (entity instanceof Player player) {
                player.getCooldowns().addCooldown(itemstack.getItem(), 160);
            }

            BlockPos aimPos = entity.level().clip(new ClipContext(
                    entity.getEyePosition(1.0F),
                    entity.getEyePosition(1.0F).add(entity.getViewVector(1.0F).scale(5.0)),
                    ClipContext.Block.COLLIDER,
                    ClipContext.Fluid.NONE,
                    entity
            )).getBlockPos();
            Vec3 aimCenter = new Vec3(aimPos.getX(), aimPos.getY(), aimPos.getZ());

            List<LivingEntity> candidates = world.getEntitiesOfClass(
                    LivingEntity.class, AABB.ofSize(aimCenter, 4.0, 4.0, 4.0), t -> t != entity && t.isAlive());
            if (candidates.isEmpty()) {
                return;
            }
            candidates.sort(Comparator.comparingDouble(t -> t.distanceToSqr(aimCenter)));
            LivingEntity target = candidates.get(0);

            if (world instanceof Level level) {
                SoundEvent sound = ForgeRegistries.SOUND_EVENTS.getValue(new ResourceLocation("the_deep_void:fog_appear"));
                if (sound != null) {
                    float pitch = (float) Mth.nextDouble(level.getRandom(), 0.7, 0.8);
                    if (!level.isClientSide()) {
                        level.playSound(null, BlockPos.containing(x, y, z), sound, SoundSource.PLAYERS, 1.0F, pitch);
                    } else {
                        level.playLocalSound(x, y, z, sound, SoundSource.PLAYERS, 1.0F, pitch, false);
                    }
                }
            }

            if (entity instanceof LivingEntity user && !user.level().isClientSide()) {
                user.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 20, 0));
            }
            if (!target.level().isClientSide()) {
                target.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 60, 0));
                target.addEffect(new MobEffectInstance(TheDeepVoidModMobEffects.ROT.get(), 20, 0));
            }

            // 一次性计算目标身后落点，杜绝原版 11 处二次射线 NPE 与双倍瞬移
            BlockPos behindPos = target.level().clip(new ClipContext(
                    target.getEyePosition(1.0F),
                    target.getEyePosition(1.0F).add(target.getViewVector(1.0F).scale(-1.0)),
                    ClipContext.Block.COLLIDER,
                    ClipContext.Fluid.NONE,
                    target
            )).getBlockPos();

            entity.teleportTo(behindPos.getX() + 0.5, target.getY(), behindPos.getZ() + 0.5);
            entity.lookAt(EntityAnchorArgument.Anchor.EYES, new Vec3(target.getX(), target.getY(), target.getZ()));
            if (entity instanceof ServerPlayer sp) {
                sp.connection.teleport(sp.getX(), sp.getY(), sp.getZ(), sp.getYRot(), sp.getXRot());
            }
        }
    }
}
