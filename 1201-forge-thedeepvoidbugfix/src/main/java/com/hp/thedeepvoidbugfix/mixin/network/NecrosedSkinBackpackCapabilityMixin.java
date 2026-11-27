package com.hp.thedeepvoidbugfix.mixin.network;

import com.hp.thedeepvoidbugfix.config.TdvBugFixConfig;
import com.hp.thedeepvoidbugfix.helper.TdvBackpackHelper;
import net.minecraftforge.items.ItemStackHandler;
import net.sombrius.thedeepvoid.item.inventory.NecrosedSkinBackpackInventoryCapability;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * 修复 MCR-06：加固坏死皮背包底层 ItemStackHandler#isItemValid，
 * 拦截潜影盒、所有 canFitInsideContainerItems() == false 的容器物品与 #the_deep_void:containers 标签，防嵌套刷物与 NBT 超限。
 */
@Mixin(value = NecrosedSkinBackpackInventoryCapability.class, remap = false)
public abstract class NecrosedSkinBackpackCapabilityMixin {

    @Inject(method = "createItemHandler", at = @At("HEAD"), cancellable = true)
    private void tdvbugfix$createSafeItemHandler(CallbackInfoReturnable<ItemStackHandler> cir) {
        if (!TdvBugFixConfig.isContainerAndPacketFixesEnabled()) {
            return;
        }
        cir.setReturnValue(TdvBackpackHelper.createSafeBackpackItemHandler());
    }
}
