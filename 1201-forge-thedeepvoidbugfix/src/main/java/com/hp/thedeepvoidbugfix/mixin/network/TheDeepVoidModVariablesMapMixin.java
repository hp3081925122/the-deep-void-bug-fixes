package com.hp.thedeepvoidbugfix.mixin.network;

import com.hp.thedeepvoidbugfix.config.TdvBugFixConfig;
import com.hp.thedeepvoidbugfix.helper.TdvBugFixHelper;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.ServerLevelAccessor;
import net.sombrius.thedeepvoid.network.TheDeepVoidModVariables;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * 修复 MCR-04：加固 MapVariables.get 空指针防护，并向停服清理回调注册 MapVariables.clientSide 重置。
 */
@Mixin(value = TheDeepVoidModVariables.MapVariables.class, remap = false)
public abstract class TheDeepVoidModVariablesMapMixin {

    @Shadow
    static TheDeepVoidModVariables.MapVariables clientSide;

    @Inject(method = "<clinit>", at = @At("TAIL"))
    private static void tdvbugfix$registerMapVarsReset(CallbackInfo ci) {
        Runnable previous = TdvBugFixHelper.clearVariablesCallback;
        TdvBugFixHelper.clearVariablesCallback = () -> {
            if (previous != null) {
                previous.run();
            }
            clientSide = new TheDeepVoidModVariables.MapVariables();
        };
    }

    @Inject(method = "get", at = @At("HEAD"), cancellable = true)
    private static void tdvbugfix$safeGetMapVariables(LevelAccessor world, CallbackInfoReturnable<TheDeepVoidModVariables.MapVariables> cir) {
        if (!TdvBugFixConfig.isCoreAndVariablesEnabled()) {
            return;
        }
        if (world instanceof ServerLevelAccessor serverWorld) {
            ServerLevel level = serverWorld.getLevel();
            MinecraftServer server = level != null ? level.getServer() : null;
            ServerLevel overworld = server != null ? server.getLevel(Level.OVERWORLD) : null;
            if (overworld == null) {
                if (clientSide == null) {
                    clientSide = new TheDeepVoidModVariables.MapVariables();
                }
                cir.setReturnValue(clientSide);
                return;
            }
            cir.setReturnValue(overworld.getDataStorage().computeIfAbsent(
                    TheDeepVoidModVariables.MapVariables::load,
                    TheDeepVoidModVariables.MapVariables::new,
                    TheDeepVoidModVariables.MapVariables.DATA_NAME
            ));
        } else {
            if (clientSide == null) {
                clientSide = new TheDeepVoidModVariables.MapVariables();
            }
            cir.setReturnValue(clientSide);
        }
    }
}
