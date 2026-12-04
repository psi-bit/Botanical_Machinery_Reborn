# Botanical Machinery → 1.12.2 移植评估

结论先行，证据在后。

| 问题 | 结论 |
| --- | --- |
| 协议允许移植吗？ | **允许。** 1.15.2 分支是 MIT，1.16.x 及以后是 Apache-2.0，两者都明确授予「修改 + 分发（含二进制、含商用）」的权利，且都没有 no-derivatives 限制。 |
| 允许分发到其他平台吗？ | **允许**（CurseForge / Modrinth / MCBBS / 自建仓库都行）。MIT 与 Apache-2.0 都不限制分发渠道。真正的限制来自上游作者在平台页面的「态度」和 Botania 的附加条款，见第 2、5 节。 |
| 参考哪个分支最合适？ | **1.15.2**。它是唯一不依赖 LibX 的分支，代码量最大但最"自包含"，且许可证最宽松。 |
| 上游有 1.12.2 版本吗？ | **没有。** 仓库只有 1.15.2 / 1.16.x / 1.18.x / 1.19.x / 1.20.x 五个分支，1.12.2 从未被支持过，所以这是"向下移植"而不是"找回旧版本"。 |

---

## 1. 五个分支的客观对比

| 分支 | LICENSE | 版权人 | Java 文件 | 引用 LibX 的文件 | mod_version | 备注 |
| --- | --- | --- | --- | --- | --- | --- |
| 1.15.2 | **MIT** | MelanX (2020) | 74 | **0** | 0.1.1 | 自带完整 datagen 产物；GUI 手写 ScreenBase |
| 1.16.x | Apache-2.0 | 未单独标注 | 65 | 51 | 0.4 | 改用 LibX 的配置/注册/网络封装 |
| 1.18.x | Apache-2.0 | 未单独标注 | 65 | 51 | 1.0 | ContainerMenu + Screen 双类结构 |
| 1.19.x | Apache-2.0 | 未单独标注 | 65 | 50 | 1.0 | 同 1.18，追加 EventListener |
| 1.20.x | Apache-2.0 | 未单独标注 | — | — | 1.0 | 仓库默认分支，1.20.1 |

数据来源：`git ls-tree` / `git grep` 直接统计各分支 HEAD。

**关键事实：`LibX` 只支持 1.16+，1.12.2 没有对应版本。** 1.16.x 之后有 51 个类 `import` 了 LibX 的
`de.melanx.libx.*`（配置系统、DeferredRegister 封装、Screen 基类、网络包、配方构建器）。选 1.16.x 及以后，
等于先要把 LibX 自己移植一遍 —— 那是另一个项目的工作量。

1.15.2 分支对 LibX 的引用数为 **0**，所有基础类（`BlockBase`、`TileBase`、`ScreenBase`、`ContainerBase`、
`BaseItemStackHandler`、`PacketHandler`）都在自己仓库里，可以直接读、直接改。

## 2. 许可证逐条分析

### 2.1 1.15.2 分支：MIT

```
MIT License

Copyright (c) 2020 MelanX
```

MIT 授权的四件事：**use / copy / modify / merge / publish / distribute / sublicense / sell**。
唯一义务是「把版权声明和这段许可声明包含在所有副本或实质性部分中」。

对移植的含义：

- ✅ 可以修改成 1.12.2 版本
- ✅ 可以把改过的版本发到任何平台（含收费整合包、含商用服务器）
- ✅ 可以换许可证（MIT 允许 sublicense，但**不能撤销**已授予的 MIT 权利）
- ⚠️ 必须保留 `Copyright (c) 2020 MelanX` + MIT 全文，放在仓库里、**也要打进 jar 里**（jar 是 "copy"）

### 2.2 1.16.x 及以后：Apache-2.0

Apache-2.0 同样允许修改与分发，义务比 MIT 多几条：

- 保留 LICENSE 与所有版权/专利/商标声明
- 修改过的文件要**标注「已修改」**
- 仓库里若有 `NOTICE` 文件必须随分发保留（本仓库**没有** NOTICE，所以不需要额外处理）
- 不得使用上游的商标/项目名暗示官方背书（第 6 条）—— 意思是不能叫「Botanical Machinery 官方 1.12.2 版」，
  加后缀（Reborn / Port）是常规做法，但也别用上游 logo 做宣传图
- 若起诉他人专利侵权，则授权自动终止

> 注意：Modrinth 项目页统一显示 **Apache-2.0**，那是按默认分支（1.20.x）取的。
> 你移植 1.15.2 的代码，适用的是 **MIT**，这一点在合规文档里要写清楚，避免被误判。

### 2.3 上游作者的态度（非法律约束，但很实际）

- CurseForge / Modrinth 项目页原文：**"You are allowed to put this mod in any modpack you like."**
- 作者 MelanX 与维护者 noeppi-noeppi 都活跃在 Chaotic Trials 的 Discord，仓库 11 个 fork。
- 仓库里没有任何 "do not port" / "ask permission first" 字样。

建议（不是必须）：动手前在 issue 或 Discord 打个招呼，说明「基于 1.15.2 分支做 1.12.2 移植，MIT 署名已保留」。
成本几乎为零，但能避免以后被误认为"盗搬"，也方便对方在 README 里给你挂个链接。

### 2.4 一个容易被忽略的点：Botania 自己的许可证

上游的方块模型直接引用了 Botania 的贴图（`botania:blocks/storage2`、`botania:model/apothecary/stone_side` 等），
代码里也 `import` 了 Botania 的非 API 包（`TileMod`、`ModRecipeTypes`、`FXWisp`）。Botania 的 LICENSE.txt 规定：

- **Attribution Clause**：必须署名 Vazkii，且「若做了改动要说明」
- **Copyleft Clause**：使用其代码/资源的项目**必须开源**，且许可证里要含一条类似条款
- **Non-Monetary Clause**：不得对分发本身收费（整合包收费、付费墙、广告短链都算）

**这不影响你的移植**（本项目本来就开源），但意味着：

1. 不能把这个 1.12.2 版做成闭源/付费 mod；
2. 建议在 jar 内和项目页都写一句「Uses the Botania API by Vazkii — https://botania.gg」；
3. 我们自己**没有**复制任何 Botania 贴图进仓库 —— 模型里只是引用 ID，运行期由玩家的 Botania 提供，这点是干净的。

### 2.5 合规最小动作清单

- [x] `LICENSE`（MIT 全文 + MelanX 版权行 + 移植方版权行）—— 已生成
- [x] `NOTICE.md`（上游署名、Botania 署名与 copyleft 声明）—— 已生成
- [x] 保留上游原始 `LICENSE` 在 `ref/upstream-1.15.2/`，作为「未修改的上游快照」证据
- [x] `mcmod.info` 的 `credits` 字段写明原作者 —— 已生成
- [ ] 发布页写明「Ported from Botanical Machinery 1.15.2 by MelanX (MIT)」并链接上游仓库
- [ ] 不要使用上游项目 logo 作为宣传主图

## 3. 为什么选 1.15.2 而不是 1.16.x

除了许可证，技术上 1.15.2 也是唯一合理选择：

1. **零 LibX 依赖** —— 见上，省掉移植一整个前置库。
2. **API 代差最小** —— 1.12.2 与 1.15.2 之间虽然隔着 1.13 扁平化，但 1.15.2 用的还是
   `Container` + `Screen`、`TileEntity`、`ItemStackHandler`、`BlockState`，这些概念在 1.12.2 里都有对应物，
   只是方法签名不同；1.18+ 换成 `ContainerMenu` + `BlockEntity` + `Registry` 体系，等于整套重写。
3. **功能已经齐全** —— 1.15.2 已包含全部 8 台机器 + 魔力电池（含创造版）+ 魔力绿宝石，
   与 1.20.x 的功能列表一致，不存在"从老版本移植会缺功能"的问题。
4. **自带 datagen 产物** —— 仓库里 `src/generated/resources/` 有 60 个已生成的 JSON
   （blockstate / 模型 / 掉落表 / 配方），不用跑 Forge 数据生成器就能直接改格式使用。
5. **资源体量小** —— 7 张方块贴图、1 张物品贴图、8 张 GUI 图、3 张 HUD 图，全部 16×16 或 256×256，
   已核对：**1.15.2 模型里引用的每一个 `botania:*` 贴图，在 Botania 1.12.2 (r1.10-364.4) 里都同名存在**，
   模型 JSON 可以原样使用。

## 4. 本仓库已完成的部分

