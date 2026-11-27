package com.hp.thedeepvoidbugfix.mixin.network;

import com.hp.thedeepvoidbugfix.config.TdvBugFixConfig;
import net.minecraft.client.Minecraft;
import net.minecraftforge.network.NetworkEvent;
import net.sombrius.thedeepvoid.network.TheDeepVoidModVariables;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 修复 MCR-04（仅客户端加载）：在 PlayerVariablesSyncMessage 客户端回调中判空 Minecraft.getInstance().player，
 * 根治进服、切维与重生竞态瞬间的客户端空指针崩溃。
 */
@Mixin(value = TheDeepVoidModVariables.PlayerVariablesSyncMessage.class, remap = false)
public abstract class PlayerVariablesSyncClientMixin {

    @Inject(method = "lambda$handler$0", at = @At("HEAD"), cancellable = true)
    private static void tdvbugfix$guardNullClientPlayer(
            NetworkEvent.Context context,
            TheDeepVoidModVariables.PlayerVariablesSyncMessage message,
            CallbackInfo ci) {
        if (!TdvBugFixConfig.isCoreAndVariablesEnabled()) {
            return;
        }
        if (Minecraft.getInstance().player == null) {
            ci.cancel();
        }
    }
}
