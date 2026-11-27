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
 * 为绑定 Space 的 WINGS_UP($11) 补齐判空与飞行翅膀/全套猎人甲二段跳门控，
 * 消除未穿戴对应技能装备时每次跳跃狂发 C2S 包的问题（B1-P0-05）。
 */
@Mixin(targets = "net.sombrius.thedeepvoid.init.TheDeepVoidModKeyMappings$11")
public abstract class KeyMappingsWingsUpGuardMixin extends KeyMapping {

    @Unique
    private Field tdvbugfix$isDownOldField;

    @Unique
    private boolean tdvbugfix$fieldLookedUp;

    @Unique
    private boolean tdvbugfix$sentPressed = false;

    protected KeyMappingsWingsUpGuardMixin(String name, int keyCode, String category) {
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
    private void tdvbugfix$guardWingsUpKey(boolean down, CallbackInfo ci) {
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

        boolean eligible = player.getItemBySlot(EquipmentSlot.CHEST).getItem() == TheDeepVoidModItems.FLY_WINGS_FLY_CHESTPLATE.get()
                || (player.getItemBySlot(EquipmentSlot.HEAD).getItem() == TheDeepVoidModItems.HUNTERS_HELMET.get()
                && player.getItemBySlot(EquipmentSlot.CHEST).getItem() == TheDeepVoidModItems.HUNTERS_CHESTPLATE.get()
                && player.getItemBySlot(EquipmentSlot.LEGS).getItem() == TheDeepVoidModItems.HUNTERS_LEGGINGS.get()
                && player.getItemBySlot(EquipmentSlot.FEET).getItem() == TheDeepVoidModItems.HUNTERS_BOOTS.get());

        if (down) {
            if (mc.screen != null || !eligible) {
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
