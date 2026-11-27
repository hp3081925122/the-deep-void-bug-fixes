package com.hp.thedeepvoidbugfix.mixin.entity;

import com.hp.thedeepvoidbugfix.config.TdvBugFixConfig;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.level.ServerLevelAccessor;
import net.sombrius.thedeepvoid.configuration.DeepVoidConfigConfiguration;
import net.sombrius.thedeepvoid.entity.MaskedHunterEntity;
import net.sombrius.thedeepvoid.network.TheDeepVoidModVariables;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import javax.annotation.Nullable;

/**
 * 配合 MaskedHunterSpawnPredicateMixin：仅在 MaskedHunter 真正通过空间与事件校验并自然生成时，
 * 才写入 MapVariables.hunterSpawnCooldown 并标脏，避免只读谓词空耗冷却与全服网络广播风暴。
 */
@Mixin(MaskedHunterEntity.class)
public abstract class MaskedHunterFinalizeSpawnCooldownMixin {
    @Inject(method = "finalizeSpawn", at = @At("RETURN"))
    private void tdv$applyHunterSpawnCooldownOnRealSpawn(
            ServerLevelAccessor level,
            DifficultyInstance difficulty,
            MobSpawnType spawnType,
            @Nullable SpawnGroupData spawnData,
            @Nullable CompoundTag dataTag,
            CallbackInfoReturnable<SpawnGroupData> cir
    ) {
        if (!TdvBugFixConfig.isEntitiesAndProjectilesEnabled() || level == null || level.isClientSide()) {
            return;
        }
        if (spawnType == MobSpawnType.NATURAL || spawnType == MobSpawnType.CHUNK_GENERATION) {
            TheDeepVoidModVariables.MapVariables vars = TheDeepVoidModVariables.MapVariables.get(level);
            vars.hunterSpawnCooldown = DeepVoidConfigConfiguration.MASKEDHUNTERCOOLDOWN.get();
            vars.setDirty();
        }
    }
}
