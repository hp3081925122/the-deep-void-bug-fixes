package com.hp.thedeepvoidbugfix.mixin.client;

import com.hp.thedeepvoidbugfix.config.TdvBugFixConfig;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;
import net.sombrius.thedeepvoid.client.gui.NecrosedSkinBackpackGUIScreen;
import net.sombrius.thedeepvoid.world.inventory.NecrosedSkinBackpackGUIMenu;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 修复 NecrosedSkinBackpackGUIScreen 静态 guistate 持有客户端按钮导致的内存泄漏，
 * 并缓存 renderBg 中每帧重复构造的 ResourceLocation（B5-P1）。
 */
@Mixin(NecrosedSkinBackpackGUIScreen.class)
public abstract class NecrosedSkinBackpackGuiScreenMixin extends AbstractContainerScreen<NecrosedSkinBackpackGUIMenu> {

    @Shadow(remap = false)
    @Final
    private static ResourceLocation texture;

    @Unique
    private static final ResourceLocation TDV_TEX_TOOL_SLOT =
            new ResourceLocation("the_deep_void", "textures/screens/gui_tool_slot.png");

    protected NecrosedSkinBackpackGuiScreenMixin(NecrosedSkinBackpackGUIMenu menu, Inventory inv, Component title) {
        super(menu, inv, title);
    }

    @Inject(method = "renderBg", at = @At("HEAD"), cancellable = true)
    private void tdvbugfix$cacheBackpackRenderBg(GuiGraphics guiGraphics, float partialTicks, int gx, int gy, CallbackInfo ci) {
        if (!TdvBugFixConfig.isClientHudAndFogFixEnabled()) {
            return;
        }
        ci.cancel();
        RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        guiGraphics.blit(texture, this.leftPos, this.topPos, 0.0F, 0.0F, this.imageWidth, this.imageHeight, this.imageWidth, this.imageHeight);
        guiGraphics.blit(TDV_TEX_TOOL_SLOT, this.leftPos - 17, this.topPos + 15, 0.0F, 0.0F, 18, 18, 18, 18);
        guiGraphics.blit(TDV_TEX_TOOL_SLOT, this.leftPos - 17, this.topPos + 33, 0.0F, 0.0F, 18, 18, 18, 18);
        guiGraphics.blit(TDV_TEX_TOOL_SLOT, this.leftPos - 17, this.topPos + 51, 0.0F, 0.0F, 18, 18, 18, 18);
        guiGraphics.blit(TDV_TEX_TOOL_SLOT, this.leftPos - 17, this.topPos + 69, 0.0F, 0.0F, 18, 18, 18, 18);
        RenderSystem.disableBlend();
    }

    @Override
    public void removed() {
        super.removed();
        if (TdvBugFixConfig.isClientHudAndFogFixEnabled()) {
            NecrosedSkinBackpackGUIMenu.guistate.clear();
        }
    }
}
