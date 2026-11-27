package com.hp.thedeepvoidbugfix.mixin.client;

import com.hp.thedeepvoidbugfix.config.TdvBugFixConfig;
import com.mojang.blaze3d.shaders.FogShape;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.LevelAccessor;
import net.minecraftforge.eventbus.api.Event;
import net.sombrius.thedeepvoid.init.TheDeepVoidModMobEffects;
import net.sombrius.thedeepvoid.procedures.HallucinateFogProcedure;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import javax.annotation.Nullable;

/**
 * 修复 HallucinateFogProcedure 在客户端渲染线程每帧执行 200 格 VoidbornEntity 扫描、
 * 60 格 Entity.class 排序扫描、无效 instanceof ServerLevel 死代码、无判空 getConnection()
 * 及重复亮度分支导致的客户端严重卡顿（MCR-49/MCR-32）。
 */
@Mixin(HallucinateFogProcedure.class)
public abstract class HallucinateFogFixMixin {

    @Inject(
            method = "execute(Lnet/minecraftforge/eventbus/api/Event;Lnet/minecraft/world/level/LevelAccessor;DDDLnet/minecraft/world/entity/Entity;)V",
            at = @At("HEAD"),
            cancellable = true,
            remap = false
    )
    private static void tdvbugfix$cleanHallucinateFog(
            @Nullable Event event,
            LevelAccessor world,
            double x,
            double y,
            double z,
            Entity entity,
            CallbackInfo ci) {
        if (!TdvBugFixConfig.isClientHudAndFogFixEnabled()) {
            return;
        }
        ci.cancel();
        if (world == null || !(entity instanceof LivingEntity living) || HallucinateFogProcedure.provider == null) {
            return;
        }
        if (!living.hasEffect(TheDeepVoidModMobEffects.HALLUCINATE.get())) {
            return;
        }
        if (entity instanceof Player player && (player.isCreative() || player.isSpectator())) {
            return;
        }

        // 仅保留纯客户端雾效距离与形态调节，单次查询光照等级并彻底移除渲染线程内的实体扫描与服务端死代码
        HallucinateFogProcedure.setShape(FogShape.SPHERE);
        int brightness = world.getMaxLocalRawBrightness(BlockPos.containing(x, y, z));
        if (brightness > 8) {
            HallucinateFogProcedure.setDistance(10.0F, 14.0F);
        } else if (brightness == 8) {
            HallucinateFogProcedure.setDistance(9.0F, 13.0F);
        } else if (brightness == 7) {
            HallucinateFogProcedure.setDistance(8.0F, 12.0F);
        } else if (brightness == 6) {
            HallucinateFogProcedure.setDistance(7.0F, 11.0F);
        } else if (brightness == 5 || brightness == 4) {
            HallucinateFogProcedure.setDistance(4.0F, 8.0F);
        } else if (brightness == 3) {
            HallucinateFogProcedure.setDistance(3.0F, 7.0F);
        } else if (brightness == 2) {
            HallucinateFogProcedure.setDistance(2.0F, 6.0F);
        } else if (brightness == 1) {
            HallucinateFogProcedure.setDistance(1.0F, 4.0F);
        } else {
            HallucinateFogProcedure.setDistance(0.0F, 1.0F);
        }
    }
}
