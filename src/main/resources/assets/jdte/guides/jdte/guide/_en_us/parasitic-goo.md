---
navigation:
  title: Parasitic Goo
  icon: "jdte:parasitic_goo"
  position: 18.6
item_ids:
  - jdte:parasitic_goo
  - jdte:goo_brush
  - jdte:goo_controller
---

# Parasitic Goo

Attach goo to the outside of a tickable machine. Sneak-place against machines with a menu. Every second it spreads one step along touching faces to matching machines, up to four blocks on each axis from the first host and 32 machines per colony. Each host receives one extra tick and still requires its normal supplies.

Use an empty hand to show the boundary. Sneak-use to toggle the colony or apply redstone to pause. Furnaces, JDT solid fuel generators and compatible modded machines are supported. Block tags under jdte:parasite_families/ group related variants. Overlapping colonies give one bonus tick per machine; time accelerators add their own work.

Goo spreads across each new host. Pulsing edges mark active hosts and disappear when the last colony pauses or loses contact.

<RecipeFor id="jdte:parasitic_goo" />

Sneak-use Parasitic Goo to coat one ordinary block. Click two corners with the brush to coat a box, sneaking on the second click to erase. Use in air to cancel. Limit 512 blocks, 64 per side. Hold the brush to see cyan links. Coatings connect face to face and disappear on block removal.

Sneak-use in air to cycle modes. Hold use in Stroke mode to paint along the crosshair. Auto link finds a short route between two clicks along exposed surfaces, favoring existing links. The sum of distances along each axis is limited to 48 blocks. Split long detours into shorter runs.

<RecipeFor id="jdte:goo_brush" />

## Goo Network Controller

Place one controller next to a coated block or active host. Coat your source chest, furnaces and output chest and connect them along the floor. The network visits loaded chunks and supports 1024 blocks including the controller. Multiple controllers pause the network.

Click a device or Ctrl/Shift-click several. Similar selects the same block type across filtered pages. Edit the right panel and apply. Enable Inherit before applying to set the default for future blocks of that type. Monitor keeps existing boosts. Boost adds one tick. Items routes items and suppresses colony boosts. Both combines routing and acceleration. Redstone pauses controller scheduling.

Outputs supply inputs with matching line numbers. Set your source to Items with output 1. Select all furnaces, choose Both, input 1 on Auto and output 2 on Bottom. Set the destination to Items with input 2. Put ore and coal in the source. Auto tries the six external faces for both fuel and ingredients.

Choose a face per port. Click + to sample an allowed item from inventory or right-click to clear. Batches run each tick, preferring item-specific inputs. The 8 billion items/tick ceiling per controller is subject to port limits and scheduling time. Greenhouses, Bio Factories and Mineral Extractors support bulk output into AE2 ME Interfaces.

<RecipeFor id="jdte:goo_controller" />
