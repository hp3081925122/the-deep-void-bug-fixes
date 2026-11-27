package com.hp.thedeepvoidbugfix.mixin.item;

import com.hp.thedeepvoidbugfix.config.TdvBugFixConfig;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.sombrius.thedeepvoid.item.BloodBowItem;
import net.sombrius.thedeepvoid.item.VoidBowItem;
import net.sombrius.thedeepvoid.procedures.BloodBowItemInInventoryTickProcedure;
import net.sombrius.thedeepvoid.procedures.HunterBowInInventoryProcedure;
import net.sombrius.thedeepvoid.procedures.SharpshooterItemInInventoryProcedure;
import net.sombrius.thedeepvoid.procedures.VoidBowInInventoryProcedure;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 修复 MCR-22：消除 4 把自定义弓（BloodBow、HunterBow、Sharpshooter、VoidBow）
 * 在背包无 Tag 时强建空 NBT 以及手持未拉弓待机时每 tick 写 loading/pulling NBT 导致的发包与抽搐风暴。
 */
@Mixin(value = {
        BloodBowItemInInventoryTickProcedure.class,
        HunterBowInInventoryProcedure.class,
        SharpshooterItemInInventoryProcedure.class,
        VoidBowInInventoryProcedure.class
}, remap = false)
public abstract class BowInventoryTickNbtMixin {

    @Inject(method = "execute", at = @At("HEAD"), cancellable = true, remap = false)
    private static void tdvbugfix$avoidIdleBowNbtWrites(Entity entity, ItemStack stack, CallbackInfo ci) {
        if (!TdvBugFixConfig.isCombatEffectsAndProceduresEnabled()) {
            return;
        }
        ci.cancel();
        if (entity == null || stack == null || stack.isEmpty() || !stack.hasTag()) {
            return;
        }
        CompoundTag tag = stack.getTag();
        if (tag == null) {
            return;
        }
        Item selfItem = stack.getItem();
        Item useItem = entity instanceof LivingEntity living ? living.getUseItem().getItem() : ItemStack.EMPTY.getItem();
        double pulling = tag.getDouble("pulling");

        if (useItem != selfItem && pulling > 0.0) {
            tag.putDouble("pulling", 0.0);
            pulling = 0.0;
        }

        boolean holding = entity instanceof LivingEntity living
                && (living.getMainHandItem().getItem() == selfItem || living.getOffhandItem().getItem() == selfItem);
        if (!holding) {
            return;
        }

        boolean loading = tag.getBoolean("loading");
        if (loading) {
            double maxPull = (selfItem instanceof BloodBowItem || selfItem instanceof VoidBowItem) ? 60.0 : 22.0;
            if (useItem == selfItem && pulling < maxPull) {
                tag.putDouble("pulling", pulling + 1.0);
            }
        } else if (pulling != 0.0) {
            // 仅当 pulling 尚未归零时才重置，待机状态下彻底避免无意义 NBT 脏写
            tag.putDouble("pulling", 0.0);
        }
    }
}
