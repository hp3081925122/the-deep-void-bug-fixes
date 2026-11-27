package com.hp.thedeepvoidbugfix.mixin.procedure.combat;

import com.hp.thedeepvoidbugfix.config.TdvBugFixConfig;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.items.IItemHandler;
import net.minecraftforge.items.ItemHandlerHelper;
import net.sombrius.thedeepvoid.procedures.GluttonBlockChestSlotCheckProcedure;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.Comparator;
import java.util.List;
import java.util.concurrent.atomic.AtomicReference;

/**
 * 修复饕餮方块向顶部箱子入箱过程：
 * 1. 补齐 !world.isClientSide() 防止客户端无限死循环；
 * 2. 改用标准 IItemHandler 与 ItemHandlerHelper.insertItemStacked，消除 -1 越界、
 *    完整保留 NBT/附魔且严格遵守最大堆叠上限（禁止叠出 64 把武器）；
 * 3. 循环结束后仅调用一次 sendBlockUpdated。
 */
@Mixin(GluttonBlockChestSlotCheckProcedure.class)
public abstract class GluttonBlockChestSlotCheckFixMixin {

    @Inject(
            method = "execute(Lnet/minecraft/world/level/LevelAccessor;DDD)V",
            at = @At("HEAD"),
            cancellable = true,
            remap = false
    )
    private static void tdvbugfix$fixChestSlotCheck(LevelAccessor world, double x, double y, double z, CallbackInfo ci) {
        if (!TdvBugFixConfig.isContainerAndPacketFixesEnabled()) {
            return;
        }
        ci.cancel();
        if (world == null || world.isClientSide()) {
            return;
        }

        BlockPos selfPos = BlockPos.containing(x, y, z);
        BlockPos abovePos = BlockPos.containing(x, y + 1.0, z);
        BlockEntity aboveBe = world.getBlockEntity(abovePos);
        if (aboveBe == null) {
            return;
        }

        AtomicReference<IItemHandler> handlerRef = new AtomicReference<>();
        aboveBe.getCapability(ForgeCapabilities.ITEM_HANDLER, null).ifPresent(handlerRef::set);
        IItemHandler handler = handlerRef.get();
        if (handler == null || handler.getSlots() <= 0) {
            return;
        }

        Vec3 center = new Vec3(x + 0.5, y + 1.0, z + 0.5);
        List<ItemEntity> items = world.getEntitiesOfClass(ItemEntity.class, new AABB(center, center).inflate(0.5), ItemEntity::isAlive);
        if (items.isEmpty()) {
            return;
        }
        items.sort(Comparator.comparingDouble(e -> e.distanceToSqr(center)));

        boolean changed = false;
        for (ItemEntity itemEntity : items) {
            ItemStack stack = itemEntity.getItem();
            if (stack.isEmpty()) {
                continue;
            }
            ItemStack remainder = ItemHandlerHelper.insertItemStacked(handler, stack.copy(), false);
            if (remainder.isEmpty()) {
                itemEntity.discard();
                changed = true;
            } else if (remainder.getCount() != stack.getCount()) {
                itemEntity.setItem(remainder);
                changed = true;
            }
        }

        if (changed) {
            BlockEntity selfBe = world.getBlockEntity(selfPos);
            if (selfBe != null) {
                selfBe.getPersistentData().putDouble("slot", 0.0);
                selfBe.setChanged();
            }
            aboveBe.setChanged();
            if (world instanceof Level level) {
                BlockState state = level.getBlockState(selfPos);
                level.sendBlockUpdated(selfPos, state, state, 3);
            }
        }
    }
}
