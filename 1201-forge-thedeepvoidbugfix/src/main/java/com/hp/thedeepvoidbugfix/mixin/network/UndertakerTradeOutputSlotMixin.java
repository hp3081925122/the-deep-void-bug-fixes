package com.hp.thedeepvoidbugfix.mixin.network;

import com.hp.thedeepvoidbugfix.config.TdvBugFixConfig;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.sombrius.thedeepvoid.entity.UndertakerEntity;
import net.sombrius.thedeepvoid.init.TheDeepVoidModItems;
import net.sombrius.thedeepvoid.world.inventory.UndertakerTradeGuiMenu;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.Map;
import java.util.UUID;

/**
 * 修复 B11-P0-04：在入殓师交易输出槽（Slot 1）服务端 onTake 中原子完成货币校验、扣款、清货架与清实体库存，
 * 不再依赖已清空的 Slot 1 反查商品或客户端发包，并消除原过程的双倍给物漏洞。
 */
@Mixin(targets = "net.sombrius.thedeepvoid.world.inventory.UndertakerTradeGuiMenu$2")
public abstract class UndertakerTradeOutputSlotMixin {

    @Unique
    private static final int[] TDV_GOODS_SLOTS = {2, 3, 4, 5, 10, 12};
    @Unique
    private static final int[] TDV_PRICE_SLOTS = {6, 7, 8, 9, 11, 13};
    @Unique
    private static final String[] TDV_QUT_KEYS = {
            "firstTradeQut", "secondTradeQut", "thirdTradeQut",
            "fourthTradeQut", "potionTradeQut", "conversionQut"
    };

    @Inject(method = "onTake", at = @At("HEAD"), cancellable = true)
    private void tdvbugfix$atomicServerTradeOnTake(Player player, ItemStack takenStack, CallbackInfo ci) {
        if (!TdvBugFixConfig.isContainerAndPacketFixesEnabled()) {
            return;
        }
        ci.cancel();
        if (!(player instanceof ServerPlayer serverPlayer)) {
            return;
        }
        if (!(serverPlayer.containerMenu instanceof UndertakerTradeGuiMenu menu)) {
            takenStack.setCount(0);
            return;
        }
        int tradeIdx = serverPlayer.getPersistentData().getInt("tdvbugfix_undertaker_trade_idx");
        if (tradeIdx < 0 || tradeIdx >= TDV_GOODS_SLOTS.length || takenStack.isEmpty()) {
            takenStack.setCount(0);
            menu.broadcastChanges();
            return;
        }

        Map<Integer, Slot> slots = menu.get();
        Slot coinSlot = slots.get(0);
        Slot outSlot = slots.get(1);
        Slot goodsSlot = slots.get(TDV_GOODS_SLOTS[tradeIdx]);
        Slot priceSlot = slots.get(TDV_PRICE_SLOTS[tradeIdx]);
        if (coinSlot == null || outSlot == null || goodsSlot == null || priceSlot == null) {
            takenStack.setCount(0);
            menu.broadcastChanges();
            return;
        }

        ItemStack goodsStack = goodsSlot.getItem();
        ItemStack priceStack = priceSlot.getItem();
        ItemStack coinStack = coinSlot.getItem();
        Item requiredCurrency = tradeIdx == 5
                ? TheDeepVoidModItems.DARK_STEEL_SCRAP.get()
                : TheDeepVoidModItems.DARK_STEEL_COIN.get();
        int cost = priceStack.getCount();

        if (goodsStack.isEmpty()
                || cost <= 0
                || !coinStack.is(requiredCurrency)
                || coinStack.getCount() < cost
                || takenStack.getItem() != goodsStack.getItem()) {
            takenStack.setCount(0);
            outSlot.set(ItemStack.EMPTY);
            menu.broadcastChanges();
            return;
        }

        // 确保玩家右键半拿时也完整交付对应商品，避免半截拿取刷物
        takenStack.setCount(goodsStack.getCount());
        coinSlot.remove(cost);
        goodsSlot.set(ItemStack.EMPTY);
        outSlot.set(ItemStack.EMPTY);
        serverPlayer.getPersistentData().putInt("tdvbugfix_undertaker_trade_idx", -1);

        String uuidStr = serverPlayer.getPersistentData().getString("undertakerUuid");
        if (!uuidStr.isEmpty() && serverPlayer.level() instanceof ServerLevel serverLevel) {
            try {
                Entity entity = serverLevel.getEntity(UUID.fromString(uuidStr));
                if (entity instanceof UndertakerEntity undertaker) {
                    undertaker.getPersistentData().putDouble(TDV_QUT_KEYS[tradeIdx], 0.0);
                }
            } catch (IllegalArgumentException ignored) {
                // 忽略异常 UUID
            }
        }
        menu.broadcastChanges();
    }
}
