package com.hp.thedeepvoidbugfix.mixin.network;

import com.hp.thedeepvoidbugfix.config.TdvBugFixConfig;
import net.minecraftforge.network.NetworkEvent;
import net.sombrius.thedeepvoid.network.TheDeepVoidModVariables;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.function.Supplier;

/**
 * 修复 MCR-04：在通用端拦截服务端误收的 PlayerVariablesSyncMessage（S2C 包不得在服务端执行），
 * 避免无谓调度与潜在越权包处理。客户端空玩家防护位于 PlayerVariablesSyncClientMixin。
 */
@Mixin(value = TheDeepVoidModVariables.PlayerVariablesSyncMessage.class, remap = false)
public abstract class PlayerVariablesSyncServerGuardMixin {

    @Inject(method = "handler", at = @At("HEAD"), cancellable = true)
    private static void tdvbugfix$dropClientboundOnServer(
            TheDeepVoidModVariables.PlayerVariablesSyncMessage message,
            Supplier<NetworkEvent.Context> contextSupplier,
            CallbackInfo ci) {
        if (!TdvBugFixConfig.isCoreAndVariablesEnabled()) {
            return;
        }
        NetworkEvent.Context context = contextSupplier.get();
        if (context.getDirection().getReceptionSide().isServer()) {
            context.setPacketHandled(true);
            ci.cancel();
        }
    }
}
