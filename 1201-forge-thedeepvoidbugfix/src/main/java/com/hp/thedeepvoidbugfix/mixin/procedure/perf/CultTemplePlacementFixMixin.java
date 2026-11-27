package com.hp.thedeepvoidbugfix.mixin.procedure.perf;

import com.hp.thedeepvoidbugfix.config.TdvBugFixConfig;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.eventbus.api.Event;
import net.sombrius.thedeepvoid.configuration.DeepVoidConfigConfiguration;
import net.sombrius.thedeepvoid.init.TheDeepVoidModGameRules;
import net.sombrius.thedeepvoid.network.TheDeepVoidModVariables;
import net.sombrius.thedeepvoid.procedures.CultTemplePlacementProcedure;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import javax.annotation.Nullable;
import java.util.Optional;

/**
 * 修复 CultTemplePlacementProcedure 在客户端 LevelEvent.Load 挖幽灵空气洞与扫 400 格全实体，
 * 并将 structureManager.getOrCreate 替换为安全只读 get(...)（MCR-52/MCR-35）。
 */
@Mixin(CultTemplePlacementProcedure.class)
public abstract class CultTemplePlacementFixMixin {

    @Unique
    private static final ResourceKey<Level> TDV_DIM_DEEP_VOID =
            ResourceKey.create(Registries.DIMENSION, new ResourceLocation("the_deep_void", "deep_void"));
    @Unique
    private static final ResourceKey<Level> TDV_DIM_THE_PIT =
            ResourceKey.create(Registries.DIMENSION, new ResourceLocation("the_deep_void", "the_pit"));

    @Unique
    private static final ResourceLocation TDV_STRUCT_OLD_TEMPLE = new ResourceLocation("the_deep_void", "void_cult_temple");
    @Unique
    private static final ResourceLocation TDV_STRUCT_NEW_TEMPLE = new ResourceLocation("the_deep_void", "cult_temple_noair3");
    @Unique
    private static final ResourceLocation TDV_STRUCT_WEAVER_SEPULCHER = new ResourceLocation("the_deep_void", "weaver_sepulcher_nogates");
    @Unique
    private static final ResourceLocation TDV_STRUCT_THE_PIT = new ResourceLocation("the_deep_void", "the_pit_7");

    @Inject(
            method = "execute(Lnet/minecraftforge/eventbus/api/Event;Lnet/minecraft/world/level/LevelAccessor;)V",
            at = @At("HEAD"),
            cancellable = true,
            remap = false
    )
    private static void tdvbugfix$fixCultTemplePlacement(@Nullable Event event, LevelAccessor world, CallbackInfo ci) {
        if (!TdvBugFixConfig.isCoreAndVariablesEnabled()) {
            return;
        }
        ci.cancel();
        // 严格限定服务端 ServerLevel，彻底杜绝客户端挖出幽灵空气洞与 400 格实体扫描
        if (!(world instanceof ServerLevel serverLevel)) {
            return;
        }

        TheDeepVoidModVariables.MapVariables mapVars = TheDeepVoidModVariables.MapVariables.get(serverLevel);
        ResourceKey<Level> dim = serverLevel.dimension();

        if (!mapVars.CultTemplePlaced
                && DeepVoidConfigConfiguration.PLACECULTTEMPLE.get()
                && dim.equals(Level.OVERWORLD)) {
            if (serverLevel.getGameRules().getBoolean(TheDeepVoidModGameRules.SPAWN_HOLE_STRUCTURE)) {
                mapVars.CultTemplePlaced = true;
                mapVars.syncData(serverLevel);
                double holeY = DeepVoidConfigConfiguration.HOLESTRUCTUREY.get();
                if (DeepVoidConfigConfiguration.OLDHOLESTRUCTURE.get()) {
                    BlockPos pos = BlockPos.containing(-8.0, holeY, -8.0);
                    if (tdvbugfix$placeStructureSafely(serverLevel, TDV_STRUCT_OLD_TEMPLE, pos)) {
                        serverLevel.setBlock(BlockPos.containing(-8.0, holeY + 1.0, -8.0), Blocks.AIR.defaultBlockState(), 3);
                    }
                } else {
                    BlockPos pos = BlockPos.containing(-12.0, holeY, -12.0);
                    if (tdvbugfix$placeStructureSafely(serverLevel, TDV_STRUCT_NEW_TEMPLE, pos)) {
                        serverLevel.setBlock(BlockPos.containing(-12.0, holeY + 1.0, -12.0), Blocks.AIR.defaultBlockState(), 3);
                    }
                }
            }
        } else if (!mapVars.WeaverTemplePlaced && dim.equals(TDV_DIM_DEEP_VOID)) {
            mapVars.WeaverTemplePlaced = true;
            mapVars.syncData(serverLevel);
            BlockPos pos = new BlockPos(-40, 1, -40);
            if (tdvbugfix$placeStructureSafely(serverLevel, TDV_STRUCT_WEAVER_SEPULCHER, pos)) {
                serverLevel.setBlock(pos, Blocks.AIR.defaultBlockState(), 3);
            }
        } else if (!mapVars.pitPlaced && dim.equals(TDV_DIM_THE_PIT)) {
            mapVars.pitPlaced = true;
            mapVars.syncData(serverLevel);
            BlockPos origin = new BlockPos(0, 0, 0);
            if (tdvbugfix$placeStructureSafely(serverLevel, TDV_STRUCT_THE_PIT, origin)) {
                Vec3 center = Vec3.ZERO;
                for (ItemEntity item : serverLevel.getEntitiesOfClass(ItemEntity.class, new AABB(center, center).inflate(200.0), e -> true)) {
                    item.discard();
                }
                serverLevel.setBlock(origin, Blocks.AIR.defaultBlockState(), 3);
            }
        }
    }

    @Unique
    private static boolean tdvbugfix$placeStructureSafely(ServerLevel level, ResourceLocation id, BlockPos pos) {
        Optional<StructureTemplate> opt = level.getStructureManager().get(id);
        if (opt.isEmpty()) {
            return false;
        }
        StructurePlaceSettings settings = new StructurePlaceSettings()
                .setRotation(Rotation.NONE)
                .setMirror(Mirror.NONE)
                .setIgnoreEntities(false);
        return opt.get().placeInWorld(level, pos, pos, settings, level.random, 3);
    }
}
