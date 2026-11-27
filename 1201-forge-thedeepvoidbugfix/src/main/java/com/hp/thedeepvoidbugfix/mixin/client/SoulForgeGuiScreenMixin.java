package com.hp.thedeepvoidbugfix.mixin.client;

import com.hp.thedeepvoidbugfix.config.TdvBugFixConfig;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;
import net.sombrius.thedeepvoid.client.gui.SoulForgeGUIScreen;
import net.sombrius.thedeepvoid.world.inventory.SoulForgeGUIMenu;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 修复 SoulForgeGUIScreen 静态 guistate 清理缺失并缓存 renderBg 中的 5 个静态 ResourceLocation（B5-P1）。
 */
@Mixin(SoulForgeGUIScreen.class)
public abstract class SoulForgeGuiScreenMixin extends AbstractContainerScreen<SoulForgeGUIMenu> {

    @Shadow(remap = false)
    @Final
    private static ResourceLocation texture;

    @Unique
    private static final ResourceLocation TDV_TEX_PLUS = new ResourceLocation("the_deep_void", "textures/screens/plus.png");
    @Unique
    private static final ResourceLocation TDV_TEX_ARROW = new ResourceLocation("the_deep_void", "textures/screens/arrow.png");
    @Unique
    private static final ResourceLocation TDV_TEX_HAMMER = new ResourceLocation("the_deep_void", "textures/screens/soul_hammer.png");
    @Unique
    private static final ResourceLocation TDV_TEX_SHARD = new ResourceLocation("the_deep_void", "textures/screens/soul_shard_icon.png");
    @Unique
    private static final ResourceLocation TDV_TEX_INGOT = new ResourceLocation("the_deep_void", "textures/screens/netherite_ingot_icon.png");

    protected SoulForgeGuiScreenMixin(SoulForgeGUIMenu menu, Inventory inv, Component title) {
        super(menu, inv, title);
    }

    @Inject(method = "renderBg", at = @At("HEAD"), cancellable = true)
    private void tdvbugfix$cacheSoulForgeRenderBg(GuiGraphics guiGraphics, float partialTicks, int gx, int gy, CallbackInfo ci) {
        if (!TdvBugFixConfig.isClientHudAndFogFixEnabled()) {
            return;
        }
        ci.cancel();
        RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        guiGraphics.blit(texture, this.leftPos, this.topPos, 0.0F, 0.0F, this.imageWidth, this.imageHeight, this.imageWidth, this.imageHeight);
        guiGraphics.blit(TDV_TEX_PLUS, this.leftPos + 49, this.topPos + 45, 0.0F, 0.0F, 13, 13, 13, 13);
        guiGraphics.blit(TDV_TEX_ARROW, this.leftPos + 93, this.topPos + 40, 0.0F, 0.0F, 22, 22, 22, 22);
        guiGraphics.blit(TDV_TEX_HAMMER, this.leftPos + 15, this.topPos + 7, 0.0F, 0.0F, 30, 30, 30, 30);
        guiGraphics.blit(TDV_TEX_SHARD, this.leftPos + 25, this.topPos + 44, 0.0F, 0.0F, 16, 16, 16, 16);
        guiGraphics.blit(TDV_TEX_INGOT, this.leftPos + 70, this.topPos + 44, 0.0F, 0.0F, 16, 16, 16, 16);
        RenderSystem.disableBlend();
    }

    @Override
    public void removed() {
        super.removed();
        if (TdvBugFixConfig.isClientHudAndFogFixEnabled()) {
            SoulForgeGUIMenu.guistate.clear();
        }
    }
}
