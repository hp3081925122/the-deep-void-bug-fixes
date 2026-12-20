package com.hp.thedeepvoidbugfix.mixin.block;

import com.hp.thedeepvoidbugfix.config.TdvBugFixConfig;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.NonNullList;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.WorldlyContainer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.entity.RandomizableContainerBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraftforge.items.IItemHandler;
import net.minecraftforge.items.wrapper.SidedInvWrapper;
import net.sombrius.thedeepvoid.block.entity.AncientDeepslateDartTrapBlockEntity;
import net.sombrius.thedeepvoid.block.entity.AncientDeepslateSawTrapBlockEntity;
import net.sombrius.thedeepvoid.block.entity.AncientPotBlockBlockEntity;
import net.sombrius.thedeepvoid.block.entity.BoneCrawlerEggBlockEntity;
import net.sombrius.thedeepvoid.block.entity.DeepslateSarcophagusBlockBlockEntity;
import net.sombrius.thedeepvoid.block.entity.DeepslateSarcophagusBlockEntity;
import net.sombrius.thedeepvoid.block.entity.DungeonDarkSteelBarsActiveBlockEntity;
import net.sombrius.thedeepvoid.block.entity.GluttonBlockBlockEntity;
import net.sombrius.thedeepvoid.block.entity.InfestedBoneCrawlerEggBlockEntity;
import net.sombrius.thedeepvoid.block.entity.SoulForgeBlockEntity;
import net.sombrius.thedeepvoid.block.entity.SoulOrbPillarBlockEntity;
import net.sombrius.thedeepvoid.block.entity.VoidriumGlassBlockEntity;
import net.sombrius.thedeepvoid.block.entity.VoidriumSawTrapBlockEntity;
import net.sombrius.thedeepvoid.block.entity.WatcherOnBlockEntity;
import net.sombrius.thedeepvoid.init.TheDeepVoidModItems;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * 修复 MCR-11 与 MCR-43：加固两个版本的全部方块实体：
 * 1. 缓存 getSlotsForFace 返回数组，消除漏斗/管道每次查询时的 IntStream.range 堆分配；
 * 2. 覆写 invalidateCaps() 正确释放 SidedInvWrapper 能力，防止区块重载或能力刷新时内存泄漏；
 * 3. 保留自定义名称并本地化方块实体名称；
 * 4. 阻断伪容器（石棺与空槽方块实体）的 ITEM_HANDLER 能力与漏斗存取；
 * 5. 禁止漏斗从 SoulForgeBlockEntity 的输入槽 0/1 抽走原料，预览由菜单单独保存。
 */
@Pseudo
@Mixin(value = {
        AncientDeepslateDartTrapBlockEntity.class,
        AncientDeepslateSawTrapBlockEntity.class,
        AncientPotBlockBlockEntity.class,
        BoneCrawlerEggBlockEntity.class,
        DeepslateSarcophagusBlockBlockEntity.class,
        DeepslateSarcophagusBlockEntity.class,
        DungeonDarkSteelBarsActiveBlockEntity.class,
        GluttonBlockBlockEntity.class,
        InfestedBoneCrawlerEggBlockEntity.class,
        SoulForgeBlockEntity.class,
        SoulOrbPillarBlockEntity.class,
        VoidriumGlassBlockEntity.class,
        VoidriumSawTrapBlockEntity.class,
        WatcherOnBlockEntity.class
}, targets = {
        "net.sombrius.thedeepvoid.block.entity.BoneFishTrapBlockEntity",
        "net.sombrius.thedeepvoid.block.entity.DarkSteelFishTrapBlockEntity"
})
public abstract class BlockEntitiesHardeningMixin extends RandomizableContainerBlockEntity {

    @Unique
    private static final int[] TDVBUGFIX_EMPTY_SLOTS = new int[0];

    @Unique
    private static final int[] TDVBUGFIX_SINGLE_SLOT = new int[]{0};

    @Unique
    private static final int[] TDVBUGFIX_THREE_SLOTS = new int[]{0, 1, 2};

    @Shadow(remap = false)
    @Final
    private LazyOptional<? extends IItemHandler>[] handlers;

    @Unique
    private static final int[] TDVBUGFIX_FIVE_SLOTS = new int[]{0, 1, 2, 3, 4};

    @Unique
    private boolean tdvbugfix$invalidated;

