package com.hp.thedeepvoidbugfix.mixin.network;

import com.hp.thedeepvoidbugfix.config.TdvBugFixConfig;
import net.minecraft.world.entity.player.Player;
import net.sombrius.thedeepvoid.network.*;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 修复 MCR-05：统一加固全部 12 个按键 C2S 网络包的 pressAction 入口，
 * 拦截 null 发送者、死亡或旁观者玩家及非法按键类型，防止崩溃与越权触发技能/坐骑/状态切换。
 */
@Mixin(value = {
        ArmorAbilityMessage.class,
        ArmorToggleMessage.class,
        MotherCallOutMessage.class,
        MountDashMessage.class,
        MountDownMessage.class,
        MountFlyMessage.class,
        MountUpMessage.class,
        WeaverBootsNoGravityMessage.class,
        WingsBackwardMessage.class,
        WingsDownMessage.class,
        WingsFowardMessage.class,
        WingsUpMessage.class
}, remap = false)
public abstract class KeyPacketsGuardMixin {

    @Inject(method = "pressAction", at = @At("HEAD"), cancellable = true)
    private static void tdvbugfix$validateKeyPressSender(Player entity, int type, int pressedms, CallbackInfo ci) {
        if (!TdvBugFixConfig.isContainerAndPacketFixesEnabled()) {
            return;
        }
        if (entity == null || !entity.isAlive() || entity.isSpectator()) {
            ci.cancel();
            return;
        }
        if (type != 0 && type != 1) {
            ci.cancel();
        }
    }
}
