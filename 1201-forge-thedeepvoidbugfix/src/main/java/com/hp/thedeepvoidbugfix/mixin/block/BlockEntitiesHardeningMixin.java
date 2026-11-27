package com.hp.thedeepvoidbugfix.mixin.block;

import com.hp.thedeepvoidbugfix.config.TdvBugFixConfig;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.entity.RandomizableContainerBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraftforge.items.IItemHandler;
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
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * 修复 MCR-11 与 MCR-43：全面加固全部 14 个方块实体：
 * 1. 缓存 getSlotsForFace 返回数组，消除漏斗/管道每次查询时的 IntStream.range 堆分配；
 * 2. 覆写 invalidateCaps() 正确释放 SidedInvWrapper 能力，防止区块重载或能力刷新时内存泄漏；
 * 3. 本地化全部 14 个方块实体的 getDefaultName() 与 getDisplayName()（共 28 处硬编码英文）；
 * 4. 阻断 11 个伪容器（含 2 个 24 槽石棺漏斗黑洞与 9 个 0 槽纯 NBT 实体）的 ITEM_HANDLER 能力与漏斗存取；
 * 5. 禁止漏斗从 SoulForgeBlockEntity 的输入槽 0/1 抽走原料（仅允许从输出槽 2 抽取）。
 */
@Mixin({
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
})
public abstract class BlockEntitiesHardeningMixin extends RandomizableContainerBlockEntity {

    @Unique
    private static final int[] TDVBUGFIX_EMPTY_SLOTS = new int[0];

    @Unique
    private static final int[] TDVBUGFIX_SINGLE_SLOT = new int[]{0};

    @Unique
    private static final int[] TDVBUGFIX_SOUL_FORGE_SLOTS = new int[]{0, 1, 2};

    @Shadow(remap = false)
    private LazyOptional<? extends IItemHandler>[] handlers;

    protected BlockEntitiesHardeningMixin(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    @Unique
    private boolean tdvbugfix$isFakeContainer() {
        Object self = this;
        return !(self instanceof AncientPotBlockBlockEntity
                || self instanceof GluttonBlockBlockEntity
                || self instanceof SoulForgeBlockEntity);
    }

    @Override
    public void invalidateCaps() {
        super.invalidateCaps();
        if (this.handlers != null) {
            for (LazyOptional<? extends IItemHandler> handler : this.handlers) {
                if (handler != null) {
                    handler.invalidate();
                }
            }
        }
    }

    @Inject(method = "getSlotsForFace", at = @At("HEAD"), cancellable = true)
    private void tdvbugfix$cachedSlotsForFace(Direction side, CallbackInfoReturnable<int[]> cir) {
        if (!TdvBugFixConfig.isBlocksAndBlockEntitiesEnabled()) {
            return;
        }
        Object self = this;
        if (self instanceof SoulForgeBlockEntity) {
            cir.setReturnValue(TDVBUGFIX_SOUL_FORGE_SLOTS);
        } else if (self instanceof AncientPotBlockBlockEntity || self instanceof GluttonBlockBlockEntity) {
            cir.setReturnValue(TDVBUGFIX_SINGLE_SLOT);
        } else {
            // 全部 11 个伪容器（含 2 个 24 槽石棺与 9 个 0 槽实体）返回空槽位数组
            cir.setReturnValue(TDVBUGFIX_EMPTY_SLOTS);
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
                && tdvbugfix$isFakeContainer()) {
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
