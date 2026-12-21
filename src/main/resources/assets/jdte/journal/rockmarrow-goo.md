---
navigation:
  title: 岩髓凝胶
  icon: "jdte:rockmarrow_goo"
  position: 18.2
item_ids:
  - jdte:rockmarrow_goo
  - jdte:raw_rockvein_iron
  - jdte:raw_rockvein_iron_cluster
  - jdte:rockvein_iron_ingot
  - jdte:rockvein_iron_block
  - jdte:embercalyx_goo
  - jdte:raw_ashbloom_gold
  - jdte:raw_ashbloom_gold_cluster
  - jdte:ashbloom_gold_ingot
  - jdte:ashbloom_gold_block
  - jdte:starpendant_goo
  - jdte:raw_starprism
  - jdte:raw_starprism_cluster
  - jdte:starprism_ingot
  - jdte:starprism_block
  - jdte:dusktide_goo
  - jdte:raw_tide_etched_alloy
  - jdte:raw_tide_etched_alloy_cluster
  - jdte:tide_etched_alloy_ingot
  - jdte:tide_etched_alloy_block
  - jdte:mineral_mother_rock
  - jdte:rockmarrow_soil
  - jdte:embercalyx_soil
  - jdte:starpendant_soil
  - jdte:dusktide_soil
---

# 岩髓凝胶

<BlockImage id="jdte:rockmarrow_goo" scale="2" />

放下的凝胶处于休眠状态。用糖或腐肉右键喂醒，也可以用凝胶激活器自动喂食。催化时，凝胶会逐渐覆盖相邻的原料。每次完成转化后，凝胶按 JDT 的配置判定是否休眠。

把岩髓凝胶放在核源铁块旁。约 20 秒后，核源铁块会变成粗岩纹铁矿簇。用石镐或更好的镐采集，获得 3～4 个粗岩纹铁，每个粗矿可烧成一个锭。初级物品放置器需要岩纹铁锭。

## 培育矿物母岩

把普通或深层煤矿石、铜矿石或铁矿石放在凝胶旁，催化后会原位生成对应的矿物母岩。留出相邻的空气方块，母岩便可向那里长出晶簇。煤、铜和铁的晶簇各有配色，成熟时长成 JDT 原矿簇的形状。

成熟晶簇使用原矿石的掉落规则，适用时运和精准采集。采完的空位可以重新生长。挖下母岩再放置时，会保留原先的矿物样本。可用[水晶培育机](crystal-incubator.md)加速生长和自动收割。

## 合成

<RecipeFor id="jdte:rockmarrow_goo" />

## 更高档凝胶

- **烬萼凝胶**吃下界疣或烈焰粉，用烈焰金块生产粗烬花金矿簇。也能催化金矿、红石矿、青金石矿和下界石英矿。烬花金锭用于高级物品放置器。
- **垂星凝胶**吃紫颂果或末影珍珠，用苍穹晶块生产粗星棱矿簇。也能催化钻石矿和绿宝石矿。星棱锭用于扩展物品放置器。
- **晦潮凝胶**吃幽匿块或幽匿催发体，用蚀空合金块生产粗回刻合金矿簇。也能催化远古残骸。回刻合金锭用于顶级容量升级。

精准采集保留固定矿簇，普通采集得到粗矿，每个粗矿烧成一个锭，用铁镐或更好的镐采收后三档矿簇。高档凝胶也能处理低档矿石。每种 JDT 材料块由对应档位的凝胶催化。

<RecipeFor id="jdte:embercalyx_goo" />
<RecipeFor id="jdte:starpendant_goo" />
<RecipeFor id="jdte:dusktide_goo" />

晦潮凝胶还能识别通用矿石标签与部分模组世界生成中登记的矿石，例如 Mekanism 的锇矿。这些母岩会继续长出原矿对应的晶簇，并保留原矿要求的镐等级。数据包可用 `jdte:gel_catalysis` 配方指定矿石、最低档位 `tier`、及可选的固定收获 `harvest`，也可用 `jdte:excluded_mineral_samples` 方块标签取消自动识别。

## 机器用料

岩纹铁用于基础物品和流体收发器、凝胶激活器、容量升级与升级收纳盒。基础流体接收器的顶部加漏斗。烬花金用于高级收发器、水晶培育机、温室和生命繁育器。普通温室从水晶培育机升级，生命繁育器可先于大型生物设备制作。

星棱锭用于高级时间加速器、高级能量传输器和大型温室。大型矿物提取器需要回刻合金锭。顶级超频、顶级容量、顶级混合并行和能量过载升级也要用到回刻合金锭。

与原版紫水晶母岩一样，生长取决于随机刻。每次随机刻有 1/5 的机会尝试一个方向，共四个阶段。高档凝胶能把相邻的任一低档矿化凝胶转成自己的档位。扩展凝胶发生器也可装入这四档凝胶，制造带样本的母岩、粗矿和升档凝胶。

## 矿块收纳

四种锭均可在工作台摆满九格压成矿块。将矿块放入合成栏可拆回九个对应的锭。

## 凝胶土壤

一份凝胶和四块泥土能合成四块对应土壤。四档土壤都能保持湿润，无需水渠，玩家和生物跳上去也不会踩坏。

| 凝胶 | 岩髓 | 烬萼 | 垂星 | 晦潮 |
|---|---|---|---|---|
| 每次土壤随机刻推进的阶段 | 2 | 4 | 8 | 16 |

土壤收到随机刻时直接推进普通作物的生长阶段。刚播种的小麦需要 7 个阶段才能成熟。晦潮土壤一次能收两轮小麦，再让第三轮长到第 2 阶段。

放置的土壤默认自动收获，从收成中留一份种子补种。潜行并空手右键土壤侧面可单独开关。关闭后作物长至成熟就会保留。遗城试验田里新生成的这四种土壤默认关闭自动收获。

地狱疣和甜浆果也能按阶段催熟。甘蔗、仙人掌和竹子收割时保留根部。瓜茎需要旁边有空地才能结果，收获时只摘相连的瓜。特殊植物遵循各自的生长方式。

## 整片田地共用容器

把箱子、木桶或其他能接收物品的容器紧贴任意一块凝胶土壤的侧面或底面，输入面朝向土壤。不用绑定，也不用在每块土壤下放漏斗。

四档 JDTE 土壤可以混铺，面贴面就能连通。拐弯、分支和关闭自动收获的地块都能传递收成。斜角、普通耕地和 JDT 土壤不能连接两片田。跨区块时，沿途区块需要保持加载。

优先把收成送入相连的容器。遇到满箱或过滤限制时会继续尝试其他相邻容器，仍放不下的物品掉在收获处。
