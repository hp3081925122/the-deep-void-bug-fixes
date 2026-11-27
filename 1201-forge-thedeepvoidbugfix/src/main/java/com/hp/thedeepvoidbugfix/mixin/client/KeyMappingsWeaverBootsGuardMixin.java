package com.hp.thedeepvoidbugfix.mixin.client;

import com.hp.thedeepvoidbugfix.config.TdvBugFixConfig;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.sombrius.thedeepvoid.init.TheDeepVoidModItems;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.lang.reflect.Field;

/**
 * 为绑定 Left Shift 的 WEAVER_BOOTS_NO_GRAVITY($4) 补齐判空与织魂靴穿戴门控，
 * 彻底消除日常潜行每次按键发送无用 C2S 包的问题（B1-P0-05）。
 */
@Mixin(targets = "net.sombrius.thedeepvoid.init.TheDeepVoidModKeyMappings$4")
public abstract class KeyMappingsWeaverBootsGuardMixin extends KeyMapping {

    @Unique
    private Field tdvbugfix$isDownOldField;

    @Unique
    private boolean tdvbugfix$fieldLookedUp;

    protected KeyMappingsWeaverBootsGuardMixin(String name, int keyCode, String category) {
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
    private void tdvbugfix$guardWeaverBootsKey(boolean down, CallbackInfo ci) {
        if (!TdvBugFixConfig.isClientHudAndFogFixEnabled()) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        Player player = mc.player;
        if (player == null || mc.getConnection() == null
                || (mc.screen != null && down)
                || player.getItemBySlot(EquipmentSlot.FEET).getItem() != TheDeepVoidModItems.WEAVER_BOOTS_BOOTS.get()) {
            super.setDown(down);
            this.tdvbugfix$syncIsDownOld(down);
            ci.cancel();
        }
    }
}
