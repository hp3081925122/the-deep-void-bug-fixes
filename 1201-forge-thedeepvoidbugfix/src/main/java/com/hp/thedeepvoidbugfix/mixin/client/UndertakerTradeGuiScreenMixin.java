package com.hp.thedeepvoidbugfix.mixin.client;

import com.hp.thedeepvoidbugfix.config.TdvBugFixConfig;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.sombrius.thedeepvoid.client.gui.UndertakerTradeGuiScreen;
import net.sombrius.thedeepvoid.procedures.UndertakerButton1StockProcedure;
import net.sombrius.thedeepvoid.procedures.UndertakerButton2StockProcedure;
import net.sombrius.thedeepvoid.procedures.UndertakerButton3StockProcedure;
import net.sombrius.thedeepvoid.procedures.UndertakerButton4StockProcedure;
import net.sombrius.thedeepvoid.procedures.UndertakerButton5StockProcedure;
import net.sombrius.thedeepvoid.procedures.UndertakerButton6StockProcedure;
import net.sombrius.thedeepvoid.procedures.UndertakerShowNormalScaleProcedure;
import net.sombrius.thedeepvoid.procedures.UndertakerShowScaleProcedure;
import net.sombrius.thedeepvoid.world.inventory.UndertakerTradeGuiMenu;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 修复 UndertakerTradeGuiScreen 静态 guistate 持有匿名 ImageButton（间接锁死 ClientLevel/LocalPlayer）导致的严重内存泄漏，
 * 并缓存 renderBg 中每帧最多 10 次重复构造的 ResourceLocation（B5-P1）。
 */
@Mixin(UndertakerTradeGuiScreen.class)
public abstract class UndertakerTradeGuiScreenMixin extends AbstractContainerScreen<UndertakerTradeGuiMenu> {

    @Shadow(remap = false)
    @Final
    private static ResourceLocation texture;

    @Shadow(remap = false)
    @Final
    private Player entity;

    @Unique
    private static final ResourceLocation TDV_TEX_SCALE = new ResourceLocation("the_deep_void", "textures/screens/scale.png");
    @Unique
    private static final ResourceLocation TDV_TEX_COINS = new ResourceLocation("the_deep_void", "textures/screens/bundle_of_coins.png");
    @Unique
    private static final ResourceLocation TDV_TEX_ONYX = new ResourceLocation("the_deep_void", "textures/screens/onyx.png");
    @Unique
    private static final ResourceLocation TDV_TEX_SCALE_DENY = new ResourceLocation("the_deep_void", "textures/screens/scale_deny.png");
    @Unique
    private static final ResourceLocation TDV_TEX_OUT_OF_STOCK = new ResourceLocation("the_deep_void", "textures/screens/button_out_of_stock.png");

    protected UndertakerTradeGuiScreenMixin(UndertakerTradeGuiMenu menu, Inventory inv, Component title) {
        super(menu, inv, title);
    }

    @Inject(method = "renderBg", at = @At("HEAD"), cancellable = true)
    private void tdvbugfix$cacheUndertakerRenderBg(GuiGraphics guiGraphics, float partialTicks, int gx, int gy, CallbackInfo ci) {
        if (!TdvBugFixConfig.isClientHudAndFogFixEnabled()) {
            return;
        }
        ci.cancel();
        RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        guiGraphics.blit(texture, this.leftPos, this.topPos, 0.0F, 0.0F, this.imageWidth, this.imageHeight, this.imageWidth, this.imageHeight);
        if (UndertakerShowNormalScaleProcedure.execute(this.entity)) {
            guiGraphics.blit(TDV_TEX_SCALE, this.leftPos + 144, this.topPos + 31, 0.0F, 0.0F, 28, 21, 28, 21);
        }
        guiGraphics.blit(TDV_TEX_COINS, this.leftPos + 74, this.topPos + 21, 0.0F, 0.0F, 34, 34, 34, 34);
        guiGraphics.blit(TDV_TEX_ONYX, this.leftPos + 114, this.topPos + 35, 0.0F, 0.0F, 16, 16, 16, 16);
        if (UndertakerShowScaleProcedure.execute(this.entity)) {
            guiGraphics.blit(TDV_TEX_SCALE_DENY, this.leftPos + 144, this.topPos + 31, 0.0F, 0.0F, 28, 21, 28, 21);
        }
        if (UndertakerButton1StockProcedure.execute(this.entity)) {
            guiGraphics.blit(TDV_TEX_OUT_OF_STOCK, this.leftPos + 4, this.topPos + 18, 0.0F, 0.0F, 68, 20, 68, 20);
        }
        if (UndertakerButton2StockProcedure.execute(this.entity)) {
            guiGraphics.blit(TDV_TEX_OUT_OF_STOCK, this.leftPos + 4, this.topPos + 38, 0.0F, 0.0F, 68, 20, 68, 20);
        }
        if (UndertakerButton3StockProcedure.execute(this.entity)) {
            guiGraphics.blit(TDV_TEX_OUT_OF_STOCK, this.leftPos + 4, this.topPos + 58, 0.0F, 0.0F, 68, 20, 68, 20);
        }
        if (UndertakerButton4StockProcedure.execute(this.entity)) {
            guiGraphics.blit(TDV_TEX_OUT_OF_STOCK, this.leftPos + 4, this.topPos + 78, 0.0F, 0.0F, 68, 20, 68, 20);
        }
        if (UndertakerButton5StockProcedure.execute(this.entity)) {
            guiGraphics.blit(TDV_TEX_OUT_OF_STOCK, this.leftPos + 4, this.topPos + 98, 0.0F, 0.0F, 68, 20, 68, 20);
        }
        if (UndertakerButton6StockProcedure.execute(this.entity)) {
            guiGraphics.blit(TDV_TEX_OUT_OF_STOCK, this.leftPos + 4, this.topPos + 118, 0.0F, 0.0F, 68, 20, 68, 20);
        }
        RenderSystem.disableBlend();
    }

    @Override
    public void removed() {
        super.removed();
        if (TdvBugFixConfig.isClientHudAndFogFixEnabled()) {
            UndertakerTradeGuiMenu.guistate.clear();
        }
    }
}
