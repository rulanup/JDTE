---
navigation:
  title: Terrain Goo
  icon: "jdte:terrain_goo"
  position: 18.5
item_ids:
  - jdte:terrain_goo
---

# Terrain Goo

Sneak-use in any registered biome, then place the goo at the destination. It processes eight columns every eight ticks. After about thirteen seconds the entire 16×16 chunk, from bottom to top, records the sampled biome. Mining the carrier interrupts pending conversion. Completed changes persist. Weather, tint and natural spawning use the actual biome.

Particles follow the advancing surface. Each column has a one-in-four chance to replace suitable natural ground with a sampled local material. Packs may add custom terrain to `jdte:terrain_materials`.

A glowing wave spreads from the chunk center over the surface, taking on the target biome’s color.

<RecipeFor id="jdte:terrain_goo" />
