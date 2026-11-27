package com.hp.thedeepvoidbugfix.mixin.procedure.perf;

import com.hp.thedeepvoidbugfix.config.TdvBugFixConfig;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Vec3i;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;
import net.sombrius.thedeepvoid.procedures.WatchingWillowSaplingOnTickUpdateProcedure;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.Optional;

/**
 * 修复 WatchingWillowSaplingOnTickUpdateProcedure 使用 getOrCreate 污染空模板及覆盖周围容器方块的问题（MCR-52/MCR-33）。
 */
@Mixin(WatchingWillowSaplingOnTickUpdateProcedure.class)
public abstract class WatchingWillowSaplingFixMixin {

    @Unique
    private static final ResourceLocation TDV_WILLOW_STRUCTURE =
            new ResourceLocation("the_deep_void", "watching_willow1_void");

    @Inject(method = "execute", at = @At("HEAD"), cancellable = true, remap = false)
    private static void tdvbugfix$fixWatchingWillowSapling(
            LevelAccessor world,
            double x,
            double y,
            double z,
            CallbackInfo ci) {
        if (!TdvBugFixConfig.isCoreAndVariablesEnabled()) {
            return;
        }
        ci.cancel();
        if (!(world instanceof ServerLevel serverLevel)) {
            return;
        }
        if (serverLevel.getRandom().nextDouble() >= 0.1) {
            return;
        }

        BlockPos saplingPos = BlockPos.containing(x, y, z);
        if (serverLevel.getBlockState(saplingPos.above(4)).canOcclude()
                || serverLevel.getBlockState(saplingPos.above(3)).canOcclude()
                || serverLevel.getBlockState(saplingPos.above(2)).canOcclude()
                || serverLevel.getBlockState(saplingPos.above(1)).canOcclude()
                || serverLevel.getBlockState(saplingPos.east()).canOcclude()
                || serverLevel.getBlockState(saplingPos.south()).canOcclude()
                || serverLevel.getBlockState(saplingPos.west()).canOcclude()
                || serverLevel.getBlockState(saplingPos.north()).canOcclude()) {
            return;
        }

        Optional<StructureTemplate> opt = serverLevel.getStructureManager().get(TDV_WILLOW_STRUCTURE);
        if (opt.isEmpty()) {
            return;
        }
        StructureTemplate template = opt.get();
        BlockPos origin = BlockPos.containing(x - 5.0, y, z - 5.0);

        if (tdvbugfix$hasProtectedBlockInBounds(serverLevel, origin, template.getSize(), saplingPos)) {
            return;
        }

        StructurePlaceSettings settings = new StructurePlaceSettings()
                .setRotation(Rotation.NONE)
                .setMirror(Mirror.NONE)
                .setIgnoreEntities(false);
        template.placeInWorld(serverLevel, origin, origin, settings, serverLevel.random, 3);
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
