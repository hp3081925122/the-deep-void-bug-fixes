package com.hp.thedeepvoidbugfix.mixin.entity;

import com.hp.thedeepvoidbugfix.config.TdvBugFixConfig;
import com.hp.thedeepvoidbugfix.helper.TdvEntityRegistrationHelper;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraftforge.registries.RegistryObject;
import net.sombrius.thedeepvoid.init.TheDeepVoidModEntities;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * 修复 MCR-14 与 MCR-44：在 TheDeepVoidModEntities 注册入口统一收敛全部 190 个实体的追踪区块数，
 * 并精确修正 57 个误标为 MONSTER 的非敌对实体 MobCategory（46 MISC / 9 CREATURE / 2 AMBIENT）。
 */
@Mixin(value = TheDeepVoidModEntities.class, remap = false)
public abstract class EntityTypeRegistrationMixin {

    @Inject(method = "register", at = @At("HEAD"))
    private static <T extends Entity> void tdv$fixEntityRegistration(
            String registryName,
            EntityType.Builder<T> entityTypeBuilder,
            CallbackInfoReturnable<RegistryObject<EntityType<T>>> cir
    ) {
        if (!TdvBugFixConfig.isEntitiesAndProjectilesEnabled() || registryName == null || entityTypeBuilder == null) {
            return;
        }
        EntityTypeBuilderAccessor accessor = (EntityTypeBuilderAccessor) entityTypeBuilder;

        MobCategory targetCategory = TdvEntityRegistrationHelper.getCategoryOverride(registryName);
        if (targetCategory != null && accessor.tdv$getCategory() == MobCategory.MONSTER) {
            accessor.tdv$setCategory(targetCategory);
            // 与原版 EntityType.Builder 构造逻辑保持一致，确保 CREATURE 与 MISC 允许远距存在
            accessor.tdv$setCanSpawnFarFromPlayer(targetCategory == MobCategory.CREATURE || targetCategory == MobCategory.MISC);
        }

        Integer targetTrackingChunks = TdvEntityRegistrationHelper.getTrackingRangeOverride(registryName);
        if (targetTrackingChunks != null) {
            // 同步更新 Forge trackingRangeSupplier 与原版 clientTrackingRange 字段，规避 MCR-44 覆盖失效
            entityTypeBuilder.setTrackingRange(targetTrackingChunks);
            accessor.tdv$setClientTrackingRange(targetTrackingChunks);
        }
    }
}
