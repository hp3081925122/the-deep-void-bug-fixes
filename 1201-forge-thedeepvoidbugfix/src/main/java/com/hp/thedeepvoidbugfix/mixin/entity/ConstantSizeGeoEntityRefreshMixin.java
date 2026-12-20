package com.hp.thedeepvoidbugfix.mixin.entity;

import com.hp.thedeepvoidbugfix.config.TdvBugFixConfig;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.level.Level;
import net.sombrius.thedeepvoid.entity.AbductorEntity;
import net.sombrius.thedeepvoid.entity.AlphaBoneCrawlerEntity;
import net.sombrius.thedeepvoid.entity.ApostleBossEntity;
import net.sombrius.thedeepvoid.entity.ApostleCloneEntity;
import net.sombrius.thedeepvoid.entity.BabyBoneCrawlerEntity;
import net.sombrius.thedeepvoid.entity.BeholderEntity;
import net.sombrius.thedeepvoid.entity.BigEyeEntity;
import net.sombrius.thedeepvoid.entity.BigOverseerEntity;
import net.sombrius.thedeepvoid.entity.BlackFlyEntity;
import net.sombrius.thedeepvoid.entity.BogWalkerEntity;
import net.sombrius.thedeepvoid.entity.BoneBlockadeEntity;
import net.sombrius.thedeepvoid.entity.BoneCageClosedEntity;
import net.sombrius.thedeepvoid.entity.BoneCageEntity;
import net.sombrius.thedeepvoid.entity.BoneCrawlerEntity;
import net.sombrius.thedeepvoid.entity.BoneSawEntity;
import net.sombrius.thedeepvoid.entity.BuiltBigOverseerEntity;
import net.sombrius.thedeepvoid.entity.BuiltOverseerEntity;
import net.sombrius.thedeepvoid.entity.CentigazeEntity;
import net.sombrius.thedeepvoid.entity.CentigazeHiddenEntity;
import net.sombrius.thedeepvoid.entity.ChainedWeaverEntity;
import net.sombrius.thedeepvoid.entity.CrossEyesEntity;
import net.sombrius.thedeepvoid.entity.DamnedEntity;
import net.sombrius.thedeepvoid.entity.DarkSteelSawEntity;
import net.sombrius.thedeepvoid.entity.DeathMawEntity;
import net.sombrius.thedeepvoid.entity.DeathVultureEntity;
import net.sombrius.thedeepvoid.entity.DevourerEntity;
import net.sombrius.thedeepvoid.entity.DoomingCoffinEntity;
import net.sombrius.thedeepvoid.entity.DoomingTombstoneEntity;
import net.sombrius.thedeepvoid.entity.EverhungerEntity;
import net.sombrius.thedeepvoid.entity.ExecutionerEntity;
import net.sombrius.thedeepvoid.entity.EyeOfTheWatcherEntity;
import net.sombrius.thedeepvoid.entity.EyekinEntity;
import net.sombrius.thedeepvoid.entity.EyekinFlyingEntity;
import net.sombrius.thedeepvoid.entity.FalseHydraArmEntity;
import net.sombrius.thedeepvoid.entity.FalseHydraEntity;
import net.sombrius.thedeepvoid.entity.FalseHydraSingingEntity;
import net.sombrius.thedeepvoid.entity.FlailExecutionerEntity;
import net.sombrius.thedeepvoid.entity.FleshCubeEntity;
import net.sombrius.thedeepvoid.entity.FleshFangsEntity;
import net.sombrius.thedeepvoid.entity.FleshLampreyEntity;
import net.sombrius.thedeepvoid.entity.FleshWormEntity;
import net.sombrius.thedeepvoid.entity.FoolEaterEntity;
import net.sombrius.thedeepvoid.entity.ForsakenEntity;
import net.sombrius.thedeepvoid.entity.FourEyesEntity;
import net.sombrius.thedeepvoid.entity.GaolerEntity;
import net.sombrius.thedeepvoid.entity.GiantBoneSpikeEntity;
import net.sombrius.thedeepvoid.entity.GiantShadowHandEntity;
import net.sombrius.thedeepvoid.entity.GooSpitterEntity;
import net.sombrius.thedeepvoid.entity.GoreExpectoratorEntity;
import net.sombrius.thedeepvoid.entity.GoreLurkerEntity;
import net.sombrius.thedeepvoid.entity.GrabbingHandsEntity;
import net.sombrius.thedeepvoid.entity.GravekeeperEntity;
import net.sombrius.thedeepvoid.entity.HiveBrainEntity;
import net.sombrius.thedeepvoid.entity.HiveFangsEntity;
import net.sombrius.thedeepvoid.entity.HiveWatcherEntity;
import net.sombrius.thedeepvoid.entity.HivemindTentaclesEntity;
import net.sombrius.thedeepvoid.entity.HollowedEntity;
import net.sombrius.thedeepvoid.entity.IdlingApostleEntity;
import net.sombrius.thedeepvoid.entity.LastingShadowHandEntity;
import net.sombrius.thedeepvoid.entity.LickerEntity;
import net.sombrius.thedeepvoid.entity.LurkerEntity;
import net.sombrius.thedeepvoid.entity.MadCultistEntity;
import net.sombrius.thedeepvoid.entity.MaggotEntity;
import net.sombrius.thedeepvoid.entity.ManiacEntity;
import net.sombrius.thedeepvoid.entity.MaskedHunterEntity;
import net.sombrius.thedeepvoid.entity.MisanthropicHivemindEntity;
import net.sombrius.thedeepvoid.entity.MotherBoneCrawlerEntity;
import net.sombrius.thedeepvoid.entity.MournerEntity;
import net.sombrius.thedeepvoid.entity.MultipleEyesEntity;
import net.sombrius.thedeepvoid.entity.MuzzledDeathVultureEntity;
import net.sombrius.thedeepvoid.entity.OverseerEntity;
import net.sombrius.thedeepvoid.entity.PenitentEntity;
import net.sombrius.thedeepvoid.entity.PitPrisonerEntity;
import net.sombrius.thedeepvoid.entity.PreserverEntity;
import net.sombrius.thedeepvoid.entity.PrimordialBoneCrawlerEntity;
import net.sombrius.thedeepvoid.entity.PrisonGuardEntity;
import net.sombrius.thedeepvoid.entity.PrisonerEntity;
import net.sombrius.thedeepvoid.entity.RideableEyekinEntity;
import net.sombrius.thedeepvoid.entity.RideableFlyingEyekinEntity;
import net.sombrius.thedeepvoid.entity.RoamerEntity;
import net.sombrius.thedeepvoid.entity.RootedCloneEntity;
import net.sombrius.thedeepvoid.entity.RootedEntity;
import net.sombrius.thedeepvoid.entity.RottenCorpseEntity;
import net.sombrius.thedeepvoid.entity.RottenCultMemberEntity;
import net.sombrius.thedeepvoid.entity.SawThrowerEntity;
import net.sombrius.thedeepvoid.entity.ScarecrowEntity;
import net.sombrius.thedeepvoid.entity.SeekerEntity;
import net.sombrius.thedeepvoid.entity.ShadowHandEntity;
import net.sombrius.thedeepvoid.entity.ShankPrisonerEntity;
import net.sombrius.thedeepvoid.entity.SkullSmasherEntity;
import net.sombrius.thedeepvoid.entity.SleepingPrimordialCrawlerEntity;
import net.sombrius.thedeepvoid.entity.SmallFleshCubeEntity;
import net.sombrius.thedeepvoid.entity.SporeSpewerEntity;
import net.sombrius.thedeepvoid.entity.SummonedDevourerEntity;
import net.sombrius.thedeepvoid.entity.SummonedHiveFangsEntity;
import net.sombrius.thedeepvoid.entity.SummonedShadowHandEntity;
import net.sombrius.thedeepvoid.entity.SwarmerEntity;
import net.sombrius.thedeepvoid.entity.ThumperEntityEntity;
import net.sombrius.thedeepvoid.entity.UndertakerEntity;
import net.sombrius.thedeepvoid.entity.VoidDwellerEntity;
import net.sombrius.thedeepvoid.entity.VoidTentacleEntity;
import net.sombrius.thedeepvoid.entity.VoidbornTentaclesEntity;
import net.sombrius.thedeepvoid.entity.WandererEntity;
import net.sombrius.thedeepvoid.entity.WardenOfThePitEntity;
import net.sombrius.thedeepvoid.entity.WatcherBlockadeEntity;
import net.sombrius.thedeepvoid.entity.WatcherTeethEntity;
import net.sombrius.thedeepvoid.entity.WatchingStalkerEntity;
import net.sombrius.thedeepvoid.entity.WeaverOfSoulsBossEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 修复 MCR-20：覆盖两版的恒定体型 GeoEntity（排除 SoulOrbEntity、StalkerEntity、VoidbornEntity 三个动态体型实体），
 * 跳过其 baseTick() 窗口内每 tick 冗余触发的 refreshDimensions() 与 EntityEvent.Size 广播开销，
 * 仅在初始化、姿态变更或幼年状态变更以及外部主动调用时正常刷新碰撞箱。
 */
