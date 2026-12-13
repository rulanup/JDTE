---
navigation:
  title: 创造能量单元
  icon: "jdte:creative_energy_cell"
  position: 29.5
item_ids:
  - jdte:creative_energy_cell
---

# 创造能量单元

<BlockImage id="jdte:creative_energy_cell" scale="2" />

创造能量单元是仅能在创造模式物品栏中获取的无限 FE 能量源，没有合成配方。它不需要输入能量，会主动向六个面相邻的所有能量设备输出 FE。

| 项目 | 默认行为 |
|------|----------|
| 储能 | 无限，界面能量条始终为满 |
| 输出方向 | 六个面全部相邻的能量设备 |
| 默认上限 | 每面每 tick 64,000 FE |

## 界面开关

- **秒传输**：开启后不再每 tick 输出，而是每秒一次性补满相邻设备的全部缺口。
- **忽略传输上限**：开启后取消每面 64,000 FE/t 的上限，单次可输出整数上限的 FE。

界面中央显示上一秒实际输出的 FE 数量和当前传输模式。
