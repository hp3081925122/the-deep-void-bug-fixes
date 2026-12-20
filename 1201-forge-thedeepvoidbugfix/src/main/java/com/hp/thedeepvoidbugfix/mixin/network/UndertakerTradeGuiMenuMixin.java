package com.hp.thedeepvoidbugfix.mixin.network;

import com.hp.thedeepvoidbugfix.config.TdvBugFixConfig;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.phys.AABB;
import net.sombrius.thedeepvoid.entity.UndertakerEntity;
import net.sombrius.thedeepvoid.init.TheDeepVoidModItems;
import net.sombrius.thedeepvoid.world.inventory.UndertakerTradeGuiMenu;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * 修复 MCR-13 与 B11-P0-04：
 * 1. 加固 UndertakerTradeGuiMenu#stillValid，绑定存活且 10 格内的目标 UndertakerEntity；
 * 2. 阻断客户端 slotChanged 发包路径，交易改由服务端原子完成；
 * 3. 修复 Shift+左键（quickMoveStack）点击槽 1 时因 var5 清空再调 onTake 导致的白嫖或部分吞货漏洞。
 */
@Mixin(UndertakerTradeGuiMenu.class)
public abstract class UndertakerTradeGuiMenuMixin extends AbstractContainerMenu {

    @Unique
    private static final int[] TDV_GOODS_SLOTS = {2, 3, 4, 5, 10, 12};
    @Unique
    private static final int[] TDV_PRICE_SLOTS = {6, 7, 8, 9, 11, 13};
    @Unique
    private static final String[] TDV_QUT_KEYS = {
            "firstTradeQut", "secondTradeQut", "thirdTradeQut",
            "fourthTradeQut", "potionTradeQut", "conversionQut"
    };

    @Shadow(remap = false)
    @Final
    private Map<Integer, Slot> customSlots;

    protected UndertakerTradeGuiMenuMixin() {
        super(null, 0);
    }

