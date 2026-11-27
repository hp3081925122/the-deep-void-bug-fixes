package com.hp.thedeepvoidbugfix.mixin.procedure.perf;

import com.hp.thedeepvoidbugfix.config.TdvBugFixConfig;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.registries.ForgeRegistries;
import net.sombrius.thedeepvoid.entity.BabyBoneCrawlerEntity;
import net.sombrius.thedeepvoid.entity.BlackFlyEntity;
import net.sombrius.thedeepvoid.init.TheDeepVoidModBlocks;
import net.sombrius.thedeepvoid.init.TheDeepVoidModEntities;
import net.sombrius.thedeepvoid.procedures.BoneCrawlerEggEntityWalksOnTheBlockProcedure;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.Map;

/**
 * 修复 BoneCrawlerEggEntityWalksOnTheBlockProcedure 的 MCR-54 动态随机循环边界、MCR-03 与缺服务端守卫问题。
 */
@Mixin(BoneCrawlerEggEntityWalksOnTheBlockProcedure.class)
public abstract class BoneCrawlerEggWalkMcr54FixMixin {

    @Unique
    private static final ResourceLocation TDV_SOUND_PARASITE =
            new ResourceLocation("the_deep_void", "parasite_enters_host");

    @SuppressWarnings({"rawtypes", "unchecked"})
    @Inject(method = "execute", at = @At("HEAD"), cancellable = true, remap = false)
    private static void tdvbugfix$fixEggWalkLoop(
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
        if (!(world instanceof ServerLevel serverLevel) || entity == null) {
            return;
        }

        BlockPos pos = BlockPos.containing(x, y, z);
        RandomSource random = serverLevel.getRandom();

        boolean isCreativeOrSpectator = entity instanceof Player player && (player.isCreative() || player.isSpectator());
        if (!isCreativeOrSpectator && !(entity instanceof BlackFlyEntity)) {
            serverLevel.destroyBlock(pos, false);
            int count = Mth.nextInt(random, 2, 6);
            for (int i = 0; i < count; i++) {
                Entity baby = TheDeepVoidModEntities.BABY_BONE_CRAWLER.get().spawn(serverLevel, pos, MobSpawnType.MOB_SUMMONED);
                if (baby != null) {
                    baby.setYRot(random.nextFloat() * 360.0F);
                }
            }
        }

        if (entity instanceof BlackFlyEntity) {
            BlockState oldState = serverLevel.getBlockState(pos);
            BlockState newState = TheDeepVoidModBlocks.INFESTED_BONE_CRAWLER_EGG.get().defaultBlockState();
            for (Map.Entry<Property<?>, Comparable<?>> entry : oldState.getValues().entrySet()) {
                Property targetProp = newState.getBlock().getStateDefinition().getProperty(entry.getKey().getName());
                if (targetProp != null && newState.hasProperty(targetProp)) {
                    try {
                        newState = newState.setValue(targetProp, (Comparable) entry.getValue());
                    } catch (Exception ignored) {
                    }
                }
            }
            serverLevel.setBlock(pos, newState, 3);
            SoundEvent sound = ForgeRegistries.SOUND_EVENTS.getValue(TDV_SOUND_PARASITE);
            if (sound != null) {
                serverLevel.playSound(null, pos, sound, SoundSource.BLOCKS, 1.0F, (float) Mth.nextDouble(random, 1.1, 1.25));
            }

            Vec3 center = new Vec3(x, y, z);
            for (BabyBoneCrawlerEntity baby : serverLevel.getEntitiesOfClass(
                    BabyBoneCrawlerEntity.class, new AABB(center, center).inflate(1.0), Entity::isAlive)) {
                baby.discard();
            }
        }
    }
}
