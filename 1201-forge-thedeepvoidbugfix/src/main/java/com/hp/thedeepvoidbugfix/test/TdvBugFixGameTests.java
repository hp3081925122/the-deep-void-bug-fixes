package com.hp.thedeepvoidbugfix.test;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.google.gson.stream.JsonReader;
import com.hp.thedeepvoidbugfix.TheDeepVoidBugFixMod;
import net.minecraft.advancements.AdvancementProgress;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.PlayerAdvancements;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.WorldlyContainer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.EmptyBlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.common.util.FakePlayerFactory;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import net.minecraftforge.items.IItemHandlerModifiable;
import net.minecraftforge.registries.RegistryObject;
import net.sombrius.thedeepvoid.TheDeepVoidMod;
import net.sombrius.thedeepvoid.block.entity.DeepslateSarcophagusBlockBlockEntity;
import net.sombrius.thedeepvoid.block.entity.DeepslateSarcophagusBlockEntity;
import net.sombrius.thedeepvoid.entity.KunaiEntity;
import net.sombrius.thedeepvoid.entity.MimicEntity;
import net.sombrius.thedeepvoid.init.TheDeepVoidModBlockEntities;
import net.sombrius.thedeepvoid.init.TheDeepVoidModBlocks;
import net.sombrius.thedeepvoid.init.TheDeepVoidModEntities;
import net.sombrius.thedeepvoid.init.TheDeepVoidModItems;
import net.sombrius.thedeepvoid.procedures.GluttonBlockHopperProcedure;
import net.sombrius.thedeepvoid.procedures.MimicOnEntityTickUpdateProcedure;
import net.sombrius.thedeepvoid.world.inventory.NecrosedSkinBackpackGUIMenu;
import net.sombrius.thedeepvoid.world.inventory.SoulForgeGUIMenu;
import net.sombrius.thedeepvoid.world.inventory.UndertakerTradeGuiMenu;
import net.sombrius.thedeepvoid.world.inventory.VoidBagGuiMenu;
import org.spongepowered.asm.mixin.MixinEnvironment;

import java.io.InputStreamReader;
import java.io.StringReader;
import java.lang.reflect.Method;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.function.Predicate;

/**
 * The Deep Void Bug Fixes（1.20.1 Forge）服务端自动化 GameTest 验收套件。
 */
@GameTestHolder(TheDeepVoidBugFixMod.MOD_ID)
@PrefixGameTestTemplate(false)
public final class TdvBugFixGameTests {

    /** 全部 48 张有效实体战利品表名称清单（已排除废弃孤儿表 maggot_grow） */
    private static final List<String> ALL_48_ENTITY_LOOT_TABLES = List.of(
            "amalgam", "black_fly", "bog_walker", "bone_crawler", "centigaze",
            "death_maw", "death_vulture", "devourer", "everhunger", "executioner",
            "eyekin", "flail_executioner", "flesh_lamprey", "flesh_worm", "fool_eater",
            "goo_spitter", "gore_expectorator", "gravekeeper", "hollowed", "licker",
            "lurker", "mad_cultist", "maggot", "maniac", "masked_hunter",
            "mother_bone_crawler", "mourner", "muzzled_death_vulture", "overseer", "overseer_big_pillar",
            "overseer_pillar", "penitent", "prison_guard", "prisoner", "roamer",
            "rooted", "rotten_corpse", "rotten_cult_member", "seeker", "shank_prisoner",
            "small_flesh_cube", "spore_spewer", "swarmer", "undertaker", "void_dweller",
            "void_tentacle", "voidborn", "wanderer"
    );

    /** 全部 13 个清洗后的活跃世界生成结构 NBT 清单 */
    private static final List<String> CLEANED_ACTIVE_STRUCTURES = List.of(
            "desolate_cave_air", "flesh_cave_air_struc",
            "cemetary", "cemetary_newer",
            "hivemind_chamber", "hivemind_chamber_new",
            "lighthouse", "lighthouse_new",
            "primordial_crawler_nest",
            "eye_trunk", "rotten_wood_root", "stalker_statue",
            "ambrosial_stem"
    );

    private TdvBugFixGameTests() {
    }

    /**
     * 1. 全量 Mixin 字节码强制审计，确保所有注入目标、签名与映射零异常。
     */
    @GameTest(template = "empty", timeoutTicks = 40)
    public static void auditAllMixins(GameTestHelper helper) {
        MixinEnvironment.getCurrentEnvironment().audit();
        helper.succeed();
    }

    /**
     * 2. 遍历全部 473 个注册方块，校验 100% 均具备有效地图色（非 MapColor.NONE）。
     */
    @GameTest(template = "empty", timeoutTicks = 40)
    public static void verifyAll473BlockMapColors(GameTestHelper helper) {
        int total = 0;
        List<String> missing = new ArrayList<>();
        for (RegistryObject<Block> entry : TheDeepVoidModBlocks.REGISTRY.getEntries()) {
            total++;
            Block block = entry.get();
            MapColor color = block.defaultBlockState().getMapColor(EmptyBlockGetter.INSTANCE, BlockPos.ZERO);
            if (color == MapColor.NONE) {
                missing.add(entry.getId().toString());
            }
        }
        helper.assertTrue(total == 473, "期望注册方块数为 473，实际为 " + total);
        helper.assertTrue(missing.isEmpty(), "仍有 " + missing.size() + " 个方块返回 MapColor.NONE：" + missing);
        helper.succeed();
    }