```
BotanicalMachineryReborn/
├── LICENSE                      MIT 全文（MelanX + 移植方）
├── NOTICE.md                    上游 / Botania / Forge 三方署名与条款说明
├── build.gradle                 ForgeGradle 3 + 1.12.2-14.23.5.2860，离线可构建
├── gradle.properties            与 ForbiddenMagicReborn 相同的内存/JDK 约束说明
├── build.sh                     一键构建（钉死 JDK8 + Gradle 4.10.3，--offline）
├── libs/Botania-1.12.2-r1.10-364.4.jar   仅编译期依赖，不打包
├── ref/upstream-1.15.2/         上游 1.15.2 原始快照（186 个文件，作为对照与证据）
├── docs/PORTING.md              本文档
└── src/main/
    ├── java/com/reborn/botanicalmachinery/
    │   ├── BotanicalMachineryReborn.java    @Mod 入口（modid 沿用 botanicalmachinery）
    │   └── proxy/{CommonProxy,ClientProxy}.java
    └── resources/
        ├── mcmod.info
        └── assets/botanicalmachinery/
            ├── blockstates/   10 个（1.15 的 variants 格式与 1.12.2 兼容，原样复制）
            ├── models/block/  14 个（含手写模型 + 生成的电池/方块模型）
            ├── models/item/   11 个
            ├── textures/blocks|items|gui/   19 个（已按 1.12.2 目录名 block→blocks、item→items 重命名）
            └── lang/en_us.json
```

已做的资源适配（1.15 → 1.12.2 目录命名差异）：

- `textures/block/` → `textures/blocks/`，`textures/item/` → `textures/items/`
- 模型里的贴图引用同步改为 `botanicalmachinery:blocks/*`、`botanicalmachinery:items/*`
  （`"parent": "botanicalmachinery:block/*"` 保持不变，1.12.2 的模型目录名仍是 `models/block`）
- `botania:blocks/*`、`botania:model/apothecary/*` 引用**不需要改**，已在 1.12.2 Botania jar 中逐个核对

## 5. 移植映射表（1.15.2 → 1.12.2）

### 5.1 Forge / 原版

| 1.15.2 | 1.12.2 | 工作量 |
| --- | --- | --- |
| `DeferredRegister` + `RegistryObject` | `RegistryEvent.Register<Block/Item>` + `@ObjectHolder` | 中（约 11 个方块 + 2 个物品） |
| `ContainerType` + `ScreenManager.registerFactory` | `IGuiHandler` + `GuiContainer`，`Container` 实现 `INamedContainerProvider` | 中（8 个 GUI） |
| `TileEntityType` + `ITickableTileEntity` | `GameRegistry.registerTileEntity` + 实现 `ITickable` | 低 |
| `LazyOptional` + `getCapability` | 直接返回 `ItemStackHandler` / `IFluidHandler` 实例 | 低（删掉 Lazy 包装即可） |
| `BlockState` / `Direction` 属性 | `IBlockState` / `PropertyDirection.create("facing", EnumFacing.Plane.HORIZONTAL)` | 低但繁琐（全仓库替换 `world`→`getWorld()` 等） |
| `SimpleChannel` + `NetworkRegistry` | `SimpleNetworkWrapper` + `IMessage`/`IMessageHandler` | 低（只有 1 个包：ManaBattery 锁定） |
| `ForgeConfigSpec` | `Configuration` + `@Config` | 低 |
| `DataGenerator` 产物 | 直接使用已生成 JSON，手工转 1.12.2 格式 | 中（配方需 oreDict） |
| `RenderTypeLookup.setRenderLayer` | `ItemBlock`/`Block` 的 `getRenderLayer()` 或 `ModelLoader.setCustomModelResourceLocation` | 低 |
| `TileEntityRenderer` + `ClientRegistry.bindTileEntityRenderer` | `TileEntitySpecialRenderer` + `bindTileEntitySpecialRenderer` | 中（7 个 TESR） |

### 5.2 Botania（已用 1.12.2 r1.10-364.4 的 jar 逐个核对类名）

| 1.15.2 | 1.12.2 | 状态 |
| --- | --- | --- |
| `vazkii.botania.common.block.tile.TileMod` | 同名 | ✅ 存在 |
| `api.internal.VanillaPacketDispatcher` | 同名 | ✅ 存在 |
| `common.core.handler.ManaNetworkHandler` | 同名 | ✅ 存在 |
| `common.block.tile.mana.TilePool` | 同名 | ✅ 存在 |
| `common.block.tile.TileRunicAltar` | `TileRuneAltar`（少个 i） | ⚠️ 改名 |
| `common.block.tile.TileAlfheimPortal` | `TileAlfPortal` | ⚠️ 改名 |
| `common.block.tile.TileBrewery` / `TileAltar` | 同名 | ✅ 存在 |
| `api.recipe.IPureDaisyRecipe` + `ModRecipeTypes.PURE_DAISY_TYPE` | `api.recipe.RecipePureDaisy` + `common.crafting.ModPureDaisyRecipes`（静态表，无 IRecipeType 注册表） | ⚠️ 结构不同，需改写配方查找 |
| `api.recipe.RecipeRuneAltar / RecipeManaInfusion / RecipeElvenTrade / RecipeBrew` | 同名 | ✅ 存在 |
| `client.fx.WispParticleData` / `SparkleParticleData`（1.15 的粒子数据对象） | 不存在；用 `client.fx.FXWisp` / `FXSparkle`（实体粒子，走 `effectRenderer.addEffect`） | ⚠️ 需改写 |
| `common.lib.ModTags`（1.15 item tag） | 无 item tag 体系，改用 `OreDictionary` | ⚠️ 需改写 |
| `client.core.helper.IconHelper` / `MiscellaneousIcons` | 无对应（1.12.2 图标走 `BakedModel` / `ItemCameraTransforms`） | ⚠️ 魔力电池的多面图标要做自定义 BakedModel 或 TESR |
| JEI `RunicAltarRecipeCategory` 等 5 个类别 | 1.12.2 JEI API 完全不同（`IRecipeCategory` 泛型、`IDrawable`） | ⚠️ 若要做 JEI 兼容需重写（可选） |
| `common.core.helper.ItemNBTHelper` / `common.core.handler.ModSounds` / `common.item.Item16Colors` / `api.brew.IBrewItem` | 同名 | ✅ 存在 |

### 5.3 资源 / 数据

| 内容 | 1.15.2 | 1.12.2 | 处理 |
| --- | --- | --- | --- |
| blockstate | `variants`，`facing=north` | 同格式 | 原样可用（已复制 10 个） |
| 方块模型 | `parent: block/block`，含 `elements` | 同格式 | 原样可用（仅贴图路径改名） |
| 物品模型 | `item/handheld` | 同格式 | 原样可用 |
| 配方 | `type: minecraft:crafting_shaped` + `tag` | `forge:ore_shaped` + `ore` 键 | ⚠️ 13 个配方需转换（`forge:storage_blocks/elementium` → `blockElvenElementium` 一类 oreDict 名） |
| 掉落表 | `loot_tables/blocks/*` | 同路径，格式兼容 | 原样可用 |
| 进度（advancements） | 配方解锁用 | 1.12.2 存在同名机制但条件不同 | 建议直接丢弃（只影响配方书） |
| Patchouli 手册 | `data/botanicalmachinery/patchouli_books/` | Patchouli 1.12.2 (1.0-23) 格式兼容度较高 | 可保留，需实测（`book.json` 的 `i18n`/`use_resource_pack` 字段差异） |

## 6. 风险与注意事项

1. **modid 保持 `botanicalmachinery`** 是刻意的：所有资源路径都以它为根，改名等于全量重写资源。
   1.12.2 生态里不存在同名 mod（上游从未发布 1.12.2 版），不会冲突。
2. **GUI 是最费时的部分**：1.15.2 的 8 个 `Screen` 依赖 `ScreenBase` 的渲染管线（`renderBackground`、`blit`、
   `MatrixStack`），1.12.2 是 `GuiContainer.drawGuiContainerBackgroundLayer(float partialTicks, int mouseX, int mouseY)`
   + `GlStateManager`，等于逐行重写。GUI 图 256×256 尺寸不用改。
3. **TESR 逐个核对**：7 个 TESR 里，机械雏菊/符文祭坛/魔力池/阿芬市场都用了 `ItemRenderer` 或 `GlStateManager` 变换，
   1.12.2 的 `GlStateManager` API 与 1.15 差别不大，但要换成 `RenderHelper`/`GlStateManager.translate` 的旧签名。
