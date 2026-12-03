# Pipez Classic (1.7.10 GTNH)

将 [Max Henkel 的 Pipez](https://github.com/henkelmax/pipez) 移植至 **Minecraft 1.7.10 / GregTech: New Horizons (GTNH 2.9.2)** 环境的轻量化、低延迟多功能管道模组。

---

## 管道类型

- **物品管道 (Item Pipe)**：支持 `IInventory` / `ISidedInventory` 与双箱自动合并。
- **流体管道 (Fluid Pipe)**：支持 `IFluidHandler` 多储罐探测与传输。
- **能量管道 (Energy Pipe)**：支持 CoFH RF（`IEnergyReceiver` / `IEnergyProvider`）被动接收与主动拉取，内置防递归循环保护。
- **EU 管道 (LV – MAX，共 14 级)**：专为 GregTech 5 Unofficial 打造的电压分级 EU 管道（覆盖 `LV` 32 EU/t 至 `MAX` 2,147,483,640 EU/t），不同电压等级彼此隔离；支持直连 GT 机器与 GT 线缆网络、通过管道升级提升最大电流、并在尝试输送超压电力时烧毁输出端管道。
- **通用管道 (Universal Pipe)**：集物品、流体、RF 能量于一体，可在界面左侧标签页中分别配置。

> 注：面向 GTNH 1.7.10 环境，已移除 Mekanism 依赖检测及气体管道。

---

## 核心特性

- **低开销设计**：全部 18 种管道共用单个方块 ID（`pipez:pipe`，依托 GTNH `EndlessIDs` 16 位 metadata 区分），普通路径管道无 `TileEntity`、零刻更新开销，EU 管道采用不参与世界 tick 的 `EuPipeTileEntity`（`canUpdate() == false`）；5 档升级共用单个物品 ID（`pipez:upgrade`），保障 NEI 有序展示；采用 `ISimpleBlockRenderingHandler` 静态区块网格渲染，无 TESR 性能损耗。
- **灵活的管道操作**：
  - 使用 **管道扳手**（或 GregTech / BuildCraft / CoFH 等兼容扳手）**Shift + 右键** 连接臂可切换抽取状态或断开连接；对管道核心面 Shift + 右键可重新连接。
  - 直接右键抽取端口打开配置界面；手持升级芯片 **Shift + 右键** 抽取端口可快速安装或替换升级。
- **五档升级体系**（配置与过滤规则全部存储在升级芯片的 NBT 中，支持合成台复制或清空配置，物品提示直观展示物品 / 流体 / RF / EU 四项速率）：
  - **无升级**：物品 `4 / 20 ticks`、流体 `50 mB / tick`、RF `256 RF / tick`、EU 最大电流 `1 A`。
  - **基础升级 (Basic)**：解锁红石控制模式（忽略 / 充能时关闭 / 充能时开启 / 始终关闭）；速率提升至物品 `8 / 15 ticks`、流体 `100 mB / tick`、RF `1,024 RF / tick`、EU `4 A`。配方接入 GTNH 铁粒矿典（`nuggetIron`）。
  - **进阶升级 (Improved)**：解锁分配模式（最近优先 / 最远优先 / 轮询调度 / 随机分配）；速率提升至物品 `16 / 10 ticks`、流体 `500 mB / tick`、RF `8,192 RF / tick`、EU `16 A`。
  - **高级升级 (Advanced)**：解锁黑白名单与完整过滤器系统；速率提升至物品 `32 / 5 ticks`、流体 `2,000 mB / tick`、RF `32,768 RF / tick`、EU `64 A`。
  - **终极升级 (Ultimate)**：接入 Et-Futurum-Requiem 下界合金锭（`ingotNetherite`）配方；速率提升至物品 `64 / tick`、流体 `10,000 mB / tick`、RF `131,072 RF / tick`、EU `256 A`。
  - **无限升级 (Infinity)**：全类型无上限传输（默认无合成表，适用于创造或魔改）。
- **GregTech EU 管道机制**：
  - **跨网络互联**：同时兼容 GT 机器（发电机、电池箱、变压器、动力仓、能源仓、机器外壳等）与 GT 线缆（`IMetaTileEntityCable`），状态变更时自动触发 `GregTechAPI.causeCableUpdate` 刷新相邻线缆网络，并内置递归环路保护。
  - **电流与电压规则**：管道等级决定最大电压，升级芯片决定每刻最大电流（均可在 `config/pipez.cfg` 的 `[eu_pipe]` 分类下调整）；当抽取端尝试向有需求的负载输送高于管道额定电压的电力时，输出管道会烧毁为火焰（并掉落已安装的升级芯片）。
  - **组装机配方**：各等级 EU 管道均在 GregTech 组装机中制作——使用对应阶段 `6× 外壳板材 + 2× 1x 线缆/超导线`，耗时 `10s`，耗电 `GTValues.VP[tier]`，产出 `16×` EU 管道。
- **适配 GTNH 的过滤器系统**：
  - 支持物品 ID 与 **元数据匹配**（`modid:item@meta`，自动适配 GregTech 多元数据物品，如 `gregtech:gt.metaitem.01@11035`）。
  - 支持 **矿物词典过滤**（以 `#` 开头，例如 `#ingotIron`、`#logWood`）。
  - 支持 **NBT 匹配**（精确匹配 / 模糊包含匹配）、单条过滤反选，以及使用 **过滤器目标工具** 绑定指定目标坐标与朝向。
  - 基于 **ModularUI 2** 构建界面：支持直接从 **NEI 拖拽物品或流体**（兼容 GT 流体展示物品、AE2 流体滴及各类流体容器）到过滤槽位或过滤列表快速添加，也支持在主界面与编辑子面板中 **Shift + 左键** 背包物品快速添加/填入。

---

## GTNH 生态集成

- **ModularUI 2 & EndlessIDs**：界面完全基于 ModularUI 2 构建（含可拖动过滤编辑子面板与原生滚动列表）；单方块 ID 的多变体元数据依托 GTNH 内置的 EndlessIDs 16 位 metadata。
- **GregTech 5 Unofficial**：提供 LV – MAX 共 14 级 EU 管道与组装机配方，实现 `IEnergyConnected` 与线缆网络更新联动；基础升级接入 GTNH 铁粒矿典（`OrePrefixes.nugget.get(Materials.Iron)`），兼容 GT 扳手（`craftingToolWrench`）。
- **Et-Futurum-Requiem**：终极管道升级接入下界合金锭（`ingotNetherite`）。
- **Waila**：准星指向管道抽取端口时显示当前升级名称与各类型传输速率（EU 管道显示当前每刻最大电流）。
- **NEI**：支持在过滤界面与过滤列表中直接拖拽 NEI 物品/流体设置过滤，自动避让通用管道界面左侧标签页区域，并可直接查阅组装机中的 EU 管道配方。
- **BuildCraft / CoFH**：支持 CoFH RF 能量传输，管道扳手双向实现 `IToolWrench` 与 `IToolHammer`。

---

## 开发与构建

本项目基于 **GTNHGradle (RetroFuturaGradle)** 构建，并通过 `io.github.DancingSnow0517.gtnh-catalog.settings` 对齐 **GTNH 2.9.2** 依赖版本。

```bash
# 格式化代码
./gradlew spotlessApply

# 编译、代码检查与重混淆打包（产物输出至 build/libs/）
./gradlew build

# 启动开发环境客户端 / 服务端
./gradlew runClient
./gradlew runServer
```

---

## 致谢

- 原版 Pipez 模组作者：[Max Henkel](https://github.com/henkelmax/pipez)
- 构建模板与生态支持：[GTNewHorizons](https://github.com/GTNewHorizons) & [gtnh-catalog](https://github.com/DancingSnow0517/gtnh-catalog)
