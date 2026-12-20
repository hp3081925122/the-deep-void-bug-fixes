package com.hp.thedeepvoidbugfix.mixin.entity;

import com.hp.thedeepvoidbugfix.config.TdvBugFixConfig;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.damagesource.DamageTypes;
import net.sombrius.thedeepvoid.entity.ApostleCloneEntity;
import net.sombrius.thedeepvoid.entity.BogWalkerEntity;
import net.sombrius.thedeepvoid.entity.BoneBlockadeEntity;
import net.sombrius.thedeepvoid.entity.BoneSawEntity;
import net.sombrius.thedeepvoid.entity.CentigazeHiddenEntity;
import net.sombrius.thedeepvoid.entity.ChainedWeaverEntity;
import net.sombrius.thedeepvoid.entity.DarkSteelSawEntity;
import net.sombrius.thedeepvoid.entity.DoomingCoffinEntity;
import net.sombrius.thedeepvoid.entity.DoomingTombstoneEntity;
import net.sombrius.thedeepvoid.entity.ExecutionerEntity;
import net.sombrius.thedeepvoid.entity.EyeOfTheWatcherEntity;
import net.sombrius.thedeepvoid.entity.FalseHydraArmEntity;
import net.sombrius.thedeepvoid.entity.FalseHydraEntity;
import net.sombrius.thedeepvoid.entity.FalseHydraSingingEntity;
import net.sombrius.thedeepvoid.entity.FlailExecutionerEntity;
import net.sombrius.thedeepvoid.entity.GiantBoneSpikeEntity;
import net.sombrius.thedeepvoid.entity.GiantShadowHandEntity;
import net.sombrius.thedeepvoid.entity.GrabbingHandsEntity;
import net.sombrius.thedeepvoid.entity.HiveBrainEntity;
import net.sombrius.thedeepvoid.entity.HiveFangsEntity;
import net.sombrius.thedeepvoid.entity.IdlingApostleEntity;
import net.sombrius.thedeepvoid.entity.LastingShadowHandEntity;
import net.sombrius.thedeepvoid.entity.ShadowHandEntity;
import net.sombrius.thedeepvoid.entity.SleepingPrimordialCrawlerEntity;
import net.sombrius.thedeepvoid.entity.StalkerEntity;
import net.sombrius.thedeepvoid.entity.SummonedHiveFangsEntity;
import net.sombrius.thedeepvoid.entity.SummonedShadowHandEntity;
import net.sombrius.thedeepvoid.entity.VoidTentacleEntity;
import net.sombrius.thedeepvoid.entity.VoidbornEntity;
import net.sombrius.thedeepvoid.entity.VoidbornTentaclesEntity;
import net.sombrius.thedeepvoid.entity.WardenOfThePitEntity;
import net.sombrius.thedeepvoid.entity.WatcherBlockadeEntity;
import net.sombrius.thedeepvoid.entity.WatcherTeethEntity;
import net.sombrius.thedeepvoid.entity.WatchingStalkerEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * 修复 MCR-60：1.20.1 MCreator 为 爆炸免疫实体生成的 hurt() 仅判断 DamageTypes.EXPLOSION，
 * 漏判了苦力怕、点燃 TNT、末影水晶与恶魂火球等实体归属爆炸使用的 DamageTypes.PLAYER_EXPLOSION，
 * 导致所有带归属实体的爆炸击穿爆炸免疫。
 * 本 Mixin 将上述实体 hurt() 中的 DamageTypes.EXPLOSION 判定扩展为标准标签 DamageTypeTags.IS_EXPLOSION，
 * 同时显式放行 DamageTypeTags.BYPASSES_INVULNERABILITY，确保 /kill 与虚空伤害不受影响。
 */
@Pseudo
@Mixin(value = {
        ApostleCloneEntity.class,
        BogWalkerEntity.class,
        BoneBlockadeEntity.class,
        BoneSawEntity.class,
        CentigazeHiddenEntity.class,
        ChainedWeaverEntity.class,
        DarkSteelSawEntity.class,
        DoomingCoffinEntity.class,
        DoomingTombstoneEntity.class,
        ExecutionerEntity.class,
        EyeOfTheWatcherEntity.class,
        FalseHydraArmEntity.class,
        FalseHydraEntity.class,
        FalseHydraSingingEntity.class,
        FlailExecutionerEntity.class,
        GiantBoneSpikeEntity.class,
        GiantShadowHandEntity.class,
        GrabbingHandsEntity.class,
        HiveBrainEntity.class,
        HiveFangsEntity.class,
        IdlingApostleEntity.class,
        LastingShadowHandEntity.class,
        ShadowHandEntity.class,
        SleepingPrimordialCrawlerEntity.class,
        StalkerEntity.class,
        SummonedHiveFangsEntity.class,
        SummonedShadowHandEntity.class,
        VoidbornEntity.class,
        VoidbornTentaclesEntity.class,
        VoidTentacleEntity.class,
        WardenOfThePitEntity.class,
        WatcherBlockadeEntity.class,
        WatcherTeethEntity.class,
        WatchingStalkerEntity.class
}, targets = {
        "net.sombrius.thedeepvoid.entity.RippleEntity"
})
public abstract class ExplosionImmunityTagFixMixin {
    @Redirect(
            method = "hurt",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/world/damagesource/DamageSource;is(Lnet/minecraft/resources/ResourceKey;)Z"
            )
    )
    private boolean tdv$expandExplosionImmunityToTag(DamageSource source, ResourceKey<DamageType> key) {
        if (TdvBugFixConfig.isEntitiesAndProjectilesEnabled() && key == DamageTypes.EXPLOSION) {
            return !source.is(DamageTypeTags.BYPASSES_INVULNERABILITY) && source.is(DamageTypeTags.IS_EXPLOSION);
        }
        return source.is(key);
    }
}
