package com.hp.thedeepvoidbugfix.mixin.entity;

import com.hp.thedeepvoidbugfix.config.TdvBugFixConfig;
import com.hp.thedeepvoidbugfix.helper.TdvBugFixHelper;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.sombrius.thedeepvoid.entity.SoulOrbEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** 只在护盾、无敌帧、吸收和伤害事件结算后破坏受伤者携带的灵魂球。 */
@Mixin(Player.class)
public abstract class PlayerSoulOrbDamageMixin {
    @Inject(method = "actuallyHurt", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/entity/player/Player;setHealth(F)V", shift = At.Shift.AFTER))
    private void tdvbugfix$shatterCarriedOrb(DamageSource source, float amount, CallbackInfo ci) {
        Player player = (Player) (Object) this;
        if (!TdvBugFixConfig.isCombatEffectsAndProceduresEnabled() || player.level().isClientSide()
                || source.getEntity() == null || source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
            return;
        }
        for (var passenger : player.getPassengers()) {
            if (passenger instanceof SoulOrbEntity orb && orb.isAlive()) {
                tdvbugfix$shatter(orb);
            }
        }
        // 旧版还支持通过持久数据跟随的灵魂球。新版只使用骑乘关系。
        if (!TdvBugFixHelper.has1996Content()) {
            String name = player.getDisplayName().getString();
            for (SoulOrbEntity orb : player.level().getEntitiesOfClass(SoulOrbEntity.class, player.getBoundingBox().inflate(4.0),
                    e -> e.isAlive() && e.getVehicle() == null && e.distanceToSqr(player) <= 9.0
                            && e.getPersistentData().getBoolean("deep_void:pickedUp")
                            && e.getPersistentData().getString("deep_void:owner").equals(name))) {
                tdvbugfix$shatter(orb);
            }
        }
    }

    private static void tdvbugfix$shatter(SoulOrbEntity orb) {
        orb.level().levelEvent(2001, orb.blockPosition(), Block.getId(Blocks.BLUE_ICE.defaultBlockState()));
        orb.discard();
    }
}