4. **配方 oreDict 映射**：`forge:storage_blocks/elementium` → `blockElvenElementium`，
   `botania:livingrock` → `livingrock`，`botania:mana_diamond` 等按 1.12.2 Botania 的 oreDict 名逐个对。
5. **别把 Botania jar 打进成品**：`compileOnly` 已经保证不打包；发布时也不要附带 Botania。
6. **1.12.2 Forge 的 capability 没有 `LazyOptional`**：上游用 Lazy 缓存的 `ItemStackHandler` 直接 new 一份即可，
   但注意 `invalidate()` 时要清理。

## 7. 建议的推进顺序

| 阶段 | 内容 | 产出 |
| --- | --- | --- |
| P1（已完成） | 许可证评估、基线选择、资源迁移、构建骨架 | 本项目当前状态 |
| P2 | `LibNames` / `Registration` / `BlockBase` / `TileBase` / `ContainerBase` 五个基础类 | 能编译的空壳 mod |
| P3 | 逐台机器：方块 + Tile + Container + GUI + 掉落 + 配方（建议顺序：魔力电池 → 机械雏菊 → 机械炼药锅 → 机械酿造 → 机械魔力池 → 符文祭坛 →  industrialization → 阿芬市场） | 每台机器可进游戏验证 |
| P4 | 7 个 TESR + 粒子效果 | 外观对齐 1.15.2 |
| P5 | 配方 oreDict 化、Patchouli 手册、JEI（可选） | 完整度对齐 |
| P6 | 发布：CurseForge / Modrinth 项目页 + LICENSE/NOTICE 随 jar 分发 + 上游署名 | 可分发版本 |

## 8. 阶段 1 实施记录（方块与物品本体，已完成）

范围：只做「能拿到、能放下、能看见」，不含任何机器逻辑、TileEntity 与 GUI。

### 8.1 涉及文件

```
src/main/java/com/reborn/botanicalmachinery/
├── BotanicalMachineryReborn.java      入口 + CREATIVE_TAB
├── core/LibNames.java                 与上游同名的注册名常量
├── core/ModCreativeTab.java           CreativeTabs（图标＝机械魔力池）
├── core/Registration.java             手动注册 10 方块 + 11 物品
├── blocks/base/BlockBase.java         朝向 / 透明度 / 碰撞箱的公共实现
├── blocks/BlockAlfheimMarket.java             ┐
├── blocks/BlockIndustrialAgglomerationFactory.java │
├── blocks/BlockManaBattery.java               │  框式机器，7 个
├── blocks/BlockMechanicalApothecary.java      │
├── blocks/BlockMechanicalBrewery.java         │
├── blocks/BlockMechanicalManaPool.java        │
├── blocks/BlockMechanicalRunicAltar.java      ┘
├── blocks/BlockMechanicalDaisy.java    无朝向，自定义选择箱/碰撞箱
├── blocks/BlockManaEmeraldBlock.java   满块，铁音效，镐 3 级
├── items/ItemManaEmerald.java
└── proxy/{CommonProxy,ClientProxy}.java   模型注册（ModelRegistryEvent）
```

### 8.2 实现阶段踩到的 API 差异（MCP stable 39 实况，不是猜的）

| 1.15.2 写法 | 本项目实际编译通过的写法 | 备注 |
| --- | --- | --- |
| `Properties.create(Material.ROCK)` | `super(Material.ROCK)` + `setHardness/setResistance/setSoundType` | 1.12.2 无 Properties |
| `BlockStateProperties.HORIZONTAL_FACING` | 继承 `BlockHorizontal` 自带的 `FACING` | 顺带白拿 `withRotation` / `withMirror` |
| `state.get(FACING)` | `state.getValue(FACING)` | |
| `Properties.variableOpacity()` / `isTransparent()` | `setLightOpacity(0)` + `isOpaqueCube()=false` | |
| `RenderTypeLookup.setRenderLayer(b, getCutout())` | 重写 `Block#getRenderLayer()` 返回 `BlockRenderLayer.CUTOUT` | **1.12.2 没有 `BlockRenderLayerMap` 类**（那是 1.13+），一开始照 1.13 写法编译直接报 symbol not found |
| `DeferredRegister` + `RegistryObject` | `ForgeRegistries.BLOCKS/ITEMS.register(...)` + 静态字段 | |
| `ModGroup#createIcon()` | `CreativeTabs#createIcon()` | 在 stable 39 里抽象方法叫 `createIcon`，**不是**老教程里的 `getTabIconItem()` |
| `setUnlocalizedName(...)` | `setTranslationKey(...)` | stable 39 已重命名，老写法编译不过 |
| `EnumFacing.getHorizontal(meta)` | `EnumFacing.byHorizontalIndex(meta)` | 同上 |
| `new Block(props).sound(METAL)` | 必须建子类，因为 `Block#setSoundType` 是 **protected** | 所以魔力绿宝石块单独成了一个类 |
| `ItemGroup` | `CreativeTabs` | 方块构造时 `setCreativeTab`，`ItemBlock` 会自动继承 |

### 8.3 两个有意的设计取舍

1. **碰撞箱用整块 AABB，不是框。** 上游用 `FRAME_SHAPE`（1px 空心框）做 `getShape`，1.12.2 里 `getBoundingBox` 同时决定碰撞与准星选取，用空心框会导致「看着能点、实际点不到」。框的视觉由 JSON 模型负责，与碰撞箱无关，所以整块 AABB 在观感与手感上都更合理。机械白雏菊例外：选择箱 11.4px、碰撞箱 3px，与上游一致。
2. **注册名保持 `botanicalmachinery`。** 资源路径、未来的配方 JSON、oreDict 名全部以它为根；改名等于全量重写资源，且 1.12.2 生态里没有同名 mod。

### 8.4 校验

- `./build.sh` → BUILD SUCCESSFUL，jar 约 60 KB，含 18 个 class + 全部资源 + META-INF/LICENSE。
- `python tools/validate_assets.py` → 10 个 blockstate、90 条引用（parent / texture / model / lang）全部可解析；`botania:*` 引用回落到 `libs/Botania-1.12.2-r1.10-364.4.jar` 校验。
- 尚未做：进游戏实测（需要客户端）。下一步应先跑一次 `runClient` 确认模型与朝向，再进入阶段 2。

### 8.5 阶段 2 建议起点

`TileBase`（1.12.2：`TileEntity implements ITickable`，`readFromNBT(CompoundNBT)` → `readFromNBT(NBTTagCompound)`）、
`ContainerBase`（`Container` + `IGuiHandler`）、以及第一台机器**魔力存储盒**（逻辑最简单：只有 mana 数值 + 锁定开关）。

### 8.6 阶段 1.1 修复记录（首次进游戏后）

首次实机测试（客户端日志 `versions/测试版/logs/latest.log`）暴露了三个**数据格式**问题，
全部来自「1.15.2 的 JSON 直接搬进 1.12.2」这一操作本身，与 Java 代码无关：

| 现象 | 日志证据 | 原因 | 修法 |
| --- | --- | --- | --- |
| 所有方块放下后是紫黑块 | `FileNotFoundException: botanicalmachinery:models/block/block/mana_battery.json` | 1.12.2 的 blockstate `"model"` 是**相对 `models/block/`** 的，加载器会自动补 `block/` 前缀；写成 `modid:block/xxx` 就变成 `block/block/xxx` | 10 个 blockstate 全部去掉 `block/` 前缀 |
| 无属性方块同样紫黑 | `Exception loading model for variant botanicalmachinery:mechanical_daisy#normal` | 1.12.2 对**没有状态属性**的方块使用 variant 名 `normal`，不是 `""` | `mechanical_daisy` / `mana_emerald_block` 的键改成 `normal` |
| 全部物品未汉化、创造标签页无标题 | 无（静默失败） | 1.12.2 只读 `lang/*.lang`（`key=value`），`lang/*.json` 是 1.13+ 的格式 | 生成 `en_us.lang` / `zh_cn.lang`，删除 json |
| 花药台/酿造台局部紫黑 | `domain minecraft is missing 3 textures: textures/block/lapis_block.png, cauldron_side.png, cauldron_inner.png` | 同上，1.12.2 原版贴图在 `textures/blocks/`（复数），`textures/block/` 是 1.13+ 的名字 | 模型里 `minecraft:block/*` → `minecraft:blocks/*` |
| 7 个机器模型各报一条贴图警告 | `Unable to resolve texture due to upward reference: #frame in ...` | 1.12.2 解析 `"particle": "#frame"` 时只沿父模型链查找，不认本模型内定义的同名变量 | `particle` 直接写贴图路径，不用 `#变量` |

