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
 * 为绑定 W/S/Left Shift 的 WINGS_FOWARD($9)、WINGS_BACKWARD($10)、WINGS_DOWN($12) 补齐判空与飞行翅膀门控，
 * 彻底消除玩家日常走路和潜行每一步狂发无用 C2S 包的带宽风暴（B1-P0-05）。
 */
@Mixin(targets = {
        "net.sombrius.thedeepvoid.init.TheDeepVoidModKeyMappings$9",
        "net.sombrius.thedeepvoid.init.TheDeepVoidModKeyMappings$10",
        "net.sombrius.thedeepvoid.init.TheDeepVoidModKeyMappings$12"
})
public abstract class KeyMappingsWingsGuardMixin extends KeyMapping {

    @Unique
    private Field tdvbugfix$isDownOldField;

    @Unique
    private boolean tdvbugfix$fieldLookedUp;

    @Unique
    private boolean tdvbugfix$sentPressed = false;

    protected KeyMappingsWingsGuardMixin(String name, int keyCode, String category) {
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
    private void tdvbugfix$guardWingsMoveKeys(boolean down, CallbackInfo ci) {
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

        boolean wearingFlyWings = player.getItemBySlot(EquipmentSlot.CHEST).getItem() == TheDeepVoidModItems.FLY_WINGS_FLY_CHESTPLATE.get();
        if (down) {
            if (mc.screen != null || !wearingFlyWings) {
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
