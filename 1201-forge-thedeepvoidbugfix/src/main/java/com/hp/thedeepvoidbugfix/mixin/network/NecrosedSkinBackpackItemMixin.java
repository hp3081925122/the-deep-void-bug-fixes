package com.hp.thedeepvoidbugfix.mixin.network;

import com.hp.thedeepvoidbugfix.config.TdvBugFixConfig;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.items.ItemStackHandler;
import net.sombrius.thedeepvoid.item.NecrosedSkinBackpackItem;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * 修复 MCR-06：
 * 1. readShareTag 在反序列化前校验 nbt != null && nbt.contains("Inventory", Tag.TAG_COMPOUND)，
 *    彻底消除铁砧重命名或附魔背包时因缺失 Inventory 标签引发的空指针崩溃；
 * 2. getShareTag 仅复制原栈 NBT 写入同步标签，不再脏写原物品栈空 NBT。
 */
@Mixin(value = NecrosedSkinBackpackItem.class, remap = false)
public abstract class NecrosedSkinBackpackItemMixin {

    @Inject(method = "getShareTag", at = @At("HEAD"), cancellable = true)
    private void tdvbugfix$safeGetShareTag(ItemStack stack, CallbackInfoReturnable<CompoundTag> cir) {
        if (!TdvBugFixConfig.isContainerAndPacketFixesEnabled()) {
            return;
        }
        cir.cancel();
        CompoundTag copy = stack.hasTag() && stack.getTag() != null ? stack.getTag().copy() : new CompoundTag();
        stack.getCapability(ForgeCapabilities.ITEM_HANDLER, null).ifPresent(handler -> {
            if (handler instanceof ItemStackHandler itemStackHandler) {
                copy.put("Inventory", itemStackHandler.serializeNBT());
            }
        });
        cir.setReturnValue(copy);
    }

    @Inject(method = "readShareTag", at = @At("HEAD"), cancellable = true)
    private void tdvbugfix$safeReadShareTag(ItemStack stack, @Nullable CompoundTag nbt, CallbackInfo ci) {
        if (!TdvBugFixConfig.isContainerAndPacketFixesEnabled()) {
            return;
        }
        ci.cancel();
        stack.setTag(nbt);
        if (nbt != null && nbt.contains("Inventory", Tag.TAG_COMPOUND)) {
            CompoundTag invTag = nbt.getCompound("Inventory");
            stack.getCapability(ForgeCapabilities.ITEM_HANDLER, null).ifPresent(handler -> {
                if (handler instanceof ItemStackHandler itemStackHandler) {
                    itemStackHandler.deserializeNBT(invTag);
                }
            });
        }
    }
}
