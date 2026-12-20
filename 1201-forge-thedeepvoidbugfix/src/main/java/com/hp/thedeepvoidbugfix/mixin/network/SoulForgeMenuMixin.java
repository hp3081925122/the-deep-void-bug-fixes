package com.hp.thedeepvoidbugfix.mixin.network;

import com.hp.thedeepvoidbugfix.config.TdvBugFixConfig;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraftforge.items.IItemHandler;
import net.minecraftforge.items.ItemStackHandler;
import net.minecraftforge.registries.ForgeRegistries;
import net.sombrius.thedeepvoid.init.TheDeepVoidModItems;
import net.sombrius.thedeepvoid.world.inventory.SoulForgeGUIMenu;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.Map;

/**
 * 修复 B1-P0-04 / B11-P0-05：
 * 1. 输出预览单独存在当前菜单，漏斗、保存与拆除都只处理真实库存；
 * 2. 阻断客户端 slotChanged 发包扣料路径；
 * 3. 在 quickMoveStack 槽 2（Shift+左键输出）服务端按真实移走数量原子扣除槽 0 与槽 1 原料。
 */
@Mixin(SoulForgeGUIMenu.class)
public abstract class SoulForgeMenuMixin extends AbstractContainerMenu {

    @Unique
    private static final ResourceLocation TDV_SOUND_ANVIL = new ResourceLocation("block.anvil.use");
    @Unique
    private static final ResourceLocation TDV_SOUND_SOUL = new ResourceLocation("the_deep_void", "soul_passing_by");

    @Shadow(remap = false)
    @Final
    private Map<Integer, Slot> customSlots;

    @Shadow(remap = false)
    public int x;

    @Shadow(remap = false)
    public int y;

    @Shadow(remap = false)
    public int z;

    protected SoulForgeMenuMixin() {
        super(null, 0);
    }

    @ModifyArg(method = "<init>", at = @At(value = "INVOKE",
            target = "Lnet/sombrius/thedeepvoid/world/inventory/SoulForgeGUIMenu$3;<init>(Lnet/sombrius/thedeepvoid/world/inventory/SoulForgeGUIMenu;Lnet/minecraftforge/items/IItemHandler;III)V",
            remap = false), index = 1, remap = false)
    private IItemHandler tdvbugfix$isolatePreview(IItemHandler storage) {
        return TdvBugFixConfig.isContainerAndPacketFixesEnabled() ? new ItemStackHandler(3) : storage;
    }

    @Inject(method = "slotChanged", at = @At("HEAD"), cancellable = true, remap = false)
    private void tdvbugfix$disableClientDrivenSlotPacket(int slotId, int changeType, int meta, CallbackInfo ci) {
        if (TdvBugFixConfig.isContainerAndPacketFixesEnabled()) {
            ci.cancel();
        }
    }

    @Inject(method = "quickMoveStack", at = @At("HEAD"), cancellable = true)
    private void tdvbugfix$atomicShiftCraftOutput(Player player, int index, CallbackInfoReturnable<ItemStack> cir) {
        if (!TdvBugFixConfig.isContainerAndPacketFixesEnabled() || index != 2) {
            return;
        }
        cir.cancel();
        if (player.containerMenu != this || !this.stillValid(player)) {
            cir.setReturnValue(ItemStack.EMPTY);
            return;
        }
        Slot slot0 = this.customSlots.get(0);
        Slot slot1 = this.customSlots.get(1);
        Slot slot2 = this.customSlots.get(2);
        if (slot0 == null || slot1 == null || slot2 == null) {
            cir.setReturnValue(ItemStack.EMPTY);
            return;
        }
        ItemStack in0 = slot0.getItem();
        ItemStack in1 = slot1.getItem();
        if (!in0.is(TheDeepVoidModItems.SOUL_SHARD.get()) || !in1.is(Items.NETHERITE_INGOT)) {
            slot2.set(ItemStack.EMPTY);
            this.broadcastChanges();
            cir.setReturnValue(ItemStack.EMPTY);
            return;
        }
        int craftable = Math.min(in0.getCount(), in1.getCount());
        if (craftable <= 0) {
            slot2.set(ItemStack.EMPTY);
            this.broadcastChanges();
            cir.setReturnValue(ItemStack.EMPTY);
            return;
        }

        ItemStack result = new ItemStack(TheDeepVoidModItems.SOUL_FUSED_INGOT.get(), craftable);
        if (!(player instanceof ServerPlayer)) {
            cir.setReturnValue(ItemStack.EMPTY);
            return;
        }

        int before = result.getCount();
        if (!this.moveItemStackTo(result, 3, this.slots.size(), true)) {
            cir.setReturnValue(ItemStack.EMPTY);
            return;
        }
        int moved = before - result.getCount();
        if (moved <= 0) {
            cir.setReturnValue(ItemStack.EMPTY);
            return;
        }

        slot0.remove(moved);
        slot1.remove(moved);

        int remainingCraftable = slot0.getItem().is(TheDeepVoidModItems.SOUL_SHARD.get())
                && slot1.getItem().is(Items.NETHERITE_INGOT)
                ? Math.min(slot0.getItem().getCount(), slot1.getItem().getCount())
                : 0;
        slot2.set(remainingCraftable > 0
                ? new ItemStack(TheDeepVoidModItems.SOUL_FUSED_INGOT.get(), remainingCraftable)
                : ItemStack.EMPTY);

        Level level = player.level();
        BlockPos pos = new BlockPos(this.x, this.y, this.z);
        SoundEvent anvil = ForgeRegistries.SOUND_EVENTS.getValue(TDV_SOUND_ANVIL);
        if (anvil != null) {
            level.playSound(null, pos, anvil, SoundSource.BLOCKS, 1.0F, 0.6F);
        }
        SoundEvent soul = ForgeRegistries.SOUND_EVENTS.getValue(TDV_SOUND_SOUL);
        if (soul != null) {
            level.playSound(null, pos, soul, SoundSource.BLOCKS, 1.0F, 0.8F);
        }
        this.broadcastChanges();
        cir.setReturnValue(ItemStack.EMPTY);
    }
}
