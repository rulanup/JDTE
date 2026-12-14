---
navigation:
  title: Parasitic Goo
  icon: "jdte:parasitic_goo"
  position: 18.6
item_ids:
  - jdte:parasitic_goo
  - jdte:goo_brush
  - jdte:goo_controller
  - jdte:goo_terminal
---

# Parasitic Goo

## Connect two barrels

Coat both barrels and a path between them. Place one controller touching the coating. Open the node editor and choose channel 1 on the left. Drag the output arrow of the first barrel onto the input arrow of the second. Insert an item in the first barrel to check the link.

## Acceleration

Attach goo to the outside of a tickable machine. Sneak-place against machines with a menu. Every second it spreads one step along touching faces to matching machines, up to four blocks on each axis from the first host and 32 machines per colony. Each host receives one extra tick and still requires its normal supplies.

Use an empty hand to show the boundary. Sneak-use to toggle the colony or apply redstone to pause. Furnaces, JDT solid fuel generators and compatible modded machines are supported. Block tags under jdte:parasite_families/ group related variants. Overlapping colonies give one bonus tick per machine; time accelerators add their own work.

Goo spreads across each new host. Pulsing edges mark active hosts and disappear when the last colony pauses or loses contact.

<RecipeFor id="jdte:parasitic_goo" />

Sneak-use Parasitic Goo to coat one ordinary block. Click two corners with the brush to coat a box, sneaking on the second click to erase. Use in air to cancel. Limit 512 blocks, 64 per side. Hold the brush to see cyan links. Coatings connect face to face and disappear on block removal.

Sneak-use in air to cycle modes. Hold use in Stroke mode to paint along the crosshair. Auto link finds a short route between two clicks along exposed surfaces, favoring existing links. The sum of distances along each axis is limited to 48 blocks. Split long detours into shorter runs.

<RecipeFor id="jdte:goo_brush" />

## Goo Network Controller

Place one controller next to a coated block or active host. Coat your source chest, furnaces and output chest and connect them along the floor. The network visits loaded chunks and supports 1024 blocks including the controller. Multiple controllers pause the network.

Ctrl+F searches. Ctrl-click to toggle, Shift-click for a range, Ctrl+A for all matches. Same selects matching blocks. Click a number to route, × to disable. Enter applies. Inherit sets defaults for new blocks of this type. Watch keeps existing boosts. Boost adds one tick. Items routes items and suppresses colony boosts. Both combines routing and acceleration. Redstone pauses controller scheduling.

Outputs supply inputs with matching line numbers. Set your source to Items with output 1. Select all furnaces, choose Both, input 1 on Auto and output 2 on Bottom. Set the destination to Items with input 2. Put ore and coal in the source. Auto tries the six external faces for both fuel and ingredients.

Click + to filter, right-click to clear. Filtered inputs take priority. Peak shows the best tick in the last 20. Throughput depends on ports, batches and time. Upgraded Sophisticated Storage barrels, Mekanism bins, Greenhouses, Bio Factories and Mineral Extractors can send bulk items to AE2 ME Interfaces.

## Device labels

Each device gets a number. Press Ctrl+F to find #01, a name or coordinates. Right-click a row or click the pencil to edit its name and color. Clear the name to restore the original. Multiple selections change only the color.

## Network view

The top buttons locate selected devices, highlight all, show paths and clear highlights. Aim at a device to see configured directions. Green means input, purple output, cyan both ways, yellow boost and blue combined. Red marks an unmatched port. Reopen to refresh.

## Output strategy

Choose a strategy on the sender. Round robin rotates per batch. Even split divides the current batch. Nearest fills the closest first. Balance tops up receivers holding fewer matching items.

## Receiver settings

In order fills lower numbers first. Zero uses the device number. Priority fills higher values first and rotates ties. Choose Receive on the destination to edit both values, then Apply to save the routes.

<RecipeFor id="jdte:goo_controller" />

## Four resources

Items, FE, fluids and Mekanism chemicals each have eight channels. Enable the matching machine sides. Set input and output on each tab, then apply once. Peak counts items over the last 20 ticks.

## Fast sawing

Send logs on item 1. Configure the factory to receive on 1 and send on 2. Collect planks and sawdust on 2. Connect power supply and factory on FE 1. Enable Mekanism item auto-eject. Point an output into air and use Auto or that face on the goo route. Existing adjacent inventories take precedence for ejection. Normal pulls continue. Full storage or an exhausted tick budget can leave items in the machine.

## Stock targets

Enable item input, then use Stock in to select up to four items. Three iron and two coal per set with four sets keeps twelve iron and eight coal. Each item ID is counted and refilled independently on the chosen face. A single input filter replaces the ingredient list.

## Node editor

Box-select nodes and drag a link to share a filter. Click the ×N badge to edit. Separate drags keep separate filters. Click a line, Ctrl-click more or box-select segments from empty space. Node centers take precedence. Backspace, Delete or Disconnect cuts selected lines. Ctrl+C / Ctrl+V copies settings. Delete removes selected nodes.

## Drag a material

Drag an output icon to another machine to make a direct link filtered by item, fluid or chemical. Redstone stands for energy. Drag an arrow for unfiltered transfer. Click a medium once to isolate it and again to show all layers.

Fluid and chemical links each carry one optional material filter. Click a badge to choose from available outputs or clear the filter. If the machine is empty, you can wire it first and filter it once the product appears.

## Find a device

Sneak-use a bound terminal on a connected machine. Hold Alt over a node to locate it. Double-click the header for a local preview and scroll to rotate. Blue marks inputs and orange marks outputs in world directions. Auto probe means the side permissions are unknown.

## Layout

| Key | Action |
|---|---|
| R | Arrange by processing stage |
| Shift + R | Arrange by world position |
| P | Pin or unpin selection |
| F | Cycle upstream, downstream, neighbors and all |

## Plan a production line

Open Plan in the node editor. Drop a finished item from JEI or EMI or click the hotbar below. Scroll through steps and click a row to cycle assignments. The top-right button changes the final recipe where alternatives exist. Review before applying.

The planner reads current smelting, infusion and fluid mixing recipes, plus Mekanism crushing, enriching, reactions, separation and rotary conversion. Supply any unresolved inputs. Conflicting connections are never replaced.

### HDPE sheets

Connect bio fuel, continuous water, two reaction chambers, a separator, a rotary condensentrator, an enrichment chamber and an output barrel. The separator supplies both hydrogen and oxygen. The first reactor supplies substrate and ethene.

Power machines separately. Set the rotary machine to chemical-to-fluid mode. Adjacent machines can auto-eject hydrogen into the converter. Disable unintended ejection and clear incompatible contents before restarting.

## Folding and blueprints

Select devices and press B. Fold changes only the current view. The three counts show incoming links, devices and outgoing links. Click to expand. A local blueprint stores block types, ports, channels, distribution and internal direct connections. It excludes inventories, external links and native machine settings.

Select idle devices before opening the library. Check the matches, click to swap identical machines and apply. Shared buses are remapped to unused channels. Each of the 32 local slots supports 64 devices and 128 direct links.

## Production and faults

Rates show accepted deliveries during the previous complete 20 game ticks, per channel or direct link. Hover for exact totals. Allow one sampling period after editing.

Hover a diagnostic to check port roles, filters and power. Blocked means an attempted delivery did not complete. Check capacity, desired stock and recipe restrictions. Idle lines alone are not faults. Click to configure or right-click to locate.

## Goo Terminal

Sneak-use the terminal on a controller. Use in air to open its network while the controller is loaded in the same dimension. Keep holding the terminal during use.

<RecipeFor id="jdte:goo_terminal" />
