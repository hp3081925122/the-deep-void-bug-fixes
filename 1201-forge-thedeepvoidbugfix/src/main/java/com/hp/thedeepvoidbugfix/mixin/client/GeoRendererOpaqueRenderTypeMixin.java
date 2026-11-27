package com.hp.thedeepvoidbugfix.mixin.client;

import com.hp.thedeepvoidbugfix.client.TdvClientRenderHelper;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderDispatcher;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.Item;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;
import software.bernie.geckolib.core.animatable.GeoAnimatable;
import software.bernie.geckolib.renderer.GeoArmorRenderer;
import software.bernie.geckolib.renderer.GeoEntityRenderer;

/**
 * 修复 MCR-38：Deep Void 的 108 个不透明实体 GeoEntityRenderer 与 4 个翅膀 GeoArmorRenderer
 * 全部错误覆写为 RenderType.entityTranslucent 导致的深度排序错乱与半透明渲染开销。
 * 严格排除确实包含半透明像素的 FalseHydraSingingRenderer 与 GiantShadowHandRenderer。
 */
public final class GeoRendererOpaqueRenderTypeMixin {

    private GeoRendererOpaqueRenderTypeMixin() {
    }

    @Mixin(EntityRenderDispatcher.class)
    public static abstract class EntityGeoRendererMixin {

        @SuppressWarnings({"unchecked", "rawtypes"})
        @Redirect(
                method = "render",
                at = @At(
                        value = "INVOKE",
                        target = "Lnet/minecraft/client/renderer/entity/EntityRenderer;render(Lnet/minecraft/world/entity/Entity;FFLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;I)V"
                )
        )
        private void tdvbugfix$useCutoutRenderType(
                EntityRenderer renderer,
                Entity entity,
                float entityYaw,
                float partialTick,
                PoseStack poseStack,
                MultiBufferSource bufferSource,
                int packedLight) {
            if (renderer instanceof GeoEntityRenderer geoRenderer
                    && entity instanceof GeoAnimatable animatable
                    && TdvClientRenderHelper.shouldUseOpaqueCutout(geoRenderer)) {
                ResourceLocation texture = geoRenderer.getTextureLocation(entity);
                if (texture != null && TdvClientRenderHelper.setAnimatableField(geoRenderer, entity)) {
                    geoRenderer.defaultRender(
                            poseStack,
                            animatable,
                            bufferSource,
                            RenderType.entityCutoutNoCull(texture),
                            null,
                            entityYaw,
                            partialTick,
                            packedLight
                    );
                    return;
                }
            }
            renderer.render(entity, entityYaw, partialTick, poseStack, bufferSource, packedLight);
        }
    }

    @Mixin(GeoArmorRenderer.class)
    public static abstract class ArmorGeoRendererMixin {

        @SuppressWarnings({"unchecked", "rawtypes"})
        @Redirect(
                method = "renderToBuffer",
                at = @At(
                        value = "INVOKE",
                        target = "Lsoftware/bernie/geckolib/renderer/GeoArmorRenderer;getRenderType(Lnet/minecraft/world/item/Item;Lnet/minecraft/resources/ResourceLocation;Lnet/minecraft/client/renderer/MultiBufferSource;F)Lnet/minecraft/client/renderer/RenderType;",
                        remap = false
                )
        )
        private RenderType tdvbugfix$useArmorCutoutRenderType(
                GeoArmorRenderer instance,
                Item animatable,
                ResourceLocation texture,
                MultiBufferSource bufferSource,
                float partialTick) {
            if (texture != null && TdvClientRenderHelper.shouldUseOpaqueCutout(instance)) {
                return RenderType.entityCutoutNoCull(texture);
            }
            return instance.getRenderType(animatable, texture, bufferSource, partialTick);
        }
    }
}
