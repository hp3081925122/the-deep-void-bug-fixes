package com.hp.thedeepvoidbugfix.mixin.entity;

import com.hp.thedeepvoidbugfix.config.TdvBugFixConfig;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.LevelAccessor;
import net.sombrius.thedeepvoid.procedures.MimicEntityIsHurtProcedure;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * 修复 MCR-29：MimicEntityIsHurtProcedure 在无攻击者实体（火焰、岩浆、摔落、溺水、窒息等环境伤害）时
 * 因入口判空直接返回 false，导致拟态怪免疫一切环境伤害；无攻击者时直接放行返回 true。
 */
@Mixin(value = MimicEntityIsHurtProcedure.class, remap = false)
public abstract class MimicHurtEnvDamageFixMixin {
    @Inject(method = "execute", at = @At("HEAD"), cancellable = true)
    private static void tdv$allowEnvironmentalDamageWithoutAttacker(
            LevelAccessor world,
            double x,
            double y,
            double z,
            Entity entity,
            Entity attacker,
            CallbackInfoReturnable<Boolean> cir
    ) {
        if (!TdvBugFixConfig.isEntitiesAndProjectilesEnabled()) {
            return;
        }
        if (entity != null && attacker == null) {
            cir.setReturnValue(true);
        }
    }
}
