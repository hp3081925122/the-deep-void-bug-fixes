package com.hp.thedeepvoidbugfix.mixin.network;

import com.hp.thedeepvoidbugfix.config.TdvBugFixConfig;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.sombrius.thedeepvoid.world.inventory.NecrosedSkinBackpackGUIMenu;
import net.sombrius.thedeepvoid.world.inventory.SoulForgeGUIMenu;
import net.sombrius.thedeepvoid.world.inventory.UndertakerTradeGuiMenu;
import net.sombrius.thedeepvoid.world.inventory.VoidBagGuiMenu;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * 修复 MCR-61：MCreator 1.20.1 为带储物槽的自定义容器菜单覆写的 moveItemStackTo 模板存在参数误传缺陷，
 * 在堆叠合并分支中错误地将槽内已有物品栈（空槽时为 ItemStack.EMPTY）传入 slot.mayPlace(itemstack)，
 * 而未校验待移入的物品栈 incomingStack。
 * 本 Mixin 重定向该合并分支中的第 0 处 Slot#mayPlace 调用，在配置启用时改为调用 slot.mayPlace(incomingStack)。
 */
@Pseudo
@Mixin(value = {
        NecrosedSkinBackpackGUIMenu.class,
        SoulForgeGUIMenu.class,
        UndertakerTradeGuiMenu.class,
        VoidBagGuiMenu.class
}, targets = {
        "net.sombrius.thedeepvoid.world.inventory.FishTrapMenu",
        "net.sombrius.thedeepvoid.world.inventory.FishTrapBoneMenu"
})
public abstract class ContainerMoveItemStackToFixMixin {

    @Redirect(
            method = "moveItemStackTo(Lnet/minecraft/world/item/ItemStack;IIZ)Z",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/world/inventory/Slot;mayPlace(Lnet/minecraft/world/item/ItemStack;)Z",
                    ordinal = 0
            )
    )
    private boolean tdvbugfix$checkIncomingStackInMergeBranch(
            Slot slot,
            ItemStack wrongStack,
            ItemStack incomingStack,
            int startIndex,
            int endIndex,
            boolean reverseDirection
    ) {
        if (TdvBugFixConfig.isContainerAndPacketFixesEnabled()) {
            return slot.mayPlace(incomingStack);
        }
        return slot.mayPlace(wrongStack);
    }
}
