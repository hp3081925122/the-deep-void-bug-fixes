package com.hp.thedeepvoidbugfix.mixin.entity;

import com.hp.thedeepvoidbugfix.config.TdvBugFixConfig;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.navigation.PathNavigation;
import net.sombrius.thedeepvoid.entity.GoreExpectoratorEntity;
import net.sombrius.thedeepvoid.entity.LurkerEntity;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 修复 MCR-17：为 LurkerEntity 与 GoreExpectoratorEntity 的自定义 RangedAttackGoal 节流高频寻路，
 * 移速为 0 的固定实体直接跳过无效 moveTo，其余实体每 10 tick 重新寻路一次，并补充 target 判空保护。
 */
@Mixin({
        LurkerEntity.RangedAttackGoal.class,
        GoreExpectoratorEntity.RangedAttackGoal.class
})
public abstract class RangedAttackGoalThrottleMixin extends Goal {
    @Shadow(remap = false)
    @Final
    private Mob mob;

    @Shadow(remap = false)
    private LivingEntity target;

    @Unique
    private int tdv$repathCooldown;

    @Inject(method = "tick", at = @At("HEAD"), cancellable = true)
    private void tdv$guardNullTarget(CallbackInfo ci) {
        if (!TdvBugFixConfig.isEntitiesAndProjectilesEnabled()) {
            return;
        }
        if (this.target == null || !this.target.isAlive()) {
            ci.cancel();
        }
    }

    @Redirect(
            method = "tick",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/world/entity/ai/navigation/PathNavigation;moveTo(Lnet/minecraft/world/entity/Entity;D)Z"
            )
    )
    private boolean tdv$throttleRangedMoveTo(PathNavigation navigation, Entity targetEntity, double speed) {
        if (!TdvBugFixConfig.isEntitiesAndProjectilesEnabled()) {
            return navigation.moveTo(targetEntity, speed);
        }
        // LurkerEntity 移速为 0.0，固定在地表无法移动，直接跳过每 tick 徒劳的 A* 寻路
        if (this.mob.getAttributeValue(Attributes.MOVEMENT_SPEED) <= 1.0E-4D) {
            return false;
        }
        if (this.tdv$repathCooldown > 0 && !navigation.isDone()) {
            this.tdv$repathCooldown--;
            return false;
        }
        this.tdv$repathCooldown = 10;
        return navigation.moveTo(targetEntity, speed);
    }

    @Inject(method = "stop", at = @At("TAIL"))
    private void tdv$resetRepathCooldown(CallbackInfo ci) {
        this.tdv$repathCooldown = 0;
    }
}