    // 交易坐标用于定位商人，不能把同格方块的物品栏当作菜单的临时库存。
    @Redirect(method = "<init>", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/level/Level;getBlockEntity(Lnet/minecraft/core/BlockPos;)Lnet/minecraft/world/level/block/entity/BlockEntity;"))
    private BlockEntity tdvbugfix$isolateTradeInventory(Level level, BlockPos pos) {
        return TdvBugFixConfig.isContainerAndPacketFixesEnabled() ? null : level.getBlockEntity(pos);
    }

    @Inject(method = "stillValid", at = @At("HEAD"), cancellable = true)
    private void tdvbugfix$strictUndertakerStillValid(Player player, CallbackInfoReturnable<Boolean> cir) {
        if (!TdvBugFixConfig.isContainerAndPacketFixesEnabled()) {
            return;
        }
        cir.cancel();
        if (player == null || !player.isAlive() || player.isSpectator()) {
            cir.setReturnValue(false);
            return;
        }
        if (player instanceof ServerPlayer serverPlayer) {
            UndertakerEntity undertaker = tdvbugfix$findBoundUndertaker(serverPlayer);
            cir.setReturnValue(undertaker != null
                    && undertaker.isAlive()
                    && undertaker.level() == serverPlayer.level()
                    && undertaker.distanceToSqr(serverPlayer) <= 100.0
                    && ((Mob) undertaker).getTarget() == null);
        } else {
            AABB box = player.getBoundingBox().inflate(12.0);
            List<UndertakerEntity> nearby = player.level().getEntitiesOfClass(UndertakerEntity.class, box, Entity::isAlive);
            cir.setReturnValue(!nearby.isEmpty());
        }
    }

    @Inject(method = "slotChanged", at = @At("HEAD"), cancellable = true, remap = false)
    private void tdvbugfix$disableClientDrivenSlotPacket(int slotId, int changeType, int meta, CallbackInfo ci) {
        if (TdvBugFixConfig.isContainerAndPacketFixesEnabled()) {
            ci.cancel();
        }
    }

    @Inject(method = "quickMoveStack", at = @At("HEAD"), cancellable = true)
    private void tdvbugfix$atomicShiftTradeOutput(Player player, int index, CallbackInfoReturnable<ItemStack> cir) {
        if (!TdvBugFixConfig.isContainerAndPacketFixesEnabled() || index != 1) {
            return;
        }
        cir.cancel();
        Slot outSlot = this.customSlots.get(1);
        if (outSlot == null || !outSlot.hasItem() || !outSlot.mayPickup(player)) {
            cir.setReturnValue(ItemStack.EMPTY);
            return;
        }
        if (!(player instanceof ServerPlayer serverPlayer)) {
            cir.setReturnValue(ItemStack.EMPTY);
            return;
        }
        int tradeIdx = serverPlayer.getPersistentData().getInt("tdvbugfix_undertaker_trade_idx");
        if (tradeIdx < 0 || tradeIdx >= TDV_GOODS_SLOTS.length) {
            cir.setReturnValue(ItemStack.EMPTY);
            return;
        }
        Slot coinSlot = this.customSlots.get(0);
        Slot goodsSlot = this.customSlots.get(TDV_GOODS_SLOTS[tradeIdx]);
        Slot priceSlot = this.customSlots.get(TDV_PRICE_SLOTS[tradeIdx]);
        if (coinSlot == null || goodsSlot == null || priceSlot == null) {
            cir.setReturnValue(ItemStack.EMPTY);
            return;
        }
        ItemStack goodsStack = goodsSlot.getItem();
        ItemStack priceStack = priceSlot.getItem();
        ItemStack coinStack = coinSlot.getItem();
        Item requiredCurrency = tradeIdx == 5
                ? TheDeepVoidModItems.DARK_STEEL_SCRAP.get()
                : TheDeepVoidModItems.DARK_STEEL_COIN.get();
        int cost = priceStack.getCount();
        if (goodsStack.isEmpty() || cost <= 0 || !coinStack.is(requiredCurrency) || coinStack.getCount() < cost) {
            cir.setReturnValue(ItemStack.EMPTY);
            return;
        }

        // 先试探玩家背包是否能完全容纳本笔交易商品，放不下则拒绝成交防止吞币或半截刷物
        ItemStack reward = goodsStack.copy();
        if (!tdvbugfix$canFitCompletely(serverPlayer, reward)) {
            cir.setReturnValue(ItemStack.EMPTY);
            return;
        }

        ItemStack moving = reward.copy();
        if (!this.moveItemStackTo(moving, 14, this.slots.size(), true) || !moving.isEmpty()) {
            // 兜底塞入玩家背包，确保绝不丢失已扣款物品
            if (!moving.isEmpty()) {
                serverPlayer.getInventory().placeItemBackInInventory(moving);
            }
        }

        coinSlot.remove(cost);
        goodsSlot.set(ItemStack.EMPTY);
        outSlot.set(ItemStack.EMPTY);
        serverPlayer.getPersistentData().putInt("tdvbugfix_undertaker_trade_idx", -1);
        UndertakerEntity undertaker = tdvbugfix$findBoundUndertaker(serverPlayer);
        if (undertaker != null) {
            undertaker.getPersistentData().putDouble(TDV_QUT_KEYS[tradeIdx], 0.0);
        }
        this.broadcastChanges();
        cir.setReturnValue(ItemStack.EMPTY);
    }

    @Unique
    private static boolean tdvbugfix$canFitCompletely(ServerPlayer player, ItemStack stack) {
        int remaining = stack.getCount();
        for (int i = 0; i < 36 && remaining > 0; i++) {
            ItemStack invStack = player.getInventory().getItem(i);
            if (invStack.isEmpty()) {
                remaining -= stack.getMaxStackSize();
            } else if (ItemStack.isSameItemSameTags(invStack, stack) && invStack.getCount() < invStack.getMaxStackSize()) {
                remaining -= (invStack.getMaxStackSize() - invStack.getCount());
            }
        }
        return remaining <= 0;
    }

    @Unique
    private static UndertakerEntity tdvbugfix$findBoundUndertaker(ServerPlayer player) {
        String uuidStr = player.getPersistentData().getString("undertakerUuid");
        if (uuidStr.isEmpty()) {
            return null;
        }
        try {
            UUID uuid = UUID.fromString(uuidStr);
            if (player.level() instanceof ServerLevel serverLevel) {
                Entity entity = serverLevel.getEntity(uuid);
                if (entity instanceof UndertakerEntity undertaker) {
                    return undertaker;
                }
            }
        } catch (IllegalArgumentException ignored) {
            return null;
        }
        return null;
    }
}
