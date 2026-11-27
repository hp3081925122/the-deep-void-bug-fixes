package com.hp.thedeepvoidbugfix.mixin.procedure.perf;

import com.hp.thedeepvoidbugfix.config.TdvBugFixConfig;
import net.minecraft.core.BlockPos;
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
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.registries.ForgeRegistries;
import net.sombrius.thedeepvoid.entity.BeholderEntity;
import net.sombrius.thedeepvoid.entity.EverhungerEntity;
import net.sombrius.thedeepvoid.init.TheDeepVoidModItems;
import net.sombrius.thedeepvoid.procedures.BeholderOnEntityTickUpdateProcedure;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.List;

/**
 * 修复 BeholderOnEntityTickUpdateProcedure 每 tick 最多 8 次 400 格 EverhungerEntity 扫描排序与高频发光药水刷新（MCR-32/MCR-27）。
 */
@Mixin(BeholderOnEntityTickUpdateProcedure.class)
public abstract class BeholderTickOptimizeMixin {

    @Unique
    private static final ResourceLocation TDV_EVERHUNGER_SCREAM_ID = new ResourceLocation("the_deep_void", "everhunger_scream");

    @Inject(method = "execute", at = @At("HEAD"), cancellable = true, remap = false)
    private static void tdvbugfix$optimizeBeholderTick(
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
        if (!(world instanceof ServerLevel serverLevel) || !(entity instanceof Mob mob) || !mob.isAlive()) {
            return;
        }

        int callCooldown = 0;
        if (entity instanceof BeholderEntity beholder) {
            callCooldown = beholder.getEntityData().get(BeholderEntity.DATA_call);
        }

        LivingEntity target = mob.getTarget();
        if (target instanceof Player targetPlayer
                && !targetPlayer.isShiftKeyDown()
                && !targetPlayer.hasEffect(MobEffects.INVISIBILITY)) {
            Player nearestPlayer = serverLevel.getNearestPlayer(x, y, z, 7.5, false);
            if (nearestPlayer != null
                    && nearestPlayer.getItemBySlot(EquipmentSlot.CHEST).getItem() != TheDeepVoidModItems.BLOODY_RIB_CAGE_CHESTPLATE.get()) {
                // 降低发光刷新频率避免每 tick 触发药水事件风暴
                MobEffectInstance glowing = mob.getEffect(MobEffects.GLOWING);
                if (glowing == null || glowing.getDuration() < 10) {
                    mob.addEffect(new MobEffectInstance(MobEffects.GLOWING, 25, 0, false, false));
                }

                // 仅在呼叫冷却归零且每 10 tick 采样一次时，单次线性查找 100 格半径内最近的 EverhungerEntity
                if (callCooldown <= 0 && entity.tickCount % 10 == 0) {
                    Vec3 center = new Vec3(x, y, z);
                    List<EverhungerEntity> everhungers = serverLevel.getEntitiesOfClass(
                            EverhungerEntity.class,
                            new AABB(center, center).inflate(100.0),
                            Entity::isAlive
                    );
                    EverhungerEntity nearest = null;
                    double bestDistSq = Double.MAX_VALUE;
                    for (EverhungerEntity candidate : everhungers) {
                        double dSq = candidate.distanceToSqr(center);
                        if (dSq < bestDistSq) {
                            bestDistSq = dSq;
                            nearest = candidate;
                        }
                    }

                    if (nearest != null) {
                        if (entity instanceof BeholderEntity beholder) {
                            callCooldown = 480;
                            beholder.getEntityData().set(BeholderEntity.DATA_call, callCooldown);
                        }
                        nearest.setTarget(targetPlayer);
                        nearest.getNavigation().moveTo(targetPlayer.getX(), targetPlayer.getY(), targetPlayer.getZ(), 1.2);
                        SoundEvent scream = ForgeRegistries.SOUND_EVENTS.getValue(TDV_EVERHUNGER_SCREAM_ID);
                        if (scream != null) {
                            BlockPos screamPos = nearest.blockPosition();
                            serverLevel.playSound(null, screamPos, scream, SoundSource.HOSTILE, 10.0F, 1.1F);
                            serverLevel.playSound(null, screamPos, scream, SoundSource.HOSTILE, 10.0F, 0.9F);
                        }
                        nearest.getPersistentData().putBoolean("deep_void_alert", true);
                    }
                }
            }
        }

        if (callCooldown > 0 && entity instanceof BeholderEntity beholder) {
            beholder.getEntityData().set(BeholderEntity.DATA_call, callCooldown - 1);
        }
    }
}
