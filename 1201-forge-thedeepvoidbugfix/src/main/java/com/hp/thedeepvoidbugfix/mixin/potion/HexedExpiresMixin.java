package com.hp.thedeepvoidbugfix.mixin.potion;

import com.hp.thedeepvoidbugfix.config.TdvBugFixConfig;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.LevelAccessor;
import net.minecraftforge.registries.ForgeRegistries;
import net.sombrius.thedeepvoid.procedures.HexedEffectExpiresProcedure;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 修复 MCR-25：HexedEffectExpiresProcedure 仅在服务端运行且校验目标存活，
 * 消除同 tick 连续叠加 8 次 soul_escape 音效，安全结算并清零 deep_void:hexedBuildUp。
 */
@Mixin(value = HexedEffectExpiresProcedure.class, remap = false)
public abstract class HexedExpiresMixin {

    @Unique
    private static final ResourceLocation TDV_SOUND_SOUL_ESCAPE = new ResourceLocation("particle.soul_escape");

    @Inject(method = "execute", at = @At("HEAD"), cancellable = true)
    private static void tdvbugfix$safeHexedBurst(
            LevelAccessor world,
            double x,
            double y,
            double z,
            Entity entity,
            CallbackInfo ci) {
        if (!TdvBugFixConfig.isCombatEffectsAndProceduresEnabled()) {
            return;
        }
        ci.cancel();
        if (entity == null || !(world instanceof ServerLevel serverLevel) || !entity.isAlive()) {
            return;
        }
        double buildUp = entity.getPersistentData().getDouble("deep_void:hexedBuildUp");
        entity.getPersistentData().putDouble("deep_void:hexedBuildUp", 0.0);

        SoundEvent sound = ForgeRegistries.SOUND_EVENTS.getValue(TDV_SOUND_SOUL_ESCAPE);
        if (sound != null) {
            float pitch = (float) Mth.nextDouble(serverLevel.getRandom(), 0.8, 1.2);
            serverLevel.playSound(null, BlockPos.containing(x, y, z), sound, SoundSource.HOSTILE, 1.0F, pitch);
        }

        float dmg = (float) Math.floor(buildUp / 12.0);
        if (dmg > 0.0F) {
            entity.hurt(
                    new DamageSource(serverLevel.registryAccess().registryOrThrow(Registries.DAMAGE_TYPE).getHolderOrThrow(DamageTypes.MAGIC)),
                    dmg
            );
        }
    }
}
