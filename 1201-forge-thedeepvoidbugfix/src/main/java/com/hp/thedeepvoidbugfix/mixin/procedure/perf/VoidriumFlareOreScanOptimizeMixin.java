package com.hp.thedeepvoidbugfix.mixin.procedure.perf;

import com.hp.thedeepvoidbugfix.config.TdvBugFixConfig;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.TagKey;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.sombrius.thedeepvoid.entity.XrayEntity;
import net.sombrius.thedeepvoid.init.TheDeepVoidModEntities;
import net.sombrius.thedeepvoid.procedures.VoidriumFlareCheckForOresProcedure;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.List;

/**
 * 修复 VoidriumFlareCheckForOresProcedure 在客户端空跑 17576 格循环并无上限刷出数百 XrayEntity 灌爆队列的问题（MCR-32/MCR-15/MCR-35）。
 */
@Mixin(VoidriumFlareCheckForOresProcedure.class)
public abstract class VoidriumFlareOreScanOptimizeMixin {

    @Unique
    private static final TagKey<Block> TDV_TAG_FORGE_ORES = BlockTags.create(new ResourceLocation("forge", "ores"));
    @Unique
    private static final TagKey<Block> TDV_TAG_C_ORES = BlockTags.create(new ResourceLocation("c", "ores"));
    @Unique
    private static final TagKey<Block> TDV_TAG_MOD_ORES = BlockTags.create(new ResourceLocation("the_deep_void", "ores"));

    @Unique
    private static final int TDV_MAX_NEARBY_XRAY = 64;
    @Unique
    private static final int TDV_MAX_SPAWN_PER_FLARE = 48;

    @Inject(method = "execute", at = @At("HEAD"), cancellable = true, remap = false)
    private static void tdvbugfix$optimizeOreFlareScan(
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

        // 先一次性统计周围已有 XrayEntity 数量与位置，防止单发信号弹或连发刷爆实体数
        Vec3 center = new Vec3(x, y, z);
        List<XrayEntity> existing = serverLevel.getEntitiesOfClass(
                XrayEntity.class,
                new AABB(center, center).inflate(15.0),
                Entity::isAlive
        );
        int existingCount = existing.size();
        if (existingCount >= TDV_MAX_NEARBY_XRAY) {
            return;
        }

        LongOpenHashSet occupied = new LongOpenHashSet(existingCount * 2 + 16);
        for (XrayEntity xray : existing) {
            occupied.add(xray.blockPosition().asLong());
        }

        int baseX = Mth.floor(x);
        int baseY = Mth.floor(y);
        int baseZ = Mth.floor(z);
        int remainingBudget = Math.min(TDV_MAX_SPAWN_PER_FLARE, TDV_MAX_NEARBY_XRAY - existingCount);
        BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();

        for (int dx = -13; dx < 13 && remainingBudget > 0; dx++) {
            for (int dy = -13; dy < 13 && remainingBudget > 0; dy++) {
                for (int dz = -13; dz < 13 && remainingBudget > 0; dz++) {
                    cursor.set(baseX + dx, baseY + dy, baseZ + dz);
                    long key = cursor.asLong();
                    if (occupied.contains(key)) {
                        continue;
                    }
                    BlockState state = serverLevel.getBlockState(cursor);
                    if (state.isAir()) {
                        continue;
                    }
                    if (!state.is(TDV_TAG_FORGE_ORES) && !state.is(TDV_TAG_C_ORES) && !state.is(TDV_TAG_MOD_ORES)) {
                        continue;
                    }
                    Entity spawned = TheDeepVoidModEntities.XRAY.get().spawn(
                            serverLevel,
                            cursor.immutable(),
                            MobSpawnType.MOB_SUMMONED
                    );
                    if (spawned != null) {
                        spawned.setYRot(serverLevel.getRandom().nextFloat() * 360.0F);
                        occupied.add(key);
                        remainingBudget--;
                    }
                }
            }
        }
    }
}
