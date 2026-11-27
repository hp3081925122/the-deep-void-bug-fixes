package com.hp.thedeepvoidbugfix.mixin.procedure.perf;

import com.hp.thedeepvoidbugfix.config.TdvBugFixConfig;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.sombrius.thedeepvoid.entity.BabyBoneCrawlerEntity;
import net.sombrius.thedeepvoid.entity.BlackFlyEntity;
import net.sombrius.thedeepvoid.entity.BoneCrawlerEntity;
import net.sombrius.thedeepvoid.entity.GooSpitterEntity;
import net.sombrius.thedeepvoid.entity.MotherBoneCrawlerEntity;
import net.sombrius.thedeepvoid.init.TheDeepVoidModEntities;
import net.sombrius.thedeepvoid.procedures.BoneCrawlerEggOnTickUpdateProcedure;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.List;

/**
 * 修复 BoneCrawlerEggOnTickUpdateProcedure 的 MCR-54 动态随机循环边界、4 处 MCR-03 checkGamemode 与冗余实体扫描。
 */
@Mixin(BoneCrawlerEggOnTickUpdateProcedure.class)
public abstract class BoneCrawlerEggTickMcr54FixMixin {

    @Inject(method = "execute", at = @At("HEAD"), cancellable = true, remap = false)
    private static void tdvbugfix$fixEggTickLoop(
            LevelAccessor world,
            double x,
            double y,
            double z,
            CallbackInfo ci) {
        if (!TdvBugFixConfig.isCombatEffectsAndProceduresEnabled()) {
            return;
        }
        ci.cancel();
        if (!(world instanceof ServerLevel serverLevel)) {
            return;
        }

        Vec3 center = new Vec3(x, y, z);
        AABB hatchBox = AABB.ofSize(center, 10.0, 10.0, 10.0);
        List<Player> players = serverLevel.getEntitiesOfClass(Player.class, hatchBox, p -> p.isAlive() && !p.isCreative() && !p.isSpectator());
        if (!players.isEmpty()) {
            boolean hasParentNearby = !serverLevel.getEntitiesOfClass(BoneCrawlerEntity.class, hatchBox, Entity::isAlive).isEmpty()
                    || !serverLevel.getEntitiesOfClass(MotherBoneCrawlerEntity.class, hatchBox, Entity::isAlive).isEmpty()
                    || !serverLevel.getEntitiesOfClass(GooSpitterEntity.class, hatchBox, Entity::isAlive).isEmpty()
                    || !serverLevel.getEntitiesOfClass(BabyBoneCrawlerEntity.class, hatchBox, Entity::isAlive).isEmpty();
            if (hasParentNearby) {
                BlockPos pos = BlockPos.containing(x, y, z);
                serverLevel.destroyBlock(pos, false);
                RandomSource random = serverLevel.getRandom();
                int count = Mth.nextInt(random, 2, 6);
                for (int i = 0; i < count; i++) {
                    Entity baby = TheDeepVoidModEntities.BABY_BONE_CRAWLER.get().spawn(serverLevel, pos, MobSpawnType.MOB_SUMMONED);
                    if (baby != null) {
                        baby.setYRot(random.nextFloat() * 360.0F);
                    }
                }
                return;
            }
        }

        List<BlackFlyEntity> flies = serverLevel.getEntitiesOfClass(BlackFlyEntity.class, AABB.ofSize(center, 20.0, 20.0, 20.0), Entity::isAlive);
        BlackFlyEntity nearestFly = null;
        double bestDistSq = Double.MAX_VALUE;
        for (BlackFlyEntity fly : flies) {
            double dSq = fly.distanceToSqr(center);
            if (dSq < bestDistSq) {
                bestDistSq = dSq;
                nearestFly = fly;
            }
        }
        if (nearestFly != null) {
            nearestFly.getNavigation().moveTo(x, y + 0.8, z, 2.0);
        }
    }
}
