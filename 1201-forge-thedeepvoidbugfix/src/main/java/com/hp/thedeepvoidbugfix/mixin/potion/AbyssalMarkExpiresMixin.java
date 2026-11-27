package com.hp.thedeepvoidbugfix.mixin.potion;

import com.hp.thedeepvoidbugfix.config.TdvBugFixConfig;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.LevelAccessor;
import net.minecraftforge.registries.ForgeRegistries;
import net.sombrius.thedeepvoid.TheDeepVoidMod;
import net.sombrius.thedeepvoid.configuration.DeepVoidConfigConfiguration;
import net.sombrius.thedeepvoid.init.TheDeepVoidModParticleTypes;
import net.sombrius.thedeepvoid.procedures.AbyssalMarkEffectExpiresProcedure;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 修复 MCR-25 与 MCR-01：AbyssalMarkEffectExpiresProcedure 仅在服务端运行，
 * 在排队 8 tick 爆发前原子消费并清零 abyssalMarkLevel 防止重复叠爆，并在延迟回调中校验目标存活。
 */
@Mixin(value = AbyssalMarkEffectExpiresProcedure.class, remap = false)
public abstract class AbyssalMarkExpiresMixin {

    @Unique
    private static final ResourceLocation TDV_SOUND_BITE = new ResourceLocation("entity.phantom.bite");
    @Unique
    private static final ResourceLocation TDV_SOUND_EXPLOSION = new ResourceLocation("the_deep_void", "fleshy_explosion");
    @Unique
    private static final ResourceKey<DamageType> TDV_ELDRITCH_VOID =
            ResourceKey.create(Registries.DAMAGE_TYPE, new ResourceLocation("the_deep_void", "eldritch_void"));

    @Inject(method = "execute", at = @At("HEAD"), cancellable = true)
    private static void tdvbugfix$safeAbyssalMarkBurst(LevelAccessor world, Entity entity, CallbackInfo ci) {
        if (!TdvBugFixConfig.isCombatEffectsAndProceduresEnabled()) {
            return;
        }
        ci.cancel();
        if (entity == null || !(world instanceof ServerLevel serverLevel) || !entity.isAlive()) {
            return;
        }
        double level = entity.getPersistentData().getDouble("abyssalMarkLevel");
        if (level <= 1.0) {
            entity.getPersistentData().putDouble("abyssalMarkLevel", 0.0);
            return;
        }
        // 立刻消费并清零层数，避免 8 tick 内连续刷新导致多次重复引爆
        entity.getPersistentData().putDouble("abyssalMarkLevel", 0.0);

        SoundEvent bite = ForgeRegistries.SOUND_EVENTS.getValue(TDV_SOUND_BITE);
        if (bite != null) {
            serverLevel.playSound(null, BlockPos.containing(entity.getX(), entity.getY(), entity.getZ()), bite, SoundSource.HOSTILE, 1.0F, 0.8F);
        }

        float burstDamage = (float) ((level + 1.0) * DeepVoidConfigConfiguration.ABYSSALMARKBURST.get());
        TheDeepVoidMod.queueServerWork(8, () -> {
            if (!entity.isAlive() || entity.isRemoved() || entity.level() != serverLevel) {
                return;
            }
            SoundEvent explosion = ForgeRegistries.SOUND_EVENTS.getValue(TDV_SOUND_EXPLOSION);
            if (explosion != null) {
                serverLevel.playSound(null, BlockPos.containing(entity.getX(), entity.getY(), entity.getZ()), explosion, SoundSource.HOSTILE, 1.0F, 0.8F);
            }
            serverLevel.sendParticles(TheDeepVoidModParticleTypes.DARK_TEAR.get(), entity.getX(), entity.getY() + 1.0, entity.getZ(), 5, 1.0, 0.1, 1.0, 0.5);
            serverLevel.sendParticles(ParticleTypes.SQUID_INK, entity.getX(), entity.getY() + 1.0, entity.getZ(), 5, 1.0, 0.1, 1.0, 0.5);
            entity.hurt(
                    new DamageSource(serverLevel.registryAccess().registryOrThrow(Registries.DAMAGE_TYPE).getHolderOrThrow(TDV_ELDRITCH_VOID)),
                    burstDamage
            );
        });
    }
}
