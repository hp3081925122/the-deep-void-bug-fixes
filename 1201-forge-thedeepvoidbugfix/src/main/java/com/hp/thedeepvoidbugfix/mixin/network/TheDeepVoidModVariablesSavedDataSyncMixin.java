package com.hp.thedeepvoidbugfix.mixin.network;

import com.hp.thedeepvoidbugfix.config.TdvBugFixConfig;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraftforge.network.NetworkEvent;
import net.sombrius.thedeepvoid.network.TheDeepVoidModVariables;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.function.Supplier;

/**
 * 修复 MCR-04：防止 SavedDataSyncMessage 序列化 data == null 时省略 writeNbt 引起字节流错位，
 * 并拒绝服务端接收伪造的 S2C 同步包。
 */
@Mixin(value = TheDeepVoidModVariables.SavedDataSyncMessage.class, remap = false)
public abstract class TheDeepVoidModVariablesSavedDataSyncMixin {

    @Shadow
    @Final
    private int type;

    @Shadow
    private SavedData data;

    @Inject(method = "buffer", at = @At("HEAD"), cancellable = true)
    private static void tdvbugfix$safeWriteBuffer(TheDeepVoidModVariables.SavedDataSyncMessage message, FriendlyByteBuf buffer, CallbackInfo ci) {
        if (!TdvBugFixConfig.isCoreAndVariablesEnabled()) {
            return;
        }
        ci.cancel();
        TheDeepVoidModVariablesSavedDataSyncMixin accessor = (TheDeepVoidModVariablesSavedDataSyncMixin) (Object) message;
        buffer.writeInt(accessor.type);
        if (accessor.data != null) {
            buffer.writeNbt(accessor.data.save(new CompoundTag()));
        } else {
            buffer.writeNbt(null);
        }
    }

    @Inject(method = "handler", at = @At("HEAD"), cancellable = true)
    private static void tdvbugfix$guardServerSideSavedDataPacket(
            TheDeepVoidModVariables.SavedDataSyncMessage message,
            Supplier<NetworkEvent.Context> contextSupplier,
            CallbackInfo ci) {
        if (!TdvBugFixConfig.isCoreAndVariablesEnabled()) {
            return;
        }
        NetworkEvent.Context context = contextSupplier.get();
        if (context.getDirection().getReceptionSide().isServer()) {
            context.setPacketHandled(true);
            ci.cancel();
            return;
        }
        TheDeepVoidModVariablesSavedDataSyncMixin accessor = (TheDeepVoidModVariablesSavedDataSyncMixin) (Object) message;
        if (accessor.data == null
                || (accessor.type == 0 && !(accessor.data instanceof TheDeepVoidModVariables.MapVariables))
                || (accessor.type != 0 && !(accessor.data instanceof TheDeepVoidModVariables.WorldVariables))) {
            context.setPacketHandled(true);
            ci.cancel();
        }
    }
}
