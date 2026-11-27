package com.hp.thedeepvoidbugfix.mixin.client;

import com.hp.thedeepvoidbugfix.config.TdvBugFixConfig;
import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.client.event.RenderGuiEvent;
import net.sombrius.thedeepvoid.client.screens.AnxietyHeartbeatSecondOverlay;
import net.sombrius.thedeepvoid.procedures.AnxietyHeartbeatSecondProcedureProcedure;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 修复 AnxietyHeartbeatSecondOverlay 无条件空跑 GL 状态切换、忽略 hideGui 与每帧新建 ResourceLocation（MCR-39）。
 */
@Mixin(AnxietyHeartbeatSecondOverlay.class)
public abstract class AnxietyHeartbeatSecondOverlayMixin {

    @Unique
    private static final ResourceLocation TDV_TEXTURE =
            new ResourceLocation("the_deep_void", "textures/screens/anxiety5.png");

    @Inject(method = "eventHandler", at = @At("HEAD"), cancellable = true, remap = false)
    private static void tdvbugfix$shortCircuitOverlay(RenderGuiEvent.Pre event, CallbackInfo ci) {
        if (!TdvBugFixConfig.isClientHudAndFogFixEnabled()) {
            return;
        }
        ci.cancel();
        Minecraft mc = Minecraft.getInstance();
        Player player = mc.player;
        if (mc.options.hideGui || player == null
                || !AnxietyHeartbeatSecondProcedureProcedure.execute(player.level(), player.getX(), player.getY(), player.getZ(), player)) {
            return;
        }

        int w = event.getWindow().getGuiScaledWidth();
        int h = event.getWindow().getGuiScaledHeight();
        RenderSystem.disableDepthTest();
        RenderSystem.depthMask(false);
        RenderSystem.enableBlend();
        RenderSystem.setShader(GameRenderer::getPositionTexShader);
        RenderSystem.blendFuncSeparate(
                GlStateManager.SourceFactor.SRC_ALPHA,
                GlStateManager.DestFactor.ONE_MINUS_SRC_ALPHA,
                GlStateManager.SourceFactor.ONE,
                GlStateManager.DestFactor.ZERO
        );
        RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
        event.getGuiGraphics().blit(TDV_TEXTURE, 0, 0, 0.0F, 0.0F, w, h, w, h);
        RenderSystem.depthMask(true);
        RenderSystem.defaultBlendFunc();
        RenderSystem.enableDepthTest();
        RenderSystem.disableBlend();
        RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
    }
}
