package com.hp.thedeepvoidbugfix.mixin.potion;

import com.hp.thedeepvoidbugfix.config.TdvBugFixConfig;
import net.sombrius.thedeepvoid.potion.AdaptedMobEffect;
import net.sombrius.thedeepvoid.potion.AdaptiveMobEffect;
import net.sombrius.thedeepvoid.potion.BrokenArmorMobEffect;
import net.sombrius.thedeepvoid.potion.ComboMobEffect;
import net.sombrius.thedeepvoid.potion.CrateMagnetMobEffect;
import net.sombrius.thedeepvoid.potion.CreatureRepellentMobEffect;
import net.sombrius.thedeepvoid.potion.DestinedToDieMobEffect;
import net.sombrius.thedeepvoid.potion.DoomMobEffect;
import net.sombrius.thedeepvoid.potion.ExperiencedMobEffect;
import net.sombrius.thedeepvoid.potion.GluttonyMobEffect;
import net.sombrius.thedeepvoid.potion.LacerationMobEffect;
import net.sombrius.thedeepvoid.potion.LookingMobEffect;
import net.sombrius.thedeepvoid.potion.LurkerHeadNearMobEffect;
import net.sombrius.thedeepvoid.potion.PainfulMobEffect;
import net.sombrius.thedeepvoid.potion.ParasitizedMobEffect;
import net.sombrius.thedeepvoid.potion.PowerfulShotMobEffect;
import net.sombrius.thedeepvoid.potion.StareMobEffect;
import net.sombrius.thedeepvoid.potion.SunderMobEffect;
import net.sombrius.thedeepvoid.potion.TerrorMobEffect;
import net.sombrius.thedeepvoid.potion.TotalBlindnessMobEffect;
import net.sombrius.thedeepvoid.potion.TributeToTheVoidMobEffect;
import net.sombrius.thedeepvoid.potion.VoidBlessingMobEffect;
import net.sombrius.thedeepvoid.potion.VoidriumMarkMobEffect;
import net.sombrius.thedeepvoid.potion.VulnerableMobEffect;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * 修复 B1-P2-02：全部 24 个经源码证实未覆写 applyEffectTick 的被动药水效果，
 * 将空转的 isDurationEffectTick() -> true 优化为返回 false，减少每 tick 无效分派。
 */
@Mixin({
        AdaptedMobEffect.class,
        AdaptiveMobEffect.class,
        BrokenArmorMobEffect.class,
        ComboMobEffect.class,
        CrateMagnetMobEffect.class,
        CreatureRepellentMobEffect.class,
        DestinedToDieMobEffect.class,
        DoomMobEffect.class,
        ExperiencedMobEffect.class,
        GluttonyMobEffect.class,
        LacerationMobEffect.class,
        LookingMobEffect.class,
        LurkerHeadNearMobEffect.class,
        PainfulMobEffect.class,
        ParasitizedMobEffect.class,
        PowerfulShotMobEffect.class,
        StareMobEffect.class,
        SunderMobEffect.class,
        TerrorMobEffect.class,
        TotalBlindnessMobEffect.class,
        TributeToTheVoidMobEffect.class,
        VoidBlessingMobEffect.class,
        VoidriumMarkMobEffect.class,
        VulnerableMobEffect.class
})
public abstract class IdleMobEffectsNoTickMixin {

    @Inject(method = "isDurationEffectTick", at = @At("HEAD"), cancellable = true)
    private void tdvbugfix$disableEmptyEffectTick(int duration, int amplifier, CallbackInfoReturnable<Boolean> cir) {
        if (TdvBugFixConfig.isCombatEffectsAndProceduresEnabled()) {
            cir.setReturnValue(false);
        }
    }
}
