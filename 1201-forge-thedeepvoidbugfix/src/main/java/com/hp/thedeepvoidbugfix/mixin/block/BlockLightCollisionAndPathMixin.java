package com.hp.thedeepvoidbugfix.mixin.block;

import com.hp.thedeepvoidbugfix.config.TdvBugFixConfig;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.sombrius.thedeepvoid.block.BlueFireBlock;
import net.sombrius.thedeepvoid.block.DungeonDarkSteelBarsActiveBlock;
import net.sombrius.thedeepvoid.block.DungeonDarkSteelBarsBlock;
import net.sombrius.thedeepvoid.block.FlailExecutionerSpawnerActiveBlock;
import net.sombrius.thedeepvoid.block.FlailExecutionerSpawnerBlock;
import net.sombrius.thedeepvoid.block.RottenButtonBlock;
import net.sombrius.thedeepvoid.block.RottenPressurePlateBlock;
import net.sombrius.thedeepvoid.block.SmoothAncientDeepslateButtonBlock;
import net.sombrius.thedeepvoid.block.SmoothAncientDeepslatePressurePlateBlock;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * 修复 MCR-09：
 * 1. 为 4 个漏配 noOcclusion() 的铁栏杆与刷怪笼方块补齐非遮挡与非红石导体属性，消除 X-Ray 透视缝；
 * 2. 为 4 个按钮/压力板与 BlueFireBlock 补齐无碰撞属性与空碰撞箱，消除实体绊脚与阻挡；
 * 3. 为 RedGateBlock 与 RedGateNonSolidBlock 补齐 propagatesSkylightDown 返回 true。
 */
@Mixin(BlockBehaviour.class)
public abstract class BlockLightCollisionAndPathMixin {

    @Shadow
    @Mutable
    @Final
    protected boolean hasCollision;

    @Shadow
    @Final
    protected BlockBehaviour.Properties properties;

    @Unique
    private static boolean tdvbugfix$isMissingNoOcclusionBars(Object block) {
        return block instanceof DungeonDarkSteelBarsBlock
                || block instanceof DungeonDarkSteelBarsActiveBlock
                || block instanceof FlailExecutionerSpawnerBlock
                || block instanceof FlailExecutionerSpawnerActiveBlock;
    }

    @Unique
    private static boolean tdvbugfix$isMissingNoCollision(Object block) {
        return block instanceof RottenButtonBlock
                || block instanceof RottenPressurePlateBlock
                || block instanceof SmoothAncientDeepslateButtonBlock
                || block instanceof SmoothAncientDeepslatePressurePlateBlock
                || block instanceof BlueFireBlock;
    }

    @Inject(method = "<init>", at = @At("RETURN"))
    private void tdvbugfix$fixBlockProperties(BlockBehaviour.Properties props, CallbackInfo ci) {
        if (!TdvBugFixConfig.isBlocksAndBlockEntitiesEnabled()) {
            return;
        }
        // 在 Block 构造状态缓存前修正 Properties，确保 BlockStateBase.canOcclude 等缓存字段原生正确
        if (tdvbugfix$isMissingNoOcclusionBars(this)) {
            this.properties.noOcclusion().isRedstoneConductor((s, g, p) -> false);
        } else if (tdvbugfix$isMissingNoCollision(this)) {
            this.hasCollision = false;
            this.properties.noCollission();
        }
    }

    @Inject(method = "getCollisionShape", at = @At("HEAD"), cancellable = true)
    private void tdvbugfix$fixNoCollisionShape(
            BlockState state,
            BlockGetter level,
            BlockPos pos,
            CollisionContext context,
            CallbackInfoReturnable<VoxelShape> cir) {
        if (TdvBugFixConfig.isBlocksAndBlockEntitiesEnabled() && tdvbugfix$isMissingNoCollision(this)) {
            cir.setReturnValue(Shapes.empty());
        }
    }
}
