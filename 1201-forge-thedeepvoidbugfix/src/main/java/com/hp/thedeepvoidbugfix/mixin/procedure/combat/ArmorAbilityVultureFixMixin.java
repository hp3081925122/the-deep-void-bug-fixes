package com.hp.thedeepvoidbugfix.mixin.procedure.combat;

import com.hp.thedeepvoidbugfix.config.TdvBugFixConfig;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.entity.projectile.Arrow;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.registries.ForgeRegistries;
import net.sombrius.thedeepvoid.init.TheDeepVoidModMobEffects;
import net.sombrius.thedeepvoid.network.TheDeepVoidModVariables;
import net.sombrius.thedeepvoid.procedures.ArmorAbilityVultureProcedure;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * 修复秃鹫盔甲技能在周围无其他存活目标时 while(getArrowCount() > 0) 永久死循环冻服，
 * 以及多目标刷可拾取箭矢的问题。
 */
@Mixin(ArmorAbilityVultureProcedure.class)
public abstract class ArmorAbilityVultureFixMixin {

    @Unique
    private static final int TDVBUGFIX_MAX_VULTURE_ARROWS = 64;

    @Inject(
            method = "execute(Lnet/minecraft/world/level/LevelAccessor;DDDLnet/minecraft/world/entity/Entity;)V",
            at = @At("HEAD"),
            cancellable = true,
            remap = false
    )
    private static void tdvbugfix$fixVultureAbility(LevelAccessor world, double x, double y, double z, Entity entity, CallbackInfo ci) {
        if (!TdvBugFixConfig.isCombatEffectsAndProceduresEnabled()) {
            return;
        }
        ci.cancel();
        if (entity == null || world == null) {
            return;
        }

        TheDeepVoidModVariables.PlayerVariables vars = entity
                .getCapability(TheDeepVoidModVariables.PLAYER_VARIABLES_CAPABILITY, null)
                .orElse(new TheDeepVoidModVariables.PlayerVariables());
        if (vars.vultureArmorAbility > 0.0) {
            return;
        }

        if (entity.isShiftKeyDown()) {
            entity.getCapability(TheDeepVoidModVariables.PLAYER_VARIABLES_CAPABILITY, null).ifPresent(v -> {
                v.vultureArmorAbility = 50.0;
                v.syncPlayerVariables(entity);
            });
            boolean hasWeaverCurse = entity instanceof LivingEntity living
                    && living.hasEffect(TheDeepVoidModMobEffects.WEAVER_CURSE.get());
            if (entity.onGround() && !hasWeaverCurse) {
                tdvbugfix$playSound(world, entity.getX(), entity.getY(), entity.getZ(), "the_deep_void:death_vulture_ambient", 1.0F);
                entity.setDeltaMovement(new Vec3(
                        Math.sin(Math.toRadians(entity.getYRot() + 180.0F)) * 1.5,
                        1.25,
                        Math.cos(Math.toRadians(entity.getYRot())) * 1.5
                ));
            }
            return;
        }

        entity.getCapability(TheDeepVoidModVariables.PLAYER_VARIABLES_CAPABILITY, null).ifPresent(v -> {
            v.vultureArmorAbility = 100.0;
            v.syncPlayerVariables(entity);
        });

        if (!(entity instanceof Player player)) {
            return;
        }
        int arrowCount = player.getArrowCount();
        if (arrowCount <= 0) {
            return;
        }

        tdvbugfix$playSound(world, entity.getX(), entity.getY(), entity.getZ(), "the_deep_void:death_vulture_ambient", 1.0F);

        if (world instanceof ServerLevel serverLevel) {
            Vec3 center = new Vec3(x, y, z);
            List<LivingEntity> candidates = serverLevel.getEntitiesOfClass(
                    LivingEntity.class,
                    new AABB(center, center).inflate(17.5),
                    target -> target != entity
                            && target != entity.getVehicle()
                            && !(target instanceof TamableAnimal tamable && tamable.isOwnedBy(player))
                            && target.isAlive()
                            && target.getHealth() > 0.0F
            );
            List<LivingEntity> targets = new ArrayList<>(candidates);
            targets.sort(Comparator.comparingDouble(t -> t.distanceToSqr(center)));

            int remaining = Math.min(arrowCount, TDVBUGFIX_MAX_VULTURE_ARROWS);
            int targetIndex = 0;
            // 有目标时按插箭数上限轮询发射不可拾取箭，每轮递减确保绝不死循环
            while (remaining > 0 && !targets.isEmpty()) {
                LivingEntity target = targets.get(targetIndex % targets.size());
                targetIndex++;
                remaining--;

                AbstractArrow arrow = new Arrow(EntityType.ARROW, serverLevel);
                arrow.setOwner(player);
                arrow.setBaseDamage(3.0);
                arrow.setKnockback(0);
                arrow.setCritArrow(true);
                arrow.pickup = AbstractArrow.Pickup.DISALLOWED;
                arrow.setPos(player.getX(), player.getY() + 1.6, player.getZ());
                arrow.shoot(
                        target.getX() - player.getX(),
                        target.getY() + target.getEyeHeight() - (player.getY() + 1.6),
                        target.getZ() - player.getZ(),
                        3.0F,
                        5.0F
                );
                serverLevel.addFreshEntity(arrow);

                if (targetIndex <= 8) {
                    float pitch = (float) Mth.nextDouble(serverLevel.getRandom(), 0.7, 1.25);
                    tdvbugfix$playSound(serverLevel, player.getX(), player.getY(), player.getZ(), "entity.arrow.shoot", pitch);
                }
            }
            player.setArrowCount(0);
        }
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
