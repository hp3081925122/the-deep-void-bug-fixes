package com.hp.thedeepvoidbugfix.mixin.entity;

import net.minecraft.world.entity.ai.goal.RandomStrollGoal;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.gen.Accessor;

/**
 * 访问器：允许修正飞行漫游目标中异常过高的漫游速度倍率（如 RideableFlyingEyekin 的 10.0 倍速）。
 */
@Mixin(RandomStrollGoal.class)
public interface RandomStrollGoalAccessor {
    @Accessor("speedModifier")
    double tdv$getSpeedModifier();

    @Mutable
    @Accessor("speedModifier")
    void tdv$setSpeedModifier(double speedModifier);
}
