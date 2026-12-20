package com.hp.thedeepvoidbugfix.test;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.google.gson.stream.JsonReader;
import com.hp.thedeepvoidbugfix.TheDeepVoidBugFixMod;
import com.hp.thedeepvoidbugfix.helper.TdvBugFixHelper;
import com.mojang.authlib.GameProfile;
import io.netty.buffer.Unpooled;
import java.util.UUID;
import net.minecraft.advancements.AdvancementProgress;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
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
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.EmptyBlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.entity.RandomizableContainerBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.common.util.FakePlayerFactory;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import net.minecraftforge.items.IItemHandlerModifiable;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;
import net.sombrius.thedeepvoid.TheDeepVoidMod;
import net.sombrius.thedeepvoid.block.entity.DeepslateSarcophagusBlockBlockEntity;
import net.sombrius.thedeepvoid.block.entity.DeepslateSarcophagusBlockEntity;
import net.sombrius.thedeepvoid.configuration.DeepVoidConfigConfiguration;
import net.sombrius.thedeepvoid.entity.KunaiEntity;
import net.sombrius.thedeepvoid.entity.MimicEntity;
import net.sombrius.thedeepvoid.init.TheDeepVoidModBlockEntities;
import net.sombrius.thedeepvoid.init.TheDeepVoidModBlocks;
import net.sombrius.thedeepvoid.init.TheDeepVoidModEntities;
import net.sombrius.thedeepvoid.init.TheDeepVoidModItems;
import net.sombrius.thedeepvoid.init.TheDeepVoidModMobEffects;
import net.sombrius.thedeepvoid.procedures.GluttonBlockHopperProcedure;
import net.sombrius.thedeepvoid.procedures.MimicOnEntityTickUpdateProcedure;
import net.sombrius.thedeepvoid.procedures.SoulForgeGUIWhileThisGUIIsOpenTickProcedure;
import net.sombrius.thedeepvoid.world.inventory.NecrosedSkinBackpackGUIMenu;
import net.sombrius.thedeepvoid.world.inventory.SoulForgeGUIMenu;
import net.sombrius.thedeepvoid.network.UndertakerTradeGuiButtonMessage;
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

    @GameTest(template = "empty", timeoutTicks = 40)
    public static void undertakerTradeInventory(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos rel = new BlockPos(2, 2, 2);
        BlockPos pos = helper.absolutePos(rel);
        helper.setBlock(rel, Blocks.CHEST);
        var chest = (RandomizableContainerBlockEntity) level.getBlockEntity(pos);
        chest.setItem(0, new ItemStack(Items.EMERALD, 7));
        chest.setItem(2, new ItemStack(Items.DIAMOND, 3));
        FakePlayer player = new FakePlayer(level, new GameProfile(UUID.randomUUID(), "tdv-trade"));
        player.moveTo(pos.getX() + 1.5, pos.getY(), pos.getZ() + 0.5);
        var merchant = TheDeepVoidModEntities.UNDERTAKER.get().create(level);
        helper.assertTrue(merchant != null, "未能创建交易商人");
        merchant.moveTo(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5);
        helper.assertTrue(level.addFreshEntity(merchant), "商人未能进入世界");
        FriendlyByteBuf buffer = new FriendlyByteBuf(Unpooled.buffer());
        try {
            player.getPersistentData().putString("undertakerUuid", merchant.getStringUUID());
            buffer.writeBlockPos(pos);
            UndertakerTradeGuiMenu menu = new UndertakerTradeGuiMenu(12, player.getInventory(), buffer);
            player.containerMenu = menu;
            helper.assertTrue(menu.stillValid(player) && !menu.getSlot(0).hasItem() && !menu.getSlot(2).hasItem(),
                    "交易菜单错误读取同位置的箱子或丢失商人绑定");
            var coin = TheDeepVoidModItems.DARK_STEEL_COIN.get();
            menu.getSlot(0).set(new ItemStack(coin, 5));
            menu.getSlot(2).set(new ItemStack(Items.APPLE, 2));
            menu.getSlot(6).set(new ItemStack(coin, 3));
            UndertakerTradeGuiButtonMessage.handleButtonAction(player, 0, pos.getX(), pos.getY(), pos.getZ());
            helper.assertTrue(menu.getSlot(1).getItem().getCount() == 2, "交易预览不正确");
            menu.quickMoveStack(player, 1);
            helper.assertTrue(player.getInventory().countItem(Items.APPLE) == 2 && menu.getSlot(0).getItem().getCount() == 2
                    && !menu.getSlot(1).hasItem(), "交易交付或扣款不正确");
            menu.removed(player);
            helper.assertTrue(player.getInventory().countItem(coin) == 2, "关闭交易菜单没有退还余款");
            helper.assertTrue(chest.getItem(0).is(Items.EMERALD) && chest.getItem(0).getCount() == 7
                    && chest.getItem(2).is(Items.DIAMOND) && chest.getItem(2).getCount() == 3
                    && chest.getItem(1).isEmpty() && chest.getItem(6).isEmpty(), "同位置箱子内容被交易修改");
            TheDeepVoidBugFixMod.LOGGER.debug("Verified isolated Undertaker trade inventory, payment and refund");
        } finally {
            buffer.release();
            merchant.discard();
        }
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 40)
    public static void storageBindingAndPreview(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos rel = new BlockPos(2, 2, 2);
        BlockPos pos = helper.absolutePos(rel);
        FakePlayer owner = new FakePlayer(level, new GameProfile(UUID.randomUUID(), "tdv-owner"));
        FakePlayer other = new FakePlayer(level, new GameProfile(UUID.randomUUID(), "tdv-other"));
        owner.moveTo(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5);
        other.moveTo(owner.getX(), owner.getY(), owner.getZ());
        var ids = TdvBugFixHelper.has1996Content() ? List.of("soul_forge", "bone_fish_trap", "dark_steel_fish_trap")
                : List.of("soul_forge");
        for (String id : ids) {
            Block block = ForgeRegistries.BLOCKS.getValue(new ResourceLocation("the_deep_void", id));
            helper.setBlock(rel, block);
            var storage = (RandomizableContainerBlockEntity) level.getBlockEntity(pos);
            helper.assertTrue(storage != null, "未创建容器：" + id);
            CompoundTag data = new CompoundTag();
            data.putString("Lock", "key");
            data.putString("CustomName", Component.Serializer.toJson(Component.literal("Test")));
            storage.load(data);
            helper.assertTrue(!storage.canOpen(owner) && storage.getDisplayName().getString().equals("Test"), "容器锁或命名失效");
            owner.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.STICK).setHoverName(Component.literal("key")));
            AbstractContainerMenu menu = storage.createMenu(11, owner.getInventory(), owner);
            owner.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
            helper.assertTrue(menu != null && menu.stillValid(owner) && !menu.stillValid(other), "菜单绑定错误：" + id);
            owner.containerMenu = menu;
            if (menu instanceof SoulForgeGUIMenu forge) {
                storage.setItem(0, new ItemStack(TheDeepVoidModItems.SOUL_SHARD.get(), 3));
                storage.setItem(1, new ItemStack(Items.NETHERITE_INGOT, 3));
                other.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.STICK).setHoverName(Component.literal("key")));
                var second = (SoulForgeGUIMenu) storage.createMenu(12, other.getInventory(), other);
                other.containerMenu = second;
                SoulForgeGUIWhileThisGUIIsOpenTickProcedure.execute(owner);
                SoulForgeGUIWhileThisGUIIsOpenTickProcedure.execute(other);
                helper.assertTrue(forge.get().get(2).getItem().getCount() == 3 && second.get().get(2).mayPickup(other),
                        "合成预览数量不正确");
                var pipe = storage.getCapability(ForgeCapabilities.ITEM_HANDLER, Direction.DOWN).orElseThrow(IllegalStateException::new);
                helper.assertTrue(storage.getItem(2).isEmpty() && pipe.extractItem(2, 1, false).isEmpty(), "预览泄漏到真实库存");
                var saved = storage.saveWithoutMetadata();
                storage.load(saved);
                helper.assertTrue(storage.getItem(2).isEmpty(), "预览写入存档");
                forge.clicked(2, 0, ClickType.QUICK_MOVE, owner);
                helper.assertTrue(owner.getInventory().countItem(TheDeepVoidModItems.SOUL_FUSED_INGOT.get()) == 3
                        && storage.isEmpty() && !second.get().get(2).mayPickup(other), "快捷合成扣料或多人旧预览校验失败");
                other.containerMenu = other.inventoryMenu;
                storage.setItem(0, new ItemStack(TheDeepVoidModItems.SOUL_SHARD.get()));
                storage.setItem(1, new ItemStack(Items.NETHERITE_INGOT));
                SoulForgeGUIWhileThisGUIIsOpenTickProcedure.execute(owner);
                forge.clicked(2, 0, ClickType.PICKUP, owner);
                helper.assertTrue(forge.getCarried().is(TheDeepVoidModItems.SOUL_FUSED_INGOT.get())
                        && forge.getCarried().getCount() == 1 && storage.isEmpty(), "普通合成扣料错误");
            }
            storage.invalidateCaps();
            storage.reviveCaps();
            helper.assertTrue(!menu.stillValid(owner), "旧菜单接受了新能力：" + id);
            owner.containerMenu = owner.inventoryMenu;
            storage.load(new CompoundTag());
            var old = storage.createMenu(13, owner.getInventory(), owner);
            helper.assertTrue(old != null && old.stillValid(owner), "容器未复原");
            storage.setItem(0, new ItemStack(Items.GOLD_INGOT));
            var mixed = storage.saveWithoutMetadata();
            mixed.putString("LootTable", "minecraft:empty");
            storage.load(mixed);
            helper.assertTrue(storage.isEmpty() && !storage.saveWithoutMetadata().contains("LootTable"),
                    "延迟战利品和旧库存同时生效");
            helper.setBlock(rel, Blocks.AIR);
            helper.setBlock(rel, block);
            helper.assertTrue(!old.stillValid(owner), "同坐标重新放置容器时复用了旧菜单");
            helper.setBlock(rel, Blocks.AIR);
        }
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 40)
    public static void carriedOrbAndSaddle(GameTestHelper helper) {
        Player owner = helper.makeMockSurvivalPlayer();
        Player other = helper.makeMockSurvivalPlayer();
        var level = helper.getLevel();
        var attacker = EntityType.ZOMBIE.create(level);
        var first = TheDeepVoidModEntities.SOUL_ORB.get().create(level);
        var second = TheDeepVoidModEntities.SOUL_ORB.get().create(level);
        helper.assertTrue(first != null && second != null && first.startRiding(owner, true)
                && second.startRiding(other, true), "灵魂球挂载失败");
        var source = level.damageSources().mobAttack(attacker);
        owner.setAbsorptionAmount(4.0F);
        owner.hurt(source, 2.0F);
        owner.hurt(source, 1.0F);
        helper.assertTrue(!first.isRemoved() && !second.isRemoved(), "吸收或无敌帧期间碎球");
        owner.invulnerableTime = 0;
        owner.setAbsorptionAmount(0.0F);
        float before = owner.getHealth();
        owner.hurt(source, 2.0F);
        helper.assertTrue(owner.getHealth() < before && first.isRemoved() && !second.isRemoved(), "有效伤害没有精确结算携带的灵魂球");
        second.discard();

        var active = UUID.randomUUID();
        String flag = TdvBugFixHelper.has1996Content() ? "eyekinSummoned" : "deep_void:eyekinSummoned";
        ItemStack saddle = new ItemStack(TheDeepVoidModItems.EYEKIN_SADDLE.get());
        saddle.getOrCreateTag().putUUID("tdvbugfix_eyekin_uuid", active);
        saddle.getOrCreateTag().putBoolean(flag, true);
        ItemStack unrelated = saddle.copy();
        unrelated.getOrCreateTag().putUUID("tdvbugfix_eyekin_uuid", UUID.randomUUID());
        owner.getInventory().setItem(0, saddle);
        owner.getInventory().setItem(1, unrelated);
        TdvBugFixHelper.clearEyekinSaddle(owner, active);
        helper.assertTrue(!saddle.getTag().getBoolean(flag) && !saddle.getTag().hasUUID("tdvbugfix_eyekin_uuid")
                && unrelated.getTag().getBoolean(flag), "坐骑死亡清理了错误的鞍");
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 40)
    public static void choiceMenuIdentity(GameTestHelper helper) {
        var player = new FakePlayer(helper.getLevel(), new GameProfile(UUID.randomUUID(), "tdv-choice"));
        var pos = helper.absolutePos(new BlockPos(1, 1, 1));
        int x = pos.getX(), y = pos.getY(), z = pos.getZ();
        helper.assertTrue(!TdvBugFixHelper.validChoice(player, "first_choice", 0, x, y, z), "未打开菜单时不应接受选择");
        for (String stage : List.of("first_choice", "second_choice", "third_choice")) {
            var type = ForgeRegistries.MENU_TYPES.getValue(new ResourceLocation("the_deep_void", stage));
            helper.assertTrue((type != null) == TdvBugFixHelper.has1996Content(), "选择菜单注册与原作版本不符");
            if (type == null) {
                continue;
            }
            var buffer = new FriendlyByteBuf(Unpooled.buffer());
            try {
                player.containerMenu = type.create(15, player.getInventory(), buffer.writeBlockPos(pos));
                helper.assertTrue(TdvBugFixHelper.validChoice(player, stage, 2, x, y, z)
                        && !TdvBugFixHelper.validChoice(player, stage, 3, x, y, z)
                        && !TdvBugFixHelper.validChoice(player, stage, 0, x + 1, y, z)
                        && !TdvBugFixHelper.validChoice(player, "void_bag_gui", 0, x, y, z), "选择菜单校验错误：" + stage);
            } finally {
                player.containerMenu = player.inventoryMenu;
                buffer.release();
            }
        }
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 40)
    public static void brokenArmorAmplifier(GameTestHelper helper) {
        var player = helper.makeMockSurvivalPlayer();
        var effect = TheDeepVoidModMobEffects.BROKEN_ARMOR.get();
        var armor = player.getAttribute(Attributes.ARMOR);
        var id = UUID.fromString("9cceef6b-390b-4032-9fad-e970a9faebbd");
        effect.addAttributeModifiers(player, player.getAttributes(), 1);
        var modifier = armor.getModifier(id);
        double expected = Math.min(1.0, DeepVoidConfigConfiguration.BROKENARMORAMPLIFIER.get()
                * (TdvBugFixHelper.has1996Content() ? 1.2 : 1.0));
        helper.assertTrue(modifier != null && Math.abs(modifier.getAmount() + expected) < 0.000001, "破甲倍率未按原作版本生效");
        effect.removeAttributeModifiers(player, player.getAttributes(), 1);
        helper.assertTrue(armor.getModifier(id) == null, "移除破甲后仍残留修饰符");
        helper.succeed();
    }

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
     * 2. 遍历各版本全部注册方块，校验 100% 均具备有效地图色（非 MapColor.NONE）。
     */
    @GameTest(template = "empty", timeoutTicks = 40)
    public static void verifyAllBlockMapColors(GameTestHelper helper) {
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
        int expected = TdvBugFixHelper.has1996Content() ? 470 : 473;
        helper.assertTrue(total == expected, "注册方块数量不符：" + total + " / " + expected);
        helper.assertTrue(missing.isEmpty(), "仍有 " + missing.size() + " 个方块返回 MapColor.NONE：" + missing);
        helper.succeed();
    }

    /**
     * 3. 遍历各版本全部注册实体，校验追踪半径收敛至 [4, 10] 区块且关键 MobCategory 修正到位。
     */
    @GameTest(template = "empty", timeoutTicks = 40)
    public static void verifyAllEntityTrackingAndCategories(GameTestHelper helper) {
        int total = 0;
        List<String> outOfRange = new ArrayList<>();
        for (RegistryObject<EntityType<?>> entry : TheDeepVoidModEntities.REGISTRY.getEntries()) {
            total++;
            int range = entry.get().clientTrackingRange();
            if (range < 4 || range > 10) {
                outOfRange.add(entry.getId() + "=" + range);
            }
        }
        int expected = TdvBugFixHelper.has1996Content() ? 192 : 190;
        helper.assertTrue(total == expected, "注册实体数量不符：" + total + " / " + expected);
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
     * 4. 校验 6 个高阶矿石/金属块标准挖掘等级标签、无碰撞方块、红门透光、WatcherOnBlock 安全信号及全部方块实体加固。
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

        // 4.5 逐项核对方块实体注册与对应方块，新版增加两种鱼笼并删除深坑铁栏。
        int expected = TdvBugFixHelper.has1996Content() ? 15 : 14;
        helper.assertTrue(TheDeepVoidModBlockEntities.REGISTRY.getEntries().size() == expected,
                "方块实体类型数量不符：" + TheDeepVoidModBlockEntities.REGISTRY.getEntries().size());
        Map<BlockEntityType<?>, Block> storageBlocks = new LinkedHashMap<>();
        for (var entry : TheDeepVoidModBlockEntities.REGISTRY.getEntries()) {
            Block block = ForgeRegistries.BLOCKS.getValue(entry.getId());
            helper.assertTrue(block != null && entry.get().isValid(block.defaultBlockState()), "没有匹配方块：" + entry.getId());
            storageBlocks.put(entry.get(), block);
        }
        for (Map.Entry<BlockEntityType<?>, Block> pair : storageBlocks.entrySet()) {
            BlockEntity be = pair.getKey().create(absPos, pair.getValue().defaultBlockState());
            helper.assertTrue(be != null, "无法实例化方块实体：" + pair.getValue());
            if (be instanceof WorldlyContainer wc) {
                int[] first = wc.getSlotsForFace(Direction.DOWN);
                int[] second = wc.getSlotsForFace(Direction.DOWN);
                helper.assertTrue(first == second, "方块实体 getSlotsForFace 未缓存复用数组：" + be.getClass().getSimpleName());
                var side = be.getCapability(ForgeCapabilities.ITEM_HANDLER, Direction.DOWN);
                var direct = be.getCapability(ForgeCapabilities.ITEM_HANDLER, null);
                if (first.length > 0) {
                    helper.assertTrue(first.length == wc.getContainerSize() && side.isPresent() && direct.isPresent(), "存取能力缺失");
                    be.onChunkUnloaded();
                    helper.assertTrue(!side.isPresent() && !direct.isPresent(), "卸载后仍有有效的物品能力");
                    be.reviveCaps();
                    var restored = be.getCapability(ForgeCapabilities.ITEM_HANDLER, Direction.DOWN);
                    helper.assertTrue(restored.isPresent() && restored != side, "侧面能力未恢复");
                    be.setRemoved();
                    be.clearRemoved();
                    helper.assertTrue(!restored.isPresent() && be.getCapability(ForgeCapabilities.ITEM_HANDLER, null).isPresent()
                            && be.getCapability(ForgeCapabilities.ITEM_HANDLER, Direction.UP).isPresent(), "重新挂载时未恢复容器");
                }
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
     * 6. 校验 4 个 /kill 免疫实体修复、Better Combat JSON 严格解析、48 张战利品表、当前版本的结构 NBT、进度空守卫与 workQueue 加固。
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
                if (tableName.equals("executioner")) {
                    helper.assertTrue(content.contains("the_deep_void:empty_rune") == TdvBugFixHelper.has1996Content(),
                            "处刑者掉落表与当前原作版本不匹配");
                }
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
            if (TdvBugFixHelper.has1996Content() && structName.equals("hivemind_chamber")) {
                helper.assertTrue(server.getResourceManager().getResource(new ResourceLocation(
                        "the_deep_void", "structures/hivemind_chamber.nbt")).isEmpty(), "补丁不应恢复已删除的旧结构");
                continue;
            }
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
     * 8. 校验 MCR-61：全部有存储槽的自定义容器菜单的 moveItemStackTo 在堆叠合并分支均向 Slot#mayPlace 传入待移入栈 incomingStack，
     * 不再误传槽内已有物品栈或 ItemStack.EMPTY。
     */
    @GameTest(template = "empty", timeoutTicks = 40)
    public static void verifyContainerMoveItemStackToMayPlaceArg(GameTestHelper helper) {
        Player player = helper.makeMockSurvivalPlayer();
        List<AbstractContainerMenu> menus = new ArrayList<>(List.of(
                new NecrosedSkinBackpackGUIMenu(0, player.getInventory(), null),
                new SoulForgeGUIMenu(0, player.getInventory(), null),
                new UndertakerTradeGuiMenu(0, player.getInventory(), null),
                new VoidBagGuiMenu(0, player.getInventory(), null)
        ));
        if (TdvBugFixHelper.has1996Content()) {
            for (String path : List.of("fish_trap", "fish_trap_bone")) {
                var type = ForgeRegistries.MENU_TYPES.getValue(new ResourceLocation("the_deep_void", path));
                helper.assertTrue(type != null, "未注册鱼笼菜单：" + path);
                menus.add(type.create(0, player.getInventory(), null));
            }
        }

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
