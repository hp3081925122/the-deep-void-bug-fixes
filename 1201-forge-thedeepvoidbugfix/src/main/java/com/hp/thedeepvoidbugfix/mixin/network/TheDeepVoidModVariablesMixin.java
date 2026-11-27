package com.hp.thedeepvoidbugfix.mixin.network;

import com.hp.thedeepvoidbugfix.config.TdvBugFixConfig;
import com.hp.thedeepvoidbugfix.helper.TdvBugFixHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.sombrius.thedeepvoid.network.TheDeepVoidModVariables;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 修复 MCR-04：
 * 1. 保护 PlayerVariables#readNBT 防止 null 或非 CompoundTag 强转抛出异常；
 * 2. 保护 PlayerVariables#syncPlayerVariables 跳过无 Netty Channel 的假玩家/模拟玩家，防止登录或更新时触发 Connection.channel() 空指针。
 */
@Mixin(value = TheDeepVoidModVariables.PlayerVariables.class, remap = false)
public abstract class TheDeepVoidModVariablesMixin {

    @Inject(method = "readNBT", at = @At("HEAD"), cancellable = true)
    private void tdvbugfix$guardNonCompoundTag(Tag nbt, CallbackInfo ci) {
        if (TdvBugFixConfig.isCoreAndVariablesEnabled() && !(nbt instanceof CompoundTag)) {
            ci.cancel();
        }
    }

    @Inject(method = "syncPlayerVariables", at = @At("HEAD"), cancellable = true)
    private void tdvbugfix$guardFakePlayerChannel(Entity entity, CallbackInfo ci) {
        if (!TdvBugFixConfig.isCoreAndVariablesEnabled()) {
            return;
        }
        if (entity instanceof ServerPlayer serverPlayer && !TdvBugFixHelper.hasActiveNetworkChannel(serverPlayer)) {
            ci.cancel();
        }
    }
}
