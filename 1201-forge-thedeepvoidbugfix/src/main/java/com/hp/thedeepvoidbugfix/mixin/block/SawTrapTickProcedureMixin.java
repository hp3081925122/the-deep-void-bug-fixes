package com.hp.thedeepvoidbugfix.mixin.block;

import com.hp.thedeepvoidbugfix.config.TdvBugFixConfig;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.sombrius.thedeepvoid.procedures.AncientDeepslateSawTrapOnTickUpdateProcedure;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 修复 MCR-10：当外部直接调用锯齿陷阱冷却过程时，仅递减服务端 cooldown 并标记脏数据，
 * 不再触发无谓的 sendBlockUpdated(..., 3) 客户端区块重编译。
 */
@Mixin(value = AncientDeepslateSawTrapOnTickUpdateProcedure.class, remap = false)
public abstract class SawTrapTickProcedureMixin {

    @Inject(method = "execute", at = @At("HEAD"), cancellable = true, remap = false)
    private static void tdvbugfix$decrementCooldownSafely(
            LevelAccessor world,
            double x,
            double y,
            double z,
            CallbackInfo ci) {
        if (!TdvBugFixConfig.isBlocksAndBlockEntitiesEnabled()) {
            return;
        }
        ci.cancel();
        if (world == null || world.isClientSide()) {
            return;
        }
        BlockEntity be = world.getBlockEntity(BlockPos.containing(x, y, z));
        if (be == null) {
            return;
        }
        double cooldown = be.getPersistentData().getDouble("cooldown");
        if (cooldown > 0.0) {
            be.getPersistentData().putDouble("cooldown", Math.max(0.0, cooldown - 1.0));
            be.setChanged();
        }
    }
}
