package com.hp.thedeepvoidbugfix.mixin.item;

import com.hp.thedeepvoidbugfix.config.TdvBugFixConfig;
import net.minecraft.world.item.ItemStack;
import net.sombrius.thedeepvoid.procedures.VoidriumBulwarkToolInInventoryTickProcedure;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 修复 MCR-22：VoidriumBulwarkToolInInventoryTickProcedure 在物品栈没有 NBT 时提前返回，
 * 避免放置在背包中时每 tick 调用 getOrCreateTag() 创建空 Tag。
 */
@Mixin(value = VoidriumBulwarkToolInInventoryTickProcedure.class, remap = false)
public abstract class VoidriumBulwarkTickNbtMixin {

    @Inject(method = "execute", at = @At("HEAD"), cancellable = true, remap = false)
    private static void tdvbugfix$skipWhenNoTag(ItemStack itemstack, CallbackInfo ci) {
        if (TdvBugFixConfig.isCombatEffectsAndProceduresEnabled() && (itemstack == null || !itemstack.hasTag())) {
            ci.cancel();
        }
    }
}
