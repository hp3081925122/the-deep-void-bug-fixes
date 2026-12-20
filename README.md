# The Deep Void Bug Fixes

Patch **1.0.7** supports The Deep Void **1.99.5 and 1.99.6** on Minecraft 1.20.1 Forge. Install the patch together with The Deep Void and GeckoLib on the server and on each client. Tested with Forge 47.4.23, Java 17 and GeckoLib 4.8.3.

**Back up your saves.** The [upstream 1.99.6 release notes](https://modrinth.com/mod/sombrius-the-deep-void/version/cLBb1Zsf) warn that opening old worlds with that release can corrupt them. Keep a 1.99.5 world on 1.99.5. Start a new world for 1.99.6.

## What the patch covers

- Dedicated server startup, work queue failures, variable synchronization, biome and dimension transitions.
- Fallback backgrounds for the Soul Forge and Void Crate screens missing from The Deep Void 1.99.6.
- Undertaker trades use a separate inventory, so nearby containers keep their contents and unspent coins return to the player.
- Soul Forge crafting, backpacks, locks, loot tables, item handlers and menu validation.
- Entity tracking, projectile lifetime, combat effects, boss encounters, world generation and block behavior.
- HUDs, models, tooltips, client resource overrides and streamed audio.

The patch detects the installed upstream content and selects the matching data and resource packs. Restart after changing registration settings in `thedeepvoidbugfix-common.toml`. Client settings are in `thedeepvoidbugfix-client.toml`.

---

# 深渊虚空漏洞修复

**1.0.7** 支持 Minecraft 1.20.1 Forge 上的深渊虚空 **1.99.5 和 1.99.6**。客户端和服务端均需安装原作、GeckoLib 与本补丁。测试环境使用 Forge 47.4.23、Java 17 和 GeckoLib 4.8.3。

**务必先备份存档。** [原作 1.99.6 发布说明](https://modrinth.com/mod/sombrius-the-deep-void/version/cLBb1Zsf) 提醒用新版打开旧世界可能损坏存档。已有的 1.99.5 世界请继续使用原作 1.99.5，游玩 1.99.6 请新建世界。补丁会自动选择匹配的资源和数据，不提供存档转换功能。

- 为原作 1.99.6 补齐灵魂熔炉、虚空箱（Void Crate）的背景，1.99.5 仍使用原有纹理。
- 入殓师交易使用独立库存，避免同位置的容器被改写，关窗时退还剩余货币。
- 修复灵魂熔炉预览泄漏、重复取锭、容器锁和旧菜单绑定问题，兼容新版骨质鱼笼、暗钢鱼笼及选择界面。
- 修复无敌帧内误碎灵魂球、眼魔鞍状态、破甲倍率、武器套装加成及原作更新后的掉落覆盖问题。
- 保留专服稳定性、任务队列、实体追踪、弹射物、渲染、世界生成等修复，补充长音频流式播放。

通用配置为 `thedeepvoidbugfix-common.toml`，客户端配置为 `thedeepvoidbugfix-client.toml`。修改方块构造或实体注册开关后请重启。两版原作的检查结果与范围见[扫描与修复记录](扫描与修复记录.md)。

## 开发与验证

在 `1201-forge-thedeepvoidbugfix` 中使用 JDK 17。将原作 JAR 按 `the_deep_void-1.99.5.jar` 和 `the_deep_void-1.99.6.jar` 命名，放到 `build.gradle` 配置的本地依赖目录。编译基线为 1.99.5。正式包只需构建一次，两个原作版本共用。

```powershell
.\gradlew.bat jar
.\gradlew.bat runGameTestServer
.\gradlew.bat '-PtdvRuntime=1.99.6' runGameTestServer
```

更换原作版本时务必使用独立的测试目录和新世界。
