package com.hp.thedeepvoidbugfix.config;

import com.electronwill.nightconfig.toml.TomlParser;
import com.hp.thedeepvoidbugfix.TheDeepVoidBugFixMod;
import net.minecraftforge.fml.loading.FMLPaths;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import net.minecraftforge.common.ForgeConfigSpec;

/**
 * The Deep Void Bug Fixes 双端配置，全部高频与引导期读取均带 SPEC.isLoaded() 安全守卫。
 */
public final class TdvBugFixConfig {
    public static final ForgeConfigSpec COMMON_SPEC;
    public static final Common COMMON;

    public static final ForgeConfigSpec CLIENT_SPEC;
    public static final Client CLIENT;

    static {
        ForgeConfigSpec.Builder commonBuilder = new ForgeConfigSpec.Builder();
        COMMON = new Common(commonBuilder);
        COMMON_SPEC = commonBuilder.build();

        ForgeConfigSpec.Builder clientBuilder = new ForgeConfigSpec.Builder();
        CLIENT = new Client(clientBuilder);
        CLIENT_SPEC = clientBuilder.build();
    }

    private TdvBugFixConfig() {
    }

    // 方块构造和实体注册发生在 Forge 加载通用配置之前。只读一次，不创建或改写配置文件。
    private record Startup(boolean blocks, boolean entities) {
        private static final Startup VALUES = load();

        private static Startup load() {
            Path path = FMLPaths.CONFIGDIR.get().resolve(TheDeepVoidBugFixMod.MOD_ID + "-common.toml");
            if (Files.isRegularFile(path)) {
                try (var reader = Files.newBufferedReader(path, StandardCharsets.UTF_8)) {
                    var config = new TomlParser().parse(reader);
                    Startup values = new Startup(
                            !Boolean.FALSE.equals(config.get(COMMON.fixBlocksMapColorsAndBlockEntities.getPath())),
                            !Boolean.FALSE.equals(config.get(COMMON.fixEntitiesProjectilesAndSpawning.getPath())));
                    TheDeepVoidBugFixMod.LOGGER.debug("Read The Deep Void startup settings: {}", values);
                    return values;
                } catch (IOException | RuntimeException ex) {
                    TheDeepVoidBugFixMod.LOGGER.warn("Unable to read startup settings at {}, using defaults", path, ex);
                }
            }
            return new Startup(COMMON.fixBlocksMapColorsAndBlockEntities.getDefault(),
                    COMMON.fixEntitiesProjectilesAndSpawning.getDefault());
        }
    }

    private static boolean getCommon(ForgeConfigSpec.BooleanValue value) {
        return COMMON_SPEC.isLoaded() ? value.get() : value.getDefault();
    }

    private static int getCommonInt(ForgeConfigSpec.IntValue value) {
        return COMMON_SPEC.isLoaded() ? value.get() : value.getDefault();
    }

    private static boolean getClient(ForgeConfigSpec.BooleanValue value) {
        return CLIENT_SPEC.isLoaded() ? value.get() : value.getDefault();
    }

    public static boolean isCoreAndVariablesEnabled() {
        return getCommon(COMMON.fixCoreFrameworkAndVariables);
    }

    public static boolean isDedicatedServerFixesEnabled() {
        return getCommon(COMMON.fixDedicatedServerCrashes);
    }

    public static boolean isContainerAndPacketFixesEnabled() {
        return getCommon(COMMON.fixContainersPacketsAndDupes);
    }

    public static boolean isBlocksAndBlockEntitiesEnabled() {
        return COMMON_SPEC.isLoaded() ? COMMON.fixBlocksMapColorsAndBlockEntities.get() : Startup.VALUES.blocks();
    }

    public static boolean isEntitiesAndProjectilesEnabled() {
        return COMMON_SPEC.isLoaded() ? COMMON.fixEntitiesProjectilesAndSpawning.get() : Startup.VALUES.entities();
    }

    public static boolean isCombatEffectsAndProceduresEnabled() {
        return getCommon(COMMON.fixCombatEffectsBossesAndProcedures);
    }

    public static boolean isMobBlockBreakingProtectionEnabled() {
        return getCommon(COMMON.fixMobBlockBreakingProtection);
    }

    public static boolean isGrimberryPieSaturationFixEnabled() {
        return getCommon(COMMON.fixGrimberryPieSaturation);
    }

    public static boolean isHardcodedLocalizationEnabled() {
        return getCommon(COMMON.localizeHardcodedTexts);
    }

    public static int getProjectileMaxLifetimeTicks() {
        return getCommonInt(COMMON.projectileMaxLifetimeTicks);
    }

    public static boolean isClientRenderOptimizationEnabled() {
        return getClient(CLIENT.optimizeGeckoLibAndModels);
    }

    public static boolean isClientHudAndFogFixEnabled() {
        return getClient(CLIENT.optimizeHudOverlaysFogAndGuis);
    }

    public static final class Common {
        public final ForgeConfigSpec.BooleanValue fixCoreFrameworkAndVariables;
        public final ForgeConfigSpec.BooleanValue fixDedicatedServerCrashes;
        public final ForgeConfigSpec.BooleanValue fixContainersPacketsAndDupes;
        public final ForgeConfigSpec.BooleanValue fixBlocksMapColorsAndBlockEntities;
        public final ForgeConfigSpec.BooleanValue fixEntitiesProjectilesAndSpawning;
        public final ForgeConfigSpec.BooleanValue fixCombatEffectsBossesAndProcedures;
        public final ForgeConfigSpec.BooleanValue fixMobBlockBreakingProtection;
        public final ForgeConfigSpec.BooleanValue fixGrimberryPieSaturation;
        public final ForgeConfigSpec.BooleanValue localizeHardcodedTexts;
        public final ForgeConfigSpec.IntValue projectileMaxLifetimeTicks;

