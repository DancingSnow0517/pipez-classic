# Pipez Classic (1.7.10 GTNH)

将 [Max Henkel 的 Pipez](https://github.com/henkelmax/pipez) 移植至 **Minecraft 1.7.10 / GregTech: New Horizons (GTNH 2.9.2)** 环境的轻量化、低延迟多功能管道模组。

---

## 管道类型

- **物品管道 (Item Pipe)**：支持 `IInventory` / `ISidedInventory` 与双箱自动合并。
- **流体管道 (Fluid Pipe)**：支持 `IFluidHandler` 多储罐探测与传输。
- **能量管道 (Energy Pipe)**：支持 CoFH RF（`IEnergyReceiver` / `IEnergyProvider`）被动接收与主动拉取，内置防递归循环保护。
- **通用管道 (Universal Pipe)**：集物品、流体、RF 能量于一体，可在界面左侧标签页中分别配置。

> 注：面向 GTNH 1.7.10 环境，已移除 Mekanism 依赖检测及气体管道。

---

## 核心特性

- **低开销设计**：仅处于抽取或手动断开状态的管道拥有 `TileEntity`（普通路径管道 `metadata == 0` 无 TE、零刻更新开销）；采用 `ISimpleBlockRenderingHandler` 静态区块网格渲染，无 TESR 性能损耗。
- **灵活的管道操作**：
  - 使用 **管道扳手**（或 GregTech / BuildCraft / CoFH 等兼容扳手）**Shift + 右键** 连接臂可切换抽取状态或断开连接；对管道核心面 Shift + 右键可重新连接。
  - 直接右键抽取端口打开配置界面；手持升级芯片 **Shift + 右键** 抽取端口可快速安装或替换升级。
- **五档升级体系**（配置与过滤规则全部存储在升级芯片的 NBT 中，支持合成台复制或清空配置）：
  - **基础升级 (Basic)**：解锁红石控制模式（忽略 / 充能时关闭 / 充能时开启 / 始终关闭）。配方接入 GTNH 铁粒矿典（`nuggetIron`）。
  - **进阶升级 (Improved)**：解锁分配模式（最近优先 / 最远优先 / 轮询调度 / 随机分配）。
  - **高级升级 (Advanced)**：解锁黑白名单与完整过滤器系统。
  - **终极升级 (Ultimate)**：接入 Et-Futurum-Requiem 下界合金锭（`ingotNetherite`）配方，提供极高传输速率。
  - **无限升级 (Infinity)**：无上限传输（默认无合成表，适用于创造或魔改）。
- **适配 GTNH 的过滤器系统**：
  - 支持物品 ID 与 **元数据匹配**（`modid:item@meta`，自动适配 GregTech 多元数据物品，如 `gregtech:gt.metaitem.01@11035`）。
  - 支持 **矿物词典过滤**（以 `#` 开头，例如 `#ingotIron`、`#logWood`）。
  - 支持 **NBT 匹配**（精确匹配 / 模糊包含匹配）、单条过滤反选，以及使用 **过滤器目标工具** 绑定指定目标坐标与朝向。
  - 在配置或过滤界面中支持 Shift + 点击快捷添加物品或流体容器过滤。

---

## GTNH 生态集成

- **GregTech 5 Unofficial**：配方接入 GTNH 铁粒矿典（`OrePrefixes.nugget.get(Materials.Iron)`），兼容 GT 扳手（`craftingToolWrench`）。
- **Et-Futurum-Requiem**：终极管道升级接入下界合金锭（`ingotNetherite`）。
- **Waila**：准星指向管道抽取端口时显示当前升级名称与各类型传输速率。
- **NEI**：自动避让通用管道界面左侧标签页区域，防止物品栏遮挡。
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
