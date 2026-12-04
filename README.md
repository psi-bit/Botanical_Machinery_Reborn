# 植物机械:重生 / Botanical Machinery Reborn

---

## 项目介绍 / Introduction

植物机械:重生（Botanical Machinery: Reborn）是把 MelanX 的经典植物魔法附属模组 **植物机械（Botanical Machinery）** 移植到 **Minecraft 1.12.2**（Forge 14.23.5.2860，协议 / License: MIT）的重生版本。原作基于 Minecraft 1.15.2，本移植以 **植物魔法（Botania 1.12.2）** 为主模组，把原作的八台自动化机器逐台对照上游源码与 Botania 配方表还原：机器读取的是 Botania 自己的配方集合（魔力灌注、符文祭坛、花瓣、植物酿造、精灵交易），所以原作能做的配方，这里一台不少。

Botanical Machinery Reborn is a revival port of MelanX's Botania addon **Botanical Machinery** to **Minecraft 1.12.2** (Forge 14.23.5.2860, licensed under MIT). The original targets Minecraft 1.15.2; this port runs on **Botania 1.12.2** and rebuilds all eight automation machines against the upstream source and Botania's own recipe registries, so nothing the original could craft is missing here.

核心内容 / Highlights:

- **八台机器**：机械白雏菊、机械魔力池、机械符文祭坛、机械植物酿造台、机械花药台、工业凝聚板、微型精灵门、魔力存储盒（含创造版）
- **原料级配方复用**：直接读取 `BotaniaAPI` 的魔力灌注 / 符文祭坛 / 花瓣 / 酿造 / 精灵交易配方列表，Botania 或其附属新增的配方会自动出现在机器里
- **工作台式一次性结算**：材料与魔力在同一 tick 一起扣除，成品立刻记入 NBT；魔力不足或输出位不足时机器完全不启动，一分不扣
- **火花供能**：每台机器实现 `IManaPool` + `ISparkAttachable`，聚集 / 扩散火花可直接挂在机器上
- **完整 GUI**：8 套界面，槽位、进度箭头、魔力/水量条、物品悬停提示全部按上游 1.15.2 的布局复刻
- **JEI 联动**：对着机器按 `R` 或点击界面里的箭头，直接跳到 Botania 对应的配方页；工业凝聚板另带一个独立的泰拉钢锭配方页
- **中英双语**：`zh_cn` / `en_us` 均完整

---

## 项目图片 / Screenshots

### 机器界面 / Machine GUIs

![机器界面布局](docs/images/gui-gallery.png)

---

## 已实现物品 / Implemented Items

以下为模组中的全部物品与方块 / All items and blocks in the mod: 10 个方块 + 1 个独立物品。

### 材料 / Materials

| 名字 Name | 用途 Purpose | 获取途径 Obtainment |
| --- | --- | --- |
| 魔力绿宝石 / Mana Emerald | 魔力绿宝石块的合成材料 | 植物魔法魔力池灌注：绿宝石 + 8,000 mana（机械魔力池同样可用） |
| 魔力绿宝石块 / Mana Emerald Block | 存储方块与装饰方块 | 9 个魔力绿宝石合成；或用绿宝石块 + 72,000 mana 灌注 |

### 机器 / Machines

| 名字 Name | 用途 Purpose | 魔力 / 水量 Cost | 耗时 Time | 界面 GUI |
| --- | --- | --- | --- | --- |
| 机械白雏菊 / Mechanical Daisy | 自动执行白雏菊转化（地狱岩→圆石、灵魂沙→沙、冰→浮冰、烈焰网→黑曜石、水→雪等） | 无 mana，仅耗材料 | 随配方 `getTime()` | ✅ |
| 机械魔力池 / Mechanical Mana Pool | 自动执行魔力灌注（含炼金、化形、共形等催化器配方） | 配方自带 `getManaToConsume()` | 即时（同 tick） | ✅ |
| 机械符文祭坛 / Mechanical Runic Altar | 自动合成符文，最多 16 份材料同时排队 | 魔力 8,000 / 四季 8,000 / 七宗罪 12,000 / 基础 5,200 | 120 tick（6 秒） | ✅ |
| 机械植物酿造台 / Mechanical Brewery | 自动酿造植物药剂，四种容器各有独立时长与价格 | 小瓶 7,000 / 烧瓶 12,000 / 熏香 40,000 / 血坠 40,000 | 7s / 12s / 40s / 40s | ✅ |
| 机械花药台 / Mechanical Apothecary | 用花瓣合成功能花与产能花，功能花优先于产能花 | 每朵 1,000 mB 水 + 1 个种子 | 20 tick（1 秒） | ✅ |
| 工业凝聚板 / Industrial Agglomeration Factory | 魔力钢锭 + 魔力珍珠 + 魔力钻石 → 泰拉钢锭 | 500,000（一次性全额） | 100 tick（5 秒） | ✅ |
| 微型精灵门 / Alfheim Market | 自动执行精灵交易（4 进 1 出） | 500 / 笔 | 即时（同 tick） | ✅ |
| 魔力存储盒 / Mana Battery | 16,000,000 mana 的池子，带物品充放接口，可被火花与魔力发散器直接读写 | 5,000 mana/t 充放 | 持续 | ✅ |
| 创造魔力存储盒 / Creative Mana Battery | 无限魔力源 / 汇，支持魔力手镜等便携设备 | 固定 5,000,000，5,000,000/t | 持续 | ✅（共用存储盒界面） |

