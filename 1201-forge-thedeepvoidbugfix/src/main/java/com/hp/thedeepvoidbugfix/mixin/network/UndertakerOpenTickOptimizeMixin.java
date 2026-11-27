package com.hp.thedeepvoidbugfix.mixin.network;

import com.hp.thedeepvoidbugfix.config.TdvBugFixConfig;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.LevelAccessor;
import net.minecraftforge.registries.ForgeRegistries;
import net.sombrius.thedeepvoid.entity.UndertakerEntity;
import net.sombrius.thedeepvoid.init.TheDeepVoidModItems;
import net.sombrius.thedeepvoid.procedures.UndertakerTradeGuiWhileThisGUIIsOpenTickProcedure;
import net.sombrius.thedeepvoid.world.inventory.UndertakerTradeGuiMenu;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.Locale;
import java.util.Map;
import java.util.UUID;

/**
 * 修复 B1-P0-04 / B11-P0-04 性能黑洞：
 * 将入殓师交易界面打开期间每 tick 19~21 次 24^3 流排序实体扫描与反复空槽广播，
 * 优化为基于 UUID 的 O(1) 实体查找与按需增量同步（零冗余发包）。
 */
@Mixin(value = UndertakerTradeGuiWhileThisGUIIsOpenTickProcedure.class, remap = false)
public abstract class UndertakerOpenTickOptimizeMixin {

    @Unique
    private static final int[] TDV_GOODS_SLOTS = {2, 3, 4, 5, 10, 12};
    @Unique
    private static final int[] TDV_PRICE_SLOTS = {6, 7, 8, 9, 11, 13};
    @Unique
    private static final String[] TDV_TRADE_KEYS = {
            "firstTrade", "secondTrade", "thirdTrade",
            "fourthTrade", "potionTrade", "conversion"
    };
    @Unique
    private static final String[] TDV_QUT_KEYS = {
            "firstTradeQut", "secondTradeQut", "thirdTradeQut",
            "fourthTradeQut", "potionTradeQut", "conversionQut"
    };
    @Unique
    private static final String[] TDV_PRICE_KEYS = {
            "firstTradePrice", "secondTradePrice", "thirdTradePrice",
            "fourthTradePrice", "potionTradePrice", "conversionPrice"
    };

    @Inject(method = "execute", at = @At("HEAD"), cancellable = true)
    private static void tdvbugfix$optimizedOpenGuiTick(
            LevelAccessor world,
            double x,
            double y,
            double z,
            Entity entity,
            CallbackInfo ci) {
        if (!TdvBugFixConfig.isContainerAndPacketFixesEnabled()) {
            return;
        }
        ci.cancel();
        if (!(world instanceof ServerLevel serverLevel) || !(entity instanceof ServerPlayer player)) {
            return;
        }
        if (!(player.containerMenu instanceof UndertakerTradeGuiMenu menu)) {
            return;
        }
        String uuidStr = player.getPersistentData().getString("undertakerUuid");
        if (uuidStr.isEmpty()) {
            return;
        }
        UndertakerEntity undertaker;
        try {
            Entity target = serverLevel.getEntity(UUID.fromString(uuidStr));
            if (!(target instanceof UndertakerEntity found) || !found.isAlive() || found.distanceToSqr(player) > 144.0) {
                return;
            }
            undertaker = found;
        } catch (IllegalArgumentException ignored) {
            return;
        }

        // 节流刷新定身效果，避免每 tick 重复下发药水更新包
        MobEffectInstance slow = undertaker.getEffect(MobEffects.MOVEMENT_SLOWDOWN);
        if (slow == null || slow.getDuration() <= 2) {
            undertaker.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 8, 99, false, false));
        }

        CompoundTag data = undertaker.getPersistentData();
        Map<Integer, Slot> slots = menu.get();
        boolean changed = false;

        for (int i = 0; i < TDV_GOODS_SLOTS.length; i++) {
            Slot goodsSlot = slots.get(TDV_GOODS_SLOTS[i]);
            if (goodsSlot != null) {
                int qut = (int) data.getDouble(TDV_QUT_KEYS[i]);
                ItemStack currentGoods = goodsSlot.getItem();
                if (qut <= 0) {
                    if (!currentGoods.isEmpty()) {
                        goodsSlot.set(ItemStack.EMPTY);
                        changed = true;
                    }
                } else if (currentGoods.isEmpty()) {
                    String itemIdStr = data.getString(TDV_TRADE_KEYS[i]).toLowerCase(Locale.ENGLISH);
                    ResourceLocation rl = ResourceLocation.tryParse(itemIdStr);
                    Item item = rl != null ? ForgeRegistries.ITEMS.getValue(rl) : null;
                    if (item != null && item != Items.AIR) {
                        ItemStack stack = new ItemStack(item, qut);
                        goodsSlot.set(stack);
                        changed = true;
                    }
                }
            }

            Slot priceSlot = slots.get(TDV_PRICE_SLOTS[i]);
            if (priceSlot != null) {
                Item currency = i == 5
                        ? TheDeepVoidModItems.DARK_STEEL_SCRAP.get()
                        : TheDeepVoidModItems.DARK_STEEL_COIN.get();
                int price = (int) data.getDouble(TDV_PRICE_KEYS[i]);
                ItemStack currentPrice = priceSlot.getItem();
                if (price <= 0) {
                    if (!currentPrice.isEmpty()) {
                        priceSlot.set(ItemStack.EMPTY);
                        changed = true;
                    }
                } else if (!currentPrice.is(currency) || currentPrice.getCount() != price) {
                    priceSlot.set(new ItemStack(currency, price));
                    changed = true;
                }
            }
        }

        if (changed) {
            menu.broadcastChanges();
        }
    }
}
