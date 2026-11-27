package com.hp.thedeepvoidbugfix.mixin.entity;

import com.hp.thedeepvoidbugfix.config.TdvBugFixConfig;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.sombrius.thedeepvoid.configuration.DeepVoidConfigConfiguration;
import net.sombrius.thedeepvoid.entity.AbductorEntity;
import net.sombrius.thedeepvoid.init.TheDeepVoidModEntities;
import net.sombrius.thedeepvoid.procedures.AbductorNaturalEntitySpawningConditionProcedure;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.ArrayList;
import java.util.List;

/**
 * 修复 MCR-15：优化 Abductor 刷怪谓词校验顺序，先执行和平模式、配置开关、主世界维度与光照短路，
 * 并用按类型短路计数替代全维度 400x400x400 跨 625 区块实体扫描。
 */
@Mixin(value = AbductorNaturalEntitySpawningConditionProcedure.class, remap = false)
public abstract class AbductorSpawnPredicateMixin {
    @Inject(method = "execute", at = @At("HEAD"), cancellable = true)
    private static void tdv$optimizeAbductorSpawnCheck(
            LevelAccessor world,
            double x,
            double y,
            double z,
            CallbackInfoReturnable<Boolean> cir
    ) {
        if (!TdvBugFixConfig.isEntitiesAndProjectilesEnabled()) {
            return;
        }
        if (world == null || world.getDifficulty() == Difficulty.PEACEFUL) {
            cir.setReturnValue(false);
            return;
        }
        if (!Boolean.TRUE.equals(DeepVoidConfigConfiguration.SPAWNABDUCTORS.get())) {
            cir.setReturnValue(false);
            return;
        }

        // 优先校验维度，彻底避免在下界、末地、深渊虚空及第三方维度触发实体扫描
        ServerLevel serverLevel = world instanceof ServerLevel sl ? sl
                : (world instanceof WorldGenLevel wgl ? wgl.getLevel() : null);
        ResourceKey<Level> dimension = serverLevel != null
                ? serverLevel.dimension()
                : (world instanceof Level lv ? lv.dimension() : Level.OVERWORLD);
        if (dimension != Level.OVERWORLD) {
            cir.setReturnValue(false);
            return;
        }

        if (world.getMaxLocalRawBrightness(BlockPos.containing(x, y, z)) != 0) {
            cir.setReturnValue(false);
            return;
        }

        // 20x20x20（半边 10 格）玩家检查直接遍历玩家列表，避免区块实体扫描
        if (serverLevel != null) {
            for (ServerPlayer player : serverLevel.players()) {
                if (Math.abs(player.getX() - x) <= 10.0
                        && Math.abs(player.getY() - y) <= 10.0
                        && Math.abs(player.getZ() - z) <= 10.0) {
                    cir.setReturnValue(false);
                    return;
                }
            }

            // 按实体类型索引短路查找 1 个半径 200 格内的存活同类，避免 400 立方跨区块遍历
            List<AbductorEntity> matched = new ArrayList<>(1);
            serverLevel.getEntities(
                    TheDeepVoidModEntities.ABDUCTOR.get(),
                    entity -> entity.isAlive()
                            && Math.abs(entity.getX() - x) <= 200.0
                            && Math.abs(entity.getY() - y) <= 200.0
                            && Math.abs(entity.getZ() - z) <= 200.0,
                    matched,
                    1
            );
            cir.setReturnValue(matched.isEmpty());
            return;
        }

        // 兜底分支：非 ServerLevel 环境缩小扫描半径防止区块卡顿
        if (!world.getEntitiesOfClass(Player.class, AABB.ofSize(new Vec3(x, y, z), 20.0, 20.0, 20.0), e -> true).isEmpty()) {
            cir.setReturnValue(false);
            return;
        }
        boolean noneNearby = world.getEntitiesOfClass(
                AbductorEntity.class,
                AABB.ofSize(new Vec3(x, y, z), 128.0, 128.0, 128.0),
                AbductorEntity::isAlive
        ).isEmpty();
        cir.setReturnValue(noneNearby);
    }
}
