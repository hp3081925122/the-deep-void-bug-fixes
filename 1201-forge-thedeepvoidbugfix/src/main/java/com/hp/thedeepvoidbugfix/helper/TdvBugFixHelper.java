package com.hp.thedeepvoidbugfix.helper;

import java.nio.file.Files;
import java.util.UUID;
import net.minecraft.advancements.Advancement;
import net.minecraft.advancements.AdvancementProgress;
import net.minecraft.core.BlockPos;
import net.minecraft.network.protocol.game.ClientboundStopSoundPacket;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.portal.PortalInfo;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.ToolAction;
import net.minecraftforge.common.util.ITeleporter;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.registries.ForgeRegistries;
import net.sombrius.thedeepvoid.init.TheDeepVoidModItems;
import org.jetbrains.annotations.Nullable;

import java.util.function.Function;

/**
 * The Deep Void Bug Fixes 共享安全工具类，供全部 Mixin 与事件处理器复用。
 */
public final class TdvBugFixHelper {
    public static void clearEyekinSaddle(Player player, UUID mountId) {
        // 只清理绑定当前坐骑的原始鞍栈，避免重置同一玩家的其他坐骑。
        var inv = player.getInventory();
        for (int i = 0; i < inv.getContainerSize(); i++) {
            var stack = inv.getItem(i);
            var tag = stack.getTag();
            if (stack.is(TheDeepVoidModItems.EYEKIN_SADDLE.get()) && tag != null
                    && tag.hasUUID("tdvbugfix_eyekin_uuid")
                    && mountId.equals(tag.getUUID("tdvbugfix_eyekin_uuid"))) {
                tag.putBoolean(has1996Content() ? "eyekinSummoned" : "deep_void:eyekinSummoned", false);
                tag.remove("tdvbugfix_eyekin_uuid");
                inv.setChanged();
            }
        }
    }

    public static boolean validChoice(Player player, String menuName, int button, int x, int y, int z) {
        if (!(player instanceof ServerPlayer) || !player.isAlive() || player.isSpectator() || button < 0 || button > 2
                || !(player.containerMenu instanceof TdvChoiceMenu menu) || !menu.tdvbugfix$matchesChoice(player, x, y, z)) {
            return false;
        }
        ResourceLocation id = ForgeRegistries.MENU_TYPES.getKey(player.containerMenu.getType());
        return id != null && id.getNamespace().equals("the_deep_void") && id.getPath().equals(menuName)
                && player.level().hasChunkAt(new BlockPos(x, y, z));
    }

    private static final ResourceLocation LOADED = new ResourceLocation("the_deep_void", "locked_and_loaded");

    public static double firstShotMultiplier(ItemStack gun, double shots, int capacity) {
        if (shots != capacity || !has1996Content()) {
            return 1.0;
        }
        var enchantment = ForgeRegistries.ENCHANTMENTS.getValue(LOADED);
        return enchantment == null ? 1.0 : 1.0 + 0.3 * gun.getEnchantmentLevel(enchantment);
    }

    private static final ResourceLocation DEBILITATED = new ResourceLocation("the_deep_void", "debilitated");

    // 直到资源加载或实际游戏过程才检查原作文件。启动引导期间不要提前解析新旧版的可选类。
    private static final class Features {
        private static final boolean FISH_TRAPS = Files.isRegularFile(ModList.get()
                .getModContainerById("the_deep_void").orElseThrow().getModInfo().getOwningFile().getFile()
                .findResource("net/sombrius/thedeepvoid/world/inventory/FishTrapMenu.class"));
    }

    public static boolean has1996Content() {
        return Features.FISH_TRAPS;
    }

    // 1.99.6 移除了深坑和虚弱效果，共用过程不能直接引用旧版注册字段。
    @Nullable
    public static MobEffect legacyDebilitated() {
        return ForgeRegistries.MOB_EFFECTS.getValue(DEBILITATED);
    }


    /** 服务端停服时回调清空 TheDeepVoidMod.workQueue */
    public static volatile Runnable clearWorkQueueCallback;
    /** 服务端停服时回调重置 MapVariables/WorldVariables 客户端静态缓存 */
    public static volatile Runnable clearVariablesCallback;

    /** 战斗事件重入保护深度计数器，阻断反伤/增伤/弹反触发 StackOverflowError */
    private static final ThreadLocal<Integer> HURT_GUARD_DEPTH = ThreadLocal.withInitial(() -> 0);

    /** 记录玩家由 WeaverBoots 开启的无重力标记键 */
    public static final String TAG_WEAVER_NO_GRAVITY = "tdvbugfix_weaver_no_gravity";
    /** 记录玩家由 VoidCloak 切换旁观前的真实游戏模式整型 ID */
    public static final String TAG_VOID_CLOAK_PREV_MODE = "tdvbugfix_void_cloak_prev_mode";

    private TdvBugFixHelper() {
    }

    /**
     * 检查 ServerPlayer 是否具备有效的 Netty 网络通道，避免向 FakePlayer 或 GameTest 模拟玩家发包触发 Connection.channel() 空指针。
     */
    public static boolean hasActiveNetworkChannel(ServerPlayer player) {
        return player != null
                && player.connection != null
                && player.connection.connection != null
                && player.connection.connection.channel() != null;
    }

