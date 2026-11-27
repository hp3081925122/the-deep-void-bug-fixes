package com.hp.thedeepvoidbugfix.mixin.network;

import com.hp.thedeepvoidbugfix.config.TdvBugFixConfig;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.AxeItem;
import net.minecraft.world.item.BowItem;
import net.minecraft.world.item.CrossbowItem;
import net.minecraft.world.item.HoeItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.PickaxeItem;
import net.minecraft.world.item.ShieldItem;
import net.minecraft.world.item.ShovelItem;
import net.minecraft.world.item.SwordItem;
import net.minecraft.world.item.TridentItem;
import net.minecraftforge.common.ToolActions;
import net.sombrius.thedeepvoid.procedures.NecrosedSkinBackpackToolSlotItemPutProcedure;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * 修复 B1-P1-07（MCR-08）：坏死皮背包工具槽兼容标准 ToolActions 与 forge:tools / minecraft:tools 标签，
 * 支持匠魂/Tetra 等模块化工具放入，并静态缓存 TagKey 避免高频分配。
 */
@Mixin(value = NecrosedSkinBackpackToolSlotItemPutProcedure.class, remap = false)
public abstract class NecrosedSkinBackpackToolSlotMixin {

    @Unique
    private static final TagKey<Item> TDV_BACKPACK_TOOLS = ItemTags.create(new ResourceLocation("the_deep_void", "backpack_tools"));
    @Unique
    private static final TagKey<Item> FORGE_TOOLS = ItemTags.create(new ResourceLocation("forge", "tools"));

    @Inject(method = "execute", at = @At("HEAD"), cancellable = true)
    private static void tdvbugfix$allowStandardAndModularTools(ItemStack stack, CallbackInfoReturnable<Boolean> cir) {
        if (!TdvBugFixConfig.isContainerAndPacketFixesEnabled()) {
            return;
        }
        cir.cancel();
        if (stack == null || stack.isEmpty()) {
            cir.setReturnValue(true);
            return;
        }
        Item item = stack.getItem();
        boolean isAllowedTool = item instanceof SwordItem
                || item instanceof PickaxeItem
                || item instanceof AxeItem
                || item instanceof ShovelItem
                || item instanceof HoeItem
                || item instanceof BowItem
                || item instanceof CrossbowItem
                || item instanceof ShieldItem
                || item instanceof TridentItem
                || stack.is(TDV_BACKPACK_TOOLS)
                || stack.is(FORGE_TOOLS)
                || stack.is(ItemTags.TOOLS)
                || stack.is(ItemTags.SWORDS)
                || stack.canPerformAction(ToolActions.PICKAXE_DIG)
                || stack.canPerformAction(ToolActions.AXE_DIG)
                || stack.canPerformAction(ToolActions.SHOVEL_DIG)
                || stack.canPerformAction(ToolActions.HOE_DIG)
                || stack.canPerformAction(ToolActions.SWORD_SWEEP)
                || stack.canPerformAction(ToolActions.SHIELD_BLOCK)
                || stack.canPerformAction(ToolActions.SHEARS_DIG);
        // 原过程返回 true 表示“禁止放入”，返回 false 表示“允许放入”
        cir.setReturnValue(!isAllowedTool);
    }
}
