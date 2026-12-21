---
navigation:
  title: 纹铸凝胶
  icon: "jdte:pattern_goo"
  position: 18.4
item_ids:
  - jdte:pattern_goo
  - jdte:pattern_restore_goo
  - jdte:pattern_restore_goo_fluid_bucket
  - jdte:block_sampler
  - jdte:sampled_stairs
---

# 纹铸凝胶

用取样器潜行右键方块，再用它右键纹铸凝胶。喂下界疣或烈焰粉，将要伪装的方块放在六个相邻面。约 8 秒后，它们会换上样本材质。楼梯保留朝向，箱子保留物品，机器继续工作。更换样本可重新染覆，拆走宿主会清除该位置的伪装。

标准烘焙模型按周围伪装后的材质计算连接纹理。方块实体单独绘制的动态部件仍由源模组渲染。

<RecipeFor id="jdte:block_sampler" />
<RecipeFor id="jdte:pattern_goo" />

## 恢复原貌

先移开还在工作的纹铸凝胶。把纹铸凝胶和黏土球合成复原凝胶，贴着需要复原的方块放置，再喂下界疣。约八秒后，六面相邻的方块恢复原材质。

大面积墙面可以用流体混合器，将复原凝胶与 1 B 多态流体混合。沿墙顶浇下，流体接触到的方块就会复原。注意墙角和地板也会接触流体。

<RecipeFor id="jdte:pattern_restore_goo" />