修复后 `python tools/validate_assets.py` 通过（10 个 blockstate / 97 条引用），
校验脚本已把上述四条规则写成断言，防止以后再次踩坑。

**尚未解决的已知观感问题**：机械魔力池内部没有液面。上游用
`TesrMechanicalManaPool` 渲染 `MiscellaneousIcons.manaWater` 精灵（1.12.2 无此类），
该 TESR 属于阶段 3，因此现阶段池内是空的，只能看到内壁。

## 9. 阶段 2：第一个可运行的机器（机械白雏菊）

### 9.1 新增文件

```
blocks/tiles/TileMechanicalDaisy.java      8 槽位、逐槽计时、配方匹配、漏斗 IO、NBT
blocks/containers/ContainerMechanicalDaisy.java  8 个槽（环形 3x3 缺中心）+ 玩家背包
client/GuiMechanicalDaisy.java             176x166 GUI + 从方块图集画纯白雏菊
core/GuiHandler.java                       IGuiHandler（替代 1.15 的 ContainerType）
core/ModRecipes.java                       Botania 魔力灌注配方（代码注册）
assets/botanicalmachinery/recipes/*.json   1.12.2 合成表（注意在 assets/ 下，不是 data/）
```

### 9.2 关键实现决定

| 点 | 做法 | 原因 |
| --- | --- | --- |
| 配方来源 | 运行时读 `BotaniaAPI.pureDaisyRecipes` | 不复制任何配方数据，其它附属加的纯净雏菊配方也自动生效 |
| 配方匹配 | `recipe.matches(world, pos, null, state)` | 反编译确认该方法**完全没用**第三个参数（SubTileEntity），传 null 安全 |
| 槽位状态 | `workingTicks[slot] = -1` 表示「已完成待取走」 | 防止成品被再次当作输入无限转换 |
| 漏斗 | 顶/四侧 = 只进（`InsertOnlyHandler`）；底 = 只出且只出已完成槽（`ExtractOnlyHandler`） | 对应「上方及四周输入，下方输出」 |
| 加速火把 | 不需要任何代码 | Torcherino 是重复调用 `update()`，进度全在 TE 里 |
| 液体 | 暂不支持 | 1.12.2 的纯净雏菊配方全是方块状态，没有流体输入 |
| 合成表 | 魔力绿宝石 9 合 1 / 1 拆 9 | 1.12.2 配方在 `assets/<modid>/recipes/`（`data/` 是 1.13+） |

### 9.3 魔力灌注

`ModRecipes.registerBotaniaRecipes()` 在 **postInit** 注册（Botania 的配方表此时才可用）：
绿宝石 → 魔力绿宝石 8000 mana；绿宝石块 → 魔力绿宝石块 72000 mana。
因为用的是 Botania 自己的 `manaInfusionRecipes`，机械魔力池将来直接读同一张表即可，不需要重复注册。

### 9.4 待验证

- 进游戏实测：GUI 是否正常打开、8 槽是否各自独立计时、漏斗方向是否正确。
- 机械白雏菊本身还没有合成表（上游配方依赖 `forge:storage_blocks/elementium` 标签，
  1.12.2 需换成 oreDict 名），测试阶段先用创造模式拿。

### 9.5 阶段 2.1 修复（首次 GUI 实测反馈）

| 现象 | 根因（已用字节码/探针验证） | 修法 |
| --- | --- | --- |
| GUI 内悬停物品无提示框 | 1.12.2 的 `GuiContainer.drawScreen` **从不**调用 `renderHoveredToolTip`；原版每个 GUI（GuiChest 等）都自己重写 `drawScreen` 再调用一次 | `GuiMechanicalDaisy#drawScreen` 里补 `this.renderHoveredToolTip(mouseX, mouseY)` |
| shift+左键只搬 1 个 | `Container#mergeItemStack` 往第一个空槽放完就 `break`，槽位上限为 1 时等于一次只搬 1 个 | 自己实现 `fillMachineSlots`：遍历 8 个槽各放 1 个 |
| 槽位上限 1（用户期望 64） | 上游设计：槽内物品**原地**变产物，没有输出槽；堆叠会与「原地转换」冲突 | 保持 1；若要堆叠需增加输出槽并改 GUI（未做） |
| 名称全部未汉化 | `pack.mcmeta` 缺失时 FML 会伪造 `pack_format: 2` 的假 mcmeta（见 `FMLFileResourcePack#getInputStreamByName`），而本整合包里能正常汉化的 Botania / ForbiddenMagicReborn / ThaumicTinkererReborn 都是自带 `pack_format: 3` | 补 `pack.mcmeta`（format 3）；同时补小写 `itemgroup.botanicalmachinery` 键兜底 |

验证手段：用 MC 自己的 `FileResourcePack` + `Locale#func_135021_a` 写了个探针，确认 jar 内
`domains=[botanicalmachinery]`、`lang exists=true`、可解析出 13 个键 —— 说明 jar 打包层没问题，
问题只可能出在「包被语言加载器读到」这一步，因此优先修 mcmeta。

## 10. 机械白雏菊的合成表与 JEI 集成

### 10.1 配方

上游 1.15.2 的 `mechanical_daisy.json` 是 `" d " / "eae"`，其中 d 是 `botania:floating_pure_daisy`。
本项目按需求方指定的材料改为**浮空消音柑**（浮空 bergamute），其余不变：

```
 . D .
 E A E      D = 浮空消音柑   E = 源质钢块 ×2   A = 高级光环之戒
```

| 材料 | 1.12.2 获取方式 |
| --- | --- |
| 浮空消音柑 | `new ItemStack(ModBlocks.floatingSpecialFlower)` + NBT `type=bergamute` |
| 源质钢块 | `botania:storage`，damage 2（lang 里就是 `tile.botania:storage2.name=源质钢块`） |
| 高级光环之戒 | `ModItems.auraRingGreater` |

### 10.2 为什么这条配方不能写成 JSON

1.12.2 的 Botania **不用 metadata 区分花的种类**：41 种花共用 `botania:specialflower`（damage 0），
种类在 NBT 的 `type` 字段里（`ItemBlockSpecialFlower.ofType(String)` 就是这么造的，
`getType(ItemStack)` 读的也是这个 tag）。

JSON 配方只能写 `"item": "botania:specialflower"`，那等于「任意一种花都能合成」。
而 Forge 的 `Ingredient.fromStacks` 只比较 item + damage，同样忽略 NBT。所以：

- 用 `IngredientNbtMatch extends IngredientNBT`（`IngredientNBT` 是 protected 构造，必须继承）；
  它的 `apply` 会额外比较 NBT，`isSimple()` 返回 false，JEI 也就能正确显示带 NBT 的那一个物品。
- 配方本体用 `ShapedOreRecipe(ResourceLocation group, ItemStack result, Object...)` 在代码里注册。

注册时机用 `@Mod.EventBusSubscriber` + `RegistryEvent.Register<IRecipe>`，与 Forge 注入 JSON 配方
处于同一阶段，不需要赌 preInit/postInit 的先后（往已冻结的 `ForgeRegistries.RECIPES` 里塞会在启动时炸）。

### 10.3 JEI

不新建分类，而是把机械白雏菊挂成 Botania 已有分类的**催化剂**：

```java
registry.addRecipeCatalyst(new ItemStack(Registration.MECHANICAL_DAISY), "botania.pureDaisy");
```

- `botania.pureDaisy` 来自 `PureDaisyRecipeCategory#getUid()`（已用 javap 核对常量池）。
- 一个 UID 同时满足两个诉求：配方页左侧的催化剂栏会出现机械白雏菊；对着它在物品栏按 U
  会打开白雏菊配方。
- **顺序安全**：`IModRegistry.addRecipeCatalyst` 只是塞进 `recipeCatalysts` 这个 multimap，
  真正校验 UID / 建索引是在 `JeiStarter` 调用 `ModRegistry.createRecipeRegistry` 时，
  那时所有插件的 `register` 都跑完了（已用字节码确认 `RecipeRegistry` 构造器接收的是完整的
  `recipeCategories` 列表 + `recipeCatalysts` 映射）。
- JEI 只作 `compileOnly`（`libs/jei_1.12.2-4.24.0.1043.jar`），不进 jar；没有 JEI 时
  只有 `@JEIPlugin` 那个类不会被加载，mod 本身照常运行。

