package com.hp.thedeepvoidbugfix.mixin.procedure.perf;

import com.hp.thedeepvoidbugfix.config.TdvBugFixConfig;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.TagKey;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.sombrius.thedeepvoid.TheDeepVoidMod;
import net.sombrius.thedeepvoid.configuration.DeepVoidConfigConfiguration;
import net.sombrius.thedeepvoid.entity.FalseHydraEntity;
import net.sombrius.thedeepvoid.init.TheDeepVoidModEntities;
import net.sombrius.thedeepvoid.procedures.FalseHydraSummonArmsProcedure;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 修复 FalseHydraSummonArmsProcedure 的 MCR-54 动态随机循环边界、延迟回调缺存活校验与客户端多余排程问题。
 */
@Mixin(FalseHydraSummonArmsProcedure.class)
public abstract class FalseHydraSummonArmsMcr54FixMixin {

    @Unique
    private static final TagKey<EntityType<?>> TDV_TAG_BOSS =
            TagKey.create(Registries.ENTITY_TYPE, new ResourceLocation("the_deep_void", "boss"));

    @Unique
    private static final ResourceKey<net.minecraft.world.damagesource.DamageType> TDV_DMG_BOSS_ATTACK =
            ResourceKey.create(Registries.DAMAGE_TYPE, new ResourceLocation("the_deep_void", "boss_attack"));

    @Inject(method = "execute", at = @At("HEAD"), cancellable = true, remap = false)
    private static void tdvbugfix$fixHydraSummonArms(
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
        if (!(world instanceof ServerLevel serverLevel) || entity == null || !entity.isAlive()) {
            return;
        }

        if (entity instanceof FalseHydraEntity hydra) {
            hydra.setAnimation("empty");
            hydra.setAnimation("animation.falseHydra_arms");
        }

        TheDeepVoidMod.queueServerWork(15, () -> {
            if (!entity.isAlive() || entity.isRemoved()) {
                return;
            }
            RandomSource random = serverLevel.getRandom();
            double bx = entity.getX();
            double by = entity.getY();
            double bz = entity.getZ();
            serverLevel.explode(null, bx, by, bz, 0.0F, Level.ExplosionInteraction.NONE);

            boolean lowHealth = entity instanceof LivingEntity living && living.getHealth() <= living.getMaxHealth() / 2.1F;
            int armAttempts = lowHealth ? 9 : 7;

            Vec3 bossCenter = new Vec3(bx, by, bz);
            for (Player player : serverLevel.getEntitiesOfClass(Player.class, new AABB(bossCenter, bossCenter).inflate(21.0), Player::isAlive)) {
                for (int i = 0; i < armAttempts; i++) {
                    double ax = player.getX() + Mth.nextInt(random, -9, 9);
                    double ay = player.getY() + Mth.nextInt(random, -1, 1);
                    double az = player.getZ() + Mth.nextInt(random, -9, 9);
                    BlockPos spawnPos = BlockPos.containing(ax, ay, az);
                    if (serverLevel.isEmptyBlock(spawnPos) && serverLevel.getBlockState(spawnPos.below()).canOcclude()) {
                        Entity arm = TheDeepVoidModEntities.FALSE_HYDRA_ARM.get().create(
                                serverLevel, null, null, spawnPos, MobSpawnType.MOB_SUMMONED, false, false);
                        if (arm != null) {
                            arm.setYRot(random.nextFloat() * 360.0F);
                            if (arm instanceof Mob armMob) {
                                armMob.setTarget(player);
                            }
                            serverLevel.addFreshEntity(arm);
                        }
                    }
                }
            }

            int strengthBonus = 0;
            if (entity instanceof LivingEntity living) {
                MobEffectInstance strength = living.getEffect(MobEffects.DAMAGE_BOOST);
                if (strength != null) {
                    strengthBonus = strength.getAmplifier();
                }
            }
            float slamDamage = (float) (DeepVoidConfigConfiguration.HYDRAHITGROUND.get() + strengthBonus);
            DamageSource bossDamage = new DamageSource(
                    serverLevel.registryAccess().registryOrThrow(Registries.DAMAGE_TYPE).getHolderOrThrow(TDV_DMG_BOSS_ATTACK),
                    entity
            );

            Vec3 impactCenter = new Vec3(x, y, z);
            for (LivingEntity victim : serverLevel.getEntitiesOfClass(
                    LivingEntity.class,
                    new AABB(impactCenter, impactCenter).inflate(4.5),
                    e -> e.isAlive() && !e.getType().is(TDV_TAG_BOSS))) {
                victim.hurt(bossDamage, slamDamage);
            }

            int groundBlockId = Block.getId(serverLevel.getBlockState(BlockPos.containing(bx, by - 1.0, bz)));
            for (int i = 0; i < 24; i++) {
                serverLevel.levelEvent(
                        2001,
                        BlockPos.containing(bx + Mth.nextInt(random, -5, 5) + 0.5, by, bz + Mth.nextInt(random, -5, 5) + 0.5),
                        groundBlockId
                );
            }

            // 前置求值落尸生成数量，彻底修复 MCR-54 动态随机循环边界
            int corpseCount = Mth.nextInt(random, 6, 12);
            BlockPos corpsePos = BlockPos.containing(bx, by + 1.0, bz);
            for (int i = 0; i < corpseCount; i++) {
                Entity corpse = TheDeepVoidModEntities.FALLING_CORPSE.get().spawn(serverLevel, corpsePos, MobSpawnType.MOB_SUMMONED);
                if (corpse != null) {
                    corpse.setYRot((float) Mth.nextDouble(random, -1.0, 1.0));
                    corpse.setYBodyRot((float) Mth.nextDouble(random, -1.0, 1.0));
                    corpse.setYHeadRot((float) Mth.nextDouble(random, -1.0, 1.0));
                    corpse.setXRot((float) Mth.nextDouble(random, -1.0, 1.0));
                    corpse.setDeltaMovement(
                            Mth.nextDouble(random, -1.0, 1.0),
                            Mth.nextDouble(random, 0.25, 1.0),
                            Mth.nextDouble(random, -1.0, 1.0)
                    );
                }
            }
        });
    }
}
