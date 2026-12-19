---
navigation:
  title: Gel Engineering Ruins
  icon: "jdte:pattern_goo"
  position: 18.8
item_ids:
  - jdte:rockmarrow_soil
  - jdte:embercalyx_soil
  - jdte:starpendant_soil
  - jdte:dusktide_soil
---

# Gel Engineering Ruins

Follow the green spill between two settling tanks into the 144×144 Shattered Conservatory in the Overworld. Look up through the broken copper hoops for the suspended drop. Explore the damaged glasshouses, rear gallery and crypt. The giant drop and spill are solid scenery. Glow Goo in the workshop spreads across matching blocks. The Nether and End retain their central tower and four corner towers.

## Finding ruins

Look in plains, sunflower plains, savannas, meadows, forests and birch forests, Nether wastes and soul sand valleys, or End highlands and midlands. Broad terrain is required. End ruins stay at least 1200 blocks from the origin.

Candidate grid widths are 2048, 2304 and 2560 blocks respectively, with 75%, 70% and 75% candidate retention. Biomes, terrain and nearby vanilla structures reject additional candidates, increasing actual distances. These settings provide neither a fixed interval nor a guaranteed distance. Explore newly generated chunks in existing saves.

## Manual maintenance

- Dormant Pattern Goo can be sampled and fed Nether Wart using supplies from the maintenance chest. Coated stairs keep their shape. Restore Goo removes coatings.
- Repair the gap in the Glow Goo demonstration with matching blocks to observe actual spread. Most architectural lighting uses permanent brush coatings.
- Empty-hand right-click toggles connected Phase Blocks. Dim frames hint at hidden rooms.
- Tide Gates always let creatures pass and toggle fluid passage. A lever controls the inlet and the outlet can be toggled manually. The short channel confines the fluid. Nether channels use lava.

## Chests

Each complex contains 8 ordinary chests, 1 maintenance chest and 3–5 hidden chests. Supplies include JDTE and JDT materials, upgrades and tools, alongside vanilla provisions.

Each hidden chest also provides a tool and one exclusive bonus roll. The Creative Upgrade has a **5%** chance, the Creative Energy Cell has a **1%** chance, and ordinary valuables receive the remaining **94%**. Both creative rewards cannot appear in the same bonus roll. Hidden chests roll individually, so the whole complex has a greater chance of yielding a creative reward than one chest.

## Specimens and crops

Six mineral and two biological mother rocks retain their real growth behavior. Coal, copper, iron and common animals appear more often. Diamonds, emeralds, ancient debris and rare creatures appear less often. Glass leaves one growth face exposed per specimen.

Complete farms contain 64 crops and partial farms contain 16. A wing may instead contain abandoned planters. Complete / partial / absent chances are 55% / 30% / 15% in the Overworld, 25% / 35% / 40% in the Nether, and 35% / 35% / 30% in the End.

Beds select from four JDT Goo Soils and four JDTE soils. High-tier selections provide at most eight high-tier soil blocks, with basic soil filling the rest. Crops retain their existing growth rules.

## Performance and customization

Generation is split into chunk-sized pieces. There is no persistent structure controller, running production line or redstone clock. A few mother rocks, crops and one Glow Goo retain their existing updates. Initial generation of a large structure still has a world-generation cost.

Datapacks can override `worldgen/structure_set/gel_ruins_*.json`, biome tags and `loot_table/chests/gel_ruins/` to customize density, location and loot. Administrators can locate the variants using `/locate structure jdte:gel_ruins_overworld`, `jdte:gel_ruins_nether` or `jdte:gel_ruins_end` in the matching dimension.
