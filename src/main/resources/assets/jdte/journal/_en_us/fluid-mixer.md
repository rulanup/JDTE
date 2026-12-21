---
navigation:
  title: Fluid Mixer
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

# Fluid Mixer

The Fluid Mixer consumes FE to mix one or two input fluids (Tank A and Tank B) along with an optional item catalyst, outputting a new target fluid.

Use the `jdte:fluid_mixer` recipe type. Supply input A and an output fluid. The second fluid and item catalyst depend on the recipe.

## Variants

| Machine | Upgrade slots | Parallel card limit | Energy Capacity | Fluid Tank Capacity |
|---------|------------------------|-------------------------|-----------------|---------------------|
| Advanced Fluid Mixer | 4 | 1 total | 100,000 FE | 3 × 8,000 mB |
| Extended Fluid Mixer | 8 | 1 total | 200,000 FE | 3 × 8,000 mB |

## Features & Layout

### Tank & Slot Structure

- **Input Tank A (Left)**: Base capacity of 8,000 mB for the first recipe fluid.
- **Input Tank B (Right)**: Base capacity of 8,000 mB for the second recipe fluid.
- **Catalyst slot** holds the item required by the recipe. One batch of Time Fluid uses one Time Fluid Catalyst.
- **Output Tank (Bottom Center)**: Base capacity of 8,000 mB for the mixed output fluid. Does not accept external insertion; fluids can only be extracted or sent via Auto I/O.

### Workflow

1. The machine constantly monitors Tank A, Tank B, and the catalyst slot to match a valid fluid mixing recipe.
2. When ingredients and FE requirements are satisfied, processing begins. Upon completion, ingredients are consumed and output fluid is deposited.
3. Supports absolute-direction Auto I/O to pull fluids/items from or push fluids to adjacent inventories.
4. Supports redstone control (Ignored, Low, High).

## Mixing Upgrade & Parallel Processing

Put a Mixing Parallel or Ultimate Mixing Parallel card in a standard upgrade slot. Install only one card across both tiers.

- **Uninstalled**: Processes 1 standard recipe batch per cycle.
- **Mixing Parallel Upgrade**: Processes at most 8 batches in parallel.
- **Ultimate Mixing Parallel Upgrade**: Raises the parallel limit to 2,147,483,647. Both upgrades still respect available ingredients, output space, and FE.

## Upgrade Effects

| Upgrade | Effect |
|---------|--------|
| Capacity | Doubles FE energy capacity and all 3 fluid tanks' capacity (max 3) |
| Fluid | Doubles all 3 fluid tanks' capacity only (max 3) |
| Overclock | Locks speed to 1 tick, runs twice per tick, triples energy cost |
| Underclock | Locks speed to 40 ticks, reduces energy cost to 20% |
| Creative | Eliminates FE cost and applies Overclock speed |
| Mixing Parallel | One card, up to 8 parallel batches |
| Ultimate Mixing Parallel | Mutually exclusive with the regular card, up to 2,147,483,647 parallel batches |
| AE Crafting Read | Only operates when a bound AE2 network has active crafting jobs |
| AE Output | Automatically exports outputs to a bound AE2 network |

## Built-in Recipe Example: Time Fluid

| Input Fluid A | Input Fluid B | Item Catalyst | Output Fluid | Process Ticks | Energy |
|---------------|---------------|---------------|--------------|---------------|--------|
| Water 1,000 mB | — | Time Fluid Catalyst ×1 | Time Fluid 250 mB | 100 ticks (5s) | 5,000 FE |

## Mekanism integration

The mixer imports Chemical Infuser recipes only when both chemical inputs and the result map to registered fluids. Pigment Mixer recipes are outside this integration.

## Crafting

### Advanced Fluid Mixer

<BlockImage id="jdte:advanced_fluid_mixer" scale="2" />

<RecipeFor id="jdte:advanced_fluid_mixer" />

### Extended Fluid Mixer

<BlockImage id="jdte:extended_fluid_mixer" scale="2" />

The extended tier has eight upgrade slots. Remove items and cards from the original machine before using it in the recipe below.

<RecipeFor id="jdte:extended_fluid_mixer" />

### Mixing Parallel Upgrade

<ItemImage id="jdte:mixing_upgrade" scale="2" />

Processes at most 8 batches in parallel.

<RecipeFor id="jdte:mixing_upgrade" />

### Ultimate Mixing Parallel Upgrade

<ItemImage id="jdte:ultimate_mixing_parallel_upgrade" scale="2" />

Raises the parallel limit to 2,147,483,647 batches.

<RecipeFor id="jdte:ultimate_mixing_parallel_upgrade" />

## Goo fluids

Mix one goo block with 1,000 mB of Polymorphic Fluid to produce 1,000 mB of its goo fluid. Both the source and flowing liquid catalyze adjacent blocks, including newly placed inputs. The source expires after 12,000 game ticks and its streams recede. Picking it up in a bucket preserves the remaining time.

Use a Block Sampler on a Pattern Goo Fluid source or mix sampled goo. Sneak to sample a biome with Terrain Goo before mixing. Each chunk the stream enters gradually takes on that biome.

Feed a Life Goo Fluid source with Life Fluid via pipe or bucket. Touching mobs consume the shared reserve based on base health and attack damage. Parasitic streams accelerate adjacent machines and spread to connected machines of the same family. Overlapping colonies grant one extra tick per machine.
