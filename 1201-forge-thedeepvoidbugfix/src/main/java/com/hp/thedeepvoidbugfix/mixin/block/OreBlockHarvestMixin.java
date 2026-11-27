package com.hp.thedeepvoidbugfix.mixin.block;

import com.hp.thedeepvoidbugfix.config.TdvBugFixConfig;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.common.ForgeHooks;
import net.sombrius.thedeepvoid.block.BlockOfDarkSteelBlock;
import net.sombrius.thedeepvoid.block.BlockOfUmbriumBlock;
import net.sombrius.thedeepvoid.block.BlockOfVoidriumAlloyBlock;
import net.sombrius.thedeepvoid.block.DarkSteelDepositBlock;
import net.sombrius.thedeepvoid.block.DarkSteelOreBlock;
import net.sombrius.thedeepvoid.block.UmbriumOreBlock;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * 修复 MCR-08：移除 6 个暗钢与虚空矿石/金属块的硬编码物品标签挖掘门控，
 * 恢复原版与 Forge 标准挖掘等级及方块标签判定（配合 forge:needs_netherite_tool），
 * 同时向后兼容原模组自身专属标签内的强化镐等工具。
 */
@Mixin(value = {
        BlockOfDarkSteelBlock.class,
        BlockOfUmbriumBlock.class,
        BlockOfVoidriumAlloyBlock.class,
        DarkSteelDepositBlock.class,
        DarkSteelOreBlock.class,
        UmbriumOreBlock.class
}, remap = false)
public abstract class OreBlockHarvestMixin {

    @Unique
    private static final TagKey<Item> TDVBUGFIX_ABOVE_NETHERITE_TOOL =
            ItemTags.create(new ResourceLocation("the_deep_void", "above_netherite_tool"));

    @Unique
    private static final TagKey<Item> TDVBUGFIX_CAN_MINE_VOIDRIUM =
            ItemTags.create(new ResourceLocation("the_deep_void", "can_mine_voidrium"));

    @Inject(method = "canHarvestBlock", at = @At("HEAD"), cancellable = true, remap = false)
    private void tdvbugfix$useStandardHarvestCheck(
            BlockState state,
            BlockGetter level,
            BlockPos pos,
            Player player,
            CallbackInfoReturnable<Boolean> cir) {
        if (!TdvBugFixConfig.isBlocksAndBlockEntitiesEnabled()) {
            return;
        }
        // 标准 Forge 工具类型与挖掘等级判定，自动兼容下界合金及以上镐与匠魂/Tetra 等模块化工具
        if (ForgeHooks.isCorrectToolForDrops(state, player)) {
            cir.setReturnValue(true);
            return;
        }
        // 兜底兼容原模组专属标签中的低 Tier 特殊工具（例如强化镐 Tier=3 但原设定允许开采）
        if (player != null) {
            ItemStack held = player.getMainHandItem();
            Block self = (Block) (Object) this;
            boolean isVoidriumFamily = self instanceof BlockOfUmbriumBlock
                    || self instanceof BlockOfVoidriumAlloyBlock
                    || self instanceof UmbriumOreBlock;
            if (held.is(isVoidriumFamily ? TDVBUGFIX_CAN_MINE_VOIDRIUM : TDVBUGFIX_ABOVE_NETHERITE_TOOL)) {
                cir.setReturnValue(true);
                return;
            }
        }
        cir.setReturnValue(false);
    }
}
