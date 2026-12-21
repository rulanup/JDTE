---
navigation:
  title: 催化煤炭
  icon: "jdte:flintvein_coal"
  position: 18.24
item_ids:
  - jdte:raw_flintvein_coal_cluster
  - jdte:flintvein_coal
  - jdte:flintvein_coal_block
  - jdte:raw_scarlet_ember_cluster
  - jdte:scarlet_ember
  - jdte:scarlet_ember_block
  - jdte:raw_starcrown_coal_cluster
  - jdte:starcrown_coal
  - jdte:starcrown_coal_block
  - jdte:raw_dusk_eclipse_ember_cluster
  - jdte:dusk_eclipse_ember
  - jdte:dusk_eclipse_ember_block
  - jdte:unrefined_flintvein_fuel_bucket
  - jdte:flintvein_fuel_bucket
  - jdte:unrefined_scarlet_fuel_bucket
  - jdte:scarlet_fuel_bucket
  - jdte:unrefined_starcrown_fuel_bucket
  - jdte:starcrown_fuel_bucket
  - jdte:unrefined_dusk_eclipse_fuel_bucket
  - jdte:dusk_eclipse_fuel_bucket
---

# 催化煤炭

<BlockImage id="jdte:raw_flintvein_coal_cluster" scale="2" />

喂醒凝胶，在相邻面放入对应煤炭块。用镐开采粗煤簇可直接获得 3～4 个燃料，精准采集可保留矿簇。扩展凝胶发生器每块基础产出 3 个，可用时运升级提高产量。

- 岩髓凝胶 + 原初煤炭块 → 燧脉煤炭
- 烬萼凝胶 + 烈焰烬质块或燧脉煤炭块 → 绯焰烬质
- 垂星凝胶 + 虚炎煤炭块或绯焰烬质块 → 星冕煤炭
- 晦潮凝胶 + 蚀空烬质块或星冕煤炭块 → 晦蚀烬质

九个燃料可以合成一个块，也能拆回九个。整块燃烧可提供十份燃料的热量。单个燃料在普通熔炉中依次能烧炼 72、216、648、1944 件物品，在 JDT 初级煤炭发电器中享受对应档位的 2、4、8、16 倍燃烧速度。

## 燃液精炼

把一份燃料丢入一格流体源，会得到一桶未精炼的燃液。把对应档位的凝胶放在源旁并喂醒，也可以让对应凝胶流体接触该源。精炼后即可供给 JDT 初级燃液发电器或扩展燃液发电器。

- 燧脉煤炭 + 多态流体 → 岩髓凝胶精炼 → 燧脉燃液（450 FE/mB）
- 绯焰烬质 + 燧脉燃液或烈焰燃液 → 烬萼凝胶精炼 → 绯焰燃液（1,350 FE/mB）
- 星冕煤炭 + 绯焰燃液或虚炎燃液 → 垂星凝胶精炼 → 星冕燃液（4,050 FE/mB）
- 晦蚀烬质 + 星冕燃液或蚀空燃液 → 晦潮凝胶精炼 → 晦蚀燃液（12,150 FE/mB）

自动化时，向流体混合器输入 1 B 原液和一份燃料。把产出的 1 B 未精炼燃液送进装有对应凝胶和食物的扩展凝胶发生器，等量精炼。将输出接入发电器，或送给下一档混合器。
