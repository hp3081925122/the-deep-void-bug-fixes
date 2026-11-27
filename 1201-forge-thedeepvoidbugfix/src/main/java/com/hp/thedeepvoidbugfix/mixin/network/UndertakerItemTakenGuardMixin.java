package com.hp.thedeepvoidbugfix.mixin.network;

import com.hp.thedeepvoidbugfix.config.TdvBugFixConfig;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.LevelAccessor;
import net.sombrius.thedeepvoid.procedures.UndertakerItemTakenFromSlotProcedure;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 修复 B11-P0-04：拦截旧版存在空槽串扣与双倍给物漏洞的 UndertakerItemTakenFromSlotProcedure，
 * 交由服务端 Slot#onTake 原子交易逻辑接管。
 */
@Mixin(value = UndertakerItemTakenFromSlotProcedure.class, remap = false)
public abstract class UndertakerItemTakenGuardMixin {

    @Inject(method = "execute", at = @At("HEAD"), cancellable = true)
    private static void tdvbugfix$disableLegacyBrokenTakeProcedure(
            LevelAccessor world,
            double x,
            double y,
            double z,
            Entity entity,
            CallbackInfo ci) {
        if (TdvBugFixConfig.isContainerAndPacketFixesEnabled()) {
            ci.cancel();
        }
    }
}
