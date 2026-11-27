package com.hp.thedeepvoidbugfix.mixin.core;

import com.hp.thedeepvoidbugfix.config.TdvBugFixConfig;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.WorldGenRegion;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.templatesystem.BlockIgnoreProcessor;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplateManager;
import net.sombrius.thedeepvoid.world.features.StructureFeature;
import net.sombrius.thedeepvoid.world.features.configurations.StructureFeatureConfiguration;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * 修复 MCR-52：统一加固 StructureFeature 及其子类 FleshMouthFeature、HuntersCabinFeature 的 place 逻辑：
 * 补齐 server 判空、使用 StructureTemplateManager#get 替代 getOrCreate、修正 Mirror 全枚举随机、
 * 并对 WorldGenRegion 施加 3x3 区块边界盒裁剪防止跨区块越界写入。
 */
@Mixin(StructureFeature.class)
public abstract class StructureFeatureMixin {

    @Inject(method = "place", at = @At("HEAD"), cancellable = true)
    private void tdvbugfix$safePlaceStructure(FeaturePlaceContext<StructureFeatureConfiguration> context, CallbackInfoReturnable<Boolean> cir) {
        if (!TdvBugFixConfig.isCoreAndVariablesEnabled()) {
            return;
        }
        cir.cancel();

        WorldGenLevel level = context.level();
        ServerLevel serverLevel = level.getLevel();
        MinecraftServer server = serverLevel != null ? serverLevel.getServer() : null;
        if (server == null) {
            cir.setReturnValue(false);
            return;
        }

        StructureFeatureConfiguration config = context.config();
        StructureTemplateManager manager = server.getStructureManager();
        StructureTemplate template = manager.get(config.structure()).orElse(null);
        if (template == null) {
            cir.setReturnValue(false);
            return;
        }

        RandomSource random = context.random();
        Rotation rotation = config.randomRotation() ? Rotation.getRandom(random) : Rotation.NONE;
        Mirror[] mirrors = Mirror.values();
        Mirror mirror = config.randomMirror() ? mirrors[random.nextInt(mirrors.length)] : Mirror.NONE;
        BlockPos placePos = context.origin().offset(config.offset());

        StructurePlaceSettings settings = new StructurePlaceSettings()
                .setRotation(rotation)
                .setMirror(mirror)
                .setRandom(random)
                .setIgnoreEntities(false)
                .addProcessor(new BlockIgnoreProcessor(config.ignoredBlocks().stream().map(Holder::get).toList()));

        if (level instanceof WorldGenRegion region) {
            ChunkPos center = region.getCenter();
            int minX = (center.x - 1) << 4;
            int minZ = (center.z - 1) << 4;
            int maxX = ((center.x + 1) << 4) + 15;
            int maxZ = ((center.z + 1) << 4) + 15;
            settings.setBoundingBox(new BoundingBox(
                    minX,
                    level.getMinBuildHeight(),
                    minZ,
                    maxX,
                    level.getMaxBuildHeight() - 1,
                    maxZ
            ));
        }

        template.placeInWorld(level, placePos, placePos, settings, random, 4);
        cir.setReturnValue(true);
    }
}
