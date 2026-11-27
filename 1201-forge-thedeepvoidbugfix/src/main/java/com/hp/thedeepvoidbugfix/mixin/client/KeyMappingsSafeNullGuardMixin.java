package com.hp.thedeepvoidbugfix.mixin.client;

import com.hp.thedeepvoidbugfix.config.TdvBugFixConfig;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.lang.reflect.Field;

/**
 * 为 ARMOR_ABILITY($1)、ARMOR_TOGGLE($2)、MOTHER_CALL_OUT($3) 按键回调补齐
 * mc.player != null && mc.getConnection() != null 判空，防止主菜单/断线时 NPE 崩端（B1-P0-05）。
 */
@Mixin(targets = {
        "net.sombrius.thedeepvoid.init.TheDeepVoidModKeyMappings$1",
        "net.sombrius.thedeepvoid.init.TheDeepVoidModKeyMappings$2",
        "net.sombrius.thedeepvoid.init.TheDeepVoidModKeyMappings$3"
})
public abstract class KeyMappingsSafeNullGuardMixin extends KeyMapping {

    @Unique
    private Field tdvbugfix$isDownOldField;

    @Unique
    private boolean tdvbugfix$fieldLookedUp;

    protected KeyMappingsSafeNullGuardMixin(String name, int keyCode, String category) {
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
    private void tdvbugfix$guardNullConnection(boolean down, CallbackInfo ci) {
        if (!TdvBugFixConfig.isClientHudAndFogFixEnabled()) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.getConnection() == null) {
            super.setDown(down);
            this.tdvbugfix$syncIsDownOld(down);
            ci.cancel();
        }
    }
}
