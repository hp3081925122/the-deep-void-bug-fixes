package com.hp.thedeepvoidbugfix.helper;

import net.minecraft.world.entity.MobCategory;

import java.util.HashMap;
import java.util.Map;

/**
 * TheDeepVoidModEntities 注册期静态覆写表（独立类加载，避免在目标类 &lt;clinit&gt; 中途调用 register 时
 * 因 Mixin 静态块被追加至 &lt;clinit&gt; 尾部而读取到 null）。
 */
public final class TdvEntityRegistrationHelper {

    private static final Map<String, Integer> TRACKING_RANGE_OVERRIDES = new HashMap<>(256);
    private static final Map<String, MobCategory> CATEGORY_OVERRIDES = new HashMap<>(96);

    static {
        // 1.99.6 新增的四个实体沿用同类的追踪距离，涟漪是水面特效。
        putTracking(10, "first_weaver");
        putTracking(8, "chest_mimic");
        putTracking(6, "ripple", "void_spit");
        putCategory(MobCategory.MISC, "ripple");

        // 10 区块追踪半径（18 个）：Boss、迷你 Boss、大型远距追踪怪与神庙远景唤醒体
        putTracking(10,
                "amalgam", "apostle_boss", "everhunger", "executioner", "false_hydra",
                "flail_executioner", "flesh_worm", "ghostly_nightmare", "hive_watcher",
                "idling_apostle", "masked_hunter", "misanthropic_hivemind", "primordial_bone_crawler",
                "stalker", "voidborn", "warden_of_the_pit", "watching_stalker", "weaver_of_souls_boss"
        );

        // 8 区块追踪半径（78 个）：常规生物、地牢守卫、可驯服生物、坐骑、NPC 与常规唤醒体
        putTracking(8,
                "abductor", "alpha_bone_crawler", "baby_bone_crawler", "beholder", "big_eye",
                "big_overseer", "black_fly", "bog_walker", "bone_crawler", "built_big_overseer",
                "built_big_overseer_pillar", "built_overseer", "built_overseer_pillar", "centigaze",
                "centigaze_hidden", "chained_weaver", "cross_eyes", "damned", "death_maw",
                "death_maw_hidden", "death_vulture", "devourer", "eye_of_the_watcher", "eyekin",
                "eyekin_flying", "false_hydra_arm", "false_hydra_singing", "flesh_cube",
                "flesh_lamprey", "fool_eater", "forsaken", "four_eyes", "gaoler",
                "giant_bone_crawler_egg", "goo_spitter", "gore_expectorator", "gore_lurker",
                "gravekeeper", "hive_brain", "hollowed", "licker", "lurker", "mad_cultist",
                "maggot", "maniac", "mimic", "mother_bone_crawler", "mourner", "multiple_eyes",
                "muzzled_death_vulture", "overseer", "overseer_big_pillar", "overseer_pillar",
                "penitent", "pit_prisoner", "preserver", "prison_guard", "prisoner",
                "rideable_eyekin", "rideable_flying_eyekin", "roamer", "rooted", "rotten_corpse",
                "rotten_cult_member", "saw_thrower", "scarecrow", "seeker", "shank_prisoner",
                "skull_smasher", "sleeping_primordial_crawler", "small_flesh_cube", "spore_spewer",
                "summoned_devourer", "swarmer", "undertaker", "void_dweller", "void_tentacle",
                "wanderer"
        );

        // 6 区块追踪半径（94 个）：全部 54 种弹射物及 40 种特效、陷阱、障碍物与幽灵（同步修复 14 个 1 区块隐身实体）
        putTracking(6,
                "acid_spit", "ambrosia_cloud", "ambrosia_spit", "apostle_clone", "barbed_arrow",
                "big_shade_arrow", "blood_spike", "blood_spit", "bloodshot",
                "bloodthirsty_claws_blood_spit", "bone_ball_projectile", "bone_blockade",
                "bone_boulder", "bone_cage", "bone_cage_closed", "bone_saw", "bright_flare_shot",
                "cathedral_ghost", "dark_dagger", "dark_knife", "dark_steel_flail",
                "dark_steel_saw", "dooming_coffin", "dooming_tombstone",
                "executioner_dark_steel_flail", "falling_corpse", "flare", "flesh_arrow",
                "flesh_fangs", "flesh_flare_shot", "ghost", "giant_bone_spike",
                "giant_shadow_hand", "golden_bloodshot", "golden_flare_shot", "golden_rot_arrow",
                "goo_block", "grabbing_hands", "greater_xp_bottle", "grim_hook", "hand_spawn",
                "hive_fangs", "hivemind_tentacles", "hook", "hook_end", "ichor_cloud",
                "ichor_flame_shot", "ichor_flare_shot", "ichor_spit", "invisible", "iron_spike",
                "kunai", "lasting_shadow_hand", "lavendite_shard_proj", "light",
                "maniac_shotgun_pellet", "marrow_roots", "marrow_roots_spawn", "needlefish_proj",
                "peril_bullet", "peril_bullet_no_cooldown", "player_cage", "poison_knife",
                "pus_ball_projectile", "red_flare_shot", "rooted_clone", "rot_knife",
                "rotten_dart_projectile", "shade_arrow", "shadow_arrow", "shadow_hand",
                "shotgun_pellet", "soul_fused_shot", "soul_hook", "soul_orb", "spawn_bone_spikes",
                "spite_arrow", "stalker_treat_thrown", "sulfur_bomb_proj", "sulfur_flare_shot",
                "sulfur_tnt_entity", "summoned_hive_fangs", "summoned_shadow_hand",
                "throwable_ichor_proj", "thrown_noxious_brew", "thumper_entity", "void_arrow",
                "void_pellet", "voidborn_tentacles", "voidrium_flare_shot", "watcher_blockade",
                "watcher_teeth", "xp_flare_shot", "xray"
        );

        // MONSTER -> MISC（46 个）：特效、光源、爆炸物、伪投射物、陷阱障碍、技能召唤物与 Boss 唤醒体
        putCategory(MobCategory.MISC,
                "ambrosia_cloud", "apostle_clone", "bone_blockade", "bone_cage",
                "bone_cage_closed", "bone_saw", "chained_weaver", "dark_steel_flail",
                "dark_steel_saw", "dooming_coffin", "dooming_tombstone",
                "executioner_dark_steel_flail", "eye_of_the_watcher", "falling_corpse",
                "false_hydra_singing", "flesh_fangs", "giant_bone_crawler_egg", "giant_bone_spike",
                "giant_shadow_hand", "grabbing_hands", "hand_spawn", "hive_brain", "hive_fangs",
                "hivemind_tentacles", "hook_end", "ichor_cloud", "idling_apostle",
                "lasting_shadow_hand", "light", "marrow_roots", "marrow_roots_spawn",
                "player_cage", "rooted_clone", "shadow_hand", "sleeping_primordial_crawler",
                "soul_orb", "spawn_bone_spikes", "sulfur_tnt_entity", "summoned_devourer",
                "summoned_hive_fangs", "summoned_shadow_hand", "thumper_entity",
                "voidborn_tentacles", "watcher_blockade", "watcher_teeth", "xray"
        );

        // MONSTER -> CREATURE（9 个）：和平交易 NPC、被动可驯服生物、玩家坐骑与建造守卫
        putCategory(MobCategory.CREATURE,
                "built_big_overseer", "built_big_overseer_pillar", "built_overseer",
                "built_overseer_pillar", "muzzled_death_vulture", "rideable_eyekin",
                "rideable_flying_eyekin", "undertaker", "wanderer"
        );

        // MONSTER -> AMBIENT（2 个）：无攻击性环境幽灵
        putCategory(MobCategory.AMBIENT,
                "cathedral_ghost", "ghost"
        );
    }

    private TdvEntityRegistrationHelper() {
    }

    private static void putTracking(int chunks, String... ids) {
        for (String id : ids) {
            TRACKING_RANGE_OVERRIDES.put(id, chunks);
        }
    }

    private static void putCategory(MobCategory category, String... ids) {
        for (String id : ids) {
            CATEGORY_OVERRIDES.put(id, category);
        }
    }

    public static Integer getTrackingRangeOverride(String registryName) {
        return TRACKING_RANGE_OVERRIDES.get(registryName);
    }

    public static MobCategory getCategoryOverride(String registryName) {
        return CATEGORY_OVERRIDES.get(registryName);
    }
}
