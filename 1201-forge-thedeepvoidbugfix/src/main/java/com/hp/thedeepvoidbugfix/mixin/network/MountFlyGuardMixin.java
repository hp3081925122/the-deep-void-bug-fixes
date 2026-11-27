package com.hp.thedeepvoidbugfix.mixin.network;

import com.hp.thedeepvoidbugfix.config.TdvBugFixConfig;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.level.LevelAccessor;
import net.sombrius.thedeepvoid.entity.RideableEyekinEntity;
import net.sombrius.thedeepvoid.entity.RideableFlyingEyekinEntity;
import net.sombrius.thedeepvoid.init.TheDeepVoidModEntities;
import net.sombrius.thedeepvoid.network.TheDeepVoidModVariables;
import net.sombrius.thedeepvoid.procedures.MountFlyOnKeyPressedProcedure;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 修复 MCR-05 与 MCR-16：加固 MountFlyOnKeyPressedProcedure，
 * 仅服务端执行，补齐起飞与降落双向冷却、!vehicle.isRemoved() 幂等锁与驯服归属校验，
 * 直接对新生成的坐骑实体驯服并骑乘，彻底堵住同 tick 连发复制坐骑与强抢他人飞天眼魔漏洞。
 */
@Mixin(value = MountFlyOnKeyPressedProcedure.class, remap = false)
public abstract class MountFlyGuardMixin {

    @Inject(method = "execute", at = @At("HEAD"), cancellable = true)
    private static void tdvbugfix$safeToggleMountFlight(
            LevelAccessor world,
            double x,
            double y,
            double z,
            Entity entity,
            CallbackInfo ci) {
        if (!TdvBugFixConfig.isContainerAndPacketFixesEnabled()) {
            return;
        }
        ci.cancel();
        if (!(world instanceof ServerLevel serverLevel) || !(entity instanceof ServerPlayer player)) {
            return;
        }
        if (!player.isAlive() || player.isSpectator() || !player.isPassenger()) {
            return;
        }
        Entity vehicle = player.getVehicle();
        if (vehicle == null || vehicle.isRemoved() || !vehicle.isAlive()) {
            return;
        }

        EntityType<?> targetType;
        if (vehicle instanceof RideableEyekinEntity) {
            targetType = TheDeepVoidModEntities.RIDEABLE_FLYING_EYEKIN.get();
        } else if (vehicle instanceof RideableFlyingEyekinEntity) {
            targetType = TheDeepVoidModEntities.RIDEABLE_EYEKIN.get();
        } else {
            return;
        }

        // 归属校验：禁止抢夺或变形他人已驯服的坐骑
        if (vehicle instanceof TamableAnimal tamable && tamable.isTame() && !tamable.isOwnedBy(player)) {
            return;
        }

        TheDeepVoidModVariables.PlayerVariables vars = player.getCapability(TheDeepVoidModVariables.PLAYER_VARIABLES_CAPABILITY, null).orElse(null);
        if (vars == null || vars.eyekinCooldown > 0.0) {
            return;
        }

        vars.eyekinCooldown = 40.0;
        vars.syncPlayerVariables(player);

        double vx = vehicle.getX();
        double vy = vehicle.getY();
        double vz = vehicle.getZ();
        float yaw = vehicle.getYRot();
        float oldHealth = vehicle instanceof LivingEntity living ? living.getHealth() : -1.0F;
        var customName = vehicle.getCustomName();
        boolean customNameVisible = vehicle.isCustomNameVisible();

        // 先下马并立即 discard，保证同 tick 重复网络包无法通过 isPassenger/isRemoved 校验
        player.stopRiding();
        vehicle.discard();

        Entity spawned = targetType.spawn(serverLevel, BlockPos.containing(vx, vy, vz), MobSpawnType.MOB_SUMMONED);
        if (spawned != null) {
            spawned.moveTo(vx, vy, vz, yaw, spawned.getXRot());
            if (customName != null) {
                spawned.setCustomName(customName);
                spawned.setCustomNameVisible(customNameVisible);
            }
            if (spawned instanceof LivingEntity spawnedLiving && oldHealth > 0.0F) {
                spawnedLiving.setHealth(Math.min(oldHealth, spawnedLiving.getMaxHealth()));
            }
            if (spawned instanceof TamableAnimal spawnedTamable) {
                spawnedTamable.tame(player);
            }
            player.startRiding(spawned, true);
        }
    }
}
