package com.hp.thedeepvoidbugfix.mixin.network;

import com.hp.thedeepvoidbugfix.config.TdvBugFixConfig;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.sombrius.thedeepvoid.network.TheDeepVoidModVariables;
import net.sombrius.thedeepvoid.procedures.ArmorToggleOnKeyPressedProcedure;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 修复 MCR-43：将 ArmorToggleOnKeyPressedProcedure 中的服务端预翻译 .getString() 替换为 Component.translatable，
 * 并避免客户端伪翻转与临时 PlayerVariables 堆分配。
 */
@Mixin(value = ArmorToggleOnKeyPressedProcedure.class, remap = false)
public abstract class ArmorToggleLocalizationMixin {

    @Inject(method = "execute", at = @At("HEAD"), cancellable = true)
    private static void tdvbugfix$localizedArmorToggle(Entity entity, CallbackInfo ci) {
        if (!TdvBugFixConfig.isHardcodedLocalizationEnabled() && !TdvBugFixConfig.isContainerAndPacketFixesEnabled()) {
            return;
        }
        ci.cancel();
        if (!(entity instanceof ServerPlayer player)) {
            return;
        }
        player.getCapability(TheDeepVoidModVariables.PLAYER_VARIABLES_CAPABILITY, null).ifPresent(vars -> {
            vars.armorToggle = !vars.armorToggle;
            vars.syncPlayerVariables(player);
            String key = vars.armorToggle
                    ? "key.the_deep_void.armor_toggle.msg_inactive"
                    : "key.the_deep_void.armor_toggle.msg_active";
            player.displayClientMessage(Component.translatable(key), true);
        });
    }
}
