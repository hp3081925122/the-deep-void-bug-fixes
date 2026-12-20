package com.hp.thedeepvoidbugfix.mixin.network;

import com.hp.thedeepvoidbugfix.config.TdvBugFixConfig;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.sombrius.thedeepvoid.init.TheDeepVoidModItems;
import net.sombrius.thedeepvoid.procedures.SoulForgeGUIWhileThisGUIIsOpenTickProcedure;
import net.sombrius.thedeepvoid.world.inventory.SoulForgeGUIMenu;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.Map;

/**
 * 修复 B1-P0-04：SoulForgeGUIWhileThisGUIIsOpenTickProcedure 仅在服务端运行，
 * 且仅当槽 2 产物与当前可合成数量不一致时才更新并 broadcastChanges()，彻底消除每 tick 空广播风暴。
 */
@Mixin(value = SoulForgeGUIWhileThisGUIIsOpenTickProcedure.class, remap = false)
public abstract class SoulForgeOpenTickMixin {

    @Inject(method = "execute", at = @At("HEAD"), cancellable = true)
    private static void tdvbugfix$syncSoulForgeOutputOnChangeOnly(Entity entity, CallbackInfo ci) {
        if (!TdvBugFixConfig.isContainerAndPacketFixesEnabled()) {
            return;
        }
        ci.cancel();
        if (!(entity instanceof ServerPlayer player) || !(player.containerMenu instanceof SoulForgeGUIMenu menu)
                || !menu.stillValid(player)) {
            return;
        }
        Map<Integer, Slot> slots = menu.get();
        Slot slot0 = slots.get(0);
        Slot slot1 = slots.get(1);
        Slot slot2 = slots.get(2);
        if (slot0 == null || slot1 == null || slot2 == null) {
            return;
        }
        ItemStack in0 = slot0.getItem();
        ItemStack in1 = slot1.getItem();
        ItemStack currentOut = slot2.getItem();

        if (in0.is(TheDeepVoidModItems.SOUL_SHARD.get()) && in1.is(Items.NETHERITE_INGOT)) {
            int expected = Math.min(in0.getCount(), in1.getCount());
            if (expected > 0) {
                if (!currentOut.is(TheDeepVoidModItems.SOUL_FUSED_INGOT.get()) || currentOut.getCount() != expected) {
                    slot2.set(new ItemStack(TheDeepVoidModItems.SOUL_FUSED_INGOT.get(), expected));
                    menu.broadcastChanges();
                }
                return;
            }
        }
        if (!currentOut.isEmpty()) {
            slot2.set(ItemStack.EMPTY);
            menu.broadcastChanges();
        }
    }
}
