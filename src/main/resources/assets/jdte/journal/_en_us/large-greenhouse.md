---
navigation:
  title: Large Greenhouse
  icon: "jdte:large_greenhouse"
  position: 19.5
item_ids:
  - jdte:large_greenhouse
---

# Large Greenhouse

<ItemImage id="jdte:large_greenhouse" scale="2" />

The **3×3×2** Large Greenhouse assembles on placement. It runs 12 independent template slots. The glass chamber displays the first nine plants. Slots 10–12 also produce crops. Templates are reusable and production requires FE and the recipe fluid.

## Quick Start

1. Clear a complete 3×3×2 area and place the machine.
2. Insert up to 12 types of seeds, flowers or saplings. Stack size determines the number of parallel plants in each slot.
3. Supply FE and the recipe's required fluid (Time Fluid by default), then select a speed from 1-32x.
4. Attach pipes to any base-layer face or configure Auto I/O in the screen.

## Core Values

| Property | Value |
|----------|-------|
| Speed | 1-32x; Overclock or Creative locks it to 64x / 640x with Ultimate Overclock |
| Base cost | 10 FE per harvest; fluid depends on the plant recipe |
| Large-structure bonus | Each lane runs at 9x production speed; batched recipe-fluid cost is divided by nine |
| Output inventory | 16 slots by default; +16 per Capacity Upgrade, up to 64 |
| Per-slot limit | 64 by default, then 2,048, 4,096 or 8,192 with one to three Capacity cards. Ultimate Capacity raises it to 6,400,000 |
| Fortune | Up to three cards; each adds 10% long-run average output |

Every batch costs at least 1 mB, so very small or slow batches may not receive the full ninefold fluid efficiency. Removing a Capacity Upgrade never deletes an oversized stack, but the slot cannot accept more until it falls below its current limit.

## Upgrades

- Supports Capacity, Fluid, Overclock, Creative, Fortune, Ultimate Capacity and Ultimate Overclock.
- Bind [crafting patterns](crafting-patterns.md) on an anvil to choose recipes. Install one Essence Conversion card across all three tiers. Seed Conversion can turn Mystical Agriculture seeds into essences first.
- Supports AE Crafting Read and either AE Output tier. Conversion runs before export. Incomplete batches stay in the machine.
- Unsupported: Range, Filter, Underclock, and Precision.

## Plants and Recipes

- Includes common vanilla crops, saplings, flowers, and similar plants.
- Automatically discovers Mystical Agriculture, Mystical Agradditions, and Botany Pots crops.
- Generically recognizes mod crops with a mature age and preserves secondary mature-block drops.
- Modpacks can add shared `jdte:greenhouse` data recipes.

JEI shows the template, base FE, required recipe fluid, and preview outputs. Clicking the growing-bed progress area also opens the category.

## KubeJS: Configured Fluids

Large Greenhouses use the shared `jdte:greenhouse` recipe format. For example, this custom carrot recipe consumes water rather than the default Time Fluid:

```js
ServerEvents.recipes(event => {
  event.remove({ id: 'jdte:greenhouse/carrot' })
  event.custom({
    type: 'jdte:greenhouse',
    seed: { item: 'minecraft:carrot' },
    outputs: [{ id: 'minecraft:carrot', count: 2 }],
    display_block: 'minecraft:carrots',
    growth_work: 20,
    fluid: 'minecraft:water',
    time_fluid: 100
  }).id('jdte:greenhouse/carrot')
})
```

Omit `fluid` to use `justdirethings:time_fluid_source`. `time_fluid` is still the per-harvest amount. The machine's one tank does not mix fluids; after `/reload`, old contents remain extractable but can operate only a recipe whose required fluid still matches.

## Automation and Acceleration

Products enter internal storage first and are batch-exported at the end of the real server tick; a blocked destination applies backpressure. Time Accelerator virtual ticks are coalesced and cannot repeatedly hammer inventories. Dynamic providers such as Botany Pots default to 128 exact calls per Greenhouse per real tick, with excess work retained for later ticks.

## Placement and Removal

The controller occupies the front-center block of the bottom layer; the other 17 blocks are structure parts. Every base-layer face accepts templates, recipe-required fluid (Time Fluid by default), and FE and exposes product extraction. Using any part opens the controller. Breaking any part removes the whole structure and returns exactly one Large Greenhouse item.

## Crafting

<RecipeFor id="jdte:large_greenhouse" />
