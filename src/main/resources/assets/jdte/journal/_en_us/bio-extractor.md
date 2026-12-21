---
navigation:
  title: Bio Extractor
  icon: "jdte:advanced_bio_extractor"
  position: 72
item_ids:
  - jdte:advanced_bio_extractor
  - jdte:extended_bio_extractor
---

# Bio Extractor

For milk, supply power, bring a cow into range and leave space for fluid output. The preview shows matching creatures and their counts. Click the preview or arrow for extraction recipes.

<BlockImage id="jdte:advanced_bio_extractor" scale="2" />

If a cow is missing, check the area offsets and entity filters. Extract wool and other items from the output slots and fluids from the output tank. The advanced machine has nine item outputs and a 16 B tank. The extended machine has 18 outputs and a 32 B tank.

## Why chickens sometimes produce nothing

The bundled recipe rolls two feathers at 75% and one egg at 50% independently. Both can drop together. Both miss 12.5% of the time. An empty roll starts the cooldown without spending FE, applying damage or playing the production sound.

The default cooldown is 1,200 ticks (60 seconds). A successful extraction costs 2,000 FE before upgrades. Leave room for both items so the machine can store the entire batch.

<RecipeFor id="jdte:advanced_bio_extractor" />

<RecipeFor id="jdte:extended_bio_extractor" />
