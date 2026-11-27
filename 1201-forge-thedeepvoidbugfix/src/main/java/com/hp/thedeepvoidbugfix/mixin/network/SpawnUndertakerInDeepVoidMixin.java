package com.hp.thedeepvoidbugfix.mixin.network;

import com.hp.thedeepvoidbugfix.config.TdvBugFixConfig;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.TagKey;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.eventbus.api.Event;
import net.sombrius.thedeepvoid.configuration.DeepVoidConfigConfiguration;
import net.sombrius.thedeepvoid.entity.StalkerEntity;
import net.sombrius.thedeepvoid.entity.UndertakerEntity;
import net.sombrius.thedeepvoid.init.TheDeepVoidModEntities;
import net.sombrius.thedeepvoid.init.TheDeepVoidModMobEffects;
import net.sombrius.thedeepvoid.network.TheDeepVoidModVariables;
import net.sombrius.thedeepvoid.procedures.SpawnUndertakerInDeepVoidProcedure;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.List;

/**
 * 修复 MCR-04 与多人截断 Bug：
 * 1. 修复 1 / players.size() 在 >=2 人时整型截断为 0 导致入殓师永不刷新；
 * 2. 消除每玩家每 tick 的 O(N^2) MapVariables 全服广播风暴；
 * 3. 使用整数 Math.floor 坐标与区块已加载检查修复高度比对恒假与强加载未加载区块问题。
 */
@Mixin(value = SpawnUndertakerInDeepVoidProcedure.class, remap = false)
public abstract class SpawnUndertakerInDeepVoidMixin {

    @Unique
    private static final ResourceKey<Level> TDV_DEEP_VOID_DIM =
            ResourceKey.create(Registries.DIMENSION, new ResourceLocation("the_deep_void", "deep_void"));
    @Unique
    private static final TagKey<Biome> TDV_UNDERTAKER_CANNOT_SPAWN =
            TagKey.create(Registries.BIOME, new ResourceLocation("the_deep_void", "undertaker_cannot_spawn"));

    @Inject(method = "execute(Lnet/minecraftforge/eventbus/api/Event;Lnet/minecraft/world/level/LevelAccessor;Lnet/minecraft/world/entity/Entity;)V", at = @At("HEAD"), cancellable = true)
    private static void tdvbugfix$fixedUndertakerSpawn(Event event, LevelAccessor world, Entity entity, CallbackInfo ci) {
        if (!TdvBugFixConfig.isCoreAndVariablesEnabled()) {
            return;
        }
        ci.cancel();
        if (!(world instanceof ServerLevel serverLevel) || !(entity instanceof ServerPlayer player)) {
            return;
        }
        if (!Boolean.TRUE.equals(DeepVoidConfigConfiguration.SPAWNUNDERTAKER.get())) {
            return;
        }
        if (!serverLevel.getGameRules().getBoolean(GameRules.RULE_DOMOBSPAWNING)) {
            return;
        }

        TheDeepVoidModVariables.MapVariables vars = TheDeepVoidModVariables.MapVariables.get(serverLevel);
        if (vars.undertakerSpawn > 0.0) {
            List<ServerPlayer> players = serverLevel.players();
            int count = Math.max(1, players.size());
            vars.undertakerSpawn = Math.max(0.0, vars.undertakerSpawn - (1.0 / count));
            vars.setDirty();
            if (vars.undertakerSpawn <= 0.0
                    || (serverLevel.getGameTime() % 200L == 0L && !players.isEmpty() && players.get(0) == player)) {
                vars.syncData(serverLevel);
            }
            return;
        }

        if (player.hasEffect(TheDeepVoidModMobEffects.WEAVER_CURSE.get())
                || player.hasEffect(TheDeepVoidModMobEffects.CALL_OF_THE_VOID.get())
                || !player.level().dimension().equals(TDV_DEEP_VOID_DIM)) {
            return;
        }

        vars.undertakerSpawn = DeepVoidConfigConfiguration.UNDERTAKERSPAWNTIMER.get();
        vars.syncData(serverLevel);

        RandomSource random = serverLevel.getRandom();
        if (random.nextDouble() >= DeepVoidConfigConfiguration.UNDERTAKERSPAWNCHANCE.get()) {
            return;
        }

        int baseX = Mth.floor(player.getX());
        int baseY = Mth.floor(player.getY());
        int baseZ = Mth.floor(player.getZ());

        for (int attempt = 0; attempt < 100; attempt++) {
            int spawnX = baseX + Mth.nextInt(random, -48, 48);
            int spawnY = baseY + Mth.nextInt(random, -4, 4);
            int spawnZ = baseZ + Mth.nextInt(random, -48, 48);
            BlockPos pos = new BlockPos(spawnX, spawnY, spawnZ);
            if (!serverLevel.isLoaded(pos)) {
                continue;
            }
            if (!serverLevel.isEmptyBlock(pos)
                    || !serverLevel.isEmptyBlock(pos.above())
                    || !serverLevel.getBlockState(pos.below()).canOcclude()) {
                continue;
            }
            if (serverLevel.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, spawnX, spawnZ) != spawnY) {
                continue;
            }
            AABB box = AABB.ofSize(Vec3.atCenterOf(pos), 96.0, 96.0, 96.0);
            if (!serverLevel.getEntitiesOfClass(UndertakerEntity.class, box, e -> true).isEmpty()
                    || !serverLevel.getEntitiesOfClass(StalkerEntity.class, box, e -> true).isEmpty()) {
                continue;
            }
            if (serverLevel.getBiome(pos).is(TDV_UNDERTAKER_CANNOT_SPAWN)) {
                continue;
            }

            Entity spawned = TheDeepVoidModEntities.UNDERTAKER.get()
                    .create(serverLevel, null, null, pos, MobSpawnType.MOB_SUMMONED, false, false);
            if (spawned != null) {
                spawned.setYRot(random.nextFloat() * 360.0F);
                if (spawned instanceof UndertakerEntity undertaker) {
                    undertaker.getEntityData().set(UndertakerEntity.DATA_despawn, 24000);
                }
                serverLevel.addFreshEntity(spawned);
            }
            break;
        }
    }
}
