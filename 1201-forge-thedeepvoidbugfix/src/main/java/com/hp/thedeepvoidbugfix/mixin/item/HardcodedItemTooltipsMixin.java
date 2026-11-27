package com.hp.thedeepvoidbugfix.mixin.item;

import com.hp.thedeepvoidbugfix.config.TdvBugFixConfig;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.sombrius.thedeepvoid.item.CreepOMeterItem;
import net.sombrius.thedeepvoid.item.EntityImmobilizerItem;
import net.sombrius.thedeepvoid.item.EntityTurnerItem;
import net.sombrius.thedeepvoid.item.EverhungryFleshGloveItem;
import net.sombrius.thedeepvoid.item.HardFleshIngotItem;
import net.sombrius.thedeepvoid.item.MiniatureCofferItem;
import net.sombrius.thedeepvoid.item.RefinedBismuthItem;
import net.sombrius.thedeepvoid.item.TheBonkItem;
import net.sombrius.thedeepvoid.item.VoidriumBulwarkItem;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.List;

/**
 * 修复 MCR-43：将 8 个直接硬编码英文 Component.literal 的物品提示（3 个常规生存物品与 5 个创造工具）
 * 替换为可本地化的 Component.translatable 翻译键，并消除 VoidriumBulwarkItem 残留的空白行提示。
 */
@Mixin({
        EverhungryFleshGloveItem.class,
        HardFleshIngotItem.class,
        RefinedBismuthItem.class,
        CreepOMeterItem.class,
        EntityImmobilizerItem.class,
        EntityTurnerItem.class,
        MiniatureCofferItem.class,
        TheBonkItem.class,
        VoidriumBulwarkItem.class
})
public abstract class HardcodedItemTooltipsMixin {

    @Inject(method = "appendHoverText", at = @At("HEAD"), cancellable = true)
    private void tdvbugfix$localizeHardcodedTooltips(
            ItemStack stack,
            Level level,
            List<Component> tooltip,
            TooltipFlag flag,
            CallbackInfo ci) {
        Object self = this;
        if (self instanceof VoidriumBulwarkItem) {
            // 原过程仅返回空字符串导致工具提示多出一行无意义空行，直接跳过
            if (TdvBugFixConfig.isHardcodedLocalizationEnabled()) {
                ci.cancel();
            }
            return;
        }
        if (!TdvBugFixConfig.isHardcodedLocalizationEnabled()) {
            return;
        }
        ci.cancel();
        if (self instanceof EverhungryFleshGloveItem) {
            tooltip.add(Component.translatable("tooltip.the_deep_void.everhungry_flesh_glove").withStyle(ChatFormatting.GRAY));
        } else if (self instanceof HardFleshIngotItem) {
            tooltip.add(Component.empty());
            tooltip.add(Component.translatable("tooltip.the_deep_void.applies_to").withStyle(ChatFormatting.GRAY));
            tooltip.add(Component.literal(" ").append(
                    Component.translatable("tooltip.the_deep_void.hard_flesh_ingot.target").withStyle(ChatFormatting.BLUE)
            ));
        } else if (self instanceof RefinedBismuthItem) {
            tooltip.add(Component.empty());
            tooltip.add(Component.translatable("tooltip.the_deep_void.applies_to").withStyle(ChatFormatting.GRAY));
            tooltip.add(Component.literal(" ").append(
                    Component.translatable("tooltip.the_deep_void.refined_bismuth.target").withStyle(ChatFormatting.BLUE)
            ));
        } else if (self instanceof CreepOMeterItem) {
            tooltip.add(Component.translatable("tooltip.the_deep_void.creative_mode_only").withStyle(ChatFormatting.AQUA));
            tooltip.add(Component.translatable("tooltip.the_deep_void.creep_o_meter.desc1").withStyle(ChatFormatting.BLUE));
            tooltip.add(Component.literal(" ").append(
                    Component.translatable("tooltip.the_deep_void.creep_o_meter.desc2").withStyle(ChatFormatting.BLUE)
            ));
            tooltip.add(Component.literal(" ").append(
                    Component.translatable("tooltip.the_deep_void.creep_o_meter.desc3").withStyle(ChatFormatting.BLUE)
            ));
        } else if (self instanceof EntityImmobilizerItem) {
            tooltip.add(Component.translatable("tooltip.the_deep_void.creative_mode_only").withStyle(ChatFormatting.AQUA));
            tooltip.add(Component.translatable("tooltip.the_deep_void.entity_immobilizer.desc1").withStyle(ChatFormatting.BLUE));
            tooltip.add(Component.translatable("tooltip.the_deep_void.entity_immobilizer.desc2").withStyle(ChatFormatting.BLUE));
        } else if (self instanceof EntityTurnerItem) {
            tooltip.add(Component.translatable("tooltip.the_deep_void.creative_mode_only").withStyle(ChatFormatting.AQUA));
            tooltip.add(Component.translatable("tooltip.the_deep_void.entity_turner.desc").withStyle(ChatFormatting.BLUE));
        } else if (self instanceof MiniatureCofferItem) {
            tooltip.add(Component.translatable("tooltip.the_deep_void.creative_mode_only").withStyle(ChatFormatting.AQUA));
            tooltip.add(Component.translatable("tooltip.the_deep_void.miniature_coffer.desc").withStyle(ChatFormatting.BLUE));
        } else if (self instanceof TheBonkItem) {
            tooltip.add(Component.translatable("tooltip.the_deep_void.creative_mode_only").withStyle(ChatFormatting.AQUA));
            tooltip.add(Component.literal(" ").append(
                    Component.translatable("tooltip.the_deep_void.the_bonk.desc").withStyle(ChatFormatting.BLUE)
            ));
        }
    }
}
