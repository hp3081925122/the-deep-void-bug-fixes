package com.hp.thedeepvoidbugfix.mixin.client;

import com.hp.thedeepvoidbugfix.config.TdvBugFixConfig;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.sombrius.thedeepvoid.client.gui.VoidBagGuiScreen;
import net.sombrius.thedeepvoid.world.inventory.VoidBagGuiMenu;
import org.spongepowered.asm.mixin.Mixin;

/**
 * 在 VoidBagGuiScreen 关闭时清空静态 guistate 映射防止状态滞留（B5-P1）。
 */
@Mixin(VoidBagGuiScreen.class)
public abstract class VoidBagGuiScreenMixin extends AbstractContainerScreen<VoidBagGuiMenu> {

    protected VoidBagGuiScreenMixin(VoidBagGuiMenu menu, Inventory inv, Component title) {
        super(menu, inv, title);
    }

    @Override
    public void removed() {
        super.removed();
        if (TdvBugFixConfig.isClientHudAndFogFixEnabled()) {
            VoidBagGuiMenu.guistate.clear();
        }
    }
}
