# Mutant More Modern Compatibility (Unofficial)

**Unofficial compatibility add-on for [Mutant More](https://www.curseforge.com/minecraft/mc-mods/new-mutant-more) by Alexander's Fun and Games.** ([Original License](https://www.curseforge.com/minecraft/mc-mods/new-mutant-more/license))

Target runtime: Minecraft `1.21.1` / NeoForge (`21.1.267`) / Java `21` (Client & Server).

## Installation

1. Install **[HPSlib](https://www.curseforge.com/minecraft/mc-mods/hpslib)** (`1.11.1` or newer) on both client and server.
2. Place this add-on together with the unmodified official **[Mutant More 1.20.1 early_access-2.0.0](https://www.curseforge.com/minecraft/mc-mods/new-mutant-more/files/7404733)** (`mutantmore-1.20.1-early_access-2.0.0.jar`) in the `mods/` directory on both client and server.
3. *(Optional)* Install **JEI** for multi-step Formula Y / Compound Z brewing and mob mutation recipe lookup, and **Jade** for boss shield counts, rage/revive states, Rodling status, and temporary quicksand info.

This repository and its builds bundle **zero** original textures, models, audio, structures, or code from Mutant More. HPSlib validates and isolates the user-supplied original archive at launch so local resources are loaded without redistributing original assets.

## Highlights

- **Derelict Laboratories & Mutation Brewing**: Laboratory Explorer Map from Wandering Traders, underground laboratories, Formula Y & Compound Z multi-step brewing, and mob mutation.
- **Mutant Bosses & Minions**: Mutant Wither Skeleton, Mutant Blaze (rotating shields), Mutant Shulker, Mutant Husk, Mutant Hoglin, Mutant Frozen Zombie, Mutant Jungle Zombie, Mutant Phantom, Rodlings, Mutant Shulker Turrets, Sentry Vines, and Concoction W.
- **Boss Gear & Devices**: Withered Scimitar, Mutant Wither Skeleton Armor, Wither Bombs, Hog Helm/Hoglance/Hogfist Gauntlet, Husk Hammer, Sand Cannon, Desert Horn, Mutant Jungle Zombie Arm, Leafblower, dyeable Mutant Shulker Shield, Mutant Blaze Shields, Adaptive Crossbow & Icicle Ammo Charge, Heatstorm/Snowstorm Generators, and Freezing Fans.
- **World Safety**: Respects `/gamerule mobGriefing false`, per-entity `grief` config toggles, NeoForge block-break hooks, and one-time stat attribute application.

## Building

Requires JDK 21. By default Gradle looks for `HPSlib` in the sibling workspace; when building standalone, pass `-PhpslibDir=<path>` (and optionally `-PhpslibJar=<path>`):

```powershell
.\gradlew.bat compileJava processResources compileHpsBootstrapJava processHpsBootstrapResources
```

## Credits

**Thanks to Alexander's Fun and Games for creating [Mutant More](https://www.curseforge.com/minecraft/mc-mods/new-mutant-more).** Please support the original author by downloading Mutant More from its official CurseForge page.

---

# 更多突变生物高版本兼容附属（非官方）

**原作 [Mutant More（更多突变生物）](https://www.curseforge.com/minecraft/mc-mods/new-mutant-more) 由 Alexander's Fun and Games 创作。**（[原作协议](https://www.curseforge.com/minecraft/mc-mods/new-mutant-more/license)）

运行环境：Minecraft `1.21.1` / NeoForge（`21.1.267`）/ Java `21`（客户端与服务端通用）。

## 安装方法

1. 在客户端与服务端安装 **[HPSlib](https://www.curseforge.com/minecraft/mc-mods/hpslib)**（`1.11.1` 及以上版本）。
2. 将本附属与未经修改的官方原版 **[Mutant More 1.20.1 early_access-2.0.0](https://www.curseforge.com/minecraft/mc-mods/new-mutant-more/files/7404733)**（保留文件名 `mutantmore-1.20.1-early_access-2.0.0.jar`）一同放入客户端与服务端的 `mods/` 根目录。
3. *(可选)* 安装 **JEI** 查询配方 Y / 复合物 Z 多步酿造与生物突变规则；安装 **Jade** 查看首领护盾层数、狂怒、剩余复活次数、小烈焰人状态与临时流沙信息。

本仓库与构建产物**不包含**任何原模组贴图、模型、音频、结构或源码；HPSlib 会在启动阶段校验并隔离玩家自备的原包，仅在本地读取资源与数据，不进行原包二次分发。

## 鸣谢

**感谢 Alexander's Fun and Games 创作了原版 [Mutant More（更多突变生物）](https://www.curseforge.com/minecraft/mc-mods/new-mutant-more)。** 欢迎前往官方页面下载并支持原作者。