    /**
     * 3. 遍历全部 190 个注册实体，校验追踪半径收敛至 [4, 10] 区块且关键 MobCategory 修正到位。
     */
    @GameTest(template = "empty", timeoutTicks = 40)
    public static void verifyAll190EntityTrackingAndCategories(GameTestHelper helper) {
        int total = 0;
        List<String> outOfRange = new ArrayList<>();
        for (RegistryObject<EntityType<?>> entry : TheDeepVoidModEntities.REGISTRY.getEntries()) {
            total++;
            int range = entry.get().clientTrackingRange();
            if (range < 4 || range > 10) {
                outOfRange.add(entry.getId() + "=" + range);
            }
        }
        helper.assertTrue(total == 190, "期望注册实体数为 190，实际为 " + total);
        helper.assertTrue(outOfRange.isEmpty(), "存在追踪半径不在 [4, 10] 区块内的实体：" + outOfRange);

        helper.assertTrue(TheDeepVoidModEntities.LIGHT.get().getCategory() == MobCategory.MISC,
                "light 必须为 MobCategory.MISC，实际为 " + TheDeepVoidModEntities.LIGHT.get().getCategory());
        helper.assertTrue(TheDeepVoidModEntities.SULFUR_TNT_ENTITY.get().getCategory() == MobCategory.MISC,
                "sulfur_tnt_entity 必须为 MobCategory.MISC，实际为 " + TheDeepVoidModEntities.SULFUR_TNT_ENTITY.get().getCategory());
        helper.assertTrue(TheDeepVoidModEntities.UNDERTAKER.get().getCategory() == MobCategory.CREATURE,
                "undertaker 必须为 MobCategory.CREATURE，实际为 " + TheDeepVoidModEntities.UNDERTAKER.get().getCategory());
        helper.assertTrue(TheDeepVoidModEntities.RIDEABLE_EYEKIN.get().getCategory() == MobCategory.CREATURE,
                "rideable_eyekin 必须为 MobCategory.CREATURE，实际为 " + TheDeepVoidModEntities.RIDEABLE_EYEKIN.get().getCategory());
        helper.succeed();
    }