    public static boolean enterHurtGuard() {
        int depth = HURT_GUARD_DEPTH.get();
        if (depth >= 2) {
            return false;
        }
        HURT_GUARD_DEPTH.set(depth + 1);
        return true;
    }

    public static void exitHurtGuard() {
        int depth = HURT_GUARD_DEPTH.get();
        if (depth <= 1) {
            HURT_GUARD_DEPTH.remove();
        } else {
            HURT_GUARD_DEPTH.set(depth - 1);
        }
    }

    /**
     * 安全跨维度传送，彻底替代 MCreator 手动发送 WIN_GAME 数据包的缺陷模板。
     */
    public static boolean safeChangeDimension(
            Entity entity,
            ResourceKey<Level> targetDim,
            double x,
            double y,
            double z,
            boolean clearEffectsSync) {
        if (entity == null || entity.level().isClientSide() || !entity.isAlive()) {
            return false;
        }
        MinecraftServer server = entity.getServer();
        if (server == null) {
            return false;
        }
        ServerLevel dest = server.getLevel(targetDim);
        if (dest == null) {
            return false;
        }
        if (entity instanceof ServerPlayer sp) {
            if (sp.level().dimension().equals(targetDim)) {
                sp.teleportTo(dest, x, y, z, sp.getYRot(), sp.getXRot());
                return true;
            }
            sp.stopRiding();
            sp.teleportTo(dest, x, y, z, sp.getYRot(), sp.getXRot());
            if (clearEffectsSync) {
                for (MobEffectInstance inst : sp.getActiveEffects()) {
                    sp.connection.send(new net.minecraft.network.protocol.game.ClientboundUpdateMobEffectPacket(sp.getId(), inst));
                }
            }
            return true;
        }
        if (entity.level().dimension().equals(targetDim)) {
            entity.teleportTo(x, y, z);
            return true;
        }
        entity.stopRiding();
        Entity moved = entity.changeDimension(dest, new ITeleporter() {
            @Override
            public Entity placeEntity(Entity e, ServerLevel currentWorld, ServerLevel destWorld, float yaw, Function<Boolean, Entity> repositionEntity) {
                return repositionEntity.apply(false);
            }

            @Override
            public PortalInfo getPortalInfo(Entity e, ServerLevel destWorld, Function<ServerLevel, PortalInfo> defaultPortalInfo) {
                return new PortalInfo(new Vec3(x, y, z), Vec3.ZERO, e.getYRot(), e.getXRot());
            }

            @Override
            public boolean playTeleportSound(ServerPlayer player, ServerLevel sourceWorld, ServerLevel destWorld) {
                return false;
            }
        });
        return moved != null;
    }

    /**
     * 按物品类型忽略 NBT 检测玩家背包是否持有指定物品（修复 MCR-24 严格 NBT 比对）。
     */
    public static boolean hasItemIgnoreNbt(Player player, Item item) {
        if (player == null || item == null) {
            return false;
        }
        Inventory inv = player.getInventory();
        for (int i = 0; i < inv.getContainerSize(); i++) {
            ItemStack stack = inv.getItem(i);
            if (!stack.isEmpty() && stack.is(item)) {
                return true;
            }
        }
        return false;
    }

    /**
     * 按物品类型忽略 NBT 统计玩家背包内指定物品总数。
     */
    public static int countItemIgnoreNbt(Player player, Item item) {
        if (player == null || item == null) {
            return 0;
        }
        int total = 0;
        Inventory inv = player.getInventory();
        for (int i = 0; i < inv.getContainerSize(); i++) {
            ItemStack stack = inv.getItem(i);
            if (!stack.isEmpty() && stack.is(item)) {
                total += stack.getCount();
            }
        }
        return total;
    }

    /**
     * 按物品类型忽略 NBT 扣除玩家背包内指定数量物品（仅在总量足够时扣除并返回 true）。
     */
    public static boolean consumeItemIgnoreNbt(Player player, Item item, int amount) {
        if (player == null || item == null || amount <= 0) {
            return false;
        }
        if (countItemIgnoreNbt(player, item) < amount) {
            return false;
        }
        int remaining = amount;
        Inventory inv = player.getInventory();
        for (int i = 0; i < inv.getContainerSize() && remaining > 0; i++) {
            ItemStack stack = inv.getItem(i);
            if (!stack.isEmpty() && stack.is(item)) {
                int take = Math.min(remaining, stack.getCount());
                stack.shrink(take);
                remaining -= take;
            }
        }
        inv.setChanged();
        return true;
    }

