package com.hp.thedeepvoidbugfix.mixin.network;

import com.hp.thedeepvoidbugfix.config.TdvBugFixConfig;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.protocol.game.ClientboundSoundPacket;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraftforge.eventbus.api.Event;
import net.minecraftforge.registries.ForgeRegistries;
import net.sombrius.thedeepvoid.network.TheDeepVoidModVariables;
import net.sombrius.thedeepvoid.procedures.AmbientSoundProcedure;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 修复 MCR-04：消除 AmbientSoundProcedure 每玩家每 tick 同步全量 92 字段 PlayerVariables 与构造临时对象，
 * 改为仅服务端计数、零分配查询、仅在触发音效重置时同步，并用原生音效包替代命令解析。
 */
@Mixin(value = AmbientSoundProcedure.class, remap = false)
public abstract class AmbientSoundProcedureMixin {

    @Unique
    private static final ResourceKey<Level> TDV_DEEP_VOID_DIM =
            ResourceKey.create(Registries.DIMENSION, new ResourceLocation("the_deep_void", "deep_void"));
    @Unique
    private static final ResourceLocation TDV_SOUND_STALKER_SCREAMS =
            new ResourceLocation("the_deep_void", "stalker_screams");
    @Unique
    private static final ResourceLocation TDV_SOUND_CAVE_MOOD =
            new ResourceLocation("the_deep_void", "deep_void_cave_mood");

    @Inject(method = "execute(Lnet/minecraftforge/eventbus/api/Event;DLnet/minecraft/world/entity/Entity;)V", at = @At("HEAD"), cancellable = true)
    private static void tdvbugfix$optimizedAmbientSound(Event event, double y, Entity entity, CallbackInfo ci) {
        if (!TdvBugFixConfig.isCoreAndVariablesEnabled()) {
            return;
        }
        ci.cancel();
        if (!(entity instanceof ServerPlayer player) || !player.level().dimension().equals(TDV_DEEP_VOID_DIM)) {
            return;
        }
        player.getCapability(TheDeepVoidModVariables.PLAYER_VARIABLES_CAPABILITY, null).ifPresent(vars -> {
            if (y >= 20.0) {
                if (vars.ForgottenValleyAmbientSound >= 12000.0) {
                    vars.ForgottenValleyAmbientSound = 0.0;
                    vars.syncPlayerVariables(player);
                    tdvbugfix$playPersonalAmbient(player, TDV_SOUND_STALKER_SCREAMS, 10.0F);
                } else {
                    vars.ForgottenValleyAmbientSound += 1.0;
                }
            } else {
                if (vars.VoidCaveAmbientSound >= 10000.0) {
                    vars.VoidCaveAmbientSound = 0.0;
                    vars.syncPlayerVariables(player);
                    tdvbugfix$playPersonalAmbient(player, TDV_SOUND_CAVE_MOOD, 6.0F);
                } else {
                    vars.VoidCaveAmbientSound += 1.0;
                }
            }
        });
    }

    @Unique
    private static void tdvbugfix$playPersonalAmbient(ServerPlayer player, ResourceLocation soundId, float volume) {
        ForgeRegistries.SOUND_EVENTS.getHolder(soundId).ifPresent(holder -> {
            Holder<SoundEvent> soundHolder = holder;
            player.connection.send(new ClientboundSoundPacket(
                    soundHolder,
                    SoundSource.AMBIENT,
                    player.getX(),
                    player.getY(),
                    player.getZ(),
                    volume,
                    1.0F,
                    player.getRandom().nextLong()
            ));
        });
    }
}
