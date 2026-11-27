package com.hp.thedeepvoidbugfix.mixin.procedure.perf;

import com.hp.thedeepvoidbugfix.config.TdvBugFixConfig;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.LevelAccessor;
import net.sombrius.thedeepvoid.entity.ApostleBossEntity;
import net.sombrius.thedeepvoid.entity.FalseHydraEntity;
import net.sombrius.thedeepvoid.entity.FleshWormEntity;
import net.sombrius.thedeepvoid.entity.HiveWatcherEntity;
import net.sombrius.thedeepvoid.entity.MisanthropicHivemindEntity;
import net.sombrius.thedeepvoid.entity.PrimordialBoneCrawlerEntity;
import net.sombrius.thedeepvoid.entity.WeaverOfSoulsBossEntity;
import net.sombrius.thedeepvoid.network.TheDeepVoidModVariables;
import net.sombrius.thedeepvoid.procedures.WeaverBossMusicProcedure;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 优化 7 个 Boss 每 tick 扫 200x200x200 全实体并构造上百次 PlayerVariables 的性能炸弹（MCR-32/MCR-04）。
 */
@Mixin(WeaverBossMusicProcedure.class)
public abstract class WeaverBossMusicOptimizeMixin {

    private static final double TDV_BOSS_MUSIC_RADIUS_SQ = 100.0 * 100.0;

    @Inject(method = "execute", at = @At("HEAD"), cancellable = true, remap = false)
    private static void tdvbugfix$optimizeBossMusic(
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
        if (!(world instanceof ServerLevel serverLevel) || entity == null) {
            return;
        }
        // 每 10 tick 检查一次，足以实时触发并切歌，大幅降低服务端开销
        if (entity.tickCount % 10 != 0) {
            return;
        }
        if (!(entity instanceof LivingEntity living) || living.getHealth() <= 0.0F || !living.isAlive()) {
            return;
        }

        final String musicTrack;
        final double replaceWait;
        if (entity instanceof WeaverOfSoulsBossEntity) {
            musicTrack = "darkmare";
            replaceWait = 3300.0;
        } else if (entity instanceof ApostleBossEntity) {
            musicTrack = "chainsaw";
            replaceWait = 2350.0;
        } else if (entity instanceof MisanthropicHivemindEntity || entity instanceof FleshWormEntity) {
            musicTrack = "pitch_black";
            replaceWait = 1700.0;
        } else if (entity instanceof PrimordialBoneCrawlerEntity) {
            musicTrack = "the_haunt";
            replaceWait = 5020.0;
        } else if (entity instanceof HiveWatcherEntity) {
            musicTrack = "monsters_lair";
            replaceWait = 3600.0;
        } else if (entity instanceof FalseHydraEntity) {
            musicTrack = "slaughter";
            replaceWait = 3200.0;
        } else {
            return;
        }

        // 直接遍历当前维度在线玩家列表，零区块扫描与零 PlayerVariables 垃圾分配
        for (ServerPlayer player : serverLevel.players()) {
            if (player.distanceToSqr(x, y, z) > TDV_BOSS_MUSIC_RADIUS_SQ) {
                continue;
            }
            player.getCapability(TheDeepVoidModVariables.PLAYER_VARIABLES_CAPABILITY, null).ifPresent(vars -> {
                if (!vars.MusicLock) {
                    vars.MusicLock = true;
                    vars.MusicTick = 0.0;
                    vars.MusicWait = 0.0;
                    vars.MusicPlay = musicTrack;
                    vars.syncPlayerVariables(player);
                } else if (vars.MusicReplace && vars.MusicWait != replaceWait) {
                    vars.MusicWait = replaceWait;
                    vars.syncPlayerVariables(player);
                }
            });
        }
    }
}
