package com.hp.thedeepvoidbugfix.mixin.entity;

import com.hp.thedeepvoidbugfix.config.TdvBugFixConfig;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.Level;
import net.sombrius.thedeepvoid.entity.BoneCageClosedEntity;
import net.sombrius.thedeepvoid.entity.BoneSawEntity;
import net.sombrius.thedeepvoid.entity.ExecutionerDarkSteelFlailEntity;
import net.sombrius.thedeepvoid.entity.FallingCorpseEntity;
import net.sombrius.thedeepvoid.entity.FleshFangsEntity;
import net.sombrius.thedeepvoid.entity.GiantShadowHandEntity;
import net.sombrius.thedeepvoid.entity.GrabbingHandsEntity;
import net.sombrius.thedeepvoid.entity.HookEndEntity;
import net.sombrius.thedeepvoid.entity.LastingShadowHandEntity;
import net.sombrius.thedeepvoid.entity.MarrowRootsEntity;
import net.sombrius.thedeepvoid.entity.MarrowRootsSpawnEntity;
import net.sombrius.thedeepvoid.entity.MuzzledDeathVultureEntity;
import net.sombrius.thedeepvoid.entity.PlayerCageEntity;
import net.sombrius.thedeepvoid.entity.RootedCloneEntity;
import net.sombrius.thedeepvoid.entity.ShadowHandEntity;
import net.sombrius.thedeepvoid.entity.SpawnBoneSpikesEntity;
import org.spongepowered.asm.mixin.Mixin;

/**
 * 修复 MCR-14 伴随缺陷：已改标为 CREATURE 的驯化坐骑（muzzled_death_vulture）与 15 个已改标为 MISC 的
 * 玩家抓钩锚点/技能手/牢笼/陷阱实体仍继承自 Monster，在和平模式下会被 Monster#shouldDespawnInPeaceful 直接删掉。
 */
@Mixin({
        MuzzledDeathVultureEntity.class,
        BoneCageClosedEntity.class,
        BoneSawEntity.class,
        ExecutionerDarkSteelFlailEntity.class,
        FallingCorpseEntity.class,
        FleshFangsEntity.class,
        GiantShadowHandEntity.class,
        GrabbingHandsEntity.class,
        HookEndEntity.class,
        LastingShadowHandEntity.class,
        MarrowRootsEntity.class,
        MarrowRootsSpawnEntity.class,
        PlayerCageEntity.class,
        RootedCloneEntity.class,
        ShadowHandEntity.class,
        SpawnBoneSpikesEntity.class
})
public abstract class PeacefulNonHostileMonsterMixin extends Monster {
    protected PeacefulNonHostileMonsterMixin(EntityType<? extends Monster> entityType, Level level) {
        super(entityType, level);
    }

    @Override
    protected boolean shouldDespawnInPeaceful() {
        if (TdvBugFixConfig.isEntitiesAndProjectilesEnabled()) {
            return false;
        }
        return super.shouldDespawnInPeaceful();
    }
}