    protected BlockEntitiesHardeningMixin(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    @Unique
    private boolean tdvbugfix$isFakeContainer() {
        return this.getContainerSize() == 0 || (Object) this instanceof DeepslateSarcophagusBlockEntity
                || (Object) this instanceof DeepslateSarcophagusBlockBlockEntity;
    }

    @Override
    public void invalidateCaps() {
        tdvbugfix$invalidated = true;
        super.invalidateCaps();
        if (this.handlers != null) {
            for (LazyOptional<? extends IItemHandler> handler : this.handlers) {
                if (handler != null) {
                    handler.invalidate();
                }
            }
        }
    }

    @Override
    public void reviveCaps() {
        if (!tdvbugfix$invalidated) {
            return;
        }
        super.reviveCaps();
        var restored = SidedInvWrapper.create((WorldlyContainer) (Object) this, Direction.values());
        System.arraycopy(restored, 0, handlers, 0, restored.length);
        tdvbugfix$invalidated = false;
    }

    @Override
    public void clearRemoved() {
        super.clearRemoved();
        if (tdvbugfix$invalidated) {
            reviveCaps();
        }
    }

    @Redirect(method = "load", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/ContainerHelper;loadAllItems(Lnet/minecraft/nbt/CompoundTag;Lnet/minecraft/core/NonNullList;)V"))
    private void tdvbugfix$loadInventory(CompoundTag tag, NonNullList<ItemStack> stacks) {
        if (TdvBugFixConfig.isBlocksAndBlockEntitiesEnabled()) {
            if (tag.contains("LootTable", Tag.TAG_STRING)) {
                stacks.clear();
                return;
            }
            this.lootTable = null;
            this.lootTableSeed = 0L;
        }
        ContainerHelper.loadAllItems(tag, stacks);
        // 仅清理旧菜单留下的无自定义数据、与输入原料恰好相符的预览。
        if (TdvBugFixConfig.isContainerAndPacketFixesEnabled() && (Object) this instanceof SoulForgeBlockEntity
                && stacks.size() == 3 && stacks.get(0).is(TheDeepVoidModItems.SOUL_SHARD.get())
                && stacks.get(1).is(net.minecraft.world.item.Items.NETHERITE_INGOT)
                && stacks.get(2).is(TheDeepVoidModItems.SOUL_FUSED_INGOT.get()) && !stacks.get(2).hasTag()
                && stacks.get(2).getCount() == Math.min(stacks.get(0).getCount(), stacks.get(1).getCount())) {
            stacks.set(2, ItemStack.EMPTY);
        }
    }

    @Inject(method = "isEmpty", at = @At("HEAD"))
    private void tdvbugfix$unpackBeforeCheckingEmpty(CallbackInfoReturnable<Boolean> cir) {
        if (this.lootTable != null && this.level != null && !this.isRemoved() && !tdvbugfix$isFakeContainer()
                && TdvBugFixConfig.isBlocksAndBlockEntitiesEnabled()) {
            unpackLootTable(null);
        }
    }

    @Inject(method = "getSlotsForFace", at = @At("HEAD"), cancellable = true)
    private void tdvbugfix$cachedSlotsForFace(Direction side, CallbackInfoReturnable<int[]> cir) {
        if (!TdvBugFixConfig.isBlocksAndBlockEntitiesEnabled()) {
            return;
        }
        // 两种鱼笼分别有三格和五格，石棺的占位槽不能作为真实库存使用。
        switch (getContainerSize()) {
            case 0, 24 -> cir.setReturnValue(TDVBUGFIX_EMPTY_SLOTS);
            case 1 -> cir.setReturnValue(TDVBUGFIX_SINGLE_SLOT);
            case 3 -> cir.setReturnValue(TDVBUGFIX_THREE_SLOTS);
            case 5 -> cir.setReturnValue(TDVBUGFIX_FIVE_SLOTS);
        }
    }

    @Inject(method = "canPlaceItemThroughFace", at = @At("HEAD"), cancellable = true)
    private void tdvbugfix$blockFakeContainerInsert(
            int index,
            ItemStack stack,
            @Nullable Direction direction,
            CallbackInfoReturnable<Boolean> cir) {
        if (TdvBugFixConfig.isBlocksAndBlockEntitiesEnabled() && tdvbugfix$isFakeContainer()) {
            cir.setReturnValue(false);
        }
    }

    @Inject(method = "canTakeItemThroughFace", at = @At("HEAD"), cancellable = true)
    private void tdvbugfix$guardExtractThroughFace(
            int index,
            ItemStack stack,
            Direction direction,
            CallbackInfoReturnable<Boolean> cir) {
        if (!TdvBugFixConfig.isBlocksAndBlockEntitiesEnabled()) {
            return;
        }
        if (tdvbugfix$isFakeContainer()) {
            cir.setReturnValue(false);
        } else if ((Object) this instanceof SoulForgeBlockEntity) {
            // 灵魂熔炉禁止漏斗抽走输入槽 0 与 1 的原料，仅允许从输出槽 2 抽取产物
            cir.setReturnValue(index == 2);
        }
    }

    @Inject(method = "getCapability", at = @At("HEAD"), cancellable = true, remap = false)
    private <T> void tdvbugfix$hideFakeContainerCapability(
            Capability<T> capability,
            @Nullable Direction facing,
            CallbackInfoReturnable<LazyOptional<T>> cir) {
        if (TdvBugFixConfig.isBlocksAndBlockEntitiesEnabled()
                && capability == ForgeCapabilities.ITEM_HANDLER
                && (tdvbugfix$invalidated || isRemoved() || tdvbugfix$isFakeContainer())) {
            cir.setReturnValue(LazyOptional.empty());
        }
    }

    @Inject(method = "getDefaultName", at = @At("HEAD"), cancellable = true)
    private void tdvbugfix$localizeDefaultName(CallbackInfoReturnable<Component> cir) {
        if (TdvBugFixConfig.isHardcodedLocalizationEnabled()) {
            cir.setReturnValue(Component.translatable(this.getBlockState().getBlock().getDescriptionId()));
        }
    }

    @Inject(method = "getDisplayName", at = @At("HEAD"), cancellable = true)
    private void tdvbugfix$localizeDisplayName(CallbackInfoReturnable<Component> cir) {
        if (TdvBugFixConfig.isHardcodedLocalizationEnabled()) {
            Component custom = this.getCustomName();
            cir.setReturnValue(custom != null
                    ? custom
                    : Component.translatable(this.getBlockState().getBlock().getDescriptionId()));
        }
    }
}
