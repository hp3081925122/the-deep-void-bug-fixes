package com.hp.thedeepvoidbugfix.mixin.potion;

import com.hp.thedeepvoidbugfix.config.TdvBugFixConfig;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeMap;
import net.sombrius.thedeepvoid.potion.AdaptedMobEffect;
import net.sombrius.thedeepvoid.potion.BrokenArmorMobEffect;
import net.sombrius.thedeepvoid.potion.ChainedMobEffect;
import net.sombrius.thedeepvoid.potion.DoomMobEffect;
import net.sombrius.thedeepvoid.potion.RottenHeartMobEffect;
import net.sombrius.thedeepvoid.potion.VanishMobEffect;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 修复 B1-P2-02：为 6 个覆写 addAttributeModifiers 却漏调 super.addAttributeModifiers 的药水效果补齐父类调用，
 * 防止外部模组通过 MobEffect#addAttributeModifier 注册的属性修饰符被吞掉。
 */
@Mixin({
        AdaptedMobEffect.class,
        BrokenArmorMobEffect.class,
        ChainedMobEffect.class,
        DoomMobEffect.class,
        RottenHeartMobEffect.class,
        VanishMobEffect.class
})
public abstract class MobEffectsAddModifiersSuperMixin extends MobEffect {

    protected MobEffectsAddModifiersSuperMixin(MobEffectCategory category, int color) {
        super(category, color);
    }

    @Inject(method = "addAttributeModifiers", at = @At("HEAD"))
    private void tdvbugfix$invokeSuperAddAttributeModifiers(LivingEntity entity, AttributeMap attributes, int amplifier, CallbackInfo ci) {
        if (TdvBugFixConfig.isCombatEffectsAndProceduresEnabled()) {
            super.addAttributeModifiers(entity, attributes, amplifier);
        }
    }
}
