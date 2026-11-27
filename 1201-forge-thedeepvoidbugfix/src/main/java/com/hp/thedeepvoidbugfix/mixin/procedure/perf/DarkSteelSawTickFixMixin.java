package com.hp.thedeepvoidbugfix.mixin.procedure.perf;

import com.hp.thedeepvoidbugfix.config.TdvBugFixConfig;
import net.minecraft.commands.arguments.EntityAnchorArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.TagKey;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.registries.ForgeRegistries;
import net.sombrius.thedeepvoid.entity.DarkSteelSawEntity;
import net.sombrius.thedeepvoid.init.TheDeepVoidModBlocks;
import net.sombrius.thedeepvoid.procedures.DarkSteelSawOnEntityTickUpdateProcedure;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.List;

/**
 * 修复 DarkSteelSawOnEntityTickUpdateProcedure 每 tick 狂塞 workQueue(1/140) 与 4 处绝对坐标 lookAt 笔误（MCR-01）。
 */
@Mixin(DarkSteelSawOnEntityTickUpdateProcedure.class)
public abstract class DarkSteelSawTickFixMixin {

    @Unique
    private static final TagKey<EntityType<?>> TDV_TRAP_VULNERABLE =
            TagKey.create(Registries.ENTITY_TYPE, new ResourceLocation("the_deep_void", "trap_vulnerable"));

    @Unique
    private static final ResourceLocation TDV_CHAINSAW_SOUND =
            new ResourceLocation("the_deep_void", "sentient_chainsaw_use");

    @Inject(method = "execute", at = @At("HEAD"), cancellable = true, remap = false)
    private static void tdvbugfix$fixDarkSteelSawTick(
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

        // 使用实体自身 tickCount 销毁，彻底消除每 tick 入队 queueServerWork(140)
        if (!entity.level().isClientSide() && entity.tickCount >= 140) {
            entity.discard();
            return;
        }

        BlockPos belowPos = BlockPos.containing(x, y - 1.0, z);
        BlockState belowState = world.getBlockState(belowPos);
        Block belowBlock = belowState.getBlock();
        if (belowBlock != TheDeepVoidModBlocks.ANCIENT_DEEPSLATE_SAW_TRAP_TRACK.get()
                && belowBlock != TheDeepVoidModBlocks.TRAPPED_ANCIENT_DEEPSLATE_SAW_TRAP_TRACK.get()) {
            if (!entity.level().isClientSide()) {
                entity.discard();
                if (world instanceof ServerLevel serverLevel) {
                    RandomSource rng = serverLevel.getRandom();
                    serverLevel.sendParticles(ParticleTypes.LAVA, x, y, z, Mth.nextInt(rng, 5, 15), 0.0, 0.1, 0.0, 0.1);
                    serverLevel.explode(null, x, y, z, 0.0F, Level.ExplosionInteraction.NONE);
                }
            }
            return;
        }

        // 修复原版漏加基准坐标 x/z 导致的绝对世界坐标朝向偏移，并同步施加移动速度（消除每 tick queueServerWork(1)）
        Direction dir = tdvbugfix$getTrackDirection(belowState);
        double speed = entity.getPersistentData().getBoolean("fast") ? 0.65 : 0.4;
        if (dir == Direction.NORTH) {
            entity.lookAt(EntityAnchorArgument.Anchor.EYES, new Vec3(x, y, z - 2.0));
            entity.setDeltaMovement(0.0, 0.0, -speed);
        } else if (dir == Direction.SOUTH) {
            entity.lookAt(EntityAnchorArgument.Anchor.EYES, new Vec3(x, y, z + 2.0));
            entity.setDeltaMovement(0.0, 0.0, speed);
        } else if (dir == Direction.WEST) {
            entity.lookAt(EntityAnchorArgument.Anchor.EYES, new Vec3(x - 2.0, y, z));
            entity.setDeltaMovement(-speed, 0.0, 0.0);
        } else if (dir == Direction.EAST) {
            entity.lookAt(EntityAnchorArgument.Anchor.EYES, new Vec3(x + 2.0, y, z));
            entity.setDeltaMovement(speed, 0.0, 0.0);
        }

        if (!(world instanceof ServerLevel serverLevel)) {
            return;
        }

        RandomSource random = serverLevel.getRandom();
        Vec3 center = new Vec3(x, y, z);
        DamageSource sawDamage = new DamageSource(
                serverLevel.registryAccess().registryOrThrow(Registries.DAMAGE_TYPE).getHolderOrThrow(DamageTypes.GENERIC)
        );
        SoundEvent sawSound = ForgeRegistries.SOUND_EVENTS.getValue(TDV_CHAINSAW_SOUND);

        // 仅扫描周围存活 LivingEntity，避免对掉落物和自身执行无谓遍历排序
        List<LivingEntity> victims = serverLevel.getEntitiesOfClass(
                LivingEntity.class,
                new AABB(center, center).inflate(1.0),
                e -> e != entity && !(e instanceof DarkSteelSawEntity) && e.isAlive()
        );
        boolean playedHitSound = false;
        for (LivingEntity victim : victims) {
            float dmg = victim.getType().is(TDV_TRAP_VULNERABLE) ? 11.0F : 6.0F;
            victim.hurt(sawDamage, dmg);
            if (!playedHitSound && sawSound != null && random.nextDouble() < 0.4) {
                serverLevel.playSound(null, BlockPos.containing(x, y, z), sawSound, SoundSource.HOSTILE, 0.4F, 1.4F);
                playedHitSound = true;
            }
        }

        // 同格碰撞其他锯片时直接查 DarkSteelSawEntity 子类
        List<DarkSteelSawEntity> collidingSaws = serverLevel.getEntitiesOfClass(
                DarkSteelSawEntity.class,
                new AABB(center, center).inflate(0.8),
                other -> other != entity && other.isAlive()
        );
        if (!collidingSaws.isEmpty()) {
            entity.discard();
            for (DarkSteelSawEntity other : collidingSaws) {
                other.discard();
            }
            serverLevel.sendParticles(ParticleTypes.LAVA, x, y, z, Mth.nextInt(random, 5, 15), 0.0, 0.1, 0.0, 0.1);
            serverLevel.explode(null, x, y, z, 0.0F, Level.ExplosionInteraction.NONE);
            return;
        }

        int sparks = Mth.nextInt(random, 0, 2);
        if (sparks > 0) {
            serverLevel.sendParticles(ParticleTypes.LAVA, x, y, z, sparks, 0.0, 0.1, 0.0, 0.1);
        }
        if (sawSound != null && random.nextDouble() < 0.1) {
            serverLevel.playSound(null, BlockPos.containing(x, y, z), sawSound, SoundSource.HOSTILE, 0.4F, 0.8F);
        }
    }

    @Unique
    private static Direction tdvbugfix$getTrackDirection(BlockState state) {
        Property<?> facingProp = state.getBlock().getStateDefinition().getProperty("facing");
        if (facingProp != null && state.getValue(facingProp) instanceof Direction dir) {
            return dir;
        }
        if (state.hasProperty(BlockStateProperties.AXIS)) {
            return Direction.fromAxisAndDirection(state.getValue(BlockStateProperties.AXIS), Direction.AxisDirection.POSITIVE);
        }
        if (state.hasProperty(BlockStateProperties.HORIZONTAL_AXIS)) {
            return Direction.fromAxisAndDirection(state.getValue(BlockStateProperties.HORIZONTAL_AXIS), Direction.AxisDirection.POSITIVE);
        }
        return Direction.NORTH;
    }
}
