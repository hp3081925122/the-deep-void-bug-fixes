package com.hp.thedeepvoidbugfix.mixin.procedure.combat;

import com.hp.thedeepvoidbugfix.config.TdvBugFixConfig;
import com.hp.thedeepvoidbugfix.helper.TdvBugFixHelper;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraftforge.registries.ForgeRegistries;
import net.sombrius.thedeepvoid.TheDeepVoidMod;
import net.sombrius.thedeepvoid.network.TheDeepVoidModVariables;
import net.sombrius.thedeepvoid.procedures.ArmorAbilityVoidCloakProcedure;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 修复虚空斗篷技能（ArmorAbilityVoidCloakProcedure）：
 * 1. 使用 TAG_VOID_CLOAK_PREV_MODE 保存真实 GameType ID，杜绝旧 InCreative 布尔残留导致的生存永久提权创造；
 * 2. 配合 clearPlayerSoftlocks 防止登出/重启永久卡旁观模式；
 * 3. 合并多次 PlayerVariables 同步为 1 次，并消除客户端队列与客户端直引。
 */
@Mixin(ArmorAbilityVoidCloakProcedure.class)
public abstract class ArmorAbilityVoidCloakFixMixin {

    @Inject(
            method = "execute(Lnet/minecraft/world/level/LevelAccessor;DDDLnet/minecraft/world/entity/Entity;)V",
            at = @At("HEAD"),
            cancellable = true,
            remap = false
    )
    private static void tdvbugfix$fixVoidCloak(LevelAccessor world, double x, double y, double z, Entity entity, CallbackInfo ci) {
        if (!TdvBugFixConfig.isCombatEffectsAndProceduresEnabled()) {
            return;
        }
        ci.cancel();
        if (world == null || world.isClientSide() || !(entity instanceof ServerPlayer sp)) {
            return;
        }

        TheDeepVoidModVariables.PlayerVariables vars = sp
                .getCapability(TheDeepVoidModVariables.PLAYER_VARIABLES_CAPABILITY, null)
                .orElse(new TheDeepVoidModVariables.PlayerVariables());
        if (vars.VoidCloakAbility > 0.0) {
            return;
        }

        GameType currentMode = sp.gameMode.getGameModeForPlayer();
        // 已处于旁观模式或已有未结算的斗篷标记时不再覆盖原模式
        if (currentMode == GameType.SPECTATOR && sp.getPersistentData().contains(TdvBugFixHelper.TAG_VOID_CLOAK_PREV_MODE)) {
            return;
        }

        sp.getPersistentData().putInt(TdvBugFixHelper.TAG_VOID_CLOAK_PREV_MODE, currentMode.getId());

        // 一次性更新冷却、返程坐标并清空遗留布尔，合并为单次网络同步
        sp.getCapability(TheDeepVoidModVariables.PLAYER_VARIABLES_CAPABILITY, null).ifPresent(v -> {
            v.VoidCloakAbility = 460.0;
            v.playerX = x;
            v.playerY = y;
            v.playerZ = z;
            v.InCreative = false;
            v.InAdventure = false;
            v.InSurvival = false;
            v.syncPlayerVariables(sp);
        });

        if (world instanceof Level level) {
            SoundEvent sound = ForgeRegistries.SOUND_EVENTS.getValue(new ResourceLocation("particle.soul_escape"));
            if (sound != null) {
                level.playSound(null, BlockPos.containing(x, y, z), sound, SoundSource.PLAYERS, 2.0F, 1.0F);
            }
        }
        if (world instanceof ServerLevel serverLevel) {
            serverLevel.sendParticles(ParticleTypes.SMOKE, x, y, z, 25, 1.0, 1.0, 1.0, 0.1);
        }

        sp.setGameMode(GameType.SPECTATOR);

        TheDeepVoidMod.queueServerWork(140, () -> {
            if (sp.isRemoved() || sp.hasDisconnected()) {
                return;
            }
            TheDeepVoidModVariables.PlayerVariables backVars = sp
                    .getCapability(TheDeepVoidModVariables.PLAYER_VARIABLES_CAPABILITY, null)
                    .orElse(new TheDeepVoidModVariables.PlayerVariables());
            double backX = backVars.playerX;
            double backY = backVars.playerY;
            double backZ = backVars.playerZ;
            sp.teleportTo(backX, backY, backZ);
            sp.connection.teleport(sp.getX(), sp.getY(), sp.getZ(), sp.getYRot(), sp.getXRot());

            var tag = sp.getPersistentData();
            if (tag.contains(TdvBugFixHelper.TAG_VOID_CLOAK_PREV_MODE)) {
                int prevId = tag.getInt(TdvBugFixHelper.TAG_VOID_CLOAK_PREV_MODE);
                tag.remove(TdvBugFixHelper.TAG_VOID_CLOAK_PREV_MODE);
                GameType restored = GameType.byId(prevId);
                if (sp.gameMode.getGameModeForPlayer() == GameType.SPECTATOR && restored != GameType.SPECTATOR) {
                    sp.setGameMode(restored);
                }
            }
        });
    }
}
