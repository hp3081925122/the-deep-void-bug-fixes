package com.hp.thedeepvoidbugfix.mixin.procedure.perf;

import com.hp.thedeepvoidbugfix.config.TdvBugFixConfig;
import com.hp.thedeepvoidbugfix.helper.TdvBugFixHelper;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.phys.Vec3;
import net.sombrius.thedeepvoid.procedures.ApostleOfCatastropheDiesProcedure;
import net.sombrius.thedeepvoid.procedures.ApostleTickUpdateAdditionsProcedure;
import net.sombrius.thedeepvoid.procedures.CrawlerTickUpdateProcedure;
import net.sombrius.thedeepvoid.procedures.FalseHydraDiesProcedure;
import net.sombrius.thedeepvoid.procedures.FalseHydraEntityDiesProcedure;
import net.sombrius.thedeepvoid.procedures.FleshWormDiesProcedure;
import net.sombrius.thedeepvoid.procedures.HiveWatcherDiesProcedure;
import net.sombrius.thedeepvoid.procedures.HiveWatcherTickAdditionsProcedure;
import net.sombrius.thedeepvoid.procedures.HivemindDiesProcedure;
import net.sombrius.thedeepvoid.procedures.HivemindNoPlayersProcedure;
import net.sombrius.thedeepvoid.procedures.HivemindTickUpdateProcedure;
import net.sombrius.thedeepvoid.procedures.PlayerDiesProcedure;
import net.sombrius.thedeepvoid.procedures.PrimordialCrawlerDiesProcedure;
import net.sombrius.thedeepvoid.procedures.WeaverOfSoulsEntityDiesProcedure;
import net.sombrius.thedeepvoid.procedures.WeaverOfSoulsOnEntityTickUpdateProcedure;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * 将核心 Boss 与死亡过程中的全服 /stopsound @a 重定向为仅影响附近玩家的原生 ClientboundStopSoundPacket（MCR-34）。
 */
@Mixin({
        ApostleOfCatastropheDiesProcedure.class,
        ApostleTickUpdateAdditionsProcedure.class,
        CrawlerTickUpdateProcedure.class,
        FalseHydraDiesProcedure.class,
        FalseHydraEntityDiesProcedure.class,
        FleshWormDiesProcedure.class,
        HiveWatcherDiesProcedure.class,
        HiveWatcherTickAdditionsProcedure.class,
        HivemindDiesProcedure.class,
        HivemindNoPlayersProcedure.class,
        HivemindTickUpdateProcedure.class,
        PlayerDiesProcedure.class,
        PrimordialCrawlerDiesProcedure.class,
        WeaverOfSoulsEntityDiesProcedure.class,
        WeaverOfSoulsOnEntityTickUpdateProcedure.class
})
public abstract class BossStopSoundNearbyRedirectMixin {

    @Redirect(
            method = {
                    "execute",
                    "lambda$execute$0",
                    "lambda$execute$1",
                    "lambda$execute$2",
                    "lambda$execute$3",
                    "lambda$execute$4",
                    "lambda$execute$5",
                    "lambda$execute$8",
                    "lambda$execute$11",
                    "lambda$execute$24"
            },
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/commands/Commands;performPrefixedCommand(Lnet/minecraft/commands/CommandSourceStack;Ljava/lang/String;)I",
                    remap = true
            ),
            remap = false,
            require = 0
    )
    private static int tdvbugfix$redirectGlobalStopSound(
            Commands commands,
            CommandSourceStack sourceStack,
            String command) {
        if (!TdvBugFixConfig.isCombatEffectsAndProceduresEnabled() || command == null || sourceStack == null) {
            return commands.performPrefixedCommand(sourceStack, command);
        }
        String trimmed = command.trim();
        if (trimmed.startsWith("/")) {
            trimmed = trimmed.substring(1).trim();
        }
        if (trimmed.startsWith("stopsound @a ")) {
            String[] parts = trimmed.split("\\s+");
            if (parts.length >= 4) {
                ServerLevel level = sourceStack.getLevel();
                Vec3 pos = sourceStack.getPosition();
                SoundSource source = tdvbugfix$parseSoundSource(parts[2]);
                ResourceLocation soundId = ResourceLocation.tryParse(parts[3]);
                if (level != null && soundId != null) {
                    TdvBugFixHelper.stopSoundForNearbyPlayers(level, pos.x, pos.y, pos.z, 128.0, soundId, source);
                    return 1;
                }
            }
        }
        return commands.performPrefixedCommand(sourceStack, command);
    }

    @Unique
    private static SoundSource tdvbugfix$parseSoundSource(String name) {
        if ("*".equals(name)) {
            return null;
        }
        for (SoundSource value : SoundSource.values()) {
            if (value.getName().equalsIgnoreCase(name)) {
                return value;
            }
        }
        return SoundSource.RECORDS;
    }
}
