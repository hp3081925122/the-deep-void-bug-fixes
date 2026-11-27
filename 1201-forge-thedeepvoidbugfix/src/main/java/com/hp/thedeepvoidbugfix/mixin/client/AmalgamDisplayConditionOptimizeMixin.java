package com.hp.thedeepvoidbugfix.mixin.client;

import com.hp.thedeepvoidbugfix.config.TdvBugFixConfig;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.LevelAccessor;
import net.sombrius.thedeepvoid.procedures.AmalgamDisplayConditionProcedure;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * 修复 AmalgamRenderer 在渲染线程每帧调用 AmalgamDisplayConditionProcedure 执行 2 次 30x30x30 实体扫描的严重卡顿（MCR-37/MCR-32）。
 */
@Mixin(AmalgamDisplayConditionProcedure.class)
public abstract class AmalgamDisplayConditionOptimizeMixin {

    @Inject(method = "execute", at = @At("HEAD"), cancellable = true, remap = false)
    private static void tdvbugfix$optimizeAmalgamDisplayCheck(
            LevelAccessor world,
            double x,
            double y,
            double z,
            CallbackInfoReturnable<Boolean> cir) {
        if (!TdvBugFixConfig.isClientRenderOptimizationEnabled()) {
            return;
        }
        if (world == null) {
            cir.setReturnValue(false);
            return;
        }
        // 直接遍历当前世界已加载玩家列表比对 15 格半边长轴距（等价原 AABB.ofSize 30），彻底消除区块实体遍历与 AABB 分配
        for (Player player : world.players()) {
            if (Math.abs(player.getX() - x) <= 15.0
                    && Math.abs(player.getY() - y) <= 15.0
                    && Math.abs(player.getZ() - z) <= 15.0) {
                cir.setReturnValue(true);
                return;
            }
        }
        cir.setReturnValue(false);
    }
}
