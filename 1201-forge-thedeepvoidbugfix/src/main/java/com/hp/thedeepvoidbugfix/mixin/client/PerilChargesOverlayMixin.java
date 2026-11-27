package com.hp.thedeepvoidbugfix.mixin.client;

import com.hp.thedeepvoidbugfix.config.TdvBugFixConfig;
import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.client.event.RenderGuiEvent;
import net.sombrius.thedeepvoid.client.screens.PerilChargesOverlay;
import net.sombrius.thedeepvoid.init.TheDeepVoidModItems;
import net.sombrius.thedeepvoid.procedures.PerilChargesDisplayOverlayIngameProcedure;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 修复 PerilChargesOverlay 无条件空跑 11 次 GL 状态切换、忽略 hideGui、
 * 每帧新建 5~10 个 ResourceLocation 以及触发 5 个 Skull 条件污染 NBT 的问题（MCR-39/MCR-22）。
 */
@Mixin(PerilChargesOverlay.class)
public abstract class PerilChargesOverlayMixin {

    @Unique
    private static final ResourceLocation TDV_TEX_EMPTY_SKULL =
            new ResourceLocation("the_deep_void", "textures/screens/peril_skull_empty.png");

    @Unique
    private static final ResourceLocation TDV_TEX_FULL_SKULL =
            new ResourceLocation("the_deep_void", "textures/screens/peril_full_skull.png");

    @Inject(method = "eventHandler", at = @At("HEAD"), cancellable = true, remap = false)
    private static void tdvbugfix$optimizePerilChargesOverlay(RenderGuiEvent.Pre event, CallbackInfo ci) {
        if (!TdvBugFixConfig.isClientHudAndFogFixEnabled()) {
            return;
        }
        ci.cancel();
        Minecraft mc = Minecraft.getInstance();
        Player player = mc.player;
        if (mc.options.hideGui || player == null || !PerilChargesDisplayOverlayIngameProcedure.execute(player)) {
            return;
        }

        // 只读检查 adrenaline 充能值，彻底避免 getOrCreateTag() 污染主副手物品
        double adrenaline = 0.0;
        Item perilItem = TheDeepVoidModItems.PERIL.get();
        ItemStack main = player.getMainHandItem();
        if (main.getItem() == perilItem) {
            if (main.hasTag() && main.getTag() != null) {
                adrenaline = main.getTag().getDouble("adrenaline");
            }
        } else {
            ItemStack off = player.getOffhandItem();
            if (off.getItem() == perilItem && off.hasTag() && off.getTag() != null) {
                adrenaline = off.getTag().getDouble("adrenaline");
            }
        }

        int halfW = event.getWindow().getGuiScaledWidth() / 2;
        int baseY = event.getWindow().getGuiScaledHeight() / 2 + 16;
        GuiGraphics graphics = event.getGuiGraphics();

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

        for (int i = 0; i < 5; i++) {
            int drawX = halfW - 25 + i * 10;
            graphics.blit(TDV_TEX_EMPTY_SKULL, drawX, baseY, 0.0F, 0.0F, 9, 9, 9, 9);
            if (adrenaline >= i + 1) {
                graphics.blit(TDV_TEX_FULL_SKULL, drawX, baseY, 0.0F, 0.0F, 9, 9, 9, 9);
            }
        }

        RenderSystem.depthMask(true);
        RenderSystem.defaultBlendFunc();
        RenderSystem.enableDepthTest();
        RenderSystem.disableBlend();
        RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
    }
}
