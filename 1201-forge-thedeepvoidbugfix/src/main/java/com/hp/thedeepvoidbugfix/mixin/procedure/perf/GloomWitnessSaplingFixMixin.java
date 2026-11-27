package com.hp.thedeepvoidbugfix.mixin.procedure.perf;

import com.hp.thedeepvoidbugfix.config.TdvBugFixConfig;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Vec3i;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;
import net.sombrius.thedeepvoid.procedures.GloomWitnessSaplingOnBoneMealSuccessProcedure;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.Optional;

/**
 * 修复 GloomWitnessSaplingOnBoneMealSuccessProcedure 缺少服务端守卫、使用 getOrCreate 污染空模板
 * 以及直接覆盖周围容器与不可破坏方块的缺陷（MCR-52/MCR-33）。
 */
@Mixin(GloomWitnessSaplingOnBoneMealSuccessProcedure.class)
public abstract class GloomWitnessSaplingFixMixin {

    @Unique
    private static final ResourceLocation TDV_SAPLING_STRUCTURE =
            new ResourceLocation("the_deep_void", "giant_gloom_lantern_plant");

    @Inject(method = "execute", at = @At("HEAD"), cancellable = true, remap = false)
    private static void tdvbugfix$fixGloomWitnessSapling(
            LevelAccessor world,
            double x,
            double y,
            double z,
            BlockState blockstate,
            CallbackInfo ci) {
        if (!TdvBugFixConfig.isCoreAndVariablesEnabled()) {
            return;
        }
        ci.cancel();
        if (!(world instanceof ServerLevel serverLevel) || blockstate == null) {
            return;
        }
        if (serverLevel.getRandom().nextDouble() >= 0.25) {
            return;
        }

        BlockPos saplingPos = BlockPos.containing(x, y, z);
        if (!serverLevel.isEmptyBlock(saplingPos.above(1))
                || !serverLevel.isEmptyBlock(saplingPos.above(2))
                || !serverLevel.isEmptyBlock(saplingPos.above(3))
                || !serverLevel.isEmptyBlock(saplingPos.above(4))
                || !serverLevel.isEmptyBlock(saplingPos.above(5))
                || !serverLevel.isEmptyBlock(saplingPos.east())
                || !serverLevel.isEmptyBlock(saplingPos.west())
                || !serverLevel.isEmptyBlock(saplingPos.north())
                || !serverLevel.isEmptyBlock(saplingPos.south())) {
            return;
        }

        Optional<StructureTemplate> opt = serverLevel.getStructureManager().get(TDV_SAPLING_STRUCTURE);
        if (opt.isEmpty()) {
            return;
        }
        StructureTemplate template = opt.get();
        BlockPos origin = BlockPos.containing(x - 3.0, y, z - 3.0);

        // 保护生长范围内的容器方块（BlockEntity）与不可破坏方块不被结构放置吞噬
        if (tdvbugfix$hasProtectedBlockInBounds(serverLevel, origin, template.getSize(), saplingPos)) {
            return;
        }

        StructurePlaceSettings settings = new StructurePlaceSettings()
                .setRotation(Rotation.NONE)
                .setMirror(Mirror.NONE)
                .setIgnoreEntities(false);
        template.placeInWorld(serverLevel, origin, origin, settings, serverLevel.random, 3);

        if (serverLevel.getBlockState(saplingPos).getBlock() == blockstate.getBlock()) {
            serverLevel.setBlock(saplingPos, Blocks.AIR.defaultBlockState(), 3);
        }

        // 仅清理结构包围盒内残留的结构方块，避免无谓扫描 19x19x19 大范围
        Vec3i size = template.getSize();
        BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();
        int maxX = Math.max(size.getX(), 7);
        int maxY = Math.max(size.getY(), 10);
        int maxZ = Math.max(size.getZ(), 7);
        for (int dx = -1; dx <= maxX; dx++) {
            for (int dy = -1; dy <= maxY; dy++) {
                for (int dz = -1; dz <= maxZ; dz++) {
                    cursor.set(origin.getX() + dx, origin.getY() + dy, origin.getZ() + dz);
                    if (serverLevel.getBlockState(cursor).is(Blocks.STRUCTURE_BLOCK)) {
                        serverLevel.setBlock(cursor, Blocks.AIR.defaultBlockState(), 3);
                    }
                }
            }
        }
    }

    @Unique
    private static boolean tdvbugfix$hasProtectedBlockInBounds(
            ServerLevel level,
            BlockPos origin,
            Vec3i size,
            BlockPos saplingPos) {
        int sx = Math.max(size.getX(), 1);
        int sy = Math.max(size.getY(), 1);
        int sz = Math.max(size.getZ(), 1);
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        for (int dx = 0; dx < sx; dx++) {
            for (int dy = 0; dy < sy; dy++) {
                for (int dz = 0; dz < sz; dz++) {
                    pos.set(origin.getX() + dx, origin.getY() + dy, origin.getZ() + dz);
                    if (pos.equals(saplingPos)) {
                        continue;
                    }
                    BlockState state = level.getBlockState(pos);
                    if (state.isAir()) {
                        continue;
                    }
                    if (state.hasBlockEntity() || state.getDestroySpeed(level, pos) < 0.0F) {
                        return true;
                    }
                }
            }
        }
        return false;
    }
}
