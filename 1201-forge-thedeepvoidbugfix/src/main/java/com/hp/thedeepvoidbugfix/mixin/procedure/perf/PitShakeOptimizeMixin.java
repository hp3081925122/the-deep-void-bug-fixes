package com.hp.thedeepvoidbugfix.mixin.procedure.perf;

import com.hp.thedeepvoidbugfix.config.TdvBugFixConfig;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.TagKey;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.sombrius.thedeepvoid.procedures.PitShakeOnEffectActiveTickProcedure;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 修复 PitShakeOnEffectActiveTickProcedure 每 tick 扫描 27x27x27=19683 格方块并在服务端空转 addParticle 的核弹热点（MCR-32/MCR-35）。
 */
@Pseudo
@Mixin(PitShakeOnEffectActiveTickProcedure.class)
public abstract class PitShakeOptimizeMixin {

    @Unique
    private static final TagKey<Block> TDV_SPAWN_PARTICLES_PIT = BlockTags.create(new ResourceLocation("the_deep_void", "spawn_particles_pit"));

    @Unique
    private static final int TDV_CLIENT_SAMPLE_ATTEMPTS = 24;

    @Unique
    private static final int TDV_PARTICLE_RADIUS = 12;

    @Inject(method = "execute", at = @At("HEAD"), cancellable = true, remap = false)
    private static void tdvbugfix$optimizePitShake(
            LevelAccessor world,
            double x,
            double y,
            double z,
            Entity entity,
            CallbackInfo ci) {
        if (!TdvBugFixConfig.isCombatEffectsAndProceduresEnabled()) {
            return;
        }
        ci.cancel();
        if (world == null || entity == null) {
            return;
        }

        RandomSource random = world.getRandom();
        float newYRot = (float) (entity.getYRot() + Mth.nextDouble(random, -0.2, 0.2));
        float newXRot = (float) (entity.getXRot() + Mth.nextDouble(random, -0.2, 0.2));
        entity.setYRot(newYRot);
        entity.setXRot(newXRot);
        entity.setYBodyRot(newYRot);
        entity.setYHeadRot(newYRot);
        entity.yRotO = newYRot;
        entity.xRotO = newXRot;
        if (entity instanceof LivingEntity living) {
            living.yBodyRotO = newYRot;
            living.yHeadRotO = newYRot;
        }

        // addParticle 在服务端完全无效，仅在客户端执行小半径随机采样生成落尘粒子
        if (!world.isClientSide()) {
            return;
        }

        int baseX = Mth.floor(x);
        int baseY = Mth.floor(y);
        int baseZ = Mth.floor(z);
        BlockPos.MutableBlockPos checkPos = new BlockPos.MutableBlockPos();
        BlockPos.MutableBlockPos belowPos = new BlockPos.MutableBlockPos();
        int maxDistSq = TDV_PARTICLE_RADIUS * TDV_PARTICLE_RADIUS;

        for (int i = 0; i < TDV_CLIENT_SAMPLE_ATTEMPTS; i++) {
            int dx = random.nextInt(TDV_PARTICLE_RADIUS * 2 + 1) - TDV_PARTICLE_RADIUS;
            int dy = random.nextInt(TDV_PARTICLE_RADIUS * 2 + 1) - TDV_PARTICLE_RADIUS;
            int dz = random.nextInt(TDV_PARTICLE_RADIUS * 2 + 1) - TDV_PARTICLE_RADIUS;
            if (dx * dx + dy * dy + dz * dz > maxDistSq) {
                continue;
            }
            checkPos.set(baseX + dx, baseY + dy, baseZ + dz);
            BlockState state = world.getBlockState(checkPos);
            if (!state.is(TDV_SPAWN_PARTICLES_PIT)) {
                continue;
            }
            belowPos.set(checkPos.getX(), checkPos.getY() - 1, checkPos.getZ());
            if (world.getBlockState(belowPos).canOcclude()) {
                continue;
            }
            world.addParticle(
                    new BlockParticleOption(ParticleTypes.BLOCK, state),
                    checkPos.getX() + 0.5 + Mth.nextDouble(random, -0.5, 0.5),
                    checkPos.getY() - 0.1,
                    checkPos.getZ() + 0.5 + Mth.nextDouble(random, -0.5, 0.5),
                    0.0,
                    -1.65,
                    0.0
            );
        }
    }
}
