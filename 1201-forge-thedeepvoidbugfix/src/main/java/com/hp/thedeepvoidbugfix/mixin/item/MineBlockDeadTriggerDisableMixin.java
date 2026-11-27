package com.hp.thedeepvoidbugfix.mixin.item;

import com.hp.thedeepvoidbugfix.config.TdvBugFixConfig;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.sombrius.thedeepvoid.item.BismuthNetheriteHoeItem;
import net.sombrius.thedeepvoid.item.BismuthNetheritePickaxeItem;
import net.sombrius.thedeepvoid.item.GravediggerShovelItem;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * 修复 MCR-45：在 BismuthNetheriteHoeItem、BismuthNetheritePickaxeItem 与 GravediggerShovelItem
 * 的 mineBlock 执行完 super.mineBlock 扣耐久后、调用已失效旧过程前提前返回，
 * 避免与主入口 TheDeepVoidBugFixMod#onBlockBreak 中在方块变为空气前触发的正确逻辑产生冲突或双触发。
 */
@Mixin({
        BismuthNetheriteHoeItem.class,
        BismuthNetheritePickaxeItem.class,
        GravediggerShovelItem.class
})
public abstract class MineBlockDeadTriggerDisableMixin {

    @Inject(
            method = "mineBlock",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/core/BlockPos;getX()I"
            ),
            cancellable = true
    )
    private void tdvbugfix$skipDeadMineBlockProcedure(
            ItemStack stack,
            Level level,
            BlockState state,
            BlockPos pos,
            LivingEntity entity,
            CallbackInfoReturnable<Boolean> cir) {
        if (TdvBugFixConfig.isCombatEffectsAndProceduresEnabled()) {
            cir.setReturnValue(true);
        }
    }
}
