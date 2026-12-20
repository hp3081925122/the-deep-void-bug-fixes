package com.hp.thedeepvoidbugfix.mixin.procedure.perf;

import com.hp.thedeepvoidbugfix.config.TdvBugFixConfig;
import com.hp.thedeepvoidbugfix.helper.TdvBugFixHelper;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.sombrius.thedeepvoid.entity.RideableEyekinEntity;
import net.sombrius.thedeepvoid.entity.RideableFlyingEyekinEntity;
import net.sombrius.thedeepvoid.init.TheDeepVoidModEntities;
import net.sombrius.thedeepvoid.init.TheDeepVoidModMobEffects;
import net.sombrius.thedeepvoid.procedures.EyekinSaddleRightclickedProcedure;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.List;
import java.util.UUID;

/**
 * 修复 EyekinSaddleRightclickedProcedure 的 8 次 1000 格全图扫描、抢夺他人坐骑与坐骑死亡后鞍具永久锁死（MCR-32/MCR-16）。
 */
@Mixin(EyekinSaddleRightclickedProcedure.class)
public abstract class EyekinSaddleOptimizeMixin {

    @Unique
    private static final String TDV_TAG_EYEKIN_UUID = "tdvbugfix_eyekin_uuid";

    @Inject(method = "execute", at = @At("HEAD"), cancellable = true, remap = false)
    private static void tdvbugfix$optimizeEyekinSaddle(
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
        if (!(world instanceof ServerLevel serverLevel) || !(entity instanceof Player player) || itemstack == null || itemstack.isEmpty()) {
            return;
        }
        if (player.getCooldowns().isOnCooldown(itemstack.getItem())) {
            return;
        }

        String flag = TdvBugFixHelper.has1996Content() ? "eyekinSummoned" : "deep_void:eyekinSummoned";
        boolean summoned = itemstack.hasTag() && itemstack.getTag().getBoolean(flag);
        if (!summoned) {
            if (player.hasEffect(TheDeepVoidModMobEffects.WEAVER_CURSE.get())) {
                return;
            }
            Entity spawned = TheDeepVoidModEntities.RIDEABLE_EYEKIN.get().spawn(
                    serverLevel,
                    BlockPos.containing(x, y, z),
                    MobSpawnType.MOB_SUMMONED
            );
            if (spawned == null || !spawned.isAddedToWorld()) {
                return;
            }
            spawned.setYRot(serverLevel.getRandom().nextFloat() * 360.0F);
            // 直接驯服新生成的实体实例，避免扫描周围抢夺他人坐骑
            if (spawned instanceof TamableAnimal tamable) {
                tamable.tame(player);
            }
            CompoundTag tag = itemstack.getOrCreateTag();
            tag.putBoolean(flag, true);
            tag.putUUID(TDV_TAG_EYEKIN_UUID, spawned.getUUID());
            player.getCooldowns().addCooldown(itemstack.getItem(), 200);
            return;
        }

        // 召回流程：优先通过 UUID O(1) 定位已召唤坐骑，消除 8 次 1000x1000x1000 扫描
        Entity ownedMount = null;
        CompoundTag tag = itemstack.getTag();
        if (tag != null && tag.hasUUID(TDV_TAG_EYEKIN_UUID)) {
            UUID savedId = tag.getUUID(TDV_TAG_EYEKIN_UUID);
            Entity found = serverLevel.getEntity(savedId);
            if (tdvbugfix$isOwnedMount(found, player)) {
                ownedMount = found;
            }
        }

        // 若坐骑在起降变身中更换了 UUID 或旧存档鞍具无 UUID，则降级为单次合理范围（128 格半径）精准子类查找
        if (ownedMount == null) {
            Vec3 center = new Vec3(x, y, z);
            AABB searchBox = new AABB(center, center).inflate(128.0);
            ownedMount = tdvbugfix$findNearestOwned(
                    serverLevel.getEntitiesOfClass(RideableEyekinEntity.class, searchBox, e -> e.isAlive() && e.isOwnedBy(player)),
                    center
            );
            if (ownedMount == null) {
                ownedMount = tdvbugfix$findNearestOwned(
                        serverLevel.getEntitiesOfClass(RideableFlyingEyekinEntity.class, searchBox, e -> e.isAlive() && e.isOwnedBy(player)),
                        center
                );
            }
        }

        if (ownedMount != null && !ownedMount.isRemoved()) {
            ownedMount.discard();
        }
        // 无论坐骑已召回还是早已死亡/丢失，都重置召唤标记防止鞍具永久报废
        CompoundTag outTag = itemstack.getOrCreateTag();
        outTag.putBoolean(flag, false);
        outTag.remove(TDV_TAG_EYEKIN_UUID);
        player.getCooldowns().addCooldown(itemstack.getItem(), 20);
    }

    @Unique
    private static boolean tdvbugfix$isOwnedMount(Entity entity, LivingEntity owner) {
        if (entity == null || !entity.isAlive() || entity.isRemoved()) {
            return false;
        }
        return (entity instanceof RideableEyekinEntity || entity instanceof RideableFlyingEyekinEntity)
                && entity instanceof TamableAnimal tamable
                && tamable.isOwnedBy(owner);
    }

    @Unique
    private static <T extends Entity> T tdvbugfix$findNearestOwned(List<T> list, Vec3 center) {
        T best = null;
        double bestDistSq = Double.MAX_VALUE;
        for (T entity : list) {
            double distSq = entity.distanceToSqr(center);
            if (distSq < bestDistSq) {
                bestDistSq = distSq;
                best = entity;
            }
        }
        return best;
    }
}
