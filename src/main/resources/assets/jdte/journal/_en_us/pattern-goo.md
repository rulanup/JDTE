---
navigation:
  title: Pattern Goo
  icon: "jdte:pattern_goo"
  position: 18.4
item_ids:
  - jdte:pattern_goo
  - jdte:pattern_restore_goo
  - jdte:pattern_restore_goo_fluid_bucket
  - jdte:block_sampler
  - jdte:sampled_stairs
---

# Pattern Goo

Sneak-use the sampler on a block, then use it on Pattern Goo. Feed nether wart or blaze powder. The six adjacent hosts take on the sampled material after about eight seconds. Stairs retain their orientation, chests retain inventory and machines keep working. Apply another sample to recoat. Removing a host clears its coating.

Baked models resolve connected textures using the painted neighborhood. Separately rendered moving parts still use their original renderer.

<RecipeFor id="jdte:block_sampler" />
<RecipeFor id="jdte:pattern_goo" />

## Restore a surface

Remove active Pattern Goo first. Combine Pattern Goo with a clay ball. Place the result next to the disguised blocks and feed Nether Wart. After about eight seconds, all six adjacent blocks regain their original appearance.

For a wall, mix the restoring goo with 1 B of Polymorphic Fluid and pour from above. The flow clears every surface it touches, including corners and floors.

<RecipeFor id="jdte:pattern_restore_goo" />