### 10.4 待验证

- 进游戏后用 JEI 查机械白雏菊的合成表，确认显示的是「浮空消音柑」而不是任意花。
- 若配方不出现，看 `latest.log` 里 `Failed to register the mechanical daisy recipe` 或
  `Could not resolve the mechanical daisy ingredients`，两处都有明确日志。

## 11. 纯雏菊全配方支持 + 桶装流体

### 11.1 1.12.2 的纯雏菊配方长什么样（反编译 `ModPureDaisyRecipes` 得到）

```
ldc "stone"        -> livingrock
ldc "logWood"      -> livingwood
ldc "netherrack"   -> cobblestone
ldc "soulSand"     -> sand
ldc "ice"          -> packed ice
ldc "blockBlaze"   -> obsidian
Blocks.WATER       -> snow            (唯一的 Block 输入)
```

**关键事实：六条配方是用矿石词典名（String）注册的，不是方块、也不是 BlockState。**
`RecipePureDaisy#matches` 的处理顺序是：

1. `input instanceof Block` → 比较 `state.getBlock()`
2. `input instanceof IBlockState` → **引用相等**（`state == input`）
3. 其它（实际就是 String）→ 把候选状态包成 `ItemStack`，再 `OreDictionary.getOres(key, false)` + `itemMatches(..., false)`

第 3 步在两个地方会静默失败：key 由别的 mod 晚注册 / key 拼写和方块名不一致（`blockBlaze` vs `blazeblock`）。
一旦失败，机器就把物品当作「不是原料」直接拒绝，界面上看起来就是「这台机器不支持这个转化」。

### 11.2 现在的匹配方式

`TileMechanicalDaisy#accepts` 自己实现三种输入类型的判断，并在矿石词典查询为空时追加一条兜底：
把配方 key 与方块注册名都做 `小写 → 去下划线 → 去 "block"` 规范化后比较。

| 配方 key | 方块注册名 | 规范化后 |
| --- | --- | --- |
| `netherrack` | `minecraft:netherrack` | netherrack = netherrack |
| `soulSand` | `minecraft:soul_sand` | soulsand = soulsand |
| `ice` | `minecraft:ice` | ice = ice |
| `blockBlaze` | `botania:blazeblock` | blaze = blaze |

这样即使矿石词典条目缺失或被改名，四条「特殊」转化也不会再被漏掉（`stone` / `logWood` 仍走词典，
`logWood` 的规范化对不上 `log`，属于预期——它的词典条目 Forge 自带）。

### 11.3 流体配方（水 → 雪）

物品槽放不下流体，所以用**装满流体的桶**代表该流体：

- 输入识别：`FluidUtil.getFluidContained(stack)` 拿到流体，取其 `Fluid#getBlock().getDefaultState()` 去匹配配方；
  因此 `water bucket → snow` 能命中 `Blocks.WATER` 那条配方。任何能装流体的容器都适用，不限于原版桶。
- 输出是方块：槽里变成产物，**空桶**返还（`Item#getContainerItem`）。
  空桶需要空槽；**没有空槽时转换会等待而不是吞掉桶**，避免物品丢失。
- 输出本身是流体：槽里变成**该流体的满桶**（`FluidUtil.getFilledBucket(FluidStack(fluid, 1000))`），不再额外返还空桶。
- 防复制：若 `getContainerItem` 返回的就是原物品本身（部分 mod 的容器），视为没有副产物。

空桶槽会被标记为 `workingTicks = -1`（已完成），否则底部只认「已完成」槽的抽取逻辑会让漏斗永远吸不走空桶。

### 11.4 诊断

`CommonProxy#postInit` 会调用 `TileMechanicalDaisy.logRecipeTable()`，在日志里打一行：

```
Pure daisy recipe table (7 entries): stone -> minecraft:livingrock, logWood -> minecraft:livingwood, ...
```

如果某个转化仍然不生效，这一行能直接证明 Botania 到底注册了哪些配方（以及有没有被别的 mod 改过），
比猜「是不是我写错了」快得多。

## 12. 底部只出产物 / GUI 禁止手动放入

### 12.1 物品丢失的真正原因（`Container#transferStackInSlot`）

旧代码的 `fillMachineSlots` 这么写：

```java
ItemStack remainder = inventory.insertItem(slot, stack, false);   // stack 是玩家槽里的那个对象
if (remainder.getCount() != stack.getCount()) {
    moved = true;
    stack.setCount(remainder.getCount());                          // ← 这里
}
```

`ItemStackHandler#insertItem` 的语义被用错了：

1. 返回的是**没插进去的剩余部分**，但玩家槽里的 `stack` 也在被调用栈里被复用；
2. 槽位上限是 1 时走 `reachedLimit` 分支，返回 `copy(count - 1)`，而传入的对象**仍指向玩家槽的 ItemStack**；
3. 一旦 `stack` 只剩 1 个（未触发 `reachedLimit`），原版实现会 **`stacks.set(slot, stack)` 把玩家槽的对象直接存进机器槽**，
   随后 `stack.setCount(0)` 会把机器槽里那份也清零 —— 物品凭空消失。

结果：shift 点击一摞 64 个石头，机器每槽放 1 个，剩下的数量被来回覆盖，最后只剩 1 个，其余全部丢失。

**修法**：不用 `insertItem` 的返回值做算术，改为「塞一个副本、塞成功再从原堆扣 1」：

```java
ItemStack one = stack.copy(); one.setCount(1);
ItemStack remainder = inventory.insertItem(slot, one, false);   // one 被吞掉或整份退回
if (remainder.isEmpty()) { stack.shrink(1); moved = true; }
```

这段代码现在已经被整体移除（见 12.2），但 `ItemStackHandler#insertItem` 的这个坑在别处照样会遇到，
所以记录在这里。

### 12.2 手动放入：允许，但插入必须走「副本」

（曾短暂改成 GUI 只读，按需求方要求已恢复手动放入。）

- 机器槽用普通 `SlotItemHandler`，`isItemValid` 走 `DaisyInventory#isItemValid` →
  `TileMechanicalDaisy#isValidInput`，即**只接受机器有配方的物品**（水桶算有效原料，空桶不算）。
- shift 点击走 `fillMachineSlots`：先 `stack.copy()` 出一个 `count = 1` 的副本交给 `insertItem`，
  **副本被完整接收（返回 EMPTY）之后**才对原堆 `shrink(1)`。原堆与机器槽从此不共享对象。
- 一次 shift 点击最多填满 8 个空槽，剩下的留在手里，不会丢。
- 与成品交换（点击已有产物的槽）由原版 `slotClick` 处理：产物回到光标，新原料进槽；
  `update()` 发现槽内容与 `produced[slot]` 不一致会把该槽重置为待加工，不会误判成成品。

### 12.3 底部只输出产物

`workingTicks == -1` 不足以判断「这是产物」：漏斗完全可能在产物被吸走的**同一 tick** 里塞进一个新原料，
此时槽位仍带着 -1 标记，底部就会把刚进来的原料当产物吸走（看起来就是「底部在输出输入的物品」）。

现在每个槽额外记录 `produced[slot]`（机器自己放进去的那一份 ItemStack）：

- 底部抽取要求 `workingTicks == -1` **且** 当前内容与 `produced[slot]` 完全相等（含 NBT / 数量）；
- 抽取成功后清空 `produced` 与标记；
- 玩家手取产物时 `DaisyInventory#extractItem` 也会清空标记（否则漏斗紧接着塞入同种物品会被误判成旧产物）；
- `readFromNBT` 时按「槽位仍标记 -1 → 内容就是产物」重建，避免存档重载后产物取不出来。

这样底部只可能给出机器产出的东西（包括空桶这一副产物），永远不会吐出原料。

## 13. 阶段 3：机械魔力池 + 机械符文祭坛 + 三台机器的收尾规则

### 13.1 公共底座 `TileManaMachine`

两台带魔力的机器都继承它，它做三件事：

| 能力 | 实现 |
| --- | --- |
| 魔力缓存 | `int mana` + `useMana/recieveMana`，上限由子类给（都是 100,000） |
| Botania 接口 | 同时实现 `IManaPool`、`ISparkAttachable`、`IManaReceiver` |
| GUI 占用 | `Set<UUID> users`，容器开/关时登记/注销 |
| 同步 | 每 10 tick `notifyBlockUpdate`，`getUpdatePacket` 里带 mana（符文祭坛另带 progress） |

