package com.hp.thedeepvoidbugfix.client;

import com.hp.thedeepvoidbugfix.config.TdvBugFixConfig;
import net.minecraft.world.entity.Entity;
import net.sombrius.thedeepvoid.client.renderer.FalseHydraSingingRenderer;
import net.sombrius.thedeepvoid.client.renderer.GiantShadowHandRenderer;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import software.bernie.geckolib.constant.DataTickets;
import software.bernie.geckolib.core.animatable.model.CoreGeoBone;
import software.bernie.geckolib.core.animation.AnimationState;
import software.bernie.geckolib.model.GeoModel;
import software.bernie.geckolib.model.data.EntityModelData;
import software.bernie.geckolib.renderer.GeoEntityRenderer;

import java.lang.reflect.Field;

/**
 * 客户端 GeckoLib 渲染辅助工具（位于 mixin 包之外，避免客户端 Mixin 加载外层非 Mixin 类触发 IllegalClassLoadError）。
 */
public final class TdvClientRenderHelper {

    private static final Field ANIMATABLE_FIELD = resolveAnimatableField();

    private TdvClientRenderHelper() {
    }

    private static Field resolveAnimatableField() {
        try {
            Field f = GeoEntityRenderer.class.getDeclaredField("animatable");
            f.setAccessible(true);
            return f;
        } catch (Throwable ignored) {
            return null;
        }
    }

    public static boolean setAnimatableField(GeoEntityRenderer<?> renderer, Entity entity) {
        if (ANIMATABLE_FIELD == null) {
            return false;
        }
        try {
            ANIMATABLE_FIELD.set(renderer, entity);
            return true;
        } catch (Throwable ignored) {
            return false;
        }
    }

    public static boolean shouldUseOpaqueCutout(Object renderer) {
        if (!TdvBugFixConfig.isClientRenderOptimizationEnabled() || renderer == null) {
            return false;
        }
        if (renderer instanceof FalseHydraSingingRenderer || renderer instanceof GiantShadowHandRenderer) {
            return false;
        }
        return renderer.getClass().getName().startsWith("net.sombrius.thedeepvoid.client.renderer.");
    }

    public static void applyHeadRotation(GeoModel<?> model, AnimationState<?> animationState, CallbackInfo ci) {
        if (!TdvBugFixConfig.isClientRenderOptimizationEnabled()) {
            return;
        }
        ci.cancel();
        if (animationState == null) {
            return;
        }
        CoreGeoBone head = model.getAnimationProcessor().getBone("Head");
        if (head == null) {
            head = model.getAnimationProcessor().getBone("head");
        }
        if (head == null) {
            return;
        }
        EntityModelData modelData = animationState.getData(DataTickets.ENTITY_MODEL_DATA);
        if (modelData != null) {
            head.setRotX(modelData.headPitch() * ((float) Math.PI / 180.0F));
            head.setRotY(modelData.netHeadYaw() * ((float) Math.PI / 180.0F));
        }
    }
}
