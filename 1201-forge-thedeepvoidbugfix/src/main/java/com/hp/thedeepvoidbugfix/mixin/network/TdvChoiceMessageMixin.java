package com.hp.thedeepvoidbugfix.mixin.network;

import com.hp.thedeepvoidbugfix.config.TdvBugFixConfig;
import com.hp.thedeepvoidbugfix.helper.TdvBugFixHelper;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.LevelAccessor;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** 选择只能从对应菜单提交，效果与关闭界面由服务端统一处理。 */
public final class TdvChoiceMessageMixin {
    private TdvChoiceMessageMixin() {
    }

    @Pseudo
    @Mixin(targets = "net.sombrius.thedeepvoid.network.FirstChoiceButtonMessage", remap = false)
    public static abstract class First {
        @Inject(method = "handleButtonAction", at = @At("HEAD"), cancellable = true)
        private static void tdvbugfix$validate(Player player, int button, int x, int y, int z, CallbackInfo ci) {
            if (TdvBugFixConfig.isContainerAndPacketFixesEnabled()
                    && !TdvBugFixHelper.validChoice(player, "first_choice", button, x, y, z)) {
                ci.cancel();
            }
        }
    }

    @Pseudo
    @Mixin(targets = "net.sombrius.thedeepvoid.network.SecondChoiceButtonMessage", remap = false)
    public static abstract class Second {
        @Inject(method = "handleButtonAction", at = @At("HEAD"), cancellable = true)
        private static void tdvbugfix$validate(Player player, int button, int x, int y, int z, CallbackInfo ci) {
            if (TdvBugFixConfig.isContainerAndPacketFixesEnabled()
                    && !TdvBugFixHelper.validChoice(player, "second_choice", button, x, y, z)) {
                ci.cancel();
            }
        }
    }

    @Pseudo
    @Mixin(targets = "net.sombrius.thedeepvoid.network.ThirdChoiceButtonMessage", remap = false)
    public static abstract class Third {
        @Inject(method = "handleButtonAction", at = @At("HEAD"), cancellable = true)
        private static void tdvbugfix$validate(Player player, int button, int x, int y, int z, CallbackInfo ci) {
            if (TdvBugFixConfig.isContainerAndPacketFixesEnabled()
                    && !TdvBugFixHelper.validChoice(player, "third_choice", button, x, y, z)) {
                ci.cancel();
            }
        }
    }

    @Pseudo
    @Mixin(targets = "net.sombrius.thedeepvoid.procedures.ChoicesGiveEffectProcedure", remap = false)
    public static abstract class Message {
        // 仅替换广播和关窗，保留原作已经施加的效果。翻译不一定包含英文大写字母或颜色码。
        @Inject(method = "execute", at = @At(value = "INVOKE", remap = true,
                target = "Lnet/minecraft/server/MinecraftServer;getPlayerList()Lnet/minecraft/server/players/PlayerList;"),
                cancellable = true)
        private static void tdvbugfix$announce(LevelAccessor world, Entity entity, String effect, String message, CallbackInfo ci) {
            if (TdvBugFixConfig.isContainerAndPacketFixesEnabled() && world.getServer() != null) {
                world.getServer().getPlayerList().broadcastSystemMessage(Component.literal(
                        "<" + entity.getDisplayName().getString() + "> " + ChatFormatting.stripFormatting(message)), false);
                if (entity instanceof Player player) {
                    player.closeContainer();
                }
                ci.cancel();
            }
        }
    }
}
