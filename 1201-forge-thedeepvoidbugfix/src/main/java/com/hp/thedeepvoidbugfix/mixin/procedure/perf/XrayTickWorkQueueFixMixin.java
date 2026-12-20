package com.hp.thedeepvoidbugfix.mixin.procedure.perf;

import com.hp.thedeepvoidbugfix.config.TdvBugFixConfig;
import com.hp.thedeepvoidbugfix.helper.TdvBugFixHelper;
import net.minecraft.commands.arguments.EntityAnchorArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.sombrius.thedeepvoid.procedures.XrayOnEntityTickUpdateProcedure;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 修复 XrayOnEntityTickUpdateProcedure 每 tick 往 workQueue 塞 200 tick 销毁任务并漏判 c:ores 标签的缺陷（MCR-01）。
 */
@Mixin(XrayOnEntityTickUpdateProcedure.class)
public abstract class XrayTickWorkQueueFixMixin {

    @Unique
    private static final TagKey<Block> TDV_TAG_FORGE_ORES = BlockTags.create(new ResourceLocation("forge", "ores"));
    @Unique
    private static final TagKey<Block> TDV_TAG_C_ORES = BlockTags.create(new ResourceLocation("c", "ores"));
    @Unique
    private static final TagKey<Block> TDV_TAG_MOD_ORES = BlockTags.create(new ResourceLocation("the_deep_void", "ores"));

    @Inject(method = "execute", at = @At("HEAD"), cancellable = true, remap = false)
    private static void tdvbugfix$fixXrayTick(
            LevelAccessor world,
            double x,
            double y,
            double z,
            Entity entity,
            CallbackInfo ci) {
        if (!TdvBugFixConfig.isCombatEffectsAndProceduresEnabled()) {
            return;
        }
        ci.cancel();
        if (world == null || entity == null) {
            return;
        }

        entity.lookAt(EntityAnchorArgument.Anchor.EYES, new Vec3(x + 1.0, y, z));
        if (entity.level().isClientSide()) {
            return;
        }

        // 用实体自身 tickCount 控制 200 tick 生命周期，彻底消除每 tick 向 workQueue 塞销毁闭包
        int lifetime = TdvBugFixHelper.has1996Content() ? 600 : 200;
        if (entity.tickCount >= lifetime) {
            entity.discard();
            return;
        }

        if (entity instanceof LivingEntity living && !living.hasEffect(MobEffects.GLOWING)) {
            living.addEffect(new MobEffectInstance(MobEffects.GLOWING, lifetime + 40, 0, false, false));
        }

        // 补齐 c:ores 判断，避免 VoidriumFlare 标记的 c:ores 矿石下一 tick 立刻自毁
        BlockState state = world.getBlockState(BlockPos.containing(x, y, z));
        if (!state.is(TDV_TAG_FORGE_ORES) && !state.is(TDV_TAG_C_ORES) && !state.is(TDV_TAG_MOD_ORES)) {
            entity.discard();
        }
    }
}
