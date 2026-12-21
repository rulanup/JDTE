---
navigation:
  title: Rockmarrow Goo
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

# Rockmarrow Goo

<BlockImage id="jdte:rockmarrow_goo" scale="2" />

Placed goo starts dormant. Right-click it with sugar or rotten flesh, or supply food automatically with a Glue Activator. The goo spreads over neighboring materials as it catalyzes them. JDT's settings determine whether it goes dormant after each completed conversion.

Place Rockmarrow Goo next to a Ferricore Block. After about 20 seconds, the block becomes a Raw Rockvein Iron Cluster. Mine the cluster for raw Rockvein Iron and smelt each piece into an ingot. The Basic Item Sender uses Rockvein Iron.

## Growing a Mineral Mother Rock

Place regular or deepslate coal, copper, or iron ore beside the goo to turn it into a Mineral Mother Rock. Leave a face open to air for a crystal to grow there. Coal, copper, and iron have distinct colors, and mature clusters have the shape of JDT raw ore clusters.

Mature clusters use the original ore's drops, including Fortune and Silk Touch. Harvested clusters grow back, and a Mother Rock keeps its sample when mined and placed again. A [Crystal Incubator](crystal-incubator.md) can accelerate growth and harvest mature clusters.

## Recipe

<RecipeFor id="jdte:rockmarrow_goo" />

## Higher Tiers

- **Embercalyx Goo** feeds on nether wart or blaze powder. It turns Blazegold Blocks into Raw Ashbloom Gold Clusters and accepts gold, redstone, lapis, and nether quartz ores. Ashbloom Gold Ingots go into the Advanced Item Sender.
- **Starpendant Goo** feeds on chorus fruit or ender pearls. It turns Celestigem Blocks into Raw Starprism Clusters and accepts diamond and emerald ores. Starprism Ingots go into the Extended Item Sender.
- **Dusktide Goo** feeds on sculk or sculk catalysts. It turns Eclipse Alloy Blocks into Raw Tide-Etched Alloy Clusters and accepts ancient debris. Tide-Etched Alloy Ingots go into the Ultimate Capacity Upgrade.

Mine each fixed cluster for 3–4 raw minerals, or use Silk Touch to collect the cluster. Smelt each raw mineral into one ingot. Mine the three higher-tier clusters with an iron pickaxe or better. Higher tiers can process lower-tier ores. Each JDT storage block requires its matching tier of goo.

<RecipeFor id="jdte:embercalyx_goo" />
<RecipeFor id="jdte:starpendant_goo" />
<RecipeFor id="jdte:dusktide_goo" />

Dusktide Goo also recognizes common ore tags and ores in supported modded world-generation features, including Mekanism's osmium ore. The clusters retain the source ore's tool requirements. A data pack can declare a source with a `jdte:gel_catalysis` recipe, including its minimum `tier` and optional fixed `harvest`. The `jdte:excluded_mineral_samples` block tag disables automatic detection for selected blocks.

## Machine materials

Rockvein Iron makes basic item and fluid endpoints, Goo Activators, Capacity Upgrades and Upgrade Storage. The basic fluid receiver has a hopper at the top. Ashbloom Gold is used by advanced endpoints, the Crystal Incubator, Greenhouse and Life Breeder. Build the Greenhouse from the incubator, and the breeder before large biological machines.

Use Starprism Ingots for the Advanced Time Accelerator, Advanced Energy Transmitter and Large Greenhouse. Save Tide-Etched Alloy Ingots for the Large Mineral Extractor and the Ultimate Overclock, Ultimate Capacity, Ultimate Mixing Parallel and Energy Overload upgrades.

Growth follows budding amethyst: one chance in five per random tick, one random face and four stages. Higher mineral goo converts any lower mineral goo to its own tier. The Extended Gel Generator accepts all four mineral goos to make imprinted rocks, raw minerals and upgraded goo.

## Storage blocks

Craft nine matching ingots into a block. Place the block in a crafting grid to recover all nine ingots.

## Goo soil

Craft one goo and four dirt into four matching soil blocks. All tiers stay hydrated without water and withstand trampling.

| Goo | Stages per soil random tick |
|---|---|
| Rockmarrow | 2 |
| Embercalyx | 4 |
| Starpendant | 8 |
| Dusktide | 16 |

Each soil random tick advances ordinary crops by the listed stages. Wheat takes seven stages to mature. Starting with a fresh seed, Dusktide can harvest twice and advance the next planting to stage two in one pulse.

Placed soil automatically harvests and reserves a seed from the drops for replanting. Sneak and right-click the side with an empty hand to toggle harvesting on that block. With harvesting off, mature crops stay in place. Newly generated JDTE soils in ruin plots start in this mode.

Nether wart and sweet berries also advance by age. Cane, cactus and bamboo keep their bottom section. Leave space beside melon and pumpkin stems for fruit. Only the attached fruit is picked. Special plants follow their own growth rules.

## Shared storage

Put a chest, barrel or another inventory beside or directly below any soil block. Its input face must point toward the soil. A single container can serve the entire field without binding or a hopper under each crop.

Mix all four JDTE tiers freely. Connected faces carry produce around corners and through branches, even across blocks with harvesting off. Diagonals, vanilla farmland and JDT soil do not bridge fields. Across chunk boundaries, the entire route must stay loaded.

If an inventory fills up or rejects an item, the field tries the other inventories. Anything left drops at the harvest site.
