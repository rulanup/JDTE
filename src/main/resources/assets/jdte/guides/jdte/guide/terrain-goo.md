---
navigation:
  title: 地貌凝胶
  icon: "jdte:terrain_goo"
  position: 18.5
item_ids:
  - jdte:terrain_goo
---

# 地貌凝胶

在任意已注册群系潜行右键取样，再把凝胶放到目的地。每 8 刻处理 8 列，约 13 秒后将所在的整个 16×16 区块从底到顶改为样本群系。破坏凝胶会中断未完成的感染；完成后移除凝胶，群系会保留。原版与模组可从世界读取新的群系，自然生成、天气与草叶颜色按对应规则生效。

感染粒子标出当前处理的地面。每列有四分之一机会将合适的天然表层换成取样地附近的一种材质。整合包可把特殊地表加入 `jdte:terrain_materials`。已有建筑、容器与邻区块不会被整片重建。

<RecipeFor id="jdte:terrain_goo" />