    /**
     * 检查生物或过程是否允许破坏/覆盖目标坐标方块（遵守 mobGriefing、不可破坏硬度与容器保护）。
     */
    public static boolean canMobBreakBlock(Level level, BlockPos pos) {
        if (level == null || pos == null || level.isClientSide()) {
            return false;
        }
        if (!level.getGameRules().getBoolean(GameRules.RULE_MOBGRIEFING)) {
            return false;
        }
        BlockState state = level.getBlockState(pos);
        if (state.isAir()) {
            return true;
        }
        if (state.getDestroySpeed(level, pos) < 0.0F) {
            return false;
        }
        if (state.hasBlockEntity()) {
            return false;
        }
        return !state.is(BlockTags.WITHER_IMMUNE)
                && !state.is(BlockTags.DRAGON_IMMUNE)
                && !state.is(Blocks.END_PORTAL)
                && !state.is(Blocks.NETHER_PORTAL);
    }

    /**
     * 安全扣除物品耐久，兼容创造模式并正确播放碎裂音效与粒子（修复 MCR-23）。
     */
    public static void safeHurtAndBreak(ItemStack stack, int amount, @Nullable Entity holder) {
        if (stack == null || stack.isEmpty() || !stack.isDamageableItem() || amount <= 0) {
            return;
        }
        if (holder instanceof Player player && player.getAbilities().instabuild) {
            return;
        }
        if (holder instanceof LivingEntity living) {
            stack.hurtAndBreak(amount, living, e -> {});
        } else if (stack.hurt(amount, net.minecraft.util.RandomSource.create(), null)) {
            stack.shrink(1);
            stack.setDamageValue(0);
        }
    }

    /**
     * 判断工具是否匹配标准 ToolAction 或标签（修复 MCR-08 兼容模块化工具）。
     */
    public static boolean hasPickaxeCapability(ItemStack stack) {
        if (stack == null || stack.isEmpty()) {
            return false;
        }
        return stack.is(ItemTags.PICKAXES) || stack.canPerformAction(net.minecraftforge.common.ToolActions.PICKAXE_DIG);
    }

    public static boolean hasToolAction(ItemStack stack, ToolAction action) {
        return stack != null && !stack.isEmpty() && stack.canPerformAction(action);
    }

    /**
     * 安全授予进度，缺失进度时不抛 NPE（修复 MCR-31）。
     */
    public static void grantAdvancementSafely(ServerPlayer player, ResourceLocation advancementId) {
        if (player == null || player.server == null || advancementId == null) {
            return;
        }
        Advancement adv = player.server.getAdvancements().getAdvancement(advancementId);
        if (adv == null) {
            return;
        }
        AdvancementProgress progress = player.getAdvancements().getOrStartProgress(adv);
        if (!progress.isDone()) {
            for (String criteria : progress.getRemainingCriteria()) {
                player.getAdvancements().award(adv, criteria);
            }
        }
    }

    /**
     * 仅向附近玩家发送原生 ClientboundStopSoundPacket，替代污染全服的 /stopsound @a（修复 MCR-34）。
     */
    public static void stopSoundForNearbyPlayers(
            ServerLevel level,
            double x,
            double y,
            double z,
            double radius,
            @Nullable ResourceLocation soundId,
            @Nullable SoundSource source) {
        if (level == null) {
            return;
        }
        double radiusSq = radius * radius;
        ClientboundStopSoundPacket packet = new ClientboundStopSoundPacket(soundId, source);
        for (ServerPlayer sp : level.players()) {
            if (sp.distanceToSqr(x, y, z) <= radiusSq) {
                sp.connection.send(packet);
            }
        }
    }

    /**
     * 在玩家登出、重生或切换状态时清理织魂靴永久失重与虚空斗篷残留旁观模式软锁。
     */
    public static void clearPlayerSoftlocks(Player player) {
        if (player == null || player.level().isClientSide()) {
            return;
        }
        var tag = player.getPersistentData();
        if (tag.getBoolean(TAG_WEAVER_NO_GRAVITY)) {
            player.setNoGravity(false);
            tag.remove(TAG_WEAVER_NO_GRAVITY);
        }
        if (player instanceof ServerPlayer sp && tag.contains(TAG_VOID_CLOAK_PREV_MODE)) {
            int prevId = tag.getInt(TAG_VOID_CLOAK_PREV_MODE);
            tag.remove(TAG_VOID_CLOAK_PREV_MODE);
            GameType restored = GameType.byId(prevId);
            if (sp.gameMode.getGameModeForPlayer() == GameType.SPECTATOR && restored != GameType.SPECTATOR) {
                sp.setGameMode(restored);
            }
        }
    }

    public static double safeDiv(double numerator, double denominator, double fallback) {
        if (denominator == 0.0 || Double.isNaN(denominator) || Double.isInfinite(denominator)) {
            return fallback;
        }
        double result = numerator / denominator;
        return Double.isNaN(result) || Double.isInfinite(result) ? fallback : result;
    }

    /**
     * 计算非损耗类合成留存物品（如 VoidedHeartItem）的留存副本（修复 MCR-66）：
     * 基于原物品栈复制并规范数量为 1，完整保留附魔、铁砧自定义名称与全部 NBT。
     */
    public static ItemStack createPreservedCraftingRemaining(ItemStack original) {
        if (original == null || original.isEmpty()) {
            return ItemStack.EMPTY;
        }
        ItemStack copy = original.copy();
        copy.setCount(1);
        return copy;
    }
}