**为什么要实现 `IManaPool` 而不只是 `ISparkAttachable`**：反编译 `EntitySpark` 可以看到它对
`IManaPool` 有显式 `instanceof` 分支。只实现 `ISparkAttachable` 时火花能"挂"在方块上，但
扩散/聚集升级的推送逻辑不会把它当成正经魔力池。补上 `isOutputtingPower/getColor/setColor`
（颜色恒 null）之后，聚集火花能从池子往机器送、扩散火花能从机器往外送。

### 13.2 机械魔力池 `TileMechanicalManaPool`

- 槽位：0 催化剂、1 输入、2 输出（GUI 坐标 53,47 / 53,25 / 111,37，与上游一致）。
- 配方直接读 `BotaniaAPI.manaInfusionRecipes`，用 `RecipeManaInfusion#matches(ItemStack)`。
- **催化剂优先**：同一物品若同时有普通配方和催化剂配方，带催化剂的那条胜出（与真实魔力池一致）。
  催化剂槽只接受 `alchemyCatalyst` / `conjurationCatalyst`。
- 每 tick 最多做一次（cooldown 1 tick），先判断魔力、再判断输出槽能否放下，最后才扣魔力 + 消耗输入。
- 物品侧：顶面只进（催化剂 + 输入），底面只出（输出），**四周不提供物品能力**（留给其他模组灌 mana）。
- 破坏：魔力消失，催化剂掉出，输入/输出丢失。

### 13.3 机械符文祭坛 `TileMechanicalRunicAltar`

- 槽位：0..15 输入（左 4x4）、16..31 输出（右 4x4），共 32 槽。GUI 216x195，玩家背包在 (28,113)。
- 配方读 `BotaniaAPI.runeAltarRecipes`（`RecipeRuneAltar extends RecipePetals`）。
- 输入匹配：把每条配方的 `getInputs()` 逐个匹配到**未被占用**的输入槽上（每个槽只喂一个材料）。
- **优先级**：按产物符文归类，魔力符文(meta 8) → 四季(4..7) → 七宗罪(9..15) → 基础(0..3) → 其他（附属）。
- **消耗**：120 tick（6 秒），每 tick 扣 `ceil(总魔力/120)`。中途没魔力就停在那里，已扣的不退；
  破坏方块材料和成品都不掉。
- **红石**：制作中（progress > 0）输出 15，状态翻转时 `notifyNeighborsOfStateChange`。
- 物品侧：顶面只进（16 个输入槽），底面只出（16 个输出槽），四周无物品能力。
- 配方在开工瞬间锁定，避免中途换材料导致产物和消耗对不上。

### 13.4 三台机器的共同规则

- **手动放入**：允许；shift 点击逐槽放 `count=1` 的**副本**，原堆只在副本被接收后 shrink，
  因此不会出现 12.1 那种"背包和槽位共享同一个 ItemStack"的丢失。
- **防刷**：所有产物都要先通过空间检查才扣材料/魔力；副产物（空桶）没有空槽时转换会等待而不是吞掉。
- **占用保护**：`removedByPlayer` 里查 `IGuiUsers#isInUse()`，占用时返回 false 并给玩家一条
  `message.botanicalmachinery.in_use`（"其他玩家正在使用%s无法破坏，请先关闭GUI页面再破坏此方块"）。
- **破坏掉落**：白雏菊、符文祭坛 → 内部物品全部消失；魔力池 → 只掉催化剂。
- **Tooltip**：三个 GUI 都在 `drawScreen` 里调用 `renderHoveredToolTip`，悬停可见名称与 lore。

### 13.5 尚未验证

- 实机：火花挂载/推送、GUI 槽位对齐、符文配方能否被真实原料匹配上（依赖 `getInputs()` 的元素类型）。
- 文档里"破坏时提示其他玩家"的文案按需求原文保留，`%s` 会替换成当前机器名。

## 14. 阶段 3.1 修复（火花供能 / 输出闪烁 / JEI 联动 / 白雏菊输入校验）

### 14.1 机械魔力池收不到魔力：三个叠加的原因

**(1) 火花根本放不上去。** 1.12.2 的右键顺序是
`Block#onBlockActivated` → `Item#onItemUse`（反编译 `PlayerControllerMP.func_187099_a`：
`Block.func_180639_a` 在 offset 306，`ItemStack.func_179546_a` 在 549/607），
而我们的 `onBlockActivated` 无条件 `return true`，于是手持火花右键只会打开 GUI。
Botania 自己的 `BlockPool` **完全没有重写 `onBlockActivated`**，正是为了不挡住火花。

修法：`BlockBase#shouldDeferToItem(player, hand)` —— 潜行、或手持 `ModItems.spark` 时返回
`false`，把这次右键让给物品。

**(2) `getAttachedSpark()` 缓存了实体引用。** 真实 `TilePool` 的 `attachSpark` 是空实现，
`getAttachedSpark()` 是**按需扫描方块上方一格**里的 `ISparkEntity`。缓存字段有两个坑：
字段不进存档（区块重载后可再放一个火花），以及火花死亡后引用永远非空 ——
`ItemSpark` 要求 `getAttachedSpark() == null` 才允许放置，于是再也放不上新火花，
表现为「这台机器永远不接收魔力」。现在照抄 TilePool 的写法。

**(3) `areIncomingTranfersDone()` 返回了 `true`。** 真实 `TilePool` 恒返回 `false`
（是否已满由 `isFull()`/`getAvailableSpaceForMana()` 表达）。已改正。

另外 `isOutputtingPower()` 改为 `false`：这两台机器是纯魔力消耗方，不再对外宣称输出。

> 1.12.2 的火花升级语义（`EntitySpark#onUpdate` 源码）：
> **聚集(DOMINANT)** 从附近的空升级火花所在魔力池抽取；**扩散(RECESSIVE)** 向附近的
> 非聚集火花推送；**弥散(DISPERSIVE)** 只给玩家身上的魔力饰品充能，**不会**给方块供能。
> 因此「机器不接魔力」的正确接法是：机器上放普通火花 + 隔壁魔力池放**扩散**火花，
> 或机器上放**聚集**火花。

### 14.2 输出槽闪烁

`TileEntity#getUpdateTag()` 在 1.12.2 **不调用 `writeToNBT`**，只写 `id/x/y/z`
（`func_189517_E_` → `func_189516_d`，已确认字节码），所以更新包里从来没有 Inventory。
而 `super.handleUpdateTag(tag)` 会走 `readFromNBT` → `inventory.deserializeNBT(空 tag)`
→ 客户端槽位被清空再重建，物品就一闪一闪；有火花每秒灌魔力时 `recieveMana` 还会
每 tick 触发一次 `notifyBlockUpdate`，闪烁就变成高频。

修法：
- `TileManaMachine#handleUpdateTag` 不再调用 super，只读 mana；符文祭坛在其上再读 progress。
- 物品内容完全走容器槽位包（原版箱子就是这么做的）。
- `recieveMana`/`useMana` 只 `markDirty()`，视觉同步交给 10 tick 的定时器。

### 14.3 JEI：催化剂 + 点击箭头查配方

| 机器 | 挂到的分类 UID | 效果 |
| --- | --- | --- |
| 机械白雏菊 | `botania.pureDaisy` | 催化剂栏 + 按 U 查配方 |
| 机械魔力池 | `botania.manaPool` | 同上（该分类含普通/炼金/炼造全部灌注配方） |
| 机械符文祭坛 | `botania.runicAltar` | 同上 |

UID 全部取自各 `getUid()` 的常量池（`botania.manaPool` / `botania.runicAltar` /
`botania.pureDaisy`）。

GUI 内新增箭头图标 `textures/gui/arrow.png`（魔力池 78,32；祭坛 88,56），
用 `IModRegistry#addRecipeClickArea(GuiClass, x, y, w, h, uid)` 把这块矩形变成
「点击查看配方」热区。坐标常量在 GUI 类里公开，GUI 与 JEI 两侧引用同一份，不会错位。

### 14.4 白雏菊：自动化只能输入有效原料

**Forge 1.12.2 的 `ItemStackHandler#insertItem` 不调用 `isItemValid`**
（1.13+ 才加；已用字节码确认），所以漏斗/管道可以无视 `isItemValid` 直接塞入圆石。
三台机器的 `insertItem` 现在都自己校验：

| 机器 | 规则 |
| --- | --- |
| 白雏菊 | 必须是纯雏菊配方能接受的物品（含装流体的桶） |
| 机械魔力池 | 催化剂槽只收炼金/炼造催化器，输入槽必须有灌注配方；输出槽放行（机器自己写） |
| 机械符文祭坛 | 输入槽必须是某条符文配方的材料；输出槽放行 |

