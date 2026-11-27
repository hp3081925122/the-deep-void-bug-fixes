package com.hp.thedeepvoidbugfix.mixin.potion;

import com.hp.thedeepvoidbugfix.config.TdvBugFixConfig;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.LevelAccessor;
import net.minecraftforge.registries.ForgeRegistries;
import net.sombrius.thedeepvoid.init.TheDeepVoidModEntities;
import net.sombrius.thedeepvoid.procedures.ParasitizedEffectExpiresProcedure;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 修复 MCR-03 与 MCR-54：ParasitizedEffectExpiresProcedure 仅服务端执行，
 * 移除无隔离的 Minecraft.getInstance() 匿名类，并将随机刷蛆循环次数外提到循环前。
 */
@Mixin(value = ParasitizedEffectExpiresProcedure.class, remap = false)
public abstract class ParasitizedExpiresMixin {

    @Unique
    private static final ResourceLocation TDV_SOUND_ENTER = new ResourceLocation("the_deep_void", "parasite_enters_host");
    @Unique
    private static final ResourceLocation TDV_SOUND_CRY = new ResourceLocation("the_deep_void", "insect_cry_2");
    @Unique
    private static final ResourceKey<DamageType> TDV_PARASITE_DAMAGE =
            ResourceKey.create(Registries.DAMAGE_TYPE, new ResourceLocation("the_deep_void", "parasite"));

    @Inject(method = "execute", at = @At("HEAD"), cancellable = true)
    private static void tdvbugfix$safeParasitizedBurst(LevelAccessor world, Entity entity, CallbackInfo ci) {
        if (!TdvBugFixConfig.isCombatEffectsAndProceduresEnabled()) {
            return;
        }
        ci.cancel();
        if (entity == null || !(world instanceof ServerLevel serverLevel) || !entity.isAlive()) {
            return;
        }
        if (!entity.getPersistentData().getBoolean("voidFlyParasitized")) {
            return;
        }
        if (entity instanceof Player player && (player.isCreative() || player.isSpectator())) {
            entity.getPersistentData().putBoolean("voidFlyParasitized", false);
            return;
        }

        entity.getPersistentData().putBoolean("voidFlyParasitized", false);
        RandomSource random = serverLevel.getRandom();
        BlockPos pos = BlockPos.containing(entity.getX(), entity.getY(), entity.getZ());

        SoundEvent enterSound = ForgeRegistries.SOUND_EVENTS.getValue(TDV_SOUND_ENTER);
        if (enterSound != null) {
            serverLevel.playSound(null, pos, enterSound, SoundSource.PLAYERS, 0.6F, (float) Mth.nextDouble(random, 1.1, 1.2));
        }

        SoundEvent crySound = ForgeRegistries.SOUND_EVENTS.getValue(TDV_SOUND_CRY);
        int spawnCount = Mth.nextInt(random, 1, 4);
        for (int i = 0; i < spawnCount; i++) {
            if (crySound != null) {
                serverLevel.playSound(null, pos, crySound, SoundSource.HOSTILE, 0.6F, (float) Mth.nextDouble(random, 1.3, 1.5));
            }
            Entity maggot = TheDeepVoidModEntities.MAGGOT.get().spawn(serverLevel, pos, MobSpawnType.MOB_SUMMONED);
            if (maggot != null) {
                maggot.setDeltaMovement(Mth.nextDouble(random, -0.4, 0.4), 0.4, Mth.nextDouble(random, -0.4, 0.4));
            }
        }

        entity.hurt(
                new DamageSource(serverLevel.registryAccess().registryOrThrow(Registries.DAMAGE_TYPE).getHolderOrThrow(TDV_PARASITE_DAMAGE)),
                8.0F
        );
    }
}