        Common(ForgeConfigSpec.Builder builder) {
            builder.push("core_and_stability");
            fixCoreFrameworkAndVariables = builder
                    .comment("修复 workQueue 泄漏与停服清理、启动并发注册、PlayerVariables/MapVariables 同步风暴、进度空指针、WIN_GAME 切维与 StructureFeature 裁剪。")
                    .define("fixCoreFrameworkAndVariables", true);
            fixDedicatedServerCrashes = builder
                    .comment("修复物理专用服务端上 57 个物品 Tooltip、ItemTooltipEvent、ItemAnimationFactory 与维度客户端直引导致的崩溃。")
                    .define("fixDedicatedServerCrashes", true);
            fixContainersPacketsAndDupes = builder
                    .comment("修复坏死皮背包、入殓师交易、灵魂熔炉、按键坐骑包、饕餮方块 ItemStack.EMPTY 污染、古罐、拟态之心、无限箭袋、经验瓶等刷物/越权漏洞，以及灵魂熔炉预览、鱼笼绑定、选择界面与自定义容器 moveItemStackTo 合并分支误传槽内物品栈校验 mayPlace（MCR-61）。")
                    .define("fixContainersPacketsAndDupes", true);
            builder.pop();

            builder.push("world_blocks_and_entities");
            fixBlocksMapColorsAndBlockEntities = builder
                    .comment("补齐可见方块 MapColor、修复 6 块挖掘工具硬编码与光照/碰撞/计划刻风暴、加固全部方块实体并阻断石棺等伪容器吞物。构造期设置重启后生效。")
                    .define("fixBlocksMapColorsAndBlockEntities", true);
            fixEntitiesProjectilesAndSpawning = builder
                    .comment("收敛 190 实体追踪半径与 57 处 MobCategory 错配、修复野生可驯服怪物占刷怪池与大半径刷怪扫描、加固 54 种投射物、108 实体冗余尺寸刷新、4 种 /kill 杀不死实体与 34 种爆炸免疫实体漏判 PLAYER_EXPLOSION（MCR-60）。")
                    .define("fixEntitiesProjectilesAndSpawning", true);
            fixMobBlockBreakingProtection = builder
                    .comment("为生物与方块破块/覆盖过程（ActiveFlesh、Stalker、Preserver、Gravekeeper、WardenOfThePit 等）补充 mobGriefing、不可破坏硬度与容器方块保护。")
                    .define("fixMobBlockBreakingProtection", true);
            projectileMaxLifetimeTicks = builder
                    .comment("Deep Void 全部 AbstractArrow 弹射物的最大服务端存活刻数上限，防止滞空或卡蜘蛛网永久泄漏。")
                    .defineInRange("projectileMaxLifetimeTicks", 400, 60, 6000);
            builder.pop();

            builder.push("gameplay_and_polish");
            fixCombatEffectsBossesAndProcedures = builder
                    .comment("修复秃鹫套死循环、递归爆栈、虚空斗篷永久旁观/提权创造、属性坏档、药水 CME 与提前引爆、灵魂织者球/原始骨爬者/使徒/血肉蠕虫/伪九头蛇/潜行者 Boss 缺陷、虚空之心合成留存保留附魔与 NBT（MCR-66）、MCR-45/53/54 及极端实体扫描。")
                    .define("fixCombatEffectsBossesAndProcedures", true);
            fixGrimberryPieSaturation = builder
                    .comment("修复阴郁浆果派（Grimberry Pie）误填 saturationMod=10.0F（160 点饱和度）的问题，修正为合理的 1.0F。")
                    .define("fixGrimberryPieSaturation", true);
            localizeHardcodedTexts = builder
                    .comment("将硬编码英文容器名、JEI 标题、提示与服务端预翻译文本转换为可翻译键。")
                    .define("localizeHardcodedTexts", true);
            builder.pop();
        }
    }

    public static final class Client {
        public final ForgeConfigSpec.BooleanValue optimizeGeckoLibAndModels;
        public final ForgeConfigSpec.BooleanValue optimizeHudOverlaysFogAndGuis;

        Client(ForgeConfigSpec.Builder builder) {
            builder.push("client");
            optimizeGeckoLibAndModels = builder
                    .comment("优化 GeckoLib 3 个动画工厂、112 个不透明 GeoRenderer 渲染类型、7 个 GeoModel 头部骨骼名与 2 个 HiveFangs 动画名，并缓存 3D 盔甲与 12 个实体渲染层 bakeLayer。")
                    .define("optimizeGeckoLibAndModels", true);
            optimizeHudOverlaysFogAndGuis = builder
                    .comment("修复 10 个 HUD 覆盖层 GL 状态空转与 NBT 污染、11 个雾效静态 provider 泄漏、4 个 GUI 静态按钮泄漏与遗忘之雾客户端拼接 OOM。")
                    .define("optimizeHudOverlaysFogAndGuis", true);
            builder.pop();
        }
    }
}
