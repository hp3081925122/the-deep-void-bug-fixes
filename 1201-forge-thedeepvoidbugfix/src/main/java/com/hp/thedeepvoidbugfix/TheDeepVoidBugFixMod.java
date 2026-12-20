package com.hp.thedeepvoidbugfix;

import com.hp.thedeepvoidbugfix.config.TdvBugFixConfig;
import com.hp.thedeepvoidbugfix.helper.TdvBugFixHelper;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.PathPackResources;
import net.minecraft.server.packs.repository.Pack;
import net.minecraft.server.packs.repository.PackSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.TagKey;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.AddPackFindersEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.level.BlockEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.fml.ModLoadingContext;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.config.ModConfig;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.sombrius.thedeepvoid.init.TheDeepVoidModBlocks;
import net.sombrius.thedeepvoid.init.TheDeepVoidModItems;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.nio.file.Path;

/**
 * The Deep Void Bug Fixes 主入口模组类。
 */
@Mod(TheDeepVoidBugFixMod.MOD_ID)
public final class TheDeepVoidBugFixMod {
    public static final String MOD_ID = "thedeepvoidbugfix";
    public static final Logger LOGGER = LogManager.getLogger(TheDeepVoidBugFixMod.class);

    private static final TagKey<Block> DEEP_VOID_ORES = BlockTags.create(new ResourceLocation("the_deep_void", "ores"));
    private static final TagKey<Block> DEEP_VOID_SCULK = BlockTags.create(new ResourceLocation("the_deep_void", "sculk"));
    private static final int[][] GRAVEDIGGER_OFFSETS = {
            {1, 0}, {-1, 0}, {0, 1}, {0, -1},
            {1, 1}, {1, -1}, {-1, 1}, {-1, -1},
            {2, 0}, {-2, 0}, {0, 2}, {0, -2}
    };

    /** 防止 GravediggerShovel 连锁挖掘触发重入 */
    private static final ThreadLocal<Boolean> GRAVEDIGGER_ACTIVE = ThreadLocal.withInitial(() -> Boolean.FALSE);

    public TheDeepVoidBugFixMod() {
        ModLoadingContext.get().registerConfig(ModConfig.Type.COMMON, TdvBugFixConfig.COMMON_SPEC);
        ModLoadingContext.get().registerConfig(ModConfig.Type.CLIENT, TdvBugFixConfig.CLIENT_SPEC);

        IEventBus modBus = FMLJavaModLoadingContext.get().getModEventBus();
        modBus.addListener(this::onAddPackFinders);

        MinecraftForge.EVENT_BUS.addListener(this::onServerStopped);
        MinecraftForge.EVENT_BUS.addListener(this::onPlayerLoggedOut);
        MinecraftForge.EVENT_BUS.addListener(this::onPlayerRespawn);
        MinecraftForge.EVENT_BUS.addListener(EventPriority.LOWEST, this::onBlockBreak);
    }

    /** 只挂载原作当前分支的掉落表、结构、语言和音效资源。 */
    private void onAddPackFinders(AddPackFindersEvent event) {
        boolean client = event.getPackType() == PackType.CLIENT_RESOURCES;
        var containerOpt = ModList.get().getModContainerById(MOD_ID);
        if (containerOpt.isEmpty()) {
            return;
        }
        boolean updated = TdvBugFixHelper.has1996Content();
        Path packPath = containerOpt.get().getModInfo().getOwningFile().getFile()
                .findResource(updated ? "resourcepacks/thedeepvoidbugfix_1996" : "resourcepacks/thedeepvoidbugfix_overrides");
        LOGGER.debug("Loading {} overrides for The Deep Void {}", event.getPackType(), updated ? "1.99.6" : "1.99.5");
        Pack pack = Pack.readMetaAndCreate(
                MOD_ID + (client ? ":client_overrides" : ":server_overrides"),
                Component.literal("The Deep Void Bug Fixes Overrides"),
                true,
                id -> new PathPackResources(id, packPath, true),
                event.getPackType(),
                Pack.Position.TOP,
                PackSource.BUILT_IN
        );
        if (pack != null) {
            event.addRepositorySource(consumer -> consumer.accept(pack));
        }
    }

    private void onServerStopped(ServerStoppedEvent event) {
        if (TdvBugFixConfig.isCoreAndVariablesEnabled()) {
            Runnable cb = TdvBugFixHelper.clearWorkQueueCallback;
            if (cb != null) {
                cb.run();
            }
            Runnable varCb = TdvBugFixHelper.clearVariablesCallback;
            if (varCb != null) {
                varCb.run();
            }
        }
    }

