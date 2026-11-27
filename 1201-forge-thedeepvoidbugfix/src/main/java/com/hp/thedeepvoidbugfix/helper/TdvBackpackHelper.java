package com.hp.thedeepvoidbugfix.helper;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.CraftingMenu;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.ShulkerBoxBlock;
import net.minecraftforge.items.ItemStackHandler;
import net.sombrius.thedeepvoid.init.TheDeepVoidModItems;
import org.jetbrains.annotations.NotNull;

/**
 * 坏死皮背包安全辅助类（位于 mixin 包之外，避免匿名内部类在 Mixin 所属包内触发 IllegalClassLoadError）。
 */
public final class TdvBackpackHelper {

    private static final TagKey<Item> TDV_CONTAINERS_TAG =
            ItemTags.create(new ResourceLocation("the_deep_void", "containers"));

    private TdvBackpackHelper() {
    }

    public static ItemStackHandler createSafeBackpackItemHandler() {
        return new SafeBackpackItemStackHandler();
    }

    public static CraftingMenu createPortableCraftingMenu(int containerId, Inventory playerInventory, ContainerLevelAccess access) {
        return new PortableBackpackCraftingMenu(containerId, playerInventory, access);
    }

    private static final class SafeBackpackItemStackHandler extends ItemStackHandler {

        private SafeBackpackItemStackHandler() {
            super(40);
        }

        @Override
        public int getSlotLimit(int slot) {
            return 64;
        }

        @Override
        public boolean isItemValid(int slot, @NotNull ItemStack stack) {
            if (stack.isEmpty()) {
                return true;
            }
            if (stack.is(TheDeepVoidModItems.NECROSED_SKIN_BACKPACK.get())) {
                return false;
            }
            if (stack.is(TDV_CONTAINERS_TAG)) {
                return false;
            }
            if (!stack.getItem().canFitInsideContainerItems()) {
                return false;
            }
            if (stack.getItem() instanceof BlockItem blockItem && blockItem.getBlock() instanceof ShulkerBoxBlock) {
                return false;
            }
            return true;
        }

        @Override
        public void setSize(int size) {
            // 保持固定 40 格容量不被反序列化篡改
        }
    }

    private static final class PortableBackpackCraftingMenu extends CraftingMenu {

        private PortableBackpackCraftingMenu(int containerId, Inventory playerInventory, ContainerLevelAccess access) {
            super(containerId, playerInventory, access);
        }

        @Override
        public boolean stillValid(Player checkPlayer) {
            return checkPlayer.isAlive()
                    && !checkPlayer.isSpectator()
                    && (checkPlayer.getMainHandItem().is(TheDeepVoidModItems.NECROSED_SKIN_BACKPACK.get())
                    || checkPlayer.getOffhandItem().is(TheDeepVoidModItems.NECROSED_SKIN_BACKPACK.get()));
        }
    }
}
