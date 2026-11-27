package com.hp.thedeepvoidbugfix.mixin.network;

import com.hp.thedeepvoidbugfix.config.TdvBugFixConfig;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.sombrius.thedeepvoid.init.TheDeepVoidModItems;
import net.sombrius.thedeepvoid.procedures.UndertakerDisableItemPickupProcedure;
import net.sombrius.thedeepvoid.world.inventory.UndertakerTradeGuiMenu;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.Map;

/**
 * 修复 B11-P0-04：加固 UndertakerDisableItemPickupProcedure，
 * 强制校验槽 0 的精确货币类型（1~5 栏须为暗钢币、6 栏须为暗钢碎片）及数量，
 * 服务端严格基于选中交易索引判定，彻底堵死碎片买高价商品与串槽绕过。
 */
@Mixin(value = UndertakerDisableItemPickupProcedure.class, remap = false)
public abstract class UndertakerPickupCheckMixin {

    @Unique
    private static final int[] TDV_GOODS_SLOTS = {2, 3, 4, 5, 10, 12};
    @Unique
    private static final int[] TDV_PRICE_SLOTS = {6, 7, 8, 9, 11, 13};

    @Inject(method = "execute", at = @At("HEAD"), cancellable = true)
    private static void tdvbugfix$strictCurrencyAndSlotPickupCheck(Entity entity, CallbackInfoReturnable<Boolean> cir) {
        if (!TdvBugFixConfig.isContainerAndPacketFixesEnabled()) {
            return;
        }
        cir.cancel();
        // 返回 true 表示禁止拿取，返回 false 表示允许拿取
        if (!(entity instanceof Player player) || !(player.containerMenu instanceof UndertakerTradeGuiMenu menu)) {
            cir.setReturnValue(true);
            return;
        }
        Map<Integer, Slot> slots = menu.get();
        Slot coinSlot = slots.get(0);
        Slot outSlot = slots.get(1);
        if (coinSlot == null || outSlot == null) {
            cir.setReturnValue(true);
            return;
        }
        ItemStack coinStack = coinSlot.getItem();
        ItemStack outStack = outSlot.getItem();
        if (coinStack.isEmpty() || outStack.isEmpty()) {
            cir.setReturnValue(true);
            return;
        }

        if (player instanceof ServerPlayer serverPlayer) {
            int tradeIdx = serverPlayer.getPersistentData().getInt("tdvbugfix_undertaker_trade_idx");
            if (tradeIdx < 0 || tradeIdx >= TDV_GOODS_SLOTS.length) {
                cir.setReturnValue(true);
                return;
            }
            cir.setReturnValue(!tdvbugfix$matchesTradeOffer(slots, coinStack, outStack, tradeIdx));
            return;
        }

        // 客户端预览分支：仅匹配非空货架槽并同样校验精确货币类型与数量
        for (int i = 0; i < TDV_GOODS_SLOTS.length; i++) {
            if (tdvbugfix$matchesTradeOffer(slots, coinStack, outStack, i)) {
                cir.setReturnValue(false);
                return;
            }
        }
        cir.setReturnValue(true);
    }

    @Unique
    private static boolean tdvbugfix$matchesTradeOffer(Map<Integer, Slot> slots, ItemStack coinStack, ItemStack outStack, int idx) {
        Slot goodsSlot = slots.get(TDV_GOODS_SLOTS[idx]);
        Slot priceSlot = slots.get(TDV_PRICE_SLOTS[idx]);
        if (goodsSlot == null || priceSlot == null) {
            return false;
        }
        ItemStack goodsStack = goodsSlot.getItem();
        ItemStack priceStack = priceSlot.getItem();
        if (goodsStack.isEmpty() || priceStack.isEmpty() || priceStack.getCount() <= 0) {
            return false;
        }
        if (outStack.getItem() != goodsStack.getItem() || outStack.getCount() != goodsStack.getCount()) {
            return false;
        }
        Item requiredCurrency = idx == 5
                ? TheDeepVoidModItems.DARK_STEEL_SCRAP.get()
                : TheDeepVoidModItems.DARK_STEEL_COIN.get();
        return coinStack.is(requiredCurrency) && coinStack.getCount() >= priceStack.getCount();
    }
}
