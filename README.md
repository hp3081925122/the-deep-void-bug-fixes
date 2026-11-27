# The Deep Void Bug Fixes

A comprehensive bug-fix, stability, compatibility, and performance patch mod for **The Deep Void (`1.99.5`, Minecraft 1.20.1 Forge)**.

Based on a 100% class-by-class audit of all **3,118** classes, **2,695** datapack files, and **5,169** client assets in The Deep Void, this patch ships **275 Mixins** (233 common + 42 client), **94 datapack overrides**, and an **8-file top-priority built-in client resource override pack**, with modular switches in `thedeepvoidbugfix-common.toml` and `thedeepvoidbugfix-client.toml`.

## Highlights
- **Core & Dedicated Server Stability**: Hardens `workQueue`, thread-safe startup registrations (`ComposterBlock`, `GameRules`, `ItemBlockRenderTypes`), dedicated server `Screen`/`Minecraft` client-class isolation across 57 item tooltips & `ItemAnimationFactory`, FakePlayer null-channel safety, `PlayerAdvancements` null guard, and `WIN_GAME` cross-dimension transfer fixes.
- **Anti-Dupe & Container Security**: Hardens all 12 keybinding packets and 4 GUI packets; fixes Undertaker cross-container item duplication, Soul Forge & Undertaker `onTake` 0-cost duping, portable crafting table remote exploits, `NecrosedSkinBackpack` anvil NPE & nesting exploits, `ItemStack.EMPTY` singleton corruption, `MountFly` duplication/theft, `AncientPot` & `MistedHeart` dupes, and `Bismuth` XP bottle exploits.
- **Blocks, Tools, Map Visibility & Worldgen**: Assigns `MapColor` to all 299 visible `MapColor.NONE` blocks; removes 6 hardcoded tool checks and supplements standard tags; restores 3 broken `mineBlock` tools; secures all 14 BlockEntities; hardens `StructureFeature`, cleans 13 active structure NBTs, and clamps 6 oversized `delta_feature` configs.
- **Entities, Combat, Bosses & Effects**: Normalizes 190 entity tracking ranges and 57 misclassified `MobCategory` entries; hardens 54 `AbstractArrow` projectiles and 108 constant-size `GeoEntity` dimension refreshes; fixes Soul Orb shatter lag, Primordial Bone Crawler softlocks, Stalker crashes, `VoidCloak` creative escalation, `Ichor Greatsword` wrong-UUID bonus, `Knightfish` `-99` hunger underflow, `MobEffect` early-expiration & `applyEffectTick` `CME` interruptions, double teleports, and dynamic random loop bounds.
- **Client Rendering, Assets & Localization**: Optimizes 3 GeckoLib animation factories, switches 112 opaque Geo renderers to `entityCutoutNoCull` (preserving translucent entities), fixes 7 GeoModel `"Head"` bone names, caches 3D armor & 12 `MobRenderer` `bakeLayer` calls, fixes 10 HUD overlays, 15 `ViewportEvent` fog leaks, 4 malformed custom models, streams 5 large music tracks, and fills 162 blank `zh_cn.json` entries plus hardcoded English tooltips/JEI titles.

See [扫描与修复记录.md](扫描与修复记录.md) for the complete technical audit and `MCR-01` ~ `MCR-56` verification checklist.

---

# The Deep Void Bug Fixes（深渊虚空漏洞修复）

面向 **The Deep Void（深渊虚空 `1.99.5`，Minecraft 1.20.1 Forge）** 的专项漏洞修复、兼容性加固与性能优化补丁模组。

基于对原模组全部 **3,118** 个顶层类、**2,695** 份数据包与 **5,169** 份客户端资源的 100% 深度审计，共包含 **275 个 Mixin**（通用 233 + 客户端 42）、**94 份数据包覆写** 与 **8 份高优先级内置客户端覆盖资源包**，提供 `thedeepvoidbugfix-common.toml` 与 `thedeepvoidbugfix-client.toml` 模块化开关。

完整扫描基线、社区反馈核实记录、配置说明与 `MCR-01` ~ `MCR-56` 终审表见 [扫描与修复记录.md](扫描与修复记录.md)。