> 合成表现状：机械白雏菊已有工作台配方（浮空消音柑 + 源质钢块 ×2 + 高级光环之戒，与上游 1.15.2 一致），两种魔力绿宝石走魔力灌注；其余机器的工作台配方仍在补，当前可在创造模式物品栏直接取得。

### 槽位与自动化接口 / Slots & Automation

| 机器 | 槽位 | 物品输入 | 物品输出 |
| --- | --- | --- | --- |
| 机械白雏菊 | 8 | 上方与四周 | 下方 |
| 机械魔力池 | 3（催化器 / 输入 / 输出） | 上方 | 下方 |
| 机械符文祭坛 | 32（16 进 / 16 出） | 上方 | 下方 |
| 机械植物酿造台 | 8（容器 + 6 材料 + 输出） | 上方与四周 | 下方 |
| 机械花药台 | 21（种子 + 16 花瓣 + 4 输出） | 上方 | 下方 |
| 工业凝聚板 | 4（3 进 / 1 出） | 上方 | 下方 |
| 微型精灵门 | 5（4 进 / 1 出） | 上方 | 下方 |
| 魔力存储盒 | 2（充电 / 放电） | 四周（仅接受 `IManaItem`） | 四周 |

机器四周（水平面）只走 mana，用于其它模组或火花向机器注入魔力。

---

## 结算方式 / Settlement

除两种魔力存储盒外，所有机器都按**工作台**的方式结算：

1. **检查**：配方匹配 → 输出位是否有空 → 魔力（或水）是否足够，三关依次判定；
2. **扣除**：三关全过才在同一 tick 扣掉全部材料与魔力，成品立刻以 `ItemStack` 写进 TileEntity 的 NBT；
3. **投放**：动画结束（即时机器为 0 tick）后放进输出槽；输出槽满则成品留在机器内部等待，不会丢失、不会掉在地上。

任何一关不过，机器完全不动，材料与魔力一点不扣。因为成品从付费那一刻就与配方表、输入槽、剩余魔力解耦，区块卸载、退出重进、服务器重启都不会丢掉已经付过钱的成品。

---

## 测试用的 Forge 版本 / Tested Forge Version

| 项 / Item | 版本 / Version |
| --- | --- |
| Minecraft | 1.12.2 |
| Forge | 14.23.5.2860 |
| 前置 / Dependency | Botania 1.12.2（实测 / tested: `Botania-1.12.2-r1.10-364.4`，必需） |
| 可选 / Optional | JEI 1.12.2（实测 / tested: `jei_1.12.2-4.24.0.1043`，仅用于配方页） |
| Java | **8**（必须 / required） |

---

## 安装方法 / Installation

1. 安装 Minecraft 1.12.2 与对应版本的 Forge（Install Minecraft 1.12.2 and matching Forge）
2. 将 Botania 的 jar 放入 `mods` 文件夹（Put the Botania jar into your `mods` folder）
3. 将本模组的 `BotanicalMachineryReborn-1.0.0.jar` 放入同一 `mods` 文件夹（Drop `BotanicalMachineryReborn-1.0.0.jar` into the same `mods` folder）
4. 可选：放入 JEI 以获得配方查询与箭头跳转（Optional: add JEI for recipe lookup and arrow hotspots）
5. 启动游戏，物品在创造模式物品栏「植物机械:重生」页签下（Launch the game; the items live in the *Botanical Machinery: Reborn* creative tab）

---

## 自行构建 / Building from Source

