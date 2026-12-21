---
navigation:
  title: 矿物提取机
  icon: "jdte:mineral_extractor"
  position: 30
item_ids:
  - jdte:mineral_extractor
  - jdte:large_mineral_extractor
  - jdte:mineral_survey
---

# 矿物提取机

<BlockImage id="jdte:mineral_extractor" scale="2" />

## 只接电也能开工

不放清单时，机器直接使用所在地的群系。先接电，看到第一块原矿就说明产线通了。

| 每批资源 | 作用 |
|---|---|
| 5,000 FE | 基础生产 |
| 25 mB 经验流体 | 可选，产量翻倍 |
| 5 mB 时间流体 | 可选，只扣加速批次 |

装一张烧炼升级后，每批改用 10,000 FE。没有熔炉配方的矿石仍会原样输出。

## 一秒能出多少批

普通机每刻积累 64 点工作量，满 20 点结算一批。按每秒 20 刻、基础倍率计算：

$$ B = \frac{64 \times 20}{20} = 64 $$

大型机的基础工作量是普通机的四倍。默认倍率上限为 32 倍，安装超频或创造升级后为 64 倍，顶级超频为 640 倍。没有加速流体也能按基础速度运行。

## 换一片群系

<ItemImage id="jdte:mineral_survey" />

- 在目的地右键空白清单，再次右键查看矿种和估算概率。
- 将清单放进左槽。重载后若提示过期，回到目标群系重新记录。

## 搭建大型机

<ItemImage id="jdte:large_mineral_extractor" />

清空 3×3×2 的空间，在正面底层中间放下控制器。管道接外围部件，避开控制器。

四张清单的矿种一起算，同种矿的权重相加。只有四槽全空才用本地群系。一张过期就会整机停工。

## 堵住了怎么办

先清输出仓，再查电量、清单是否过期、过滤后是否还有候选矿。塞不下的工作会保留。

| 容量卡 | 输出格 | 每格上限 |
|---|---|---|
| 0 | 16 | 64 |
| 1 | 32 | 2048 |
| 2 | 48 | 4096 |
| 3 | 64 | 8192 |

## KubeJS 换流体

下面把时运改成岩浆、加速改成水。两种流体必须不同，重建配方时保留原 ID。

```js
ServerEvents.recipes(event => {
  event.remove({ id: 'jdte:mineral_extractor_resources' })
  event.custom({
    type: 'jdte:mineral_extractor_resources',
    fortune_fluid: 'minecraft:lava',
    acceleration_fluid: 'minecraft:water'
  }).id('jdte:mineral_extractor_resources')
})
```

- `fortune_fluid` 与 `acceleration_fluid` 必须指定不同的流体。
- 流体用量仍由现有的 `experienceFluidPerCycle` 与 `timeFluidPerAcceleratedCycle` 配置键控制；替换配方只改变角色流体，不改变这些消耗量。
- 必须保留固定配方 ID。缺失时，JDTE 会回退到旧的默认流体，并在日志中警告。
- `/reload` 不会删除机器内已有流体。旧角色流体仍可抽出，但不再参与生产；清空储罐后，机器才会接受新配置的角色流体。

## 过滤与自动化

- 支持容量、流体、过滤、超频、创造、顶级超频、顶级容量、AE 合成读取和两档 AE 输出。每台还可安装一张 JDT 烧炼升级。
- 烧炼结果在矿物来源、过滤条件或升级状态变化时统一缓存；生产结算不会逐批查询配方。
- 黑白名单匹配最终矿石方块；过滤后会重新归一化剩余矿物权重。
- 自动 I/O 和管道可输入矿物清单、两种角色流体（默认分别为 JDT 经验流体与 JDT 时间流体）和 FE，并从输出仓提取产物。
- 自定义世界生成 Feature 无法自动识别时，整合包可通过 `data/<namespace>/jdte/mineral_sources/*.json` 提供矿物来源覆盖。

## 合成

### 矿物清单

<RecipeFor id="jdte:mineral_survey" />

### 矿物提取机

<RecipeFor id="jdte:mineral_extractor" />

### 大型矿物提取机

<RecipeFor id="jdte:large_mineral_extractor" />
