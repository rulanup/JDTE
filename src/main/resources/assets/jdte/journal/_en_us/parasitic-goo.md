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

Coat two barrels and a path between them. Place a controller against the coating. Open it and drag from the dot on the right of the first barrel’s item row onto the second barrel. Put an item in the first barrel to test the link.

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

A connection enables logistics. Select a machine and toggle Boost on the right for one extra tick, with or without logistics. Inherit applies device settings to new blocks of the same type. Change redstone control at the bottom.

To feed several furnaces, drag the general item output of a supply chest into empty space to create a hub. Drag from the right side of that hub to each furnace. Collect their outputs through a second hub feeding a storage chest.

Select a hub to change its senders’ output strategy together. This also affects their other outputs. Select a link to change its machine faces on the right. Auto tries the six external faces.

## Device labels

Press Ctrl+F to search by number, name, position or material. Click a match to center it. Ctrl-click to toggle, Shift-click to add matching blocks or Ctrl+A for all results. Rename and color on the right. Clear a name to restore it.

## Network view

Select a device and use Pin on the right to locate it. Right-click empty space to highlight all devices, show item channel paths or clear highlights. Aim at a device to see directions. Red indicates an unmatched port.

## Output strategy

Choose a strategy on the sender. Round robin rotates per batch. Even split divides the current batch. Nearest fills the closest first. Balance tops up receivers holding fewer matching items.

## Receiver settings

In order fills lower numbers first. Zero uses the device number. Priority fills higher values first and rotates ties. Select a receiver, edit either value on the right and press Enter.

<RecipeFor id="jdte:goo_controller" />

## Four resources

Items, FE, fluids and Mekanism chemicals appear together. Enable the matching machine sides. Each resource has eight hubs corresponding to the original channels. A device can use one incoming and one outgoing hub per resource.

## Fast sawing

Send logs on item 1. Configure the factory to receive on 1 and send on 2. Collect planks and sawdust on 2. Connect power supply and factory on FE 1. Enable Mekanism item auto-eject. Point an output into air and use Auto or that face on the goo route. Existing adjacent inventories take precedence for ejection. Normal pulls continue. Full storage or an exhausted tick budget can leave items in the machine.

## Stock targets

Select Stock in on a receiver and choose up to four items from your inventory. Three iron and two coal per set with four sets keeps twelve iron and eight coal. Enter zero to remove an item. Counts use the receiving face. Direct filters still apply. Clear hub input filters before setting stock.

## Node editor

Box-select devices, right-drag to pan and scroll to zoom. Drag from a selection to share a filter. Delete cuts a selected link. Right-click a device or use Ctrl+C and Ctrl+V to copy settings and direct links. Delete removes a device. Right-click empty space to restore devices.

## Drag a material

Drag a material row to a machine to filter the direct link and add a matching input on the left. Links use material colors. General ports allow any material. There is one direct link per resource and direction between two devices. Dragging another material replaces its filter.

Select a link to edit item filters or cycle through available source fluids or chemicals. Use general ports before production starts.

## Locate faults

Click an entry under Faults to locate a power shortage, unmatched port or blocked delivery. Select a line for transfers during the last complete 20 ticks. Hub branches show the hub total. Idle machines alone do not trigger blockage warnings.

## Find a device

Sneak-use a bound terminal on a connected machine. Hold Alt over a node to locate it. Double-click the header for a local preview and scroll to rotate. Blue marks inputs and orange marks outputs in world directions. Auto probe means the side permissions are unknown.

## Layout

| Key | Action |
|---|---|
| R | Arrange by processing stage |
| Shift + R | Arrange by world position |
| P | Pin or unpin selection |
| F | Cycle upstream, downstream, neighbors and all |

## Goo Terminal

Sneak-use the terminal on a controller. Use in air to open its network while the controller is loaded in the same dimension. Keep holding the terminal during use.

<RecipeFor id="jdte:goo_terminal" />
