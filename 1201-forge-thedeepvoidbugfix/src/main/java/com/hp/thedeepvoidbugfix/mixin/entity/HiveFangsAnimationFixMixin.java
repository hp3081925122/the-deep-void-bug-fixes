package com.hp.thedeepvoidbugfix.mixin.entity;

import com.hp.thedeepvoidbugfix.config.TdvBugFixConfig;
import net.sombrius.thedeepvoid.entity.HiveFangsEntity;
import net.sombrius.thedeepvoid.entity.SummonedHiveFangsEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

/**
 * 修复 B5（HiveFangsEntity 与 SummonedHiveFangsEntity）：
 * 将 movementPredicate 中引用不存在的动画名 "animation.hiveFangs_idle"
 * 修正为 hivefangs.animation.json 实际定义的 "animation.fleshFangs_idle"。
 */
@Mixin(value = {
        HiveFangsEntity.class,
        SummonedHiveFangsEntity.class
}, remap = false)
public abstract class HiveFangsAnimationFixMixin {
    @ModifyArg(
            method = "movementPredicate",
            at = @At(
                    value = "INVOKE",
                    target = "Lsoftware/bernie/geckolib/core/animation/RawAnimation;thenLoop(Ljava/lang/String;)Lsoftware/bernie/geckolib/core/animation/RawAnimation;"
            ),
            index = 0
    )
    private String tdv$fixHiveFangsIdleAnimationName(String animationName) {
        if (TdvBugFixConfig.isEntitiesAndProjectilesEnabled() && "animation.hiveFangs_idle".equals(animationName)) {
            return "animation.fleshFangs_idle";
        }
        return animationName;
    }
}