GUI 侧本来就走 `Slot#isItemValid`，所以手动放入的规则不变。

## 15. 阶段 3.3：mana 即时结算 + 箭头热区对齐

### 15.1 符文祭坛改为「开工即扣」

旧流程是「每 tick 扣一点 mana，跑满 120 tick 才扣材料」，所以 GUI 里的魔力条是一格一格往下爬，
材料也要到合成结束才消失。现在与工作台一致：

```
找到配方 → 一次性扣光 mana → 一次性扣掉每种配料各 1 个 → 记下 pendingOutput
         → 120 tick 只剩动画 → 结束把符文放进输出槽
```

- 魔力不足时**一点进度都不开始**（不再有「付了半价卡住」的状态）。
- `pendingOutput` 是 `ItemStack` 并且写进 NBT，区块重载不会丢掉已经付过钱的成品。
- 输出槽满了就停在最后一 tick 等空间，不会销毁符文。
- 中断（拆方块）依旧不退款，符合"合成中断不返回已消耗的魔力"。

### 15.2 mana 变化即时同步

上一版为了避免输出槽闪烁，把 `useMana/recieveMana` 的视觉同步砍成了 10 tick 一次。
闪烁的真正原因是 `handleUpdateTag` 用空 tag 重置客户端库存（见 14.2），那个已经修掉，
所以现在恢复成：mana 一变就 `sync()`，GUI 魔力条在同一 tick 就能反映出来。

### 15.3 箭头「位置偏移」的真正原因：GUI 贴图必须是 256×256

`Gui#drawTexturedModalRect` 的 uv 归一化是**写死除以 256**的。之前生成的 `arrow.png` 是 16×12，
于是采样区间只有 `0 ~ 16/256`（即图片最左边 1 像素列），而那一列刚好是透明的 ——
箭头实际上**没有被画出来**，看起来就像"点击热区跑到了别的地方"。

现在 `arrow.png` 是 256×256 画布，箭头画在左上 16×12。

JEI 侧坐标本身是对的，两处都已用字节码核对：
- `mezz.jei.input.InputHandler`：`getRecipeClickableArea(gui, mouseX - gui.getGuiLeft(), mouseY - gui.getGuiTop())`
- `mezz.jei.gui.GuiEventHandler`（悬停提示）同样减去 `guiLeft/guiTop`
- `ModRegistry#addRecipeClickArea` 把 `(x, y)` 转成 `HoverChecker(top=y, bottom=y+h, left=x, right=x+w)`

也就是说热区与我们绘制箭头用的 `guiLeft + ARROW_X` 是同一套基准，贴图正常后二者必然重合。

## 16. 阶段 4：剩下五台机器

### 16.1 机械植物酿造台 `TileMechanicalBrewery`

| 项 | 值 |
| --- | --- |
| 槽位 | 0 = 容器（中间），1..6 = 材料，7 = 输出 |
| 时间 / 魔力 | 小瓶 7s·7000 / 烧瓶 12s·12000 / 熏香 40s·40000 / 吊坠 40s·40000 |
| 配方 | `BotaniaAPI.brewRecipes`（`getInputs()` 逐槽分配，`getOutput(container)` 生成成品） |
| 物品侧 | 顶 + 四侧只进，底只出 |
| 破坏 | 内部全部消失 |

容器类型**按注册名判断**（`flask` / `incense` / `pendant` / 其余当小瓶），不是按物品字段：
Botania 1.12.2 的小瓶与烧瓶共用 `ItemVial`，写死字段迟早会错。

### 16.2 机械花药台 `TileMechanicalApothecary`

- 21 槽：0 中心槽、1..16 环形材料、17..20 输出；`petalRecipes` 匹配。
- 水：独立 `FluidTank(8000)`，每份 1000 mB，**四周**才是流体面（顶/底不接流体）。
- `fill()` 在机器内没有任何材料时直接返回 0 —— 对应“只有输入材料，机器才接受水”。
- 优先级：功能花 &gt; 产能花。`BotaniaAPI.subTiles` 在 1.12.2 是 private，这里一次性反射读取
  （`core/FlowerKind`），失败则退化为“都同级”，不影响机器运行。
- 20 tick 一份，材料与水的扣除都在开工那一 tick。

### 16.3 工业凝聚板 `TileIndustrialAgglomerationFactory`

- 500,000  mana / 5 秒（真泰拉板 25 秒，这里是 5 倍速）；缓存上限也就是 500,000，正好一份。
- 只认 `ingotManasteel` / `manaPearl` / `manaDiamond` 三个矿词，顺序任意，产物 `ingotTerrasteel`。
- 顶进、底出、四侧无物品能力（留给别的模组灌 mana）。
- 魔力不足不扣材料、不走进度；破坏掉材料与魔力。
- 加了普通火花也不会主动吸魔力（1.12.2 的 NONE 火花不会搬运魔力），只有聚集火花会拉。

### 16.4 微型精灵门 `TileAlfheimMarket`

- 4 进 1 出，`elvenTradeRecipes`，每次 500 mana，即时完成。
- 同样只有“聚集火花 / 池子上的扩散火花”能供电，普通火花不产生任何传输。

### 16.5 魔力存储盒 `TileManaBattery`

| 项 | 普通 | 创造 |
| --- | --- | --- |
| 容量 | 16,000,000 | 固定 5,000,000 |
| 速率 | 5,000 /t（双向） | 5,000,000 /t（双向） |
| 槽位 | 0 充能（电池→物品）、1 抽能（物品→电池） | 同左，手镜也可 |

- 通过 `IManaPool` + `ISparkAttachable` 支持火花，也就能被附近的魔力发射器抽取。
- 创造版 `getCurrentMana()` 恒返回 5,000,000，`recieveMana` / `useMana` 都是空操作。
- 变体从**方块状态**判断（`BlockManaBattery.variant`），因此两种方块共用同一个 TE 类。

### 16.6 JEI

| 机器 | 分类 UID | 来源 |
| --- | --- | --- |
| 酿造台 | `botania.brewery` | Botania |
| 花药台 | `botania.petals` | Botania |
| 精灵门 | `botania.elvenTrade` | Botania |
| 凝聚板 | `botanicalmachinery.terrasteel` | **本模组自建**（Botania 没有泰拉板的 JEI 页） |

自建分类只有一个配方（三材料 → 泰拉钢锭，标注 500,000 mana / 5s），背景是
`textures/gui/jei_terrasteel.png`。六个 GUI 的箭头都通过 `addRecipeClickArea` 指向对应 UID。
魔力存储盒没有配方，所以没有箭头。

### 16.7 尚未实机验证

- 酿造台：`RecipeBrew#getOutput` 对空瓶/空烧瓶的返回、`brewKey` 判断。
- 花药台：水的 `IFluidHandler` 与管道模组的交互、功能花优先级（依赖反射取到 `subTiles`）。
- 凝聚板：`ingotManasteel` 等矿词在整合包里是否被改名。
- 精灵门：多产物配方只取第一个产物。

## 17. 统一为「工作台式」一次性结算（阶段 4.1）

改造目标：除两种魔力存储盒外，所有机器都像工作台一样**一次算清**，不允许出现
「材料扣了、魔力扣了一点、成品还没出来」这种中间态。

### 17.1 三段式模型

```
① 结算 settle   →  ② 入账 record  →  ③ 投放 deliver
```

1. **结算**：`tryStart()` 里按顺序过三道门禁——
   配方匹配 → 输出位够不够（`MachineStacks.canStore`）→ 魔力够不够（`useMana`）。
   任何一道不过就 `return`，**一个材料不扣、一点 mana 不扣**。
2. **入账**：材料与 mana 在同一 tick 全部扣除，随即 `pending.begin(output, ticks)`。
   成品以 `ItemStack` 形态进入 `PendingCraft`，并立刻进入 `writeToNBT` 的覆盖范围。
3. **投放**：动画结束（或 `ticks == 0` 的即时机器）后 `tryDeliver()` 把成品塞进输出槽。
   输出槽满 → 成品留在缓冲区继续等，**不会丢、不会掉地上**。

关键点：成品从被「买下」的那一刻起就与配方表、输入槽、剩余 mana 全部解耦，
所以区块卸载/存档/重启后靠 NBT 就能还原（`PendingCraft.readFromNBT`）。

### 17.2 新组件

