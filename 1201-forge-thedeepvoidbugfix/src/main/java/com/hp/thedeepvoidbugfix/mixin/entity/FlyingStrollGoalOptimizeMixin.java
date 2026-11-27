package com.hp.thedeepvoidbugfix.mixin.entity;

import com.hp.thedeepvoidbugfix.config.TdvBugFixConfig;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.goal.RandomStrollGoal;
import net.minecraft.world.entity.ai.util.AirAndWaterRandomPos;
import net.minecraft.world.entity.ai.util.HoverRandomPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.sombrius.thedeepvoid.entity.RideableFlyingEyekinEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * 修复 MCR-17：优化 4 个使用 FlyingPathNavigation 的飞行实体（BlackFly、EyekinFlying、RideableFlyingEyekin、Swarmer）
 * 的匿名随机漫游选点逻辑，改用避开地下实心岩层的空中选点并修正 RideableFlyingEyekin 过高的 10.0 漫游速度倍率。
 */
@Mixin(targets = {
        "net.sombrius.thedeepvoid.entity.BlackFlyEntity$3",
        "net.sombrius.thedeepvoid.entity.EyekinFlyingEntity$2",
        "net.sombrius.thedeepvoid.entity.RideableFlyingEyekinEntity$2",
        "net.sombrius.thedeepvoid.entity.SwarmerEntity$2"
})
public abstract class FlyingStrollGoalOptimizeMixin extends RandomStrollGoal {
    protected FlyingStrollGoalOptimizeMixin(PathfinderMob mob, double speedModifier, int interval) {
        super(mob, speedModifier, interval);
    }

    @Inject(method = "getPosition", at = @At("HEAD"), cancellable = true)
    private void tdv$selectSafeAirStrollPosition(CallbackInfoReturnable<Vec3> cir) {
        if (!TdvBugFixConfig.isEntitiesAndProjectilesEnabled()) {
            return;
        }
        // 将 RideableFlyingEyekin 异常的 10.0 漫游速度倍率收敛至合理的 2.0
        if (this.mob instanceof RideableFlyingEyekinEntity) {
            RandomStrollGoalAccessor accessor = (RandomStrollGoalAccessor) this;
            if (accessor.tdv$getSpeedModifier() > 2.0D) {
                accessor.tdv$setSpeedModifier(2.0D);
            }
        }

        Vec3 view = this.mob.getViewVector(0.0F);
        Vec3 pos = HoverRandomPos.getPos(this.mob, 12, 7, view.x, view.z, ((float) Math.PI / 2.0F), 3, 1);
        if (pos == null) {
            pos = AirAndWaterRandomPos.getPos(this.mob, 12, 4, -2, view.x, view.z, ((float) Math.PI / 2.0F));
        }
        if (pos != null) {
            cir.setReturnValue(pos);
            return;
        }

        // 封闭洞穴内兜底采样：最多尝试 6 次仅接受空气方块坐标，彻底避开实心岩层 3D A* 寻路死算
        Level level = this.mob.level();
        RandomSource random = this.mob.getRandom();
        BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();
        for (int i = 0; i < 6; i++) {
            double tx = this.mob.getX() + (random.nextDouble() * 2.0D - 1.0D) * 10.0D;
            double ty = this.mob.getY() + (random.nextDouble() * 2.0D - 1.0D) * 6.0D;
            double tz = this.mob.getZ() + (random.nextDouble() * 2.0D - 1.0D) * 10.0D;
            cursor.set(tx, ty, tz);
            if (level.isInWorldBounds(cursor) && level.isEmptyBlock(cursor)) {
                cir.setReturnValue(new Vec3(tx, ty, tz));
                return;
            }
        }
        cir.setReturnValue(null);
    }
}
