package com.hp.thedeepvoidbugfix.mixin.entity;

import com.hp.thedeepvoidbugfix.config.TdvBugFixConfig;
import net.minecraft.tags.DamageTypeTags;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.sombrius.thedeepvoid.procedures.HiveFangsEntityIsHurtProcedure;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 修复 MCR-29：HiveFangsEntityIsHurtProcedure 在 LivingAttackEvent 中无条件取消针对 HiveFangs 与 SummonedHiveFangs 的攻击，
 * 补充 DamageTypeTags.BYPASSES_INVULNERABILITY 放行，避免事件层再次拦截 /kill 与虚空伤害。
 */
@Mixin(value = HiveFangsEntityIsHurtProcedure.class, remap = false)
public abstract class HiveFangsAttackEventBypassMixin {
    @Inject(method = "onEntityAttacked", at = @At("HEAD"), cancellable = true)
    private static void tdv$allowKillAndVoidOnHiveFangs(LivingAttackEvent event, CallbackInfo ci) {
        if (!TdvBugFixConfig.isEntitiesAndProjectilesEnabled() || event == null || event.getSource() == null) {
            return;
        }
        if (event.getSource().is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
            ci.cancel();
        }
    }
}
