package com.hp.thedeepvoidbugfix.mixin.network;

import com.hp.thedeepvoidbugfix.config.TdvBugFixConfig;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraftforge.items.IItemHandler;
import net.minecraftforge.items.SlotItemHandler;
import net.minecraftforge.registries.ForgeRegistries;
import net.sombrius.thedeepvoid.init.TheDeepVoidModItems;
import net.sombrius.thedeepvoid.world.inventory.SoulForgeGUIMenu;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.Map;

/**
 * 修复 B1-P0-04 / B11-P0-05：在灵魂熔炉输出槽（Slot 2）服务端 onTake 中，
 * 按真实拿取数量原子扣除槽 0 灵魂碎片与槽 1 下界合金锭，彻底封堵 100% 零消耗无限刷锭。
 */
@Mixin(targets = "net.sombrius.thedeepvoid.world.inventory.SoulForgeGUIMenu$3")
public abstract class SoulForgeOutputSlotMixin extends SlotItemHandler {

    protected SoulForgeOutputSlotMixin(IItemHandler handler, int index, int x, int y) {
        super(handler, index, x, y);
    }

    @Override
    public boolean mayPickup(Player player) {
        if (!TdvBugFixConfig.isContainerAndPacketFixesEnabled() || player.level().isClientSide()) {
            return super.mayPickup(player);
        }
        // 两个玩家可以同时打开同一座熔炉。旧预览不能在下一次刷新前被快捷键或双击取走。
        if (!(player.containerMenu instanceof SoulForgeGUIMenu menu) || !menu.stillValid(player)
                || menu.get().get(2) != this) {
            return false;
        }
        ItemStack shard = menu.get().get(0).getItem();
        ItemStack ingot = menu.get().get(1).getItem();
        ItemStack result = getItem();
        return shard.is(TheDeepVoidModItems.SOUL_SHARD.get()) && ingot.is(Items.NETHERITE_INGOT)
                && result.is(TheDeepVoidModItems.SOUL_FUSED_INGOT.get())
                && result.getCount() == Math.min(shard.getCount(), ingot.getCount());
    }

    @Unique
    private static final ResourceLocation TDV_SOUND_ANVIL = new ResourceLocation("block.anvil.use");
    @Unique
    private static final ResourceLocation TDV_SOUND_SOUL = new ResourceLocation("the_deep_void", "soul_passing_by");

    @Inject(method = "onTake", at = @At("HEAD"), cancellable = true)
    private void tdvbugfix$atomicServerCraftOnTake(Player player, ItemStack takenStack, CallbackInfo ci) {
        if (!TdvBugFixConfig.isContainerAndPacketFixesEnabled()) {
            return;
        }
        ci.cancel();
        if (!(player instanceof ServerPlayer serverPlayer)) {
            return;
        }
        if (!(serverPlayer.containerMenu instanceof SoulForgeGUIMenu menu)) {
            takenStack.setCount(0);
            return;
        }
        Map<Integer, Slot> slots = menu.get();
        Slot slot0 = slots.get(0);
        Slot slot1 = slots.get(1);
        Slot slot2 = slots.get(2);
        if (slot0 == null || slot1 == null || slot2 == null) {
            takenStack.setCount(0);
            return;
        }
        ItemStack in0 = slot0.getItem();
        ItemStack in1 = slot1.getItem();
        if (!in0.is(TheDeepVoidModItems.SOUL_SHARD.get()) || !in1.is(Items.NETHERITE_INGOT)) {
            takenStack.setCount(0);
            slot2.set(ItemStack.EMPTY);
            menu.broadcastChanges();
            return;
        }

        int available = Math.min(in0.getCount(), in1.getCount());
        int taken = takenStack.getCount();
        if (taken <= 0) {
            return;
        }
        if (taken > available) {
            taken = available;
            takenStack.setCount(available);
        }
        if (taken <= 0) {
            slot2.set(ItemStack.EMPTY);
            menu.broadcastChanges();
            return;
        }

        slot0.remove(taken);
        slot1.remove(taken);

        int remaining = slot0.getItem().is(TheDeepVoidModItems.SOUL_SHARD.get())
                && slot1.getItem().is(Items.NETHERITE_INGOT)
                ? Math.min(slot0.getItem().getCount(), slot1.getItem().getCount())
                : 0;
        slot2.set(remaining > 0
                ? new ItemStack(TheDeepVoidModItems.SOUL_FUSED_INGOT.get(), remaining)
                : ItemStack.EMPTY);

        Level level = serverPlayer.level();
        BlockPos pos = new BlockPos(menu.x, menu.y, menu.z);
        SoundEvent anvil = ForgeRegistries.SOUND_EVENTS.getValue(TDV_SOUND_ANVIL);
        if (anvil != null) {
            level.playSound(null, pos, anvil, SoundSource.BLOCKS, 1.0F, 0.6F);
        }
        SoundEvent soul = ForgeRegistries.SOUND_EVENTS.getValue(TDV_SOUND_SOUL);
        if (soul != null) {
            level.playSound(null, pos, soul, SoundSource.BLOCKS, 1.0F, 0.8F);
        }
        menu.broadcastChanges();
    }
}
