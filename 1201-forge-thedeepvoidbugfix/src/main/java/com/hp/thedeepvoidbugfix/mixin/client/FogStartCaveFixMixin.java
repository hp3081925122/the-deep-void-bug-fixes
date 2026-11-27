package com.hp.thedeepvoidbugfix.mixin.client;

import com.hp.thedeepvoidbugfix.config.TdvBugFixConfig;
import com.mojang.blaze3d.shaders.FogShape;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.eventbus.api.Event;
import net.sombrius.thedeepvoid.configuration.DeepVoidConfigConfiguration;
import net.sombrius.thedeepvoid.entity.ApostleBossEntity;
import net.sombrius.thedeepvoid.init.TheDeepVoidModMobEffects;
import net.sombrius.thedeepvoid.procedures.FogStartCaveProcedure;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import javax.annotation.Nullable;

/**
 * 修复 FogStartCaveProcedure 无判空 getConnection()、每渲染帧 22 次重复 getBiome/TagKey 分配
 * 以及 Y 坐标在 (1.0, 2.0] 区间时的雾效断层问题（MCR-49）。
 */
@Mixin(FogStartCaveProcedure.class)
public abstract class FogStartCaveFixMixin {

    @Unique
    private static final ResourceKey<Level> TDV_DIM_DEEP_VOID =
            ResourceKey.create(Registries.DIMENSION, new ResourceLocation("the_deep_void", "deep_void"));
    @Unique
    private static final TagKey<Biome> TDV_TAG_FORCE_FOG =
            TagKey.create(Registries.BIOME, new ResourceLocation("the_deep_void", "force_fog"));

    @Unique
    private static final ResourceLocation TDV_BIOME_GLOOMY = new ResourceLocation("the_deep_void", "gloomy_deathgrounds");
    @Unique
    private static final ResourceLocation TDV_BIOME_STARING = new ResourceLocation("the_deep_void", "staring_hills");
    @Unique
    private static final ResourceLocation TDV_BIOME_GRIM = new ResourceLocation("the_deep_void", "grim_canopy");
    @Unique
    private static final ResourceLocation TDV_BIOME_MARROWS = new ResourceLocation("the_deep_void", "deep_marrows");
    @Unique
    private static final ResourceLocation TDV_BIOME_WATCHING = new ResourceLocation("the_deep_void", "watching_undergrowth");
    @Unique
    private static final ResourceLocation TDV_BIOME_CRAWLER = new ResourceLocation("the_deep_void", "crawler_nest");
    @Unique
    private static final ResourceLocation TDV_BIOME_GAOL = new ResourceLocation("the_deep_void", "gaol_of_heretics");

