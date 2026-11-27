package com.hp.thedeepvoidbugfix.mixin.potion;

import com.hp.thedeepvoidbugfix.config.TdvBugFixConfig;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.sombrius.thedeepvoid.TheDeepVoidMod;
import net.sombrius.thedeepvoid.configuration.DeepVoidConfigConfiguration;
import net.sombrius.thedeepvoid.entity.FalseHydraEntity;
import net.sombrius.thedeepvoid.entity.FalseHydraSingingEntity;
import net.sombrius.thedeepvoid.init.TheDeepVoidModEntities;
import net.sombrius.thedeepvoid.init.TheDeepVoidModMobEffects;
import net.sombrius.thedeepvoid.network.TheDeepVoidModVariables;
import net.sombrius.thedeepvoid.procedures.BrainFogEffectExpiresProcedure;
import net.sombrius.thedeepvoid.procedures.BrainFogOnEffectActiveTickProcedure;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 修复 ConcurrentModificationException 与 MCR-03：
 * 1. BrainFogOnEffectActiveTickProcedure 仅在服务端运行，移除裸引 Minecraft.getInstance() 的 checkGamemode 匿名类；
 * 2. 将 applyEffectTick 内直接调用 removeEffect(BRAIN_FOG) 改为 queueServerWork(1) 安全延迟移除，彻底消除遍历 CME。
 */
@Mixin(value = BrainFogOnEffectActiveTickProcedure.class, remap = false)
public abstract class BrainFogTickSafetyMixin {

    @Unique
    private static final ResourceLocation TDV_MISTED_REMNANTS = new ResourceLocation("the_deep_void", "misted_remnants");

    @Inject(method = "execute", at = @At("HEAD"), cancellable = true)
    private static void tdvbugfix$safeBrainFogTick(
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
        if (!(world instanceof ServerLevel serverLevel) || !(entity instanceof LivingEntity living)) {
            return;
        }
        if (TheDeepVoidModVariables.MapVariables.get(serverLevel).hydraKilled) {
            return;
        }

        MobEffectInstance brainFog = living.getEffect(TheDeepVoidModMobEffects.BRAIN_FOG.get());
        if (brainFog == null) {
            return;
        }
        if (brainFog.getDuration() == 1) {
            BrainFogEffectExpiresProcedure.execute(serverLevel, x, y, z, living);
        }

        boolean isCreative = living instanceof Player player && player.isCreative();
        BlockPos pos = BlockPos.containing(x, y, z);
        boolean inMistedRemnants = serverLevel.getBiome(pos).is(TDV_MISTED_REMNANTS);
        Vec3 center = new Vec3(x, y, z);

        if ((!inMistedRemnants || !serverLevel.getEntitiesOfClass(FalseHydraEntity.class, AABB.ofSize(center, 64.0, 64.0, 64.0), e -> true).isEmpty())
                && !isCreative) {
            if (serverLevel.getEntitiesOfClass(FalseHydraSingingEntity.class, AABB.ofSize(center, 128.0, 128.0, 128.0), e -> true).isEmpty()) {
                // 延迟到本 tick 末再移除，防止在 LivingEntity#tickEffects 遍历 activeEffects 时抛 CME
                TheDeepVoidMod.queueServerWork(1, () -> {
                    if (living.isAlive() && !living.isRemoved()) {
                        living.removeEffect(TheDeepVoidModMobEffects.BRAIN_FOG.get());
                    }
                });
            }
        } else if (living.isPassenger()
                && living.getVehicle() instanceof TamableAnimal tamable
                && tamable.isOwnedBy(living)
                && brainFog.getAmplifier() >= 2) {
            living.stopRiding();
        }

        if (inMistedRemnants
                && brainFog.getAmplifier() >= 4
                && Boolean.TRUE.equals(DeepVoidConfigConfiguration.FALSEHYDRAFROMBRAINFOG.get())
                && serverLevel.getEntitiesOfClass(FalseHydraEntity.class, AABB.ofSize(center, 240.0, 240.0, 240.0), e -> true).isEmpty()
                && serverLevel.getEntitiesOfClass(FalseHydraSingingEntity.class, AABB.ofSize(center, 240.0, 240.0, 240.0), e -> true).isEmpty()) {
            double timer = living.getPersistentData().getDouble("spawnHydraSing");
            if (timer >= 600.0) {
                living.getPersistentData().putDouble("spawnHydraSing", 0.0);
                int dir = Mth.nextInt(serverLevel.getRandom(), 1, 4);
                BlockPos spawnPos = switch (dir) {
                    case 1 -> BlockPos.containing(x + 60.0, y, z);
                    case 2 -> BlockPos.containing(x - 60.0, y, z);
                    case 3 -> BlockPos.containing(x, y, z + 60.0);
                    default -> BlockPos.containing(x, y, z - 60.0);
                };
                if (serverLevel.isLoaded(spawnPos) && serverLevel.getBiome(spawnPos).is(TDV_MISTED_REMNANTS)) {
                    Entity hydraSing = TheDeepVoidModEntities.FALSE_HYDRA_SINGING.get().spawn(serverLevel, spawnPos, MobSpawnType.MOB_SUMMONED);
                    if (hydraSing != null) {
                        hydraSing.setYRot(serverLevel.getRandom().nextFloat() * 360.0F);
                    }
                }
            } else {
                living.getPersistentData().putDouble("spawnHydraSing", timer + 1.0);
            }
        }
    }
}
