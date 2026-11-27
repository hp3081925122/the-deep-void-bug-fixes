package com.hp.thedeepvoidbugfix.mixin.client;

import com.hp.thedeepvoidbugfix.config.TdvBugFixConfig;
import net.minecraft.client.model.geom.EntityModelSet;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * 缓存 12 个原版 MobRenderer 匿名发光/覆盖层（共 14 处）的 bakeLayer 结果，
 * 彻底消除每渲染帧对每个可见实体重建完整 ModelPart 树导致的 GC 抖动与掉帧（MCR-37）。
 * 自动追踪 EntityModelSet 实例引用，完整支持资源包重载（F3+T）。
 */
@Mixin(targets = {
        "net.sombrius.thedeepvoid.client.renderer.AmalgamRenderer$1",
        "net.sombrius.thedeepvoid.client.renderer.AmalgamRenderer$2",
        "net.sombrius.thedeepvoid.client.renderer.BuiltBigOverseerPillarRenderer$1",
        "net.sombrius.thedeepvoid.client.renderer.BuiltOverseerPillarRenderer$1",
        "net.sombrius.thedeepvoid.client.renderer.DarkSteelFlailRenderer$1",
        "net.sombrius.thedeepvoid.client.renderer.DarkSteelFlailRenderer$2",
        "net.sombrius.thedeepvoid.client.renderer.DeathMawHiddenRenderer$1",
        "net.sombrius.thedeepvoid.client.renderer.GhostlyNightmareRenderer$1",
        "net.sombrius.thedeepvoid.client.renderer.HandSpawnRenderer$1",
        "net.sombrius.thedeepvoid.client.renderer.OverseerBigPillarRenderer$1",
        "net.sombrius.thedeepvoid.client.renderer.OverseerPillarRenderer$1",
        "net.sombrius.thedeepvoid.client.renderer.PlayerCageRenderer$1",
        "net.sombrius.thedeepvoid.client.renderer.SoulOrbRenderer$1",
        "net.sombrius.thedeepvoid.client.renderer.SulfurTntEntityRenderer$1"
})
public abstract class EntityLayerBakeLayerCacheMixin {

    @Unique
    private EntityModelSet tdvbugfix$cachedModelSet;

    @Unique
    private ModelLayerLocation tdvbugfix$cachedLocation;

    @Unique
    private ModelPart tdvbugfix$cachedPart;

    @Redirect(
            method = "render",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/client/model/geom/EntityModelSet;bakeLayer(Lnet/minecraft/client/model/geom/ModelLayerLocation;)Lnet/minecraft/client/model/geom/ModelPart;",
                    remap = true
            ),
            remap = false,
            require = 0
    )
    private ModelPart tdvbugfix$cacheLayerBake(EntityModelSet modelSet, ModelLayerLocation layerLocation) {
        if (!TdvBugFixConfig.isClientRenderOptimizationEnabled()) {
            return modelSet.bakeLayer(layerLocation);
        }
        if (this.tdvbugfix$cachedPart == null
                || this.tdvbugfix$cachedModelSet != modelSet
                || !layerLocation.equals(this.tdvbugfix$cachedLocation)) {
            this.tdvbugfix$cachedModelSet = modelSet;
            this.tdvbugfix$cachedLocation = layerLocation;
            this.tdvbugfix$cachedPart = modelSet.bakeLayer(layerLocation);
        }
        return this.tdvbugfix$cachedPart;
    }
}
