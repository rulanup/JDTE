---
navigation:
  title: 流体混合器
  icon: "jdte:advanced_fluid_mixer"
  position: 15.5
item_ids:
  - jdte:parasitic_goo_fluid_bucket
  - jdte:life_goo_fluid_bucket
  - jdte:terrain_goo_fluid_bucket
  - jdte:pattern_goo_fluid_bucket
  - jdte:blazebloom_goo_fluid_bucket
  - jdte:dusktide_goo_fluid_bucket
  - jdte:embercalyx_goo_fluid_bucket
  - jdte:primogel_goo_fluid_bucket
  - jdte:rockmarrow_goo_fluid_bucket
  - jdte:shadowpulse_goo_fluid_bucket
  - jdte:starpendant_goo_fluid_bucket
  - jdte:voidshimmer_goo_fluid_bucket
  - jdte:advanced_fluid_mixer
  - jdte:extended_fluid_mixer
  - jdte:mixing_upgrade
  - jdte:ultimate_mixing_parallel_upgrade
---

# 流体混合器

流体混合器消耗 FE 能量，将一种或两种输入流体（输入罐 A 与输入罐 B）以及可选的物品催化剂混合，合成输出新的目标流体。

配方类型为 `jdte:fluid_mixer`。输入罐 A 和产物流体必填，第二种流体和物品催化剂按配方选用。

## 变体

| 机器 | 升级槽 | 并行卡上限 | 能量容量 | 储罐容量 |
|------|-----------|-----------|----------|----------|
| 高级流体混合器 | 4 | 共 1 张 | 100,000 FE | 3 × 8,000 mB |
| 扩展流体混合器 | 8 | 共 1 张 | 200,000 FE | 3 × 8,000 mB |

## 功能与布局

### 储罐与槽位结构

- **输入罐 A（左侧）**：基础容量 8,000 mB，用于注入第一种配方流体。
- **输入罐 B（右侧）**：基础容量 8,000 mB，用于注入第二种配方流体。
- **物品催化剂槽**放入配方所需物品。例如每批时间流体需要 1 个时间流体催化剂。
- **输出罐（居中下方）**：基础容量 8,000 mB，用于接收混合产出的流体。不接受外部主动灌入，仅供抽取或自动 I/O 输出。

### 处理流程

1. 机器自动检测输入罐 A、输入罐 B 中的流体以及中间槽位的物品，匹配有效配方。
2. 满足配方需求且拥有足够 FE 时开始处理，并在进度条推进完成后扣除原料并产出流体。
3. 支持通过绝对方向自动 I/O（Auto I/O）向相邻容器自动抽取原料或推送产物流体。
4. 支持红石控制（无视红石 / 低电平工作 / 高电平工作）。

## 混合升级与并行

把混合并行升级或顶级混合并行升级放入普通升级槽。两者互斥，每台机器只能安装其中一张。

- **未安装**：每次混合处理 1 个标准配方批次。
- **混合并行升级**：最多并行处理 8 批。
- **顶级混合并行升级**：并行上限为 2,147,483,647 批。两种升级都会按原料、输出空间和 FE 的实际余量限制本次批次数。

## 升级效果

| 升级 | 效果 |
|------|------|
| 容量 | 使机器的 FE 容量和所有 3 个流体储罐容量翻倍（最多 3 张） |
| 流体 | 仅使 3 个流体储罐容量翻倍（最多 3 张） |
| 超频 | 锁定 1 tick 处理间隔，每 tick 运行 2 次，能耗变为 3 倍 |
| 降频 | 锁定 40 tick 处理间隔，能耗降至 20% |
| 创造 | 免除 FE 能耗，并提供超频速度效果 |
| 混合并行 | 两档共限 1 张，最多并行 8 批 |
| 顶级混合并行 | 与普通版互斥，上限 2,147,483,647 批 |
| AE 读取 | 仅在绑定的 AE2 网络有合成任务时工作 |
| AE 输出 | 将输出流体与副产物自动回传至绑定的 AE2 网络 |

## 原生配方示例：时间流体

| 输入流体 A | 输入流体 B | 物品催化剂 | 产物流体 | 耗时 | 能耗 |
|-----------|-----------|-----------|----------|------|------|
| 水 1,000 mB | — | 时间流体催化剂 1 个 | 时间流体 250 mB | 100 tick (5 秒) | 5,000 FE |

## Mekanism 联动

机器会尝试读取化学灌注机配方。两种输入化学品和产物都能映射为已注册流体时，才能在混合器中加工。颜料混合机配方不在此兼容范围。

## 合成

### 高级流体混合器

<BlockImage id="jdte:advanced_fluid_mixer" scale="2" />

<RecipeFor id="jdte:advanced_fluid_mixer" />

### 扩展流体混合器

<BlockImage id="jdte:extended_fluid_mixer" scale="2" />

扩展版有 8 个升级槽。先取出原机器的物品和升级卡，再按下方配方合成。

<RecipeFor id="jdte:extended_fluid_mixer" />

### 混合并行升级

<ItemImage id="jdte:mixing_upgrade" scale="2" />

最多并行处理 8 批。

<RecipeFor id="jdte:mixing_upgrade" />

### 顶级混合并行升级

<ItemImage id="jdte:ultimate_mixing_parallel_upgrade" scale="2" />

并行上限为 2,147,483,647 批。

<RecipeFor id="jdte:ultimate_mixing_parallel_upgrade" />

## 凝胶流体

将 1 个凝胶和 1000 mB 多态流体混合，得到 1000 mB 对应凝胶流体。倒出后，源头与支流会催化接触的方块，流水旁新放的方块也能加工。源头在 12000 游戏刻后蒸发，支流逐渐退去。用桶回收可保存剩余时间。

用方块取样器右键纹铸流体源，或混合已保存样本的凝胶。地貌凝胶先潜行取样再混合，流体进入的区块会逐步改变群系。

向生命凝胶流体源接入生命流体管道或手持生命流体桶右键补充。生物碰到支流时按基础生命和攻击力扣费。寄生流体能加速相邻机器并向同类机器蔓延，重叠时只额外运行一次。
