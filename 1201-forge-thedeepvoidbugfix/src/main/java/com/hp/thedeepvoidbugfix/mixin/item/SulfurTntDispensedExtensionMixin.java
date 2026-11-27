package com.hp.thedeepvoidbugfix.mixin.item;

import com.hp.thedeepvoidbugfix.config.TdvBugFixConfig;
import net.minecraft.core.BlockPos;
import net.minecraft.core.BlockSource;
import net.minecraft.core.Direction;
import net.minecraft.core.dispenser.OptionalDispenseItemBehavior;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.DispenserBlock;
import net.minecraft.world.level.gameevent.GameEvent;
import net.sombrius.thedeepvoid.init.TheDeepVoidModEntities;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * 修复 MCR-23：重构硫磺 TNT 发射器扩展行为，直接使用发射器朝向计算目标坐标，
 * 消除每次发射新建 6 个匿名类反复查方块的冗余开销，并补齐 setSuccess 状态、阻挡检查与点火音效。
 */
@Mixin(targets = "net.sombrius.thedeepvoid.item.extension.SulfurTntDispensedItemExtension$1")
public abstract class SulfurTntDispensedExtensionMixin extends OptionalDispenseItemBehavior {

    @Inject(method = "execute", at = @At("HEAD"), cancellable = true)
    private void tdvbugfix$dispenseSulfurTntProperly(
            BlockSource source,
            ItemStack stack,
            CallbackInfoReturnable<ItemStack> cir) {
        if (!TdvBugFixConfig.isCombatEffectsAndProceduresEnabled()) {
            return;
        }
        ServerLevel level = source.getLevel();
        Direction facing = source.getBlockState().getValue(DispenserBlock.FACING);
        BlockPos targetPos = source.getPos().relative(facing);
        if (!level.getBlockState(targetPos).getCollisionShape(level, targetPos).isEmpty()) {
            this.setSuccess(false);
            cir.setReturnValue(stack);
            return;
        }
        Entity entity = TheDeepVoidModEntities.SULFUR_TNT_ENTITY.get().spawn(level, targetPos, MobSpawnType.MOB_SUMMONED);
        if (entity != null) {
            entity.setYRot(level.getRandom().nextFloat() * 360.0F);
            level.playSound(null, targetPos, SoundEvents.TNT_PRIMED, SoundSource.BLOCKS, 1.0F, 1.0F);
            level.gameEvent(null, GameEvent.ENTITY_PLACE, targetPos);
            this.setSuccess(true);
            stack.shrink(1);
            cir.setReturnValue(stack);
            return;
        }
        this.setSuccess(false);
        cir.setReturnValue(stack);
    }
}
