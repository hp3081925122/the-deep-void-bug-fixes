package com.hp.thedeepvoidbugfix.mixin.entity;

import com.hp.thedeepvoidbugfix.config.TdvBugFixConfig;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.Level;
import net.sombrius.thedeepvoid.entity.AbductorEntity;
import net.sombrius.thedeepvoid.entity.BoneCageClosedEntity;
import net.sombrius.thedeepvoid.entity.BoneCageEntity;
import net.sombrius.thedeepvoid.entity.EverhungerEntity;
import net.sombrius.thedeepvoid.entity.HivemindTentaclesEntity;
import net.sombrius.thedeepvoid.entity.ManiacEntity;
import net.sombrius.thedeepvoid.entity.MaskedHunterEntity;
import net.sombrius.thedeepvoid.entity.SulfurTntEntityEntity;
import net.sombrius.thedeepvoid.entity.WatchingStalkerEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * 修复 MCR-14：解除 5 个自然刷新非 Boss 怪、1 个自然陷阱与 3 个瞬态实体构造函数中误设的永久持久化，
 * 恢复随距离自然刷新消失机制（自定义命名个体依然保留），防止长期占满刷怪池与锁死数百格刷怪半径。
 */
@Mixin({
        AbductorEntity.class,
        EverhungerEntity.class,
        ManiacEntity.class,
        MaskedHunterEntity.class,
        WatchingStalkerEntity.class,
        BoneCageEntity.class,
        BoneCageClosedEntity.class,
        HivemindTentaclesEntity.class,
        SulfurTntEntityEntity.class
})
public abstract class EntityPersistenceAndDespawnMixin extends Mob {
    protected EntityPersistenceAndDespawnMixin(EntityType<? extends Mob> entityType, Level level) {
        super(entityType, level);
    }

    @Inject(method = "<init>(Lnet/minecraft/world/entity/EntityType;Lnet/minecraft/world/level/Level;)V", at = @At("RETURN"))
    private void tdv$clearConstructorPersistence(EntityType<?> entityType, Level level, CallbackInfo ci) {
        if (TdvBugFixConfig.isEntitiesAndProjectilesEnabled()) {
            ((MobPersistenceAccessor) this).tdv$setPersistenceRequired(false);
        }
    }

    @Inject(method = "removeWhenFarAway", at = @At("HEAD"), cancellable = true)
    private void tdv$allowNaturalDespawn(double distanceToClosestPlayer, CallbackInfoReturnable<Boolean> cir) {
        if (TdvBugFixConfig.isEntitiesAndProjectilesEnabled()) {
            cir.setReturnValue(!this.hasCustomName());
        }
    }
}