| 类 | 职责 |
| --- | --- |
| `core/PendingCraft` | 已付费成品 + 进度 + total 的持有者；`begin/advance/isReady/clear`；`writeToNBT/readFromNBT` 持久化；`writeSync/readSync` 只同步进度与「是否被输出位卡住」 |
| `core/MachineStacks` | `canStore(handler, from, to, stack)` / `store(...)`，统一按槽位上限判断能否放下，替代六份复制粘贴 |

NBT 键：`PendingOutput`（成品）、`CraftProgress`、`CraftTotal`、`CraftBlocked`（仅网络包）。
旧存档里的 `Progress` / `MaxProgress` 会被忽略；旧的 `PendingOutput` 仍能读出来，
且因 `CraftTotal` 缺失被当作 `total = 0`，读档后第一 tick 直接投放——旧存档里
「卡在进度条 100% 的成品」不会丢。

### 17.3 各机器的结算参数

| 机器 | 成本 | ticks | 立即投放 |
| --- | --- | --- | --- |
| 机械魔力池 | `manaInfusionRecipes.getManaToConsume()` | 0 | 是（同 tick） |
| 机械符文祭坛 | 魔力 8000 / 四季 8000 / 七宗罪 12000 / 基础 5200 | 120 | 否 |
| 机械植物酿造台 | 小瓶 7000 / 烧瓶 12000 / 熏香 40000 / 吊坠 40000 | 7s / 12s / 40s / 40s | 否 |
| 机械花药台 | 1000 mB 水 | 20 | 否 |
| 工业凝聚板 | 500,000 | 100 | 否 |
| 微型精灵门 | 500 | 0 | 是（同 tick） |
| 机械白雏菊 | 无 | 配方自带 `getTime()` | 原地替换，见 17.4 |

### 17.4 机械白雏菊为什么没有 `PendingCraft`

它没有 mana、也没有独立输出槽：输入物品在完成那一 tick 被成品**原地替换**，
替换本身是原子的，成品就是槽位内容，也就是 NBT 里已有的东西。
唯一需要「等空位」的情况是桶装流体的空桶返还（需要另一个空槽），
此时机器不消耗输入、只是暂不转换，等价于「输出空位不足则不合成」。

### 17.5 顺手修掉的一个坑

酿造台原先是先 `container.shrink(1)` 再 `ticksFor(container)` / `manaFor(container)`：
小瓶数量为 1 时 `shrink` 后栈已空，`kindOf()` 再取 `getItem()` 就可能拿到 null
（NPE）或退化成默认值，导致**时长与 mana 价按错的容器算**。
现在改为进入结算前先 `Kind kind = kindOf(container)`，扣除与计价都用这份快照。

### 17.6 GUI 反馈

输出位被占满时进度条会停在 100%，以前看起来像卡死。现在 `isOutputBlocked()`
（服务端 `pending.isReady()`，客户端靠 `CraftBlocked` 同步）会为真，
把鼠标放到进度条上会多出一行：`输出已满：成品已保存在机器内，腾出空位后自动输出`。

## 18. GUI 几何修正（阶段 4.2）

问题：箭头画了两遍（贴图自带一个 + 自绘 `arrow.png`），花药台的水量条在框外又画了一条黑条。
根因是之前对照上游时只抄了槽位坐标，没抄绘制几何。本章按上游 1.15.2 的 `Screen*` 类
逐项对齐——本地 GUI 贴图与上游**逐像素一致**（已用 PIL 比对），所以上游坐标可以直接用。

### 18.1 箭头：只用贴图自带的

`arrow.png` 从此只服务 JEI 自己的配方页，机器 GUI 一律不再绘制它。

每张面板贴图都已经画好箭头，并且**在同一张贴图的 `(xSize, 0)` 处放了"已填充"副本**，
进度用 `drawTexturedModalRect(destX, destY, xSize, 0, round(W*pct), H)` 从左往右盖上去。
两条箭头再也不会重叠。

| GUI | 箭头矩形 (x,y,w,h) | 填充源坐标 | 方向 |
| --- | --- | --- | --- |
| 机械魔力池 | 77,36,22,16 | 无（即时机器） | — |
| 机械符文祭坛 | 87,64,22,16 | 216,0 | 左→右 |
| 机械植物酿造台 | 96,48,22,16 | 176,0 | 左→右 |
| 机械花药台 | 87,64,22,16 | 196,0 | 左→右 |
| 微型精灵门 | 77,35,22,16 | 无（即时机器） | — |
| 工业凝聚板 | 73,51,30,25 | 176,0，底边 76 向上长 | 下→上 |

`JEIPluginBotanicalMachinery` 的 `addRecipeClickArea` 直接引用上面这些常量，所以热区与
背景箭头严格重合——点背景箭头就出配方。

### 18.2 花药台水量条：填进原框里

贴图右侧 `x=162..180, y=15..97` 就是原版水量条（黑边框 + 内部 1px 细条纹，条纹在偶数行）。
之前自绘的黑条在 `x=178` 处，跑到框外面去了。现在：

- 蓝条只填内部 `x=163..179, y=16..96`（17×81），`0xFF3F76E4`；
- 液面按 `WATER_CELL=2` 对齐，一格一格涨（满箱时补上最后那 1 行）；
- 在蓝条上按同样相位重画 1px 暗线，保留"每格"的分段感；
- 顶部加一条 1px 高光当作液面；
- 自绘黑条彻底删除。

### 18.3 魔力条为什么不换成 `misc/mana_bar.png`

`misc/mana_bar.png` 是 **纯黑 16×78 占位图**（每个像素都是 `0,0,0,255`），
`misc/current_mana.png` 才是蓝色填充。照上游坐标画出来是一根黑柱子，比自绘的还难看。
所以魔力机器继续用自绘扁平条（暗色轨道 + 蓝色填充），由 `client/GuiManaBar` 统一绘制；
它**不是重复绘制**——这些面板贴图里根本没有魔力槽位，不存在"原版魔力条"。

### 18.4 花药台 0 号槽 = 种子槽

对照上游 `TileMechanicalApothecary#isValidStack`（`slot == 0` 只收 `Tags.Items.SEEDS`）：

- 0 号槽只收种子：`listAllSeeds` 矿词 + 原版四种种子（小麦/南瓜/西瓜/甜菜）；
- 花瓣只认 1..16 环槽（`assignSlots(..., INPUT_START, OUTPUT_START)`）；
- **每朵花消耗 1 个种子**，与花瓣、1000 mB 水在同一次结算里一起扣；
- 没有种子时 `findRecipe` 直接返回 null，机器不启动、不扣任何东西；
- GUI 在 0 号槽为空时画一个淡化的小麦种子做提示，悬停显示"种子槽"说明。

### 18.5 水量条位置修正（第二次）

症状：花药台的水量条跑到 4x4 花瓣格子上方（GUI 坐标约 48,8），而量表在 162..180。

两个问题叠在一起：

1. **`GuiContainer` 的背景层没有平移**。1.12.2 的 `drawGuiContainerBackgroundLayer` 是在
   绝对（已缩放）坐标里作画的，所以面板用 `drawTexturedModalRect(guiLeft, guiTop, ...)`，
   任何 `drawRect` 也必须自己加 `guiLeft/guiTop`。原来的 `drawRect(WATER_X, ...)` 少了这一步。
2. **在 `drawRect` 之前调用物品渲染会污染坐标系**。`drawSeedHint()` 用了
   `renderItemAndEffectIntoGUI`，它内部会 push/translate/scale 一次；在这之后继续用
   `drawRect` 画矩形，位置就不对了。旧版没有种子提示，所以当时的黑条位置是"对的"。

修法：

- 水量改成**贴图切片**：新资源 `textures/gui/apothecary_water.png`（17x81，深浅蓝 1px 交替，
  与量表本身的条纹相位一致），用 `Gui.drawModalRectWithCustomSizedTexture` 从底部裁 `filled`
  行贴到 `(guiLeft + 163, guiTop + 97 - filled)`——和面板走同一条绘制路径。
- 种子提示挪到**最后**画，并包在 `pushMatrix/popMatrix` 里，画完立刻恢复矩阵。
- 保留一行一次性日志 `apothecary water gauge: guiLeft=... filled=... drawAt=(x,y)`，
  下次再对不上可以直接从 `latest.log` 读出运行时的真实坐标。

顺带说明：`drawRect` 本身没有问题（旧版黑条在 178 时确实出现在最右侧），
问题在于背景层没有平移 + 物品渲染留下的变换。
