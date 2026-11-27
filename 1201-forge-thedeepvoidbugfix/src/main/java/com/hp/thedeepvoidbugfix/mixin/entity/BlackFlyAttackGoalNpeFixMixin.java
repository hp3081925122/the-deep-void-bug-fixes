package com.hp.thedeepvoidbugfix.mixin.entity;

import com.hp.thedeepvoidbugfix.config.TdvBugFixConfig;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.goal.Goal;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.lang.reflect.Field;

/**
 * 修复 MCR-17：为 BlackFlyEntity 匿名冲锋 Goal（BlackFlyEntity$2）的 start 与 tick 入口补充目标判空与存活校验，
 * 防止目标在同 tick 死亡、跨维或被清空时触发 Ticking entity 空指针崩服。
 */
@Mixin(targets = "net.sombrius.thedeepvoid.entity.BlackFlyEntity$2")
public abstract class BlackFlyAttackGoalNpeFixMixin extends Goal {
    @Unique
    private Field tdv$outerField;

    @Unique
    private boolean tdv$hasAliveTarget() {
        try {
            if (this.tdv$outerField == null) {
                Field field = this.getClass().getDeclaredField("this$0");
                field.setAccessible(true);
                this.tdv$outerField = field;
            }
            Object outer = this.tdv$outerField.get(this);
            if (outer instanceof Mob mob) {
                LivingEntity target = mob.getTarget();
                return target != null && target.isAlive();
            }
        } catch (Throwable ignored) {
        }
        return true;
    }

    @Inject(method = "start", at = @At("HEAD"), cancellable = true)
    private void tdv$guardStartNullTarget(CallbackInfo ci) {
        if (TdvBugFixConfig.isEntitiesAndProjectilesEnabled() && !this.tdv$hasAliveTarget()) {
            ci.cancel();
        }
    }

    @Inject(method = "tick", at = @At("HEAD"), cancellable = true)
    private void tdv$guardTickNullTarget(CallbackInfo ci) {
        if (TdvBugFixConfig.isEntitiesAndProjectilesEnabled() && !this.tdv$hasAliveTarget()) {
            ci.cancel();
        }
    }
}