    private void onPlayerLoggedOut(PlayerEvent.PlayerLoggedOutEvent event) {
        if (TdvBugFixConfig.isCombatEffectsAndProceduresEnabled()) {
            TdvBugFixHelper.clearPlayerSoftlocks(event.getEntity());
        }
    }

    private void onPlayerRespawn(PlayerEvent.PlayerRespawnEvent event) {
        if (TdvBugFixConfig.isCombatEffectsAndProceduresEnabled()) {
            TdvBugFixHelper.clearPlayerSoftlocks(event.getEntity());
        }
    }

    /**
     * 修复 MCR-45：在 BlockEvent.BreakEvent（目标方块尚未变为 AIR）阶段正确触发
     * BismuthNetheriteHoe、BismuthNetheritePickaxe 与 GravediggerShovel 原本在 mineBlock 中 100% 失效的特性。
     */
    private void onBlockBreak(BlockEvent.BreakEvent event) {
        if (event.isCanceled() || !TdvBugFixConfig.isCombatEffectsAndProceduresEnabled()) {
            return;
        }
        Player player = event.getPlayer();
        if (player == null || !(event.getLevel() instanceof ServerLevel serverLevel)) {
            return;
        }
        ItemStack held = player.getMainHandItem();
        if (held.isEmpty()) {
            return;
        }
        BlockState brokenState = event.getState();
        BlockPos pos = event.getPos();

        // 1. 铋下界合金镐：挖掘 the_deep_void:ores 标签矿石时额外掉落 1..8 经验球（精准采集时不触发）
        if (held.is(TheDeepVoidModItems.BISMUTH_NETHERITE_PICKAXE.get())) {
            if (brokenState.is(DEEP_VOID_ORES)
                    && EnchantmentHelper.getItemEnchantmentLevel(Enchantments.SILK_TOUCH, held) <= 0) {
                int xp = Mth.nextInt(serverLevel.getRandom(), 1, 8);
                serverLevel.addFreshEntity(new ExperienceOrb(serverLevel, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, xp));
            }
            return;
        }

        // 2. 铋下界合金锄：挖掘 the_deep_void:sculk 标签方块时额外掉落 0..4 经验球（精准采集时不触发）
        if (held.is(TheDeepVoidModItems.BISMUTH_NETHERITE_HOE.get())) {
            if (brokenState.is(DEEP_VOID_SCULK)
                    && EnchantmentHelper.getItemEnchantmentLevel(Enchantments.SILK_TOUCH, held) <= 0) {
                int xp = Mth.nextInt(serverLevel.getRandom(), 0, 4);
                if (xp > 0) {
                    serverLevel.addFreshEntity(new ExperienceOrb(serverLevel, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, xp));
                }
            }
            return;
        }

        // 3. 掘墓人铁铲：挖掘尸骸/骨堆时对称连锁清除相邻 12 格同族方块，遵守服务端守卫、时运/精准采集与耐久扣除
        if (held.is(TheDeepVoidModItems.GRAVEDIGGER_SHOVEL.get())
                && !player.isShiftKeyDown()
                && isGravediggerTarget(brokenState)
                && !Boolean.TRUE.equals(GRAVEDIGGER_ACTIVE.get())) {
            GRAVEDIGGER_ACTIVE.set(Boolean.TRUE);
            try {
                for (int[] off : GRAVEDIGGER_OFFSETS) {
                    if (held.isEmpty() || (held.isDamageableItem() && held.getDamageValue() >= held.getMaxDamage() - 1 && !player.getAbilities().instabuild)) {
                        break;
                    }
                    BlockPos targetPos = pos.offset(off[0], 0, off[1]);
                    BlockState targetState = serverLevel.getBlockState(targetPos);
                    if (!isGravediggerTarget(targetState)) {
                        continue;
                    }
                    if (player instanceof net.minecraft.server.level.ServerPlayer sp) {
                        sp.gameMode.destroyBlock(targetPos);
                    }
                }
            } finally {
                GRAVEDIGGER_ACTIVE.remove();
            }
        }
    }

    private static boolean isGravediggerTarget(BlockState state) {
        Block block = state.getBlock();
        return block == TheDeepVoidModBlocks.CORPSE.get()
                || block == TheDeepVoidModBlocks.CORPSE_SPAWN.get()
                || block == TheDeepVoidModBlocks.WALL_CORPSE.get()
                || block == TheDeepVoidModBlocks.CORPSE_SPAWN_GRAVEYARD.get()
                || block == TheDeepVoidModBlocks.PILE_OF_BONES_BLOCK.get()
                || block == TheDeepVoidModBlocks.PILE_OF_BONES.get();
    }
}
