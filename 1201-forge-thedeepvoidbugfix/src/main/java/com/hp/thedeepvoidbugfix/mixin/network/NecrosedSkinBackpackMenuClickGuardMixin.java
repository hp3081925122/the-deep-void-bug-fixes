package com.hp.thedeepvoidbugfix.mixin.network;

import com.hp.thedeepvoidbugfix.config.TdvBugFixConfig;
import net.minecraft.core.NonNullList;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.sombrius.thedeepvoid.init.TheDeepVoidModItems;
import net.sombrius.thedeepvoid.world.inventory.NecrosedSkinBackpackGUIMenu;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 修复 MCR-06：在 AbstractContainerMenu#clicked 拦截打开坏死皮背包期间对当前手持背包本体的
 * 点击、丢弃、快捷转移及数字键/副手 SWAP 换走操作，彻底封堵换包刷物漏洞。
 */
@Mixin(AbstractContainerMenu.class)
public abstract class NecrosedSkinBackpackMenuClickGuardMixin {

    @Shadow
    @Final
    public NonNullList<Slot> slots;

    @Inject(method = "clicked", at = @At("HEAD"), cancellable = true)
    private void tdvbugfix$preventMovingOpenBackpack(int slotId, int button, ClickType clickType, Player player, CallbackInfo ci) {
        if (!TdvBugFixConfig.isContainerAndPacketFixesEnabled()) {
            return;
        }
        if (!((Object) this instanceof NecrosedSkinBackpackGUIMenu) || player == null) {
            return;
        }
        ItemStack mainHand = player.getMainHandItem();
        ItemStack offHand = player.getOffhandItem();
        boolean mainIsBackpack = mainHand.is(TheDeepVoidModItems.NECROSED_SKIN_BACKPACK.get());
        boolean offIsBackpack = offHand.is(TheDeepVoidModItems.NECROSED_SKIN_BACKPACK.get());

        // 拦截 SWAP（数字键 1-9 换走主手背包，或按 F 键交换副手背包）
        if (clickType == ClickType.SWAP) {
            if (button == 40 && (offIsBackpack || mainIsBackpack)) {
                ci.cancel();
                return;
            }
            if (button >= 0 && button < 9) {
                if (mainIsBackpack && button == player.getInventory().selected) {
                    ci.cancel();
                    return;
                }
                ItemStack hotbarStack = player.getInventory().getItem(button);
                if (hotbarStack == mainHand && mainIsBackpack) {
                    ci.cancel();
                    return;
                }
            }
        }

        // 拦截任何直接作用于当前手持背包所在槽位的点击、Shift 移动、丢弃等操作
        if (slotId >= 0 && slotId < this.slots.size()) {
            Slot targetSlot = this.slots.get(slotId);
            if (targetSlot != null) {
                ItemStack stack = targetSlot.getItem();
                if (!stack.isEmpty() && ((mainIsBackpack && stack == mainHand) || (offIsBackpack && stack == offHand))) {
                    ci.cancel();
                }
            }
        }
    }
}