```
# 1. 准备依赖（放入 libs/）Place dependencies into libs/:
#    - Botania-1.12.2-r1.10-364.4.jar   编译期必需，请自行获取 / obtain it yourself
#    - jei_1.12.2-4.24.0.1043.jar       可选，仅编译 JEI 插件 / optional, JEI plugin only

# 2. 构建 Build（JDK 8）:
bash build.sh
# 产物 / Output: build/libs/BotanicalMachineryReborn-1.0.0.jar
```

- 必须使用 JDK 8；`build.sh` 会自行定位本机 JDK 与 Gradle 4.10.3（JDK 8 is required; the script locates the local JDK and Gradle 4.10.3）
- 构建走 `--offline` 与本地 Gradle 缓存（ForgeGradle 3 的离线约束），依赖需事先落在 `libs/`（Builds run `--offline` against a local Gradle cache）
- `bash build.sh compileJava` 只编译、反馈更快；`RESET=1 bash build.sh` 用于 Gradle daemon 卡死时
- `python tools/validate_assets.py` 会校验 blockstate / 模型 / 贴图 / lang 的引用是否全部可解析

---

## 代码语言比例及代码类型 / Language Breakdown

| 语言 / Language | 占比 Share | 类型 Type | 规模 Size |
| --- | --- | --- | --- |
| Java | ~63% | 模组逻辑：方块 / 物品 / TileEntity 注册，八台机器的 tick 与结算，容器与 GUI，JEI 插件，Botania API 适配（Mod logic: registration, tile entities, machine ticks, containers & GUIs, JEI plugin, Botania API glue） | 57 文件，约 7,400 行 / 57 files, ~7,400 lines |
| JSON | ~31% | 资源描述：方块模型、blockstate、合成表、`mcmod.info`（Resource descriptors: block models, blockstates, recipes, `mcmod.info`） | 33 文件，约 8,200 行 / 33 files, ~8,200 lines |
| .lang | ~1% | 本地化：简体中文 / English (US)（Localization: zh_CN / en_US） | 2 文件 / 2 files |
| PNG | ~6% | 贴图：方块、物品、GUI 面板与进度条（Textures: blocks, items, GUI panels and bars） | 22 文件 / 22 files |

代码风格 / Code style: Java 8，面向 1.12.2 MCP `stable_39` 映射，客户端代码集中在 `client` 包并由 `@SideOnly(Side.CLIENT)` 隔离（Java 8, targeting the 1.12.2 MCP `stable_39` mappings, with client code isolated in the `client` package behind `@SideOnly(Side.CLIENT)`）。

---

## 协议相关 / Licensing

- 本项目遵循原作 **Botanical Machinery** 的授权 **MIT**，详见 `LICENSE`（This project is licensed under the **MIT** license, same as the original Botanical Machinery by MelanX — see `LICENSE`）
- 上游基线为 1.15.2 分支，`Copyright (c) 2020 MelanX`；上游仓库 / Original repo: [ChaoticTrials/BotanicalMachinery](https://github.com/ChaoticTrials/BotanicalMachinery)（1.15.2 分支）
- 贴图、方块模型与 GUI 资源来自上游 1.15.2（MIT），已按 1.12.2 的目录规范与模型格式重制（Textures, models and GUI assets come from the upstream 1.15.2 branch under MIT, re-authored for the 1.12.2 asset layout）
- 运行时依赖 **Botania**（作者 Vazkii），本模组不重新分发 Botania 本体；因引用了 Botania 的部分非 API 类，按 Botania 许可证的 Copyleft 条款，本项目保持开源且不收费（Botania itself is not redistributed; because a few non-API Botania classes are referenced, this project stays open source and free, per Botania's copyleft clause）
- 署名与逐条合规说明见 `NOTICE.md`，移植过程记录见 `docs/PORTING.md`

---

## 模组归属与开发者 / Ownership & Developers

- **MelanX** — 模组 **Botanical Machinery** 的原作者（Original author of **Botanical Machinery**）
- **noeppi-noeppi / Chaotic Trials** — 上游 1.16+ 分支的维护者（Maintainers of the upstream 1.16+ branches）
- **psi-bit** — 本模组（Botanical Machinery: Reborn）的 1.12.2 移植开发者（Developer of this 1.12.2 port）

问题反馈与功能建议请开 Issue：<https://github.com/psi-bit/Botanical_Machinery_Reborn/issues>

---

*植物机械:重生 / Botanical Machinery Reborn — 花田不用自己动手了。/ The flower field runs itself now.*
