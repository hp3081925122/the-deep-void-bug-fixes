package com.hp.thedeepvoidbugfix.mixin.procedure.perf;

import com.hp.thedeepvoidbugfix.config.TdvBugFixConfig;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.sombrius.thedeepvoid.init.TheDeepVoidModMobEffects;
import net.sombrius.thedeepvoid.procedures.PlayerRespawnsProcedure;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

import java.util.Collections;
import java.util.List;
import java.util.function.Predicate;

/**
 * 修复 PlayerRespawnsProcedure 在玩家重生时扫描 4000x4000x4000 全图 Entity.class 导致的主线程卡顿（MCR-32）。
 */
@Mixin(PlayerRespawnsProcedure.class)
public abstract class PlayerRespawnsScanOptimizeMixin {

    @SuppressWarnings("unchecked")
    @Redirect(
            method = "execute(Lnet/minecraftforge/eventbus/api/Event;Lnet/minecraft/world/level/LevelAccessor;Lnet/minecraft/world/entity/Entity;)V",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/world/level/LevelAccessor;getEntitiesOfClass(Ljava/lang/Class;Lnet/minecraft/world/phys/AABB;Ljava/util/function/Predicate;)Ljava/util/List;"
            ),
            require = 0
    )
    private static <T extends Entity> List<T> tdvbugfix$optimizeRespawnParasiteScan(
            LevelAccessor world,
            Class<T> entityClass,
            AABB originalBox,
            Predicate<? super T> originalPredicate) {
        if (!TdvBugFixConfig.isCombatEffectsAndProceduresEnabled()) {
            return world.getEntitiesOfClass(entityClass, originalBox, originalPredicate);
        }
        if (world == null || world.isClientSide()) {
            return Collections.emptyList();
        }
        // 仅扫描合理加载范围内的存活寄生宿主，避免 4000 格全图遍历所有非生物实体
        Vec3 center = originalBox.getCenter();
        AABB narrowedBox = new AABB(center, center).inflate(96.0);
        var parasitizedEffect = TheDeepVoidModMobEffects.PARASITIZED.get();
        List<LivingEntity> hosts = world.getEntitiesOfClass(
                LivingEntity.class,
                narrowedBox,
                living -> living != null && living.isAlive() && living.hasEffect(parasitizedEffect)
        );
        return (List<T>) (List<?>) hosts;
    }
}
