package com.hp.thedeepvoidbugfix.mixin.client;

import com.hp.thedeepvoidbugfix.config.TdvBugFixConfig;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.sombrius.thedeepvoid.entity.RideableEyekinEntity;
import net.sombrius.thedeepvoid.entity.RideableFlyingEyekinEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.lang.reflect.Field;

/**
 * 为 MOUNT_FLY($5, Space)、MOUNT_UP($6)、MOUNT_DOWN($7)、MOUNT_DASH($8) 按键补齐判空与坐骑骑乘门控，
 * 仅在玩家实际骑乘本模组眼魔坐骑时发包，彻底消除日常跳跃狂发 C2S 包风暴（B1-P0-05）。
 */
@Mixin(targets = {
        "net.sombrius.thedeepvoid.init.TheDeepVoidModKeyMappings$5",
        "net.sombrius.thedeepvoid.init.TheDeepVoidModKeyMappings$6",
        "net.sombrius.thedeepvoid.init.TheDeepVoidModKeyMappings$7",
        "net.sombrius.thedeepvoid.init.TheDeepVoidModKeyMappings$8"
})
public abstract class KeyMappingsMountGuardMixin extends KeyMapping {

    @Unique
    private Field tdvbugfix$isDownOldField;

    @Unique
    private boolean tdvbugfix$fieldLookedUp;

    @Unique
    private boolean tdvbugfix$sentPressed = false;

    protected KeyMappingsMountGuardMixin(String name, int keyCode, String category) {
        super(name, keyCode, category);
    }

    @Unique
    private void tdvbugfix$syncIsDownOld(boolean down) {
        if (!this.tdvbugfix$fieldLookedUp) {
            this.tdvbugfix$fieldLookedUp = true;
            try {
                Field f = this.getClass().getDeclaredField("isDownOld");
                f.setAccessible(true);
                this.tdvbugfix$isDownOldField = f;
            } catch (Throwable ignored) {
                this.tdvbugfix$isDownOldField = null;
            }
        }
        if (this.tdvbugfix$isDownOldField != null) {
            try {
                this.tdvbugfix$isDownOldField.setBoolean(this, down);
            } catch (Throwable ignored) {
            }
        }
    }

    @Inject(method = "setDown", at = @At("HEAD"), cancellable = true)
    private void tdvbugfix$guardMountKeys(boolean down, CallbackInfo ci) {
        if (!TdvBugFixConfig.isClientHudAndFogFixEnabled()) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        Player player = mc.player;
        if (player == null || mc.getConnection() == null) {
            this.tdvbugfix$sentPressed = false;
            super.setDown(down);
            this.tdvbugfix$syncIsDownOld(down);
            ci.cancel();
            return;
        }

        Entity vehicle = player.getVehicle();
        boolean ridingModMount = vehicle instanceof RideableEyekinEntity || vehicle instanceof RideableFlyingEyekinEntity;
        if (down) {
            if (mc.screen != null || !ridingModMount) {
                super.setDown(true);
                this.tdvbugfix$syncIsDownOld(true);
                ci.cancel();
                return;
            }
            this.tdvbugfix$sentPressed = true;
        } else {
            if (!this.tdvbugfix$sentPressed) {
                super.setDown(false);
                this.tdvbugfix$syncIsDownOld(false);
                ci.cancel();
                return;
            }
            this.tdvbugfix$sentPressed = false;
        }
    }
}
