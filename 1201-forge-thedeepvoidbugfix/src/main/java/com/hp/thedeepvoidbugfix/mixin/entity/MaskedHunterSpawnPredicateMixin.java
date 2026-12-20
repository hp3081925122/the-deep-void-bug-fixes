package com.hp.thedeepvoidbugfix.mixin.entity;

import com.hp.thedeepvoidbugfix.config.TdvBugFixConfig;
import com.hp.thedeepvoidbugfix.helper.TdvBugFixHelper;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.sombrius.thedeepvoid.configuration.DeepVoidConfigConfiguration;
import net.sombrius.thedeepvoid.entity.MaskedHunterEntity;
import net.sombrius.thedeepvoid.init.TheDeepVoidModEntities;
import net.sombrius.thedeepvoid.network.TheDeepVoidModVariables;
import net.sombrius.thedeepvoid.procedures.MaskedHunterNaturalEntitySpawningConditionProcedure;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.ArrayList;
import java.util.List;

/**
 * 修复 MCR-15：优化 MaskedHunter 刷怪谓词：
 * 1. 禁止在只读刷怪谓词中修改与全服同步 MapVariables.hunterSpawnCooldown（冷却扣减已迁移至 finalizeSpawn）；
 * 2. 补充和平模式拦截并优先执行 O(1) 高度、配置、维度、冷却与方块标签短路；
 * 3. 用按实体类型索引短路查找替代 600x600x600（跨 38x38 区块）实体扫描。
 */
@Mixin(value = MaskedHunterNaturalEntitySpawningConditionProcedure.class, remap = false)
public abstract class MaskedHunterSpawnPredicateMixin {
    @Unique
    private static final TagKey<Block> TDV$MASKED_HUNTER_SPAWNABLE_ON =
            BlockTags.create(new ResourceLocation("the_deep_void", "masked_hunter_spawnable_on"));

    @Inject(method = "execute", at = @At("HEAD"), cancellable = true)
    private static void tdv$optimizeMaskedHunterSpawnCheck(
            LevelAccessor world,
            double x,
            double y,
            double z,
            CallbackInfoReturnable<Boolean> cir
    ) {
        if (!TdvBugFixConfig.isEntitiesAndProjectilesEnabled()) {
            return;
        }
        if (world == null || world.getDifficulty() == Difficulty.PEACEFUL || y < 50.0) {
            cir.setReturnValue(false);
            return;
        }
        if (!Boolean.TRUE.equals(DeepVoidConfigConfiguration.SPAWNMASKEDHUNTERS.get())) {
            cir.setReturnValue(false);
            return;
        }

        ServerLevel serverLevel = world instanceof ServerLevel sl ? sl
                : (world instanceof WorldGenLevel wgl ? wgl.getLevel() : null);
        ResourceKey<Level> dimension = serverLevel != null
                ? serverLevel.dimension()
                : (world instanceof Level lv ? lv.dimension() : Level.OVERWORLD);
        if (!TdvBugFixHelper.has1996Content() && dimension != Level.OVERWORLD) {
            cir.setReturnValue(false);
            return;
        }

        // 只读检查冷却，绝不在刷怪谓词阶段写入或全服广播
        if (TheDeepVoidModVariables.MapVariables.get(world).hunterSpawnCooldown > 0.0) {
            cir.setReturnValue(false);
            return;
        }

        if (!world.getBlockState(BlockPos.containing(x, y - 1.0, z)).is(TDV$MASKED_HUNTER_SPAWNABLE_ON)) {
            cir.setReturnValue(false);
            return;
        }

        double playerCheckSize = Math.max(0.0, DeepVoidConfigConfiguration.MASKEDHUNTERSPAWNRADIUS.get());
        double playerHalf = playerCheckSize * 0.5;

        if (serverLevel != null) {
            if (playerHalf > 0.0) {
                for (ServerPlayer player : serverLevel.players()) {
                    if (Math.abs(player.getX() - x) <= playerHalf
                            && Math.abs(player.getY() - y) <= playerHalf
                            && Math.abs(player.getZ() - z) <= playerHalf) {
                        cir.setReturnValue(false);
                        return;
                    }
                }
            }

            // 按实体类型索引短路检查 1 个半径 300 格内的存活猎手，彻底消除 38x38 区块扫描
            List<MaskedHunterEntity> matched = new ArrayList<>(1);
            serverLevel.getEntities(
                    TheDeepVoidModEntities.MASKED_HUNTER.get(),
                    entity -> entity.isAlive()
                            && Math.abs(entity.getX() - x) <= 300.0
                            && Math.abs(entity.getY() - y) <= 300.0
                            && Math.abs(entity.getZ() - z) <= 300.0,
                    matched,
                    1
            );
            cir.setReturnValue(matched.isEmpty());
            return;
        }

        if (playerCheckSize > 0.0
                && !world.getEntitiesOfClass(Player.class, AABB.ofSize(new Vec3(x, y, z), playerCheckSize, playerCheckSize, playerCheckSize), e -> true).isEmpty()) {
            cir.setReturnValue(false);
            return;
        }
        boolean noneNearby = world.getEntitiesOfClass(
                MaskedHunterEntity.class,
                AABB.ofSize(new Vec3(x, y, z), 128.0, 128.0, 128.0),
                MaskedHunterEntity::isAlive
        ).isEmpty();
        cir.setReturnValue(noneNearby);
    }
}
