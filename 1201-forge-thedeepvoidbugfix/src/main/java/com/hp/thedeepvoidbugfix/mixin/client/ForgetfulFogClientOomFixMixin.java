package com.hp.thedeepvoidbugfix.mixin.client;

import com.hp.thedeepvoidbugfix.config.TdvBugFixConfig;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.eventbus.api.Event;
import net.sombrius.thedeepvoid.init.TheDeepVoidModMobEffects;
import net.sombrius.thedeepvoid.init.TheDeepVoidModParticleTypes;
import net.sombrius.thedeepvoid.procedures.PlayerForgetfulFogAppearsProcedure;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import javax.annotation.Nullable;

/**
 * 修复 PlayerForgetfulFogAppearsProcedure 在客户端每 tick 对周围玩家与宠物无限前置拼接 "§k"
 * 导致字符串指数级膨胀并引发客户端 OOM 崩溃的致命缺陷（B9-P0）。
 */
@Mixin(PlayerForgetfulFogAppearsProcedure.class)
public abstract class ForgetfulFogClientOomFixMixin {

    @Unique
    private static final String TDV_OBFUSCATE_PREFIX = "\u00a7k";

    @Inject(
            method = "execute(Lnet/minecraftforge/eventbus/api/Event;Lnet/minecraft/world/level/LevelAccessor;DDLnet/minecraft/world/entity/Entity;)V",
            at = @At("HEAD"),
            cancellable = true,
            remap = false
    )
    private static void tdvbugfix$preventForgetfulFogNameOom(
            @Nullable Event event,
            LevelAccessor world,
            double x,
            double z,
            Entity entity,
            CallbackInfo ci) {
        if (!TdvBugFixConfig.isClientHudAndFogFixEnabled()) {
            return;
        }
        ci.cancel();
        if (!(world instanceof ClientLevel clientLevel) || !(entity instanceof LivingEntity viewer)) {
            return;
        }
        MobEffect brainFog = TheDeepVoidModMobEffects.BRAIN_FOG.get();
        MobEffectInstance inst = viewer.getEffect(brainFog);
        if (inst == null || inst.getAmplifier() < 2) {
            return;
        }

        RandomSource random = clientLevel.getRandom();
        SimpleParticleType fogParticle = (SimpleParticleType) TheDeepVoidModParticleTypes.FORGETFUL_FOG.get();

        for (Entity other : clientLevel.entitiesForRendering()) {
            if (other == viewer) {
                continue;
            }
            if (other instanceof Player) {
                Vec3 look = other.getLookAngle();
                clientLevel.addParticle(
                        fogParticle,
                        other.getX() + Mth.nextDouble(random, -1.0, 1.0),
                        other.getY() + Mth.nextDouble(random, 0.0, 1.8),
                        other.getZ() + Mth.nextDouble(random, -1.0, 1.0),
                        Mth.nextDouble(random, -0.005, 0.005),
                        0.0,
                        Mth.nextDouble(random, -0.005, 0.005)
                );
                clientLevel.addParticle(
                        fogParticle,
                        other.getX() + look.x * 0.7,
                        other.getY() + 1.8,
                        other.getZ() + look.z * 0.7,
                        Mth.nextDouble(random, -0.005, 0.005),
                        0.0,
                        Mth.nextDouble(random, -0.005, 0.005)
                );
                tdvbugfix$applyObfuscatedNameOnce(other);
            } else if (other instanceof TamableAnimal tamable && tamable.isOwnedBy(viewer)) {
                Vec3 look = other.getLookAngle();
                clientLevel.addParticle(
                        fogParticle,
                        other.getX() + Mth.nextDouble(random, -1.0, 1.0),
                        other.getY() + other.getEyeHeight() + Mth.nextDouble(random, -1.0, 1.0),
                        other.getZ() + Mth.nextDouble(random, -1.0, 1.0),
                        Mth.nextDouble(random, -0.005, 0.005),
                        0.0,
                        Mth.nextDouble(random, -0.005, 0.005)
                );
                clientLevel.addParticle(
                        fogParticle,
                        other.getX() + look.x,
                        other.getY() + other.getEyeHeight(),
                        other.getZ() + look.z,
                        Mth.nextDouble(random, -0.005, 0.005),
                        0.0,
                        Mth.nextDouble(random, -0.005, 0.005)
                );
                tdvbugfix$applyObfuscatedNameOnce(other);
            }
        }
    }

    /**
     * 仅单次将实体客户端显示名称混淆且限制固定长度上限，彻底杜绝每 tick 重复拼接导致客户端 OOM。
     */
    @Unique
    private static void tdvbugfix$applyObfuscatedNameOnce(Entity target) {
        String current = target.getDisplayName().getString();
        if (current.isEmpty() || current.startsWith(TDV_OBFUSCATE_PREFIX)) {
            return;
        }
        String stripped = current.replace(TDV_OBFUSCATE_PREFIX, "");
        if (stripped.length() > 32) {
            stripped = stripped.substring(0, 32);
        }
        if (!stripped.isEmpty()) {
            target.setCustomName(Component.literal(TDV_OBFUSCATE_PREFIX + stripped));
        }
    }
}
