package com.hp.thedeepvoidbugfix.mixin.entity;

import com.hp.thedeepvoidbugfix.config.TdvBugFixConfig;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.level.Level;
import net.sombrius.thedeepvoid.entity.AlphaBoneCrawlerEntity;
import net.sombrius.thedeepvoid.entity.BabyBoneCrawlerEntity;
import net.sombrius.thedeepvoid.entity.BoneCrawlerEntity;
import net.sombrius.thedeepvoid.entity.GooSpitterEntity;
import net.sombrius.thedeepvoid.entity.MotherBoneCrawlerEntity;
import net.sombrius.thedeepvoid.entity.WandererEntity;
import org.spongepowered.asm.mixin.Mixin;

/**
 * 修复 MCR-14：6 个继承自 TamableAnimal 的自然刷新/孵化实体继承了 Animal#removeWhenFarAway 恒返回 false，
 * 野生未驯服状态既永不消失又持续占用 70 个 MONSTER 上限。覆写为仅已驯服或自定义命名时保留。
 */
@Mixin({
        BoneCrawlerEntity.class,
        AlphaBoneCrawlerEntity.class,
        GooSpitterEntity.class,
        MotherBoneCrawlerEntity.class,
        WandererEntity.class,
        BabyBoneCrawlerEntity.class
})
public abstract class TamableMonsterDespawnMixin extends TamableAnimal {
    protected TamableMonsterDespawnMixin(EntityType<? extends TamableAnimal> entityType, Level level) {
        super(entityType, level);
    }

    @Override
    public boolean removeWhenFarAway(double distanceToClosestPlayer) {
        if (!TdvBugFixConfig.isEntitiesAndProjectilesEnabled()) {
            return super.removeWhenFarAway(distanceToClosestPlayer);
        }
        return !this.isTame() && !this.hasCustomName();
    }
}
