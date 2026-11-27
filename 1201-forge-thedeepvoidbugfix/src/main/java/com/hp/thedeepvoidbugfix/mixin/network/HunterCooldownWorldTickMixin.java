package com.hp.thedeepvoidbugfix.mixin.network;

import com.hp.thedeepvoidbugfix.config.TdvBugFixConfig;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraftforge.eventbus.api.Event;
import net.sombrius.thedeepvoid.network.TheDeepVoidModVariables;
import net.sombrius.thedeepvoid.procedures.HunterCooldownWorldTickProcedure;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 修复 MCR-04：HunterCooldownWorldTickProcedure 仅在主世界服务端递减冷却，
 * 并将每 tick 全服广播同步改为跨越 0 或每 200 tick 节流同步一次，彻底消除 60 包/秒全服风暴。
 */
@Mixin(value = HunterCooldownWorldTickProcedure.class, remap = false)
public abstract class HunterCooldownWorldTickMixin {

    @Inject(method = "execute(Lnet/minecraftforge/eventbus/api/Event;Lnet/minecraft/world/level/LevelAccessor;)V", at = @At("HEAD"), cancellable = true)
    private static void tdvbugfix$throttleHunterCooldownSync(Event event, LevelAccessor world, CallbackInfo ci) {
        if (!TdvBugFixConfig.isCoreAndVariablesEnabled()) {
            return;
        }
        ci.cancel();
        if (!(world instanceof ServerLevel serverLevel) || serverLevel.dimension() != Level.OVERWORLD) {
            return;
        }
        TheDeepVoidModVariables.MapVariables vars = TheDeepVoidModVariables.MapVariables.get(serverLevel);
        if (vars.hunterSpawnCooldown > 0.0) {
            vars.hunterSpawnCooldown = Math.max(0.0, vars.hunterSpawnCooldown - 1.0);
            vars.setDirty();
            if (vars.hunterSpawnCooldown <= 0.0 || ((long) vars.hunterSpawnCooldown) % 200L == 0L) {
                vars.syncData(serverLevel);
            }
        }
    }
}