    @Inject(
            method = "execute(Lnet/minecraftforge/eventbus/api/Event;Lnet/minecraft/world/level/LevelAccessor;DDDLnet/minecraft/world/entity/Entity;)V",
            at = @At("HEAD"),
            cancellable = true,
            remap = false
    )
    private static void tdvbugfix$optimizeCaveFog(
            @Nullable Event event,
            LevelAccessor world,
            double x,
            double y,
            double z,
            Entity entity,
            CallbackInfo ci) {
        if (!TdvBugFixConfig.isClientHudAndFogFixEnabled()) {
            return;
        }
        ci.cancel();
        if (world == null || entity == null || FogStartCaveProcedure.provider == null) {
            return;
        }
        if (!DeepVoidConfigConfiguration.DEEPVOIDFOG.get()) {
            return;
        }

        Holder<Biome> biome = world.getBiome(BlockPos.containing(x, y, z));
        double ey = entity.getY();

        if (entity.level().dimension().equals(TDV_DIM_DEEP_VOID)
                && !(entity instanceof Player player && player.isSpectator())) {
            boolean forceFog = biome.is(TDV_TAG_FORCE_FOG);
            if (ey <= 40.0 && ey >= 1.0 && !forceFog) {
                FogStartCaveProcedure.setShape(FogShape.SPHERE);
            }
            if (ey <= 1.0) {
                if (!(entity instanceof LivingEntity living && living.hasEffect(TheDeepVoidModMobEffects.HALLUCINATE.get()))) {
                    FogStartCaveProcedure.setDistance(10.0F, 20.0F);
                }
            } else if (ey <= 40.0 && !forceFog) {
                if (ey > 38.0) {
                    FogStartCaveProcedure.setDistance(100.0F, 120.0F);
                } else if (ey > 36.0) {
                    FogStartCaveProcedure.setDistance(95.0F, 115.0F);
                } else if (ey > 34.0) {
                    FogStartCaveProcedure.setDistance(90.0F, 110.0F);
                } else if (ey > 32.0) {
                    FogStartCaveProcedure.setDistance(85.0F, 105.0F);
                } else if (ey > 30.0) {
                    FogStartCaveProcedure.setDistance(80.0F, 100.0F);
                } else if (ey > 28.0) {
                    FogStartCaveProcedure.setDistance(75.0F, 95.0F);
                } else if (ey > 26.0) {
                    FogStartCaveProcedure.setDistance(70.0F, 90.0F);
                } else if (ey > 24.0) {
                    FogStartCaveProcedure.setDistance(65.0F, 85.0F);
                } else if (ey > 22.0) {
                    FogStartCaveProcedure.setDistance(60.0F, 80.0F);
                } else if (ey > 20.0) {
                    FogStartCaveProcedure.setDistance(55.0F, 75.0F);
                } else if (ey > 18.0) {
                    FogStartCaveProcedure.setDistance(50.0F, 75.0F);
                } else if (ey > 16.0) {
                    FogStartCaveProcedure.setDistance(45.0F, 70.0F);
                } else if (ey > 14.0) {
                    FogStartCaveProcedure.setDistance(40.0F, 65.0F);
                } else if (ey > 12.0) {
                    FogStartCaveProcedure.setDistance(35.0F, 60.0F);
                } else if (ey > 10.0) {
                    FogStartCaveProcedure.setDistance(30.0F, 55.0F);
                } else if (ey > 8.0) {
                    FogStartCaveProcedure.setDistance(25.0F, 50.0F);
                } else if (ey > 6.0) {
                    FogStartCaveProcedure.setDistance(20.0F, 45.0F);
                } else if (ey > 4.0) {
                    FogStartCaveProcedure.setDistance(15.0F, 40.0F);
                } else if (ey > 3.0) {
                    FogStartCaveProcedure.setDistance(10.0F, 35.0F);
                } else if (ey > 2.0) {
                    FogStartCaveProcedure.setDistance(10.0F, 30.0F);
                } else {
                    FogStartCaveProcedure.setDistance(10.0F, 25.0F);
                }
            }
        }

        if (ey > 40.0) {
            float near = -1.0F;
            float far = -1.0F;
            if (biome.is(TDV_BIOME_GLOOMY) || biome.is(TDV_BIOME_STARING)) {
                near = 80.0F;
                far = 180.0F;
            } else if (biome.is(TDV_BIOME_GRIM) || biome.is(TDV_BIOME_MARROWS) || biome.is(TDV_BIOME_GAOL)) {
                near = 50.0F;
                far = 120.0F;
            } else if (biome.is(TDV_BIOME_WATCHING)) {
                near = 5.0F;
                far = 80.0F;
            } else if (biome.is(TDV_BIOME_CRAWLER)) {
                near = 35.0F;
                far = 100.0F;
            }
            if (near >= 0.0F
                    && world.getEntitiesOfClass(ApostleBossEntity.class, AABB.ofSize(new Vec3(x, y, z), 60.0, 60.0, 60.0), Entity::isAlive).isEmpty()) {
                FogStartCaveProcedure.setDistance(near, far);
                FogStartCaveProcedure.setShape(FogShape.CYLINDER);
            }
        }
    }
}
