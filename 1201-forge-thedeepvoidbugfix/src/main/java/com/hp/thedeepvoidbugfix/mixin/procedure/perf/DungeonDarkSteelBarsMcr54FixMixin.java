package com.hp.thedeepvoidbugfix.mixin.procedure.perf;

import com.hp.thedeepvoidbugfix.config.TdvBugFixConfig;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.sombrius.thedeepvoid.entity.PitPrisonerEntity;
import net.sombrius.thedeepvoid.entity.ShankPrisonerEntity;
import net.sombrius.thedeepvoid.init.TheDeepVoidModBlocks;
import net.sombrius.thedeepvoid.init.TheDeepVoidModEntities;
import net.sombrius.thedeepvoid.init.TheDeepVoidModParticleTypes;
import net.sombrius.thedeepvoid.procedures.DungeonDarkSteelBarsActiveOnTickUpdateProcedure;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.List;

/**
 * 修复 DungeonDarkSteelBarsActiveOnTickUpdateProcedure 的 MCR-54 动态随机循环边界、
 * 15 次重复 25 格玩家扫描排序、MCR-03 checkGamemode 与创造/旁观玩家提前消耗刷怪计数的问题。
 */
@Pseudo
@Mixin(DungeonDarkSteelBarsActiveOnTickUpdateProcedure.class)
public abstract class DungeonDarkSteelBarsMcr54FixMixin {

    @Inject(method = "execute", at = @At("HEAD"), cancellable = true, remap = false)
    private static void tdvbugfix$fixDungeonBarsTick(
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

        BlockPos pos = BlockPos.containing(x, y, z);
        BlockEntity be = serverLevel.getBlockEntity(pos);
        double spawnCount = be != null ? be.getPersistentData().getDouble("spawn") : -1.0;

        Vec3 center = new Vec3(x, y, z);
        AABB box = AABB.ofSize(center, 25.0, 25.0, 25.0);
        boolean hasPrisoners = !serverLevel.getEntitiesOfClass(PitPrisonerEntity.class, box, Entity::isAlive).isEmpty()
                || !serverLevel.getEntitiesOfClass(ShankPrisonerEntity.class, box, Entity::isAlive).isEmpty();
        if (hasPrisoners) {
            return;
        }

        if (spawnCount >= 4.0) {
            serverLevel.destroyBlock(pos, false);
            BlockPos belowPos = pos.below();
            if (serverLevel.getBlockState(belowPos).getBlock() == TheDeepVoidModBlocks.DARK_STEEL_BARS.get()) {
                serverLevel.destroyBlock(belowPos, false);
            }
            return;
        }

        // 先单次筛选非创造/非旁观的最近玩家，避免创造/旁观玩家白白累加 spawn 计数并消除 15 次重复扫描
        List<Player> validPlayers = serverLevel.getEntitiesOfClass(
                Player.class, box, p -> p.isAlive() && !p.isCreative() && !p.isSpectator());
        if (validPlayers.isEmpty()) {
            return;
        }

        Player nearestPlayer = validPlayers.get(0);
        double bestDistSq = nearestPlayer.distanceToSqr(center);
        for (int i = 1; i < validPlayers.size(); i++) {
            Player candidate = validPlayers.get(i);
            double dSq = candidate.distanceToSqr(center);
            if (dSq < bestDistSq) {
                bestDistSq = dSq;
                nearestPlayer = candidate;
            }
        }

        if (be != null) {
            be.getPersistentData().putDouble("spawn", spawnCount + 1.0);
            BlockState state = serverLevel.getBlockState(pos);
            serverLevel.sendBlockUpdated(pos, state, state, 3);
        }

        RandomSource random = serverLevel.getRandom();
        BlockPos playerBlockPos = nearestPlayer.blockPosition();
        int waveSize = Mth.nextInt(random, 2, 4);
        for (int i = 0; i < waveSize; i++) {
            Entity mob = (random.nextDouble() < 0.33
                    ? TheDeepVoidModEntities.SHANK_PRISONER.get()
                    : TheDeepVoidModEntities.PIT_PRISONER.get())
                    .create(serverLevel, null, null, playerBlockPos, MobSpawnType.MOB_SUMMONED, false, false);
            if (mob != null) {
                mob.setYRot(random.nextFloat() * 360.0F);
                if (mob instanceof LivingEntity living) {
                    living.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 10, 99, false, false));
                    living.addEffect(new MobEffectInstance(MobEffects.INVISIBILITY, 10, 0, false, false));
                }
                mob.setDeltaMovement(new Vec3(
                        Mth.nextDouble(random, -1.5, 1.5),
                        0.1,
                        Mth.nextDouble(random, -1.5, 1.5)
                ));
                serverLevel.addFreshEntity(mob);
            }
        }

        serverLevel.sendParticles(
                (SimpleParticleType) TheDeepVoidModParticleTypes.BLACK_FLAME.get(),
                nearestPlayer.getX(),
                nearestPlayer.getY(),
                nearestPlayer.getZ(),
                15,
                0.05,
                0.1,
                0.05,
                0.1
        );
    }
}
