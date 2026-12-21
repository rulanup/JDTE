---
navigation:
  title: Creative Energy Cell
  icon: "jdte:creative_energy_cell"
  position: 29.5
item_ids:
  - jdte:creative_energy_cell
---

# Creative Energy Cell

<BlockImage id="jdte:creative_energy_cell" scale="2" />

This machine has no upgrade slots. Set its output rate on the control panel.

Place an Advanced Energy Transmitter beside living Dusktide Goo. When the infection finishes, it has a **0.1%** chance to become a Creative Energy Cell in place. Failure consumes the transmitter. Each hidden chest in Gel Engineering Ruins also has a 1% chance to contain a cell.

The Creative Energy Cell is an inexhaustible FE source. It needs no energy input and actively pushes FE into every energy handler on its six sides.

| Property | Default |
|------|----------|
| Storage | Infinite; the energy bar is always full |
| Output | All six adjacent energy handlers |
| Default limit | 64,000 FE per side per tick |

## Screen toggles

- **Per-second transfer**: instead of pushing every tick, fills the whole demand of the neighbours once per second.
- **Ignore transfer limit**: removes the 64,000 FE/t per-side limit so a single push can deliver up to the integer maximum.

The middle of the screen shows the FE actually delivered in the last second and the current transfer mode.