    /**
     * 4. 校验 6 个高阶矿石/金属块标准挖掘等级标签、无碰撞方块、红门透光、WatcherOnBlock 安全信号及全部 14 个方块实体加固。
     */
    @GameTest(template = "empty", timeoutTicks = 40)
    public static void verifyBlocksToolsAndBlockEntities(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos absPos = helper.absolutePos(new BlockPos(2, 2, 2));

        // 4.1 校验 6 个高阶矿石与金属块支持 forge:needs_netherite_tool 与标准挖掘体系
        TagKey<Block> needsNetherite = BlockTags.create(new ResourceLocation("forge", "needs_netherite_tool"));
        TagKey<Block> forgeOres = BlockTags.create(new ResourceLocation("forge", "ores"));
        TagKey<Block> deepVoidOres = BlockTags.create(new ResourceLocation("the_deep_void", "ores"));

        List<Block> netheriteTierBlocks = List.of(
                TheDeepVoidModBlocks.DARK_STEEL_DEPOSIT.get(),
                TheDeepVoidModBlocks.DARK_STEEL_ORE.get(),
                TheDeepVoidModBlocks.BLOCK_OF_DARK_STEEL.get(),
                TheDeepVoidModBlocks.VOIDRIUM_ORE.get(),
                TheDeepVoidModBlocks.BLOCK_OF_VOIDRIUM.get(),
                TheDeepVoidModBlocks.BLOCK_OF_VOIDRIUM_ALLOY.get()
        );

        Player survivalPlayer = helper.makeMockSurvivalPlayer();
        for (Block block : netheriteTierBlocks) {
            BlockState state = block.defaultBlockState();
            helper.assertTrue(state.is(needsNetherite), "方块缺失 forge:needs_netherite_tool 标签：" + block);
            survivalPlayer.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.NETHERITE_PICKAXE));
            helper.assertTrue(state.canHarvestBlock(level, absPos, survivalPlayer),
                    "原版下界合金镐应能正常挖掘高阶方块：" + block);
            survivalPlayer.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.DIAMOND_PICKAXE));
            helper.assertTrue(!state.canHarvestBlock(level, absPos, survivalPlayer),
                    "原版钻石镐不应越级挖掘下界合金级方块：" + block);
        }

        BlockState darkSteelOre = TheDeepVoidModBlocks.DARK_STEEL_ORE.get().defaultBlockState();
        helper.assertTrue(darkSteelOre.is(forgeOres), "dark_steel_ore 缺失 forge:ores 标签");
        helper.assertTrue(darkSteelOre.is(deepVoidOres), "dark_steel_ore 缺失 the_deep_void:ores 标签");

        // 4.2 校验按钮、压力板与蓝火无碰撞箱
        List<Block> noCollisionBlocks = List.of(
                TheDeepVoidModBlocks.ROTTEN_BUTTON.get(),
                TheDeepVoidModBlocks.SMOOTH_ANCIENT_DEEPSLATE_BUTTON.get(),
                TheDeepVoidModBlocks.ROTTEN_PRESSURE_PLATE.get(),
                TheDeepVoidModBlocks.SMOOTH_ANCIENT_DEEPSLATE_PRESSURE_PLATE.get(),
                TheDeepVoidModBlocks.BLUE_FIRE.get()
        );
        for (Block block : noCollisionBlocks) {
            helper.assertTrue(block.defaultBlockState().getCollisionShape(level, absPos).isEmpty(),
                    "方块应无碰撞箱：" + block);
        }

        // 4.3 校验红门透光
        for (Block gate : List.of(TheDeepVoidModBlocks.RED_GATE.get(), TheDeepVoidModBlocks.RED_GATE_NON_SOLID.get())) {
            BlockState gs = gate.defaultBlockState();
            helper.assertTrue(gs.getLightBlock(level, absPos) == 0, "红门阻光值应为 0：" + gate);
            helper.assertTrue(gs.propagatesSkylightDown(level, absPos), "红门应允许天空光照穿透：" + gate);
        }

        // 4.4 校验 WatcherOnBlock#getSignal 在 EmptyBlockGetter 下不抛 ClassCastException
        int watcherSignal = TheDeepVoidModBlocks.WATCHER_ON.get().defaultBlockState()
                .getSignal(EmptyBlockGetter.INSTANCE, BlockPos.ZERO, Direction.NORTH);
        helper.assertTrue(watcherSignal >= 0, "WatcherOnBlock#getSignal 返回了异常信号值：" + watcherSignal);

        // 4.5 校验全部 14 个方块实体的 getSlotsForFace 数组复用以及石棺伪容器漏斗阻断
        Map<BlockEntityType<?>, Block> all14BlockEntities = new LinkedHashMap<>();
        all14BlockEntities.put(TheDeepVoidModBlockEntities.GLUTTON_BLOCK.get(), TheDeepVoidModBlocks.GLUTTON_BLOCK.get());
        all14BlockEntities.put(TheDeepVoidModBlockEntities.DEEPSLATE_SARCOPHAGUS.get(), TheDeepVoidModBlocks.DEEPSLATE_SARCOPHAGUS.get());
        all14BlockEntities.put(TheDeepVoidModBlockEntities.DEEPSLATE_SARCOPHAGUS_BLOCK.get(), TheDeepVoidModBlocks.DEEPSLATE_SARCOPHAGUS_BLOCK.get());
        all14BlockEntities.put(TheDeepVoidModBlockEntities.BONE_CRAWLER_EGG.get(), TheDeepVoidModBlocks.BONE_CRAWLER_EGG.get());
        all14BlockEntities.put(TheDeepVoidModBlockEntities.VOIDRIUM_GLASS.get(), TheDeepVoidModBlocks.VOIDRIUM_GLASS.get());
        all14BlockEntities.put(TheDeepVoidModBlockEntities.SOUL_ORB_PILLAR.get(), TheDeepVoidModBlocks.SOUL_ORB_PILLAR.get());
        all14BlockEntities.put(TheDeepVoidModBlockEntities.SOUL_FORGE.get(), TheDeepVoidModBlocks.SOUL_FORGE.get());
        all14BlockEntities.put(TheDeepVoidModBlockEntities.ANCIENT_POT_BLOCK.get(), TheDeepVoidModBlocks.ANCIENT_POT_BLOCK.get());
        all14BlockEntities.put(TheDeepVoidModBlockEntities.WATCHER_ON.get(), TheDeepVoidModBlocks.WATCHER_ON.get());
        all14BlockEntities.put(TheDeepVoidModBlockEntities.ANCIENT_DEEPSLATE_SAW_TRAP.get(), TheDeepVoidModBlocks.ANCIENT_DEEPSLATE_SAW_TRAP.get());
        all14BlockEntities.put(TheDeepVoidModBlockEntities.VOIDRIUM_SAW_TRAP.get(), TheDeepVoidModBlocks.VOIDRIUM_SAW_TRAP.get());
        all14BlockEntities.put(TheDeepVoidModBlockEntities.ANCIENT_DEEPSLATE_DART_TRAP.get(), TheDeepVoidModBlocks.ANCIENT_DEEPSLATE_DART_TRAP.get());
        all14BlockEntities.put(TheDeepVoidModBlockEntities.INFESTED_BONE_CRAWLER_EGG.get(), TheDeepVoidModBlocks.INFESTED_BONE_CRAWLER_EGG.get());
        all14BlockEntities.put(TheDeepVoidModBlockEntities.DUNGEON_DARK_STEEL_BARS_ACTIVE.get(), TheDeepVoidModBlocks.DUNGEON_DARK_STEEL_BARS_ACTIVE.get());

        helper.assertTrue(TheDeepVoidModBlockEntities.REGISTRY.getEntries().size() == 14,
                "期望方块实体类型为 14，实际为 " + TheDeepVoidModBlockEntities.REGISTRY.getEntries().size());

        for (Map.Entry<BlockEntityType<?>, Block> pair : all14BlockEntities.entrySet()) {
            BlockEntity be = pair.getKey().create(absPos, pair.getValue().defaultBlockState());
            helper.assertTrue(be != null, "无法实例化方块实体：" + pair.getValue());
            if (be instanceof WorldlyContainer wc) {
                int[] first = wc.getSlotsForFace(Direction.DOWN);
                int[] second = wc.getSlotsForFace(Direction.DOWN);
                helper.assertTrue(first == second, "方块实体 getSlotsForFace 未缓存复用数组：" + be.getClass().getSimpleName());
            }
            if (be instanceof DeepslateSarcophagusBlockEntity || be instanceof DeepslateSarcophagusBlockBlockEntity) {
                helper.assertTrue(!be.getCapability(ForgeCapabilities.ITEM_HANDLER, Direction.DOWN).isPresent(),
                        "石棺伪容器必须隐藏 ITEM_HANDLER 能力：" + be.getClass().getSimpleName());
                WorldlyContainer wc = (WorldlyContainer) be;
                ItemStack probe = new ItemStack(Items.DIAMOND);
                helper.assertTrue(!wc.canPlaceItemThroughFace(0, probe, Direction.UP),
                        "石棺伪容器必须阻断漏斗塞入：" + be.getClass().getSimpleName());
                helper.assertTrue(!wc.canTakeItemThroughFace(0, probe, Direction.DOWN),
                        "石棺伪容器必须阻断漏斗抽取：" + be.getClass().getSimpleName());
            }
        }
        helper.succeed();
    }

    /**
     * 5. 校验食物数值安全、背包缺失 Inventory 键防 NPE、ItemStack.EMPTY 全局单例安全及弹射物独立副本。
     */
    @GameTest(template = "empty", timeoutTicks = 40)
    public static void verifyItemsContainersAndItemStackEmptySafety(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();

        // 5.1 校验骑士鱼营养与饱和度非负、阴郁浆果派饱和度已修正
        ItemStack knightfish = new ItemStack(TheDeepVoidModItems.KNIGHTFISH.get());
        FoodProperties kfFood = knightfish.getFoodProperties(null);
        helper.assertTrue(kfFood != null, "Knightfish 缺失 FoodProperties");
        helper.assertTrue(kfFood.getNutrition() >= 0, "Knightfish 营养值不得为负：" + kfFood.getNutrition());
        helper.assertTrue(kfFood.getSaturationModifier() >= 0.0F, "Knightfish 饱和度倍率不得为负：" + kfFood.getSaturationModifier());

        ItemStack pie = new ItemStack(TheDeepVoidModItems.GRIMBERRY_PIE.get());
        FoodProperties pieFood = pie.getFoodProperties(null);
        helper.assertTrue(pieFood != null, "GrimberryPie 缺失 FoodProperties");
        helper.assertTrue(pieFood.getSaturationModifier() <= 2.0F,
                "GrimberryPie 饱和度倍率应已从 10.0F 修复，实际为 " + pieFood.getSaturationModifier());

        // 5.2 校验坏死皮背包 readShareTag 在 NBT 缺少 "Inventory" 键时不抛 NPE
        ItemStack backpack = new ItemStack(TheDeepVoidModItems.NECROSED_SKIN_BACKPACK.get());
        CompoundTag tagWithoutInventory = new CompoundTag();
        tagWithoutInventory.putString("tdv_test_custom_tag", "anvil_rename_sim");
        TheDeepVoidModItems.NECROSED_SKIN_BACKPACK.get().readShareTag(backpack, tagWithoutInventory);

        // 5.3 校验 GluttonBlockHopperProcedure 吐出无效物品后 ItemStack.EMPTY 单例完好无损
        BlockPos gluttonRel = new BlockPos(2, 2, 2);
        BlockPos gluttonAbs = helper.absolutePos(gluttonRel);
        helper.setBlock(gluttonRel, TheDeepVoidModBlocks.GLUTTON_BLOCK.get());
        BlockEntity gluttonBe = level.getBlockEntity(gluttonAbs);
        helper.assertTrue(gluttonBe != null, "GluttonBlock 方块实体创建失败");
        gluttonBe.getCapability(ForgeCapabilities.ITEM_HANDLER, null).ifPresent(handler -> {
            if (handler instanceof IItemHandlerModifiable mod && mod.getSlots() > 0) {
                mod.setStackInSlot(0, new ItemStack(Items.BEDROCK));
            }
        });
        GluttonBlockHopperProcedure.execute(level, gluttonAbs.getX(), gluttonAbs.getY(), gluttonAbs.getZ());
        level.getEntitiesOfClass(ItemEntity.class, new AABB(gluttonAbs).inflate(4.0)).forEach(net.minecraft.world.entity.Entity::discard);
        helper.assertTrue(ItemStack.EMPTY.isEmpty() && ItemStack.EMPTY.getCount() == 0,
                "GluttonBlockHopperProcedure 污染了全局 ItemStack.EMPTY 单例！count=" + ItemStack.EMPTY.getCount());

        // 5.4 校验 Mimic 面对空手玩家执行 tick 后 ItemStack.EMPTY 单例完好无损
        MimicEntity mimic = TheDeepVoidModEntities.MIMIC.get().create(level);
        helper.assertTrue(mimic != null, "无法创建 MimicEntity");
        try {
            Player emptyHandPlayer = helper.makeMockSurvivalPlayer();
            emptyHandPlayer.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
            emptyHandPlayer.setItemInHand(InteractionHand.OFF_HAND, ItemStack.EMPTY);
            mimic.moveTo(gluttonAbs.getX() + 0.5, gluttonAbs.getY() + 1.0, gluttonAbs.getZ() + 0.5);
            mimic.setTarget(emptyHandPlayer);
            MimicOnEntityTickUpdateProcedure.execute(level, mimic.getX(), mimic.getY(), mimic.getZ(), mimic);
            helper.assertTrue(ItemStack.EMPTY.isEmpty() && ItemStack.EMPTY.getCount() == 0,
                    "MimicOnEntityTickUpdateProcedure 污染了全局 ItemStack.EMPTY 单例！count=" + ItemStack.EMPTY.getCount());
        } finally {
            mimic.discard();
        }

        // 5.5 校验 AbstractArrow 弹射物 getPickupItem() 返回独立副本，绝不污染静态 PROJECTILE_ITEM 单例
        KunaiEntity kunai = TheDeepVoidModEntities.KUNAI.get().create(level);
        helper.assertTrue(kunai != null, "无法创建 KunaiEntity");
        try {
            Method getPickup = resolveGetPickupItemMethod();
            ItemStack pickup1 = (ItemStack) getPickup.invoke(kunai);
            ItemStack pickup2 = (ItemStack) getPickup.invoke(kunai);
            helper.assertTrue(pickup1 != pickup2, "KunaiEntity#getPickupItem 返回了同一个单例对象引用");
            pickup1.setCount(0);
            helper.assertTrue(!KunaiEntity.PROJECTILE_ITEM.isEmpty() && KunaiEntity.PROJECTILE_ITEM.getCount() > 0,
                    "修改 getPickupItem() 返回栈污染了静态 KunaiEntity.PROJECTILE_ITEM 单例");
        } catch (ReflectiveOperationException e) {
            helper.fail("反射调用 AbstractArrow#getPickupItem 失败：" + e.getMessage());
            return;
        }

        helper.succeed();
    }

    /**
     * 6. 校验 4 个 /kill 免疫实体修复、Better Combat JSON 严格解析、48 张战利品表、13 个结构 NBT、进度空守卫与 workQueue 加固。
     */
    @GameTest(template = "empty", timeoutTicks = 60)
    public static void verifyUnkillableEntitiesAdvancementsAndDatapacks(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        MinecraftServer server = level.getServer();
        BlockPos absPos = helper.absolutePos(new BlockPos(2, 2, 2));

        // 6.1 验证 4 个原本无视 /kill 的实体均可被 BYPASSES_INVULNERABILITY 伤害击杀
        List<RegistryObject<? extends EntityType<? extends LivingEntity>>> unkillableTypes = List.of(
                TheDeepVoidModEntities.LIGHT,
                TheDeepVoidModEntities.MIMIC,
                TheDeepVoidModEntities.HIVE_FANGS,
                TheDeepVoidModEntities.SUMMONED_HIVE_FANGS
        );
        DamageSource genericKill = level.damageSources().genericKill();
        for (RegistryObject<? extends EntityType<? extends LivingEntity>> typeObj : unkillableTypes) {
            LivingEntity entity = typeObj.get().create(level);
            helper.assertTrue(entity != null, "无法创建待测实体：" + typeObj.getId());
            entity.moveTo(absPos.getX() + 0.5, absPos.getY() + 1.0, absPos.getZ() + 0.5);
            level.addFreshEntity(entity);
            try {
                boolean hurt = entity.hurt(genericKill, 10000.0F);
                boolean defeated = !entity.isAlive() || entity.isDeadOrDying() || entity.isRemoved();
                helper.assertTrue(hurt && defeated,
                        "实体未能被 BYPASSES_INVULNERABILITY (/kill) 伤害击杀：" + typeObj.getId()
                                + " (hurt=" + hurt + ", hp=" + entity.getHealth() + ")");
            } finally {
                if (!entity.isRemoved()) {
                    entity.discard();
                }
            }
        }

        // 6.2 严格模式解析修复后的 Better Combat weapon_attributes JSON
        List<String> weaponAttrNames = List.of(
                "penitent_cross", "the_catcher", "tombstone", "claw_scythe", "rotten_sickle"
        );
        for (String name : weaponAttrNames) {
            ResourceLocation rl = new ResourceLocation("the_deep_void", "weapon_attributes/" + name + ".json");
            Optional<Resource> resOpt = server.getResourceManager().getResource(rl);
            helper.assertTrue(resOpt.isPresent(), "缺失 Better Combat 配置文件：" + rl);
            try (InputStreamReader isr = new InputStreamReader(resOpt.get().open(), StandardCharsets.UTF_8);
                 JsonReader reader = new JsonReader(isr)) {
                reader.setLenient(false);
                JsonElement elem = JsonParser.parseReader(reader);
                helper.assertTrue(elem.isJsonObject(), "JSON 根节点不是对象：" + rl);
                JsonObject attrs = elem.getAsJsonObject().getAsJsonObject("attributes");
                helper.assertTrue(attrs != null && attrs.has("attacks") && attrs.getAsJsonArray("attacks").size() > 0,
                        "Better Combat 配置缺少有效 attacks 数组：" + rl);
            } catch (Exception e) {
                helper.fail("严格 JSON 解析失败 " + rl + "：" + e.getMessage());
                return;
            }
        }

        // 6.3 验证全部 48 张有效实体战利品表非空且包含 looting_enchant
        helper.assertTrue(ALL_48_ENTITY_LOOT_TABLES.size() == 48, "战利品表验收清单长度不为 48");
        for (String tableName : ALL_48_ENTITY_LOOT_TABLES) {
            ResourceLocation tableId = new ResourceLocation("the_deep_void", "entities/" + tableName);
            LootTable table = server.getLootData().getLootTable(tableId);
            helper.assertTrue(table != LootTable.EMPTY, "实体战利品表解析为空：" + tableId);

            ResourceLocation fileId = new ResourceLocation("the_deep_void", "loot_tables/entities/" + tableName + ".json");
            Optional<Resource> resOpt = server.getResourceManager().getResource(fileId);
            helper.assertTrue(resOpt.isPresent(), "未找到实体战利品表 JSON 资源：" + fileId);
            try (var in = resOpt.get().open()) {
                String content = new String(in.readAllBytes(), StandardCharsets.UTF_8);
                helper.assertTrue(content.contains("looting_enchant"),
                        "实体战利品表未包含 looting_enchant 函数：" + fileId);
                try (JsonReader jr = new JsonReader(new StringReader(content))) {
                    jr.setLenient(false);
                    JsonParser.parseReader(jr);
                }
            } catch (Exception e) {
                helper.fail("读取或校验战利品表失败 " + fileId + "：" + e.getMessage());
                return;
            }
        }

        // 6.4 验证全部 13 个清洗后的活跃结构 NBT 均可正常加载
        for (String structName : CLEANED_ACTIVE_STRUCTURES) {
            ResourceLocation structId = new ResourceLocation("the_deep_void", structName);
            helper.assertTrue(server.getStructureManager().get(structId).isPresent(),
                    "清洗后的活跃结构 NBT 加载失败：" + structId);
        }

        // 6.5 验证 PlayerAdvancements#getOrStartProgress(null) 不会抛出 NPE（使用 FakePlayerFactory 规避 Forge 1.20.1 makeMockServerPlayerInLevel 空 channel 缺陷）
        ServerPlayer mockServerPlayer = FakePlayerFactory.getMinecraft(level);
        PlayerAdvancements advancements = mockServerPlayer.getAdvancements();
        if (advancements == null) {
            try {
                Path tempAdvFile = Files.createTempFile("tdvbugfix_adv_", ".json");
                tempAdvFile.toFile().deleteOnExit();
                advancements = new PlayerAdvancements(
                        server.getFixerUpper(),
                        server.getPlayerList(),
                        server.getAdvancements(),
                        tempAdvFile,
                        mockServerPlayer
                );
            } catch (Exception e) {
                helper.fail("构造测试用 PlayerAdvancements 失败：" + e.getMessage());
                return;
            }
        }
        AdvancementProgress nullProgress = advancements.getOrStartProgress(null);
        helper.assertTrue(nullProgress != null && nullProgress.isDone(),
                "PlayerAdvancements#getOrStartProgress(null) 应返回已完成的非空安全占位进度");

        // 6.6 验证 TheDeepVoidMod.workQueue 对 tick=0 钳位执行与单任务异常隔离
        AtomicBoolean zeroTickExecuted = new AtomicBoolean(false);
        AtomicBoolean postErrorExecuted = new AtomicBoolean(false);
        TheDeepVoidMod.queueServerWork(0, () -> {
            throw new RuntimeException("GameTest 预期异常：验证 workQueue 单任务异常隔离");
        });
        TheDeepVoidMod.queueServerWork(0, () -> zeroTickExecuted.set(true));
        TheDeepVoidMod.queueServerWork(2, () -> postErrorExecuted.set(true));

        helper.runAfterDelay(5, () -> {
            helper.assertTrue(zeroTickExecuted.get(), "workQueue 传入 tick=0 的任务未能执行（疑似永久泄漏）");
            helper.assertTrue(postErrorExecuted.get(), "workQueue 前置任务抛异常后阻断了后续任务执行");
            helper.succeed();
        });
    }

    /**
     * 7. 校验 MCR-60：爆炸免疫实体面对带实体归属的爆炸（DamageTypes.PLAYER_EXPLOSION）时免疫伤害且不扣血，同时 /kill 仍正常生效。
     */
    @GameTest(template = "empty", timeoutTicks = 40)
    public static void explosionImmunityBlocksPlayerExplosion(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos absPos = helper.absolutePos(new BlockPos(2, 2, 2));

        Creeper creeper = EntityType.CREEPER.create(level);
        helper.assertTrue(creeper != null, "无法创建测试用 Creeper 实体");
        try {
            DamageSource playerExplosion = level.damageSources().explosion(creeper, creeper);
            helper.assertTrue(playerExplosion.is(DamageTypes.PLAYER_EXPLOSION)
                            && !playerExplosion.is(DamageTypes.EXPLOSION)
                            && playerExplosion.is(DamageTypeTags.IS_EXPLOSION),
                    "测试爆炸伤害源必须为 PLAYER_EXPLOSION 且携带 IS_EXPLOSION 标签");

            DamageSource genericKill = level.damageSources().genericKill();
            List<RegistryObject<? extends EntityType<? extends LivingEntity>>> targets = List.of(
                    TheDeepVoidModEntities.EXECUTIONER,
                    TheDeepVoidModEntities.CHAINED_WEAVER,
                    TheDeepVoidModEntities.BOG_WALKER,
                    TheDeepVoidModEntities.IDLING_APOSTLE,
                    TheDeepVoidModEntities.SLEEPING_PRIMORDIAL_CRAWLER
            );

            for (RegistryObject<? extends EntityType<? extends LivingEntity>> typeObj : targets) {
                LivingEntity entity = typeObj.get().create(level);
                helper.assertTrue(entity != null, "无法创建待测爆炸免疫实体：" + typeObj.getId());
                entity.moveTo(absPos.getX() + 0.5, absPos.getY() + 1.0, absPos.getZ() + 0.5);
                level.addFreshEntity(entity);
                try {
                    float beforeHealth = entity.getHealth();
                    boolean explosionHurt = entity.hurt(playerExplosion, 20.0F);
                    helper.assertTrue(!explosionHurt,
                            "爆炸免疫实体被 PLAYER_EXPLOSION 击穿：" + typeObj.getId());
                    helper.assertTrue(entity.getHealth() == beforeHealth && entity.isAlive() && !entity.isRemoved(),
                            "爆炸免疫实体在 PLAYER_EXPLOSION 后发生异常扣血或被移除：" + typeObj.getId()
                                    + " (before=" + beforeHealth + ", after=" + entity.getHealth() + ")");

                    boolean killHurt = entity.hurt(genericKill, 10000.0F);
                    boolean defeated = !entity.isAlive() || entity.isDeadOrDying() || entity.isRemoved();
                    helper.assertTrue(killHurt && defeated,
                            "爆炸免疫实体未能被 BYPASSES_INVULNERABILITY (/kill) 正常击杀：" + typeObj.getId()
                                    + " (hurt=" + killHurt + ", hp=" + entity.getHealth() + ")");
                } finally {
                    if (!entity.isRemoved()) {
                        entity.discard();
                    }
                }
            }
        } finally {
            creeper.discard();
        }
        helper.succeed();
    }

    /**
     * 8. 校验 MCR-61：全部 4 个自定义容器菜单的 moveItemStackTo 在堆叠合并分支均向 Slot#mayPlace 传入待移入栈 incomingStack，
     * 不再误传槽内已有物品栈或 ItemStack.EMPTY。
     */
    @GameTest(template = "empty", timeoutTicks = 40)
    public static void verifyContainerMoveItemStackToMayPlaceArg(GameTestHelper helper) {
        Player player = helper.makeMockSurvivalPlayer();
        List<AbstractContainerMenu> menus = List.of(
                new NecrosedSkinBackpackGUIMenu(0, player.getInventory(), null),
                new SoulForgeGUIMenu(0, player.getInventory(), null),
                new UndertakerTradeGuiMenu(0, player.getInventory(), null),
                new VoidBagGuiMenu(0, player.getInventory(), null)
        );

        for (AbstractContainerMenu menu : menus) {
            String menuName = menu.getClass().getSimpleName();
            Method moveMethod;
            try {
                moveMethod = resolveDeclaredMoveItemStackTo(menu.getClass());
            } catch (NoSuchMethodException e) {
                helper.fail("无法定位容器菜单的 moveItemStackTo 方法：" + menuName + " -> " + e.getMessage());
                return;
            }

            try {
                // 场景一：空槽扫描不得误传 ItemStack.EMPTY，非空同类槽仅当实参为 incomingStack 时允许合并
                SimpleContainer mergeContainer = new SimpleContainer(2);
                mergeContainer.setItem(1, new ItemStack(Items.COBBLESTONE, 1));
                ItemStack incoming = new ItemStack(Items.COBBLESTONE, 2);
                MayPlaceProbeSlot emptySlot = new MayPlaceProbeSlot(mergeContainer, 0, stack -> false);
                MayPlaceProbeSlot mergeSlot = new MayPlaceProbeSlot(mergeContainer, 1, stack -> stack == incoming);
                menu.slots.set(0, emptySlot);
                menu.slots.set(1, mergeSlot);

                boolean merged = (boolean) moveMethod.invoke(menu, incoming, 0, 2, false);
                helper.assertTrue(merged, menuName + " 的 moveItemStackTo 合并分支未能完成合法堆叠合并");
                helper.assertTrue(!emptySlot.receivedStacks.isEmpty(),
                        menuName + " 合并循环未调用空槽 mayPlace");
                for (int i = 0; i < emptySlot.receivedStacks.size(); i++) {
                    ItemStack received = emptySlot.receivedStacks.get(i);
                    boolean wasEmptyAtCall = emptySlot.receivedEmptyFlags.get(i);
                    helper.assertTrue(received == incoming && received != ItemStack.EMPTY && !wasEmptyAtCall,
                            menuName + " 空槽 mayPlace 在调用时误收到了非 incomingStack 或空栈参数：wasEmpty=" + wasEmptyAtCall);
                }
                helper.assertTrue(!mergeSlot.receivedStacks.isEmpty(),
                        menuName + " 合并循环未调用目标槽 mayPlace");
                for (int i = 0; i < mergeSlot.receivedStacks.size(); i++) {
                    ItemStack received = mergeSlot.receivedStacks.get(i);
                    boolean wasEmptyAtCall = mergeSlot.receivedEmptyFlags.get(i);
                    helper.assertTrue(received == incoming && !wasEmptyAtCall,
                            menuName + " 目标槽 mayPlace 误收到了槽内已有栈或空栈而非 incomingStack");
                }
                helper.assertTrue(mergeSlot.getItem().getCount() == 3 && incoming.isEmpty(),
                        menuName + " 合并后槽内数量应为 3 且入参栈清空，实际 slot="
                                + mergeSlot.getItem().getCount() + ", incoming=" + incoming.getCount());

                // 场景二：反向校验，槽内已有栈合法但待移入栈被 mayPlace 拒绝时，绝不得绕过校验强行合并
                SimpleContainer rejectContainer = new SimpleContainer(1);
                rejectContainer.setItem(0, new ItemStack(Items.STONE, 1));
                ItemStack forbiddenIncoming = new ItemStack(Items.STONE, 2);
                MayPlaceProbeSlot rejectSlot = new MayPlaceProbeSlot(rejectContainer, 0, stack -> stack != forbiddenIncoming);
                menu.slots.set(0, rejectSlot);

                boolean movedForbidden = (boolean) moveMethod.invoke(menu, forbiddenIncoming, 0, 1, false);
                helper.assertTrue(!movedForbidden,
                        menuName + " 绕过了对 incomingStack 的 mayPlace 拒绝判定");
                helper.assertTrue(rejectSlot.receivedStacks.size() == 1
                                && rejectSlot.receivedStacks.get(0) == forbiddenIncoming,
                        menuName + " 反向校验槽未精确收到 forbiddenIncoming 引用");
                helper.assertTrue(rejectSlot.getItem().getCount() == 1 && forbiddenIncoming.getCount() == 2,
                        menuName + " 拒绝合并后物品数量被意外改动：slot="
                                + rejectSlot.getItem().getCount() + ", incoming=" + forbiddenIncoming.getCount());
            } catch (ReflectiveOperationException e) {
                helper.fail("反射调用 " + menuName + "#moveItemStackTo 失败：" + e.getMessage());
                return;
            }
        }
        helper.succeed();
    }

    /**
     * 9. 验证虚空之心（VoidedHeartItem）参与合成留存时完整保留附魔、自定义名称与自定义 NBT，且数量规范为 1（MCR-66）。
     */
    @GameTest(template = "empty", timeoutTicks = 40)
    public static void verifyVoidedHeartCraftingRemainingPreservesNbt(GameTestHelper helper) {
        ItemStack heart = new ItemStack(TheDeepVoidModItems.VOIDED_HEART.get(), 2);
        heart.enchant(Enchantments.UNBREAKING, 3);
        heart.setHoverName(Component.literal("SoulRelic"));
        heart.getOrCreateTag().putString("tdv_custom_marker", "kept");

        ItemStack remaining = heart.getCraftingRemainingItem();
        helper.assertFalse(remaining.isEmpty(), "VoidedHeart 合成留存物不应为空");
        helper.assertTrue(remaining.is(TheDeepVoidModItems.VOIDED_HEART.get()), "VoidedHeart 合成留存物物品类型异常");
        helper.assertTrue(remaining.getCount() == 1, "VoidedHeart 合成留存物数量应规范为 1，实际: " + remaining.getCount());
        helper.assertTrue(remaining.getEnchantmentLevel(Enchantments.UNBREAKING) == 3, "VoidedHeart 合成留存物丢失附魔");
        helper.assertTrue(remaining.hasCustomHoverName() && "SoulRelic".equals(remaining.getHoverName().getString()),
                "VoidedHeart 合成留存物丢失自定义名称");
        helper.assertTrue(remaining.hasTag() && "kept".equals(remaining.getTag().getString("tdv_custom_marker")),
                "VoidedHeart 合成留存物丢失自定义 NBT");
        helper.assertTrue(remaining != heart, "VoidedHeart 合成留存物应为独立副本而非原栈引用");
        heart.getOrCreateTag().putString("tdv_custom_marker", "mutated");
        helper.assertTrue("kept".equals(remaining.getTag().getString("tdv_custom_marker")),
                "修改原栈 NBT 不应污染已返回的留存副本");
        helper.succeed();
    }

    /**
     * 兼容 Mojmap 与 SRG 名称定位容器菜单覆写的 moveItemStackTo 保护方法。
     */
    private static Method resolveDeclaredMoveItemStackTo(Class<?> menuClass) throws NoSuchMethodException {
        Method method;
        try {
            method = menuClass.getDeclaredMethod("moveItemStackTo", ItemStack.class, int.class, int.class, boolean.class);
        } catch (NoSuchMethodException ignored) {
            method = menuClass.getDeclaredMethod("m_38903_", ItemStack.class, int.class, int.class, boolean.class);
        }
        method.setAccessible(true);
        return method;
    }

    /**
     * 用于 GameTest 验证 Slot#mayPlace 实参引用与调用瞬间非空状态的探针槽位。
     */
    private static final class MayPlaceProbeSlot extends Slot {
        private final Predicate<ItemStack> predicate;
        private final List<ItemStack> receivedStacks = new ArrayList<>();
        private final List<Boolean> receivedEmptyFlags = new ArrayList<>();

        private MayPlaceProbeSlot(SimpleContainer container, int slotIndex, Predicate<ItemStack> predicate) {
            super(container, slotIndex, 0, 0);
            this.predicate = predicate;
        }

        @Override
        public boolean mayPlace(ItemStack stack) {
            this.receivedStacks.add(stack);
            this.receivedEmptyFlags.add(stack.isEmpty());
            return this.predicate.test(stack);
        }
    }

    /**
     * 兼容 Mojmap 与 SRG 名称定位 AbstractArrow#getPickupItem 保护方法。
     */
    private static Method resolveGetPickupItemMethod() throws NoSuchMethodException {
        Method method;
        try {
            method = AbstractArrow.class.getDeclaredMethod("getPickupItem");
        } catch (NoSuchMethodException ignored) {
            method = AbstractArrow.class.getDeclaredMethod("m_7941_");
        }
        method.setAccessible(true);
        return method;
    }
}