@Pseudo
@Mixin(value = {
        AbductorEntity.class,
        AlphaBoneCrawlerEntity.class,
        ApostleBossEntity.class,
        ApostleCloneEntity.class,
        BabyBoneCrawlerEntity.class,
        BeholderEntity.class,
        BigEyeEntity.class,
        BigOverseerEntity.class,
        BlackFlyEntity.class,
        BogWalkerEntity.class,
        BoneBlockadeEntity.class,
        BoneCageClosedEntity.class,
        BoneCageEntity.class,
        BoneCrawlerEntity.class,
        BoneSawEntity.class,
        BuiltBigOverseerEntity.class,
        BuiltOverseerEntity.class,
        CentigazeEntity.class,
        CentigazeHiddenEntity.class,
        ChainedWeaverEntity.class,
        CrossEyesEntity.class,
        DamnedEntity.class,
        DarkSteelSawEntity.class,
        DeathMawEntity.class,
        DeathVultureEntity.class,
        DevourerEntity.class,
        DoomingCoffinEntity.class,
        DoomingTombstoneEntity.class,
        EverhungerEntity.class,
        ExecutionerEntity.class,
        EyeOfTheWatcherEntity.class,
        EyekinEntity.class,
        EyekinFlyingEntity.class,
        FalseHydraArmEntity.class,
        FalseHydraEntity.class,
        FalseHydraSingingEntity.class,
        FlailExecutionerEntity.class,
        FleshCubeEntity.class,
        FleshFangsEntity.class,
        FleshLampreyEntity.class,
        FleshWormEntity.class,
        FoolEaterEntity.class,
        ForsakenEntity.class,
        FourEyesEntity.class,
        GaolerEntity.class,
        GiantBoneSpikeEntity.class,
        GiantShadowHandEntity.class,
        GooSpitterEntity.class,
        GoreExpectoratorEntity.class,
        GoreLurkerEntity.class,
        GrabbingHandsEntity.class,
        GravekeeperEntity.class,
        HiveBrainEntity.class,
        HiveFangsEntity.class,
        HiveWatcherEntity.class,
        HivemindTentaclesEntity.class,
        HollowedEntity.class,
        IdlingApostleEntity.class,
        LastingShadowHandEntity.class,
        LickerEntity.class,
        LurkerEntity.class,
        MadCultistEntity.class,
        MaggotEntity.class,
        ManiacEntity.class,
        MaskedHunterEntity.class,
        MisanthropicHivemindEntity.class,
        MotherBoneCrawlerEntity.class,
        MournerEntity.class,
        MultipleEyesEntity.class,
        MuzzledDeathVultureEntity.class,
        OverseerEntity.class,
        PenitentEntity.class,
        PitPrisonerEntity.class,
        PreserverEntity.class,
        PrimordialBoneCrawlerEntity.class,
        PrisonGuardEntity.class,
        PrisonerEntity.class,
        RideableEyekinEntity.class,
        RideableFlyingEyekinEntity.class,
        RoamerEntity.class,
        RootedCloneEntity.class,
        RootedEntity.class,
        RottenCorpseEntity.class,
        RottenCultMemberEntity.class,
        SawThrowerEntity.class,
        ScarecrowEntity.class,
        SeekerEntity.class,
        ShadowHandEntity.class,
        ShankPrisonerEntity.class,
        SkullSmasherEntity.class,
        SleepingPrimordialCrawlerEntity.class,
        SmallFleshCubeEntity.class,
        SporeSpewerEntity.class,
        SummonedDevourerEntity.class,
        SummonedHiveFangsEntity.class,
        SummonedShadowHandEntity.class,
        SwarmerEntity.class,
        ThumperEntityEntity.class,
        UndertakerEntity.class,
        VoidDwellerEntity.class,
        VoidTentacleEntity.class,
        VoidbornTentaclesEntity.class,
        WandererEntity.class,
        WardenOfThePitEntity.class,
        WatcherBlockadeEntity.class,
        WatcherTeethEntity.class,
        WatchingStalkerEntity.class,
        WeaverOfSoulsBossEntity.class
}, targets = {
        "net.sombrius.thedeepvoid.entity.ChestMimicEntity",
        "net.sombrius.thedeepvoid.entity.RippleEntity",
        "net.sombrius.thedeepvoid.entity.FirstWeaverEntity"
})
public abstract class ConstantSizeGeoEntityRefreshMixin extends Mob {
    @Unique
    private boolean tdv$inConstantBaseTick;

    @Unique
    private boolean tdv$dimCached;

    @Unique
    private Pose tdv$lastPose;

    @Unique
    private boolean tdv$lastBaby;

    protected ConstantSizeGeoEntityRefreshMixin(EntityType<? extends Mob> entityType, Level level) {
        super(entityType, level);
    }

    @Inject(method = "baseTick", at = @At("HEAD"))
    private void tdv$enterConstantBaseTick(CallbackInfo ci) {
        this.tdv$inConstantBaseTick = true;
    }

    @Inject(method = "baseTick", at = @At("RETURN"))
    private void tdv$exitConstantBaseTick(CallbackInfo ci) {
        this.tdv$inConstantBaseTick = false;
    }

    @Override
    public void refreshDimensions() {
        if (this.tdv$inConstantBaseTick && TdvBugFixConfig.isEntitiesAndProjectilesEnabled()) {
            Pose pose = this.getPose();
            boolean baby = this.isBaby();
            if (this.tdv$dimCached && this.tdv$lastPose == pose && this.tdv$lastBaby == baby) {
                return;
            }
            this.tdv$dimCached = true;
            this.tdv$lastPose = pose;
            this.tdv$lastBaby = baby;
        }
        super.refreshDimensions();
    }
}
