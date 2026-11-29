**The Deep Void Bug Fixes** is a non-invasive bug-fix, security, and performance addon for **The Deep Void**, fixing crashes, dupes, Boss soft-locks, lag spikes, and broken assets while preserving original gameplay.

## What It Fixes
- **Crashes & Dedicated Server**: Fixes client-class crashes across tooltips and procedures, startup races, delayed-task leaks, FakePlayer/advancement/variable NPEs, and broken End Poem transfers.
- **Anti-Dupe & Containers**: Blocks trade/forge 0-cost dupes, mount theft/duplication, portable crafting exploits, and hopper item voiding; hardens the Necrosed Skin Backpack against anvil crashes and nesting.
- **Bosses, Combat & Entities**: Fixes Stalker crashes, Primordial Bone Crawler soft-locks, Void Cloak Creative/Spectator exploits, damage-reflection loops, weapon-damage bugs, early potion triggers, and oversized tracking ranges.
- **Maps, Tools & Worldgen**: Adds map colors to 299 invisible blocks, replaces hardcoded tool checks with standard tags (restoring broken tool effects), fixes far-chunk errors, adds Looting to 48 loot tables, and cleans Better Combat / JEI warnings.
- **Rendering, Audio & Localization**: Optimizes GeckoLib renderers and model caches, fixes HUD/fog OpenGL and memory leaks, streams 5 oversized music tracks properly, repairs broken models, and completes missing translations.

Configurable in `thedeepvoidbugfix-common.toml` and `thedeepvoidbugfix-client.toml`.  
Source Code: https://github.com/hp3081925122/the-deep-void-bug-fixes

---

**The Deep Void Bug Fixes（深渊虚空 Bug 修复）** 是面向 **深渊虚空（The Deep Void）** 的非侵入式漏洞修复与性能优化补丁模组，在保留原版玩法与美术风格的前提下修复崩服、复制漏洞、Boss 软锁、卡顿与资源缺陷。

## 修复内容
- **崩服与专用服务端安全**：修复物品提示与过程导致的专服崩溃、启动并发竞态、延迟队列泄漏、假玩家/进度/变量空指针，以及跨维传送误触发终末之诗的问题。
- **防刷物与容器安全**：封堵入殓师/灵魂熔炉 0 成本刷物、坐骑复制/抢夺、随身工作台越权与漏斗吞物，并加固坏死皮背包防止铁砧崩溃与容器套娃。
- **Boss、战斗与实体优化**：修复潜行者崩溃、原始骨爬虫软锁、虚空斗篷提权、反伤递归、武器永久叠伤与药水提前引爆，并收敛超大追踪半径与错误分类。
- **地图、工具与世界生成**：为 299 个隐形方块补齐地图色，改用标准挖掘标签并救活失效工具效果，消除远区块报错，为 48 张生物表补齐抢夺加成并清理 JEI/Better Combat 告警。
- **渲染、音频与汉化**：优化 GeckoLib 渲染并缓存模型，修复 HUD/雾效 OpenGL 与内存泄漏，为 5 首超大背景音乐启用流式加载，修复损坏模型并补全缺失中英文译文。

可在 `thedeepvoidbugfix-common.toml` 与 `thedeepvoidbugfix-client.toml` 中独立开关。  
源码仓库：https://github.com/hp3081925122/the-deep-void-bug-fixes
