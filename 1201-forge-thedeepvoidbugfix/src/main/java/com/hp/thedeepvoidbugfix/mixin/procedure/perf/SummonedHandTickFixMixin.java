package com.hp.thedeepvoidbugfix.mixin.procedure.perf;

import com.hp.thedeepvoidbugfix.config.TdvBugFixConfig;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.LevelAccessor;
import net.sombrius.thedeepvoid.entity.SummonedShadowHandEntity;
import net.sombrius.thedeepvoid.procedures.SummonedHandTickProcedure;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 修复 SummonedHandTickProcedure 每 tick 双端嵌套塞入 workQueue(100 -> 20) 导致的队列洪泛（MCR-01）。
 */
@Mixin(SummonedHandTickProcedure.class)
public abstract class SummonedHandTickFixMixin {

    @Inject(method = "execute", at = @At("HEAD"), cancellable = true, remap = false)
    private static void tdvbugfix$fixSummonedHandTick(
            LevelAccessor world,
            Entity entity,
            CallbackInfo ci) {
        if (!TdvBugFixConfig.isCombatEffectsAndProceduresEnabled()) {
            return;
        }
        ci.cancel();
        if (world == null || entity == null || entity.level().isClientSide()) {
            return;
        }

        // 用实体自身 tickCount 精确驱动入场收尾与销毁，零 workQueue 任务积压
        if (entity.tickCount == 100) {
            if (entity instanceof SummonedShadowHandEntity hand) {
                hand.setAnimation("animation.shadowHand_enter");
            }
            if (entity instanceof LivingEntity living) {
                living.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 20, 99, false, false));
            }
        } else if (entity.tickCount >= 120) {
            entity.discard();
        }
    }
}
