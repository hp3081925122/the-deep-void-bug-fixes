package com.hp.thedeepvoidbugfix.mixin.entity;

import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.gen.Accessor;

/**
 * 访问器：在实体注册阶段修改 EntityType.Builder 的分类、客户端追踪区块数与远距生成标记。
 */
@Mixin(EntityType.Builder.class)
public interface EntityTypeBuilderAccessor {
    @Accessor("category")
    MobCategory tdv$getCategory();

    @Mutable
    @Accessor("category")
    void tdv$setCategory(MobCategory category);

    @Accessor("clientTrackingRange")
    void tdv$setClientTrackingRange(int range);

    @Accessor("canSpawnFarFromPlayer")
    void tdv$setCanSpawnFarFromPlayer(boolean canSpawnFarFromPlayer);
}
