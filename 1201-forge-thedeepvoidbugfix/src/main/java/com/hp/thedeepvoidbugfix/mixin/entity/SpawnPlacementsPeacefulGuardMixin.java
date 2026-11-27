package com.hp.thedeepvoidbugfix.mixin.entity;

import com.hp.thedeepvoidbugfix.config.TdvBugFixConfig;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.SpawnPlacements;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraftforge.registries.ForgeRegistries;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * 修复 MCR-15：在 SpawnPlacements 公共校验入口为 The Deep Void 全部绕过和平模式的敌对自定义刷怪谓词
 * 补充 Difficulty.PEACEFUL 拦截，防止通过刷怪笼、结构或事件在和平模式下强行刷新敌对怪物。
 */
@Mixin(SpawnPlacements.class)
public abstract class SpawnPlacementsPeacefulGuardMixin {
    @Inject(method = "checkSpawnRules", at = @At("HEAD"), cancellable = true)
    private static <T extends Entity> void tdv$blockHostileSpawnsInPeaceful(
            EntityType<T> entityType,
            ServerLevelAccessor level,
            MobSpawnType spawnType,
            BlockPos pos,
            RandomSource random,
            CallbackInfoReturnable<Boolean> cir
    ) {
        if (!TdvBugFixConfig.isEntitiesAndProjectilesEnabled() || entityType == null || level == null) {
            return;
        }
        if (level.getDifficulty() != Difficulty.PEACEFUL) {
            return;
        }
        if (entityType.getCategory() != MobCategory.MONSTER) {
            return;
        }
        ResourceLocation key = ForgeRegistries.ENTITY_TYPES.getKey(entityType);
        if (key != null && "the_deep_void".equals(key.getNamespace())) {
            cir.setReturnValue(false);
        }
    }
}
