# JDT Extras

[![CurseForge downloads](https://cf.way2muchnoise.eu/full_1566414_downloads.svg)](https://www.curseforge.com/minecraft/mc-mods/jdte)
[![Minecraft versions on CurseForge](https://cf.way2muchnoise.eu/versions/1566414.svg)](https://www.curseforge.com/minecraft/mc-mods/jdte/files/all)
[![MIT License](docs/images/license-mit.svg)](LICENSE)

**v1.0.0.0** · Minecraft 1.21.1 · NeoForge · [简体中文](README_ZH.md) · [Release notes](docs/releases/1.0.0.0.md) · [Changelog](CHANGELOG.md) · [KubeJS](KUBEJS_EN.md)

![In-game tiered display of JDTE goos, soils, solar panels, machines and three assembled multiblock factories](docs/images/jdte-showcase.png)

JDT Extras extends [Just Dire Things](https://www.curseforge.com/minecraft/mc-mods/just-dire-things). Grow a renewable mother rock from a single iron ore block, then connect a Crystal Incubator, an Item Sender and storage to automate your first mining line.

## Start with a single goo

1. Craft the [Engineering Journal](src/main/resources/assets/jdte/journal/_en_us/getting-started.md) with a book and a slimeball. Hold the journal and Shift-right-click a documented block to open its entry.
2. Feed sugar or rotten flesh to Rockmarrow Goo next to iron ore. Leave a face of the resulting mother rock open. Harvest the mature cluster and leave the rock in place to regrow it.
3. Combine goo and dirt to make soil. The four tiers advance ordinary crops by 2, 4, 8 or 16 growth stages per soil random tick. A chest beside or under any tile serves the entire face-connected JDTE field. Sneak-right-click a side with an empty hand to toggle automatic harvesting.

## Goo engineering and exploration

Four mineral goos turn JDT storage blocks into clusters. Mine the clusters and smelt their raw minerals into ingots for basic, advanced, extended and ultimate equipment. Terrain Goo permanently converts its chunk to the sampled biome. Life Goo turns nearby mobs into mother rocks that grow harvestable loot pods. Pattern Goo coats existing blocks with a sampled texture. Parasitic Goo speeds up connected machines of a matching type. Connect devices with the Goo Brush, then drag between controller ports to route resources.

[Mineral Goo](src/main/resources/assets/jdte/journal/_en_us/rockmarrow-goo.md) · [Terrain Goo](src/main/resources/assets/jdte/journal/_en_us/terrain-goo.md) · [Life Goo](src/main/resources/assets/jdte/journal/_en_us/bio-mother-rock.md) · [Pattern Goo](src/main/resources/assets/jdte/journal/_en_us/pattern-goo.md) · [Parasitic Goo](src/main/resources/assets/jdte/journal/_en_us/parasitic-goo.md)

[Gel Engineering Ruins](src/main/resources/assets/jdte/journal/_en_us/gel-ruins.md) generate across all three dimensions, with manual goo experiments, real mother rocks, randomized farms and hidden chests. Each hidden chest rolls an exclusive 5% Creative Upgrade / 1% Creative Energy Cell / 94% ordinary valuables bonus. Generation uses chunk-sized pieces without a persistent structure controller.

Use [Glow Goo](src/main/resources/assets/jdte/journal/_en_us/glow-goo.md) to light up your builds and [Morph Goo](src/main/resources/assets/jdte/journal/_en_us/morph-goo.md) to make interactive blocks. A [Player Clone](src/main/resources/assets/jdte/journal/_en_us/player-clone.md) can record and replay actions.

**Two high-risk Dusktide Goo recipes** work only in the world. An Extended Advanced Time Accelerator has a 1% chance to drop a Creative Upgrade. An Advanced Energy Transmitter has a 0.1% chance to become a Creative Energy Cell. Failure consumes the machine.

> **Upgrading an old world?** Back up your save. Recover installed upgrades and dismantle Extended Energy Transmitters in the old version. This version removes that machine.

## Main Features

### Upgrade System

Most upgradable machines have four or eight slots. The Creative Energy Cell has none. Empty slots show supported upgrade types, installed counts, and limits. Sneak-right-click a machine with an Upgrade Card to insert it directly; FTB Ultimine can insert cards into selected machines in bulk.

| Upgrade | Primary effect | Limit |
|---|---|---:|
| Capacity | Multiplies FE and fluid capacity by powers of two | 3 |
| Overclock | Increases operation speed and transfer batches at a higher energy cost | 1 |
| Underclock | Reduces operation speed and energy cost | 1 |
| Fluid | Increases fluid capacity only | 3 |
| Fluid Storage | Adds an internal tank to JDT Clickers | 1 |
| Generator | Uses more fuel for increased generation | 1 |
| Range | Raises area radius and offset limits | 2 |
| Filter | Adds nine filter slots per card | 2 |
| Creative | Removes FE cost and includes overclock behavior | 1 |
| Fortune | Adds one vanilla Fortune level per card in Gel Generators and Crystal Incubators; adds 10% average output per card in both Greenhouses | 8 (3 in Greenhouse) |
| Precision | Crystal Incubator only; harvests through vanilla Silk Touch loot logic and conflicts with Fortune | 1 |
| AE Acceleration | Time Accelerator tiers only; accelerates individual AE2 devices by default or a whole Grid with JDTE-AE | 1 |
| AE Crafting Read | Lets compatible machines read active crafting tasks from a linked AE2 network; pauses when unlinked, offline, or idle | 1 |
| AE Output | For supported item or fluid outputs and the Advanced Item Collector. Once bound in a Wireless Access Point it returns item or fluid products directly to that AE network | 1 |
| Essence Conversion | Greenhouses accept one of three tiers with up to 1, 3 or 2,147,483,647 [crafting patterns](src/main/resources/assets/jdte/journal/_en_us/crafting-patterns.md) | 1 |
| Seed Conversion | Greenhouses only; converts harvested copies of the planted Mystical Agriculture seed into its essence | 1 |
| Advanced AE Output | Up to ten extractions per tick, mutually exclusive with AE Output | 1 |
| Ultimate Overclock | Ten operations per tick at 50× energy cost | 1 |
| Ultimate Capacity | 50× capacity multiplier and expanded output limits on supported machines | 1 |
| Thunderstorm | Lets the Charged Lightning Rod operate without a thunderstorm | 1 |
| Energy Overload | Removes batch and tick limits on energy transmitters | 1 |
| Mixing Parallel | Up to 8 batches or 2,147,483,647 with the ultimate tier | 1 |
| AE Extraction | Binds to a Wireless Access Point and refills carried JDT/JDTE FE and fluid items; supports Applied Flux | 1 |
| Looting | Dedicated to Bio Crushers, the Loot Fabricator, and the Bio Factory | 6 / 3 / 4 |
| Sharpness | Bio Crusher only; adds five damage per card | 6 |
| Energy Brewing | Advanced Potion Brewer only; replaces Blaze Powder fuel with FE and disables the fuel slot while installed | 1 |

The first 20 rows cover standard upgrade types. Each machine sets its own limits for dedicated cards. Overclock and Underclock are mutually exclusive. The AE Crafting Read Upgrade must first be bound by placing it in an AE2 Wireless Access Point's linking input, then installed in a compatible machine's standard or extended upgrade slot. The machine pauses when unbound, when the access point is unloaded or offline, while the network is booting, or with no crafting task; it runs automatically when a task is available after recovery. AE2 remains optional for the main `jdte` mod; without the JDTE-AE addon, the AE Acceleration Upgrade retains its per-device fallback through `IGridTickable`.

### Time And Extended Machines

- Basic Time Accelerator: 16x by default or 32x with Overclock/Creative; consumes JDT Time Fluid only.
- Advanced Time Accelerator: adjustable from 1-64x or 128x with Overclock/Creative; consumes Time Fluid and FE at twice the Basic tier's Time Fluid rate.
- Extended Time Accelerator: an eight-slot tier adjustable from 1-512x or 1024x with Overclock/Creative; consumes Time Fluid at five times the Basic tier's rate.
- All three tiers share the managed scheduler. A nominal multiplier includes the target's native tick: one nominal `X` accelerator contributes `X - 1` additional cycles, and overlaps produce `1 + Σ(Xᵢ - 1)`, so two 16x accelerators produce 31x. Ordinary block entities and random-tick targets use chunk discovery, paid pending queues, and fixed per-tick execution and scan budgets; high server MSPT does not pause them, and excess work remains queued.
- Advanced & Extended Entity Accelerators: machines consuming Time Fluid and FE to directly accelerate living entities (`LivingEntity`) in a configurable area with adjustable multiplier 1-64x (Extended tier 1-512x, up to 1024x overclocked). Automatically suspends entity AI pathfinding, navigation, and pushing physics during accelerated extra ticks to ensure stable biological ticking without erratic movement; supports ghost spawn egg filtering and automatically excludes players.
- Full AE Grid acceleration requires matching versions of JDTE-AE (`jdte-ae`) and JDTE plus AE2 19.2.17+ on both client and server. Covering any online, fully booted node gives its entire Grid the full multiplier; covering multiple nodes on the same Grid does not count one accelerator more than once.
- AE Grid work synchronously runs complete Server Start, Level Start, Level End, and Server End lifecycles. Nominal 1024x runs 1023 additional Grid lifecycles per real tick and bypasses the ordinary target budget of 4096 executions, so it can raise server MSPT substantially. Insufficient FE or Time Fluid rejects the whole batch without execution or charge instead of silently reducing the multiplier.
- The Extended Upgrade converts JDT T2 Clickers, Block Breakers, Block Placers, Block Swappers, Droppers, Sensors, Fluid Collectors, and Fluid Placers into eight-slot variants while preserving machine data.

### Automation Machines

| Machine | Purpose |
|---|---|
| Advanced Item Collector | Inserts drops into its facing inventory before they enter the world; supports oversized-stack pre-transfer, AE2 `ME_STORAGE`, and ExtendedAE interfaces |
| Advanced Energy Transmitter | Fairly supplies every FE receiver in a configurable 3D area; fixed-budget demand batching raises overclocked throughput without more scans, AE2 plus Applied Flux enables direct ME-cable access to FE stored on energy disks, and an optional player binding prioritizes FE equipment in the online player's hotbar, hands, armor, and Curios slots across dimensions |
| Creative Energy Cell | Inexhaustible FE source (0.1% chance when Dusktide Goo infects an Advanced Energy Transmitter) that pushes into the energy handlers on all six sides; 64,000 FE/t per side by default, with GUI toggles for per-second transfer (one full top-up every second) and ignoring the transfer limit |
| AE Extraction Upgrade | Bind it in an AE2 Wireless Access Point, then smith it onto a JDT/JDTE FE or fluid item to refill carried resources; Applied Flux is optional and empty universal fluid containers are never selected speculatively |
| Entity Suppressor | Suppresses entity updates, prevents entity spawning, disables entity rendering, disables block entity rendering, or disables particles |
| Range Blocker | Contains mobs inside an area or prevents player magnets from attracting items within it |
| Glue Activator | Automates JDT glue operations |
| Gel Generator | Performs JDT goo-spread conversions; Fortune Upgrades increase JDT raw ore output |
| Fluid Stabilizer | Performs JDT FluidDrop conversions inside a configured area |
| Item/Fluid Senders | Send internal items or fluid to area targets |
| Item/Fluid Receivers | Pull items or fluid from area targets |
| Crystal Incubator | Consumes Time Fluid and FE to accelerate conventional budding blocks at an adjustable 1-512x or 1024x when overclocked, auto-outputs mature clusters, and supports Fortune or Precision harvesting |
| Greenhouse | Original horizontally connectable machine with four stackable plant templates, a 16-64 slot high-capacity output store shown on one screen, Fortune, JEI, real-tick-coalesced acceleration, and bounded Auto I/O |
| Large Greenhouse | Places as one 3×3×2 machine with its sole controller at the front-center of the bottom layer, 12 stackable plant templates, and up to 64 unified output slots; all base-layer faces accept input/output |
| [Solar Panels](src/main/resources/assets/jdte/journal/_en_us/solar-panels.md) | Five tiers in JDTE. At least seven same-tier panels in a level 3×3 area grant a 2× adjacency bonus |
| Charged Lightning Rod | Spends FE to summon lightning only where entities can tick |
| Fluid Mixer | Mixes one or two fluids with an optional catalyst and a separate product tank |
| Bio Extractor | Collects milk, wool, eggs, feathers and other products from nearby mobs |
| Bio Factory | Uses reusable spawn eggs or Productive Bees cages, food/flowers, FE, and separate Life/Time/culture/product fluids; supports the Life Fluid Bee flowering on Life Extractors, adjustable 1-32x or 64x operation, auto I/O, eight default outputs, loaded bee JEI recipes, and all four Productivity Upgrade tiers |
| Life Breeder | Automatically feeds and pairs standard animals or Villagers in a configured area, advances baby growth and breeding cooldowns at 1-32x, completes them with Overclock/Creative, supports spawn-egg allowlist/denylist filters and time-derived Life Fluid costs, and collects bounded batches of real drops into 4x2 outputs |
| Life Synthesis Vat | Places as one 3×3×2 culture vat that grows tissue from organic media, Water, and FE and distills it into Life Fluid; plant/protein/enriched recipe tiers, Time Fluid doubling boost, direct-neighbor distillation priority, and a progress-tracking red viewport liquid column |
| Factory Packer | Transactionally relocates blocks, populated block entities, non-player entities, and scheduled ticks with live-source recapture, safe Mekanism reactor and radioactive-transmitter handling, dependent multiblock teardown support, cached previews, rotation, AE2 move strategies, asynchronous I/O, rollback, and restart recovery |
| Bio Crusher | Kills targets through a FakePlayer and produces loot and Experience Fluid; supports spawners and dedicated upgrades |
| Life Extractor | Converts target health into Life Fluid without normal drops or experience |
| Infusion Machine | Processes gel, item, and dynamic spawn-egg infusion recipes; with Productive Bees, one Egg, 64 B of Life Fluid, and 1,000,000 FE create a Life Fluid Bee |
| Advanced Potion Brewer | Ordered six-step brewing with recipe locking, water and Time Fluid, auto I/O, a separate external Blaze Powder input toggle, and JEI brewing chains |
| Loot Fabricator | Uses spawn egg templates, Life Fluid, Time Fluid, and FE to manufacture mob loot |
| Mineral Extractor | Produces weighted ore batches from its local biome or a Mineral Survey; supports Experience/Time Fluid, smelting, filtering, a single-screen output store, auto I/O, and adjustable operation up to 64x |
| Large Mineral Extractor | A 3×3×2 multiblock with its controller at the front-center of the bottom layer; merges up to four Mineral Surveys, has four times the standard extractor's base throughput, and exposes capabilities and auto I/O only through outer structure parts |

### Automatic I/O

Machines with real item or fluid interfaces can configure each absolute world direction:

`Disabled -> Auto Input/Output -> Auto Input (orange) -> Auto Output (blue) -> Disabled`

Unsupported modes are skipped. Senders expose Auto Input only and Receivers expose Auto Output only. Auto I/O defaults to batches of 10,000 items or 1,000,000 mB. Senders and Receivers default to 64 items or 20,000 mB and gain higher throughput with an Overclock or Creative Upgrade.

### Time Multitool

- Automatically combines pickaxe, shovel, axe, and hoe behavior. Normal use tills soil, strips logs, flattens paths, or extinguishes campfires without switching tools.
- Reuses the JDT Eclipse Alloy Paxel ability and upgrade system and stores 500,000 FE plus 1,000,000 mB of Time Fluid.
- Sneak-use in air cycles 1x/2x/4x/16x/256x/1024x mining; sneak-use on a block opens the JDT tool settings.
- 1x costs no Time Fluid. Faster modes consume 2/4/16/256/1024 mB per successfully broken block and fall back to 1x without partial draining when fluid is insufficient.

### Eclipse Alloy Wrench

- Right-click rotates compatible machines; sneak-right-click picks up supported machines while preserving NBT.
- Standard wrench tags allow mods such as AE2 to use their native rotation and dismantling behavior.
- Two left-clicked corners define an area with a JDT-style preview and live dimensions; left-click an area machine to write the selection.
- Applied selections remain locked for reuse across multiple machines; Shift-left-click clears them.
- Supports FTB Ultimine bulk operations and prevents accidental Creative-mode block breaking while held.

### Compatibility And Information

- Jade displays icons, localized names, and aggregated counts for installed upgrades, plus ME network and bound-player charging status for the Advanced Energy Transmitter.
- JEI shows goo catalysis, machine recipes and output chances. With EMI installed, click the output grid scrollbar to browse products.
- Optional integrations include FTB Ultimine, AE2/ExtendedAE, Mekanism, Apothic Spawners, Draconic Evolution, and Productive Bees; the latter adds a non-self-breeding Life Fluid Bee, Life Extractor flowering, and 250 mB centrifuge output per comb.

### Modpack Content Controls

`config/jdte/jdte.toml` can disable JDTE content without removing registry IDs. Disabled blocks are hidden from Creative tabs and cannot be newly placed, opened, ticked, or accessed through automation capabilities. Existing blocks remain in old worlds and can still be removed, avoiding missing-registry save damage. `disabledRecipes` accepts exact recipe IDs and directory prefixes; for example, `greenhouse` matches both `jdte:greenhouse` and `jdte:greenhouse/*`.

```toml
[jdte.content]
disabledBlocks = ["advanced_item_collector", "bio_factory"]
disabledRecipes = ["greenhouse"]
timeAcceleratorEnabled = false
timeFreezerEnabled = false

[jdte.greenhouse]
recipeGenerationEnabled = false
```

The Greenhouse, Loot Fabricator, and Bio Factory `recipeGenerationEnabled` switches only stop dynamic JEI recipe generation; data-pack/KubeJS recipes and the machines remain usable. Add the block ID to `disabledBlocks` to disable the machine itself. See [KUBEJS_EN.md](KUBEJS_EN.md) for complete English KubeJS recipe replacement and content-control examples.

## Requirements

- Minecraft `1.21.1`
- NeoForge `21.1.216+` (development builds use `21.1.238`)
- Just Dire Things `1.5.7+`
- Java `21`

Place `jdte-1.0.0.0.jar` in both the client and server `mods` folders. Full AE Grid acceleration additionally requires the matching `jdte-ae-1.0.0.0.jar` and AE2 19.2.17+ on both sides; the main mod alone does not require AE2.

## Development Build

```bash
./gradlew compileJava
./gradlew jar
./gradlew runClient
./gradlew runServer
```

See [AGENTS.md](AGENTS.md) and [开发文档.md](开发文档.md) for architecture and development workflows. See [CHANGELOG.md](CHANGELOG.md) for release history.

## License

[MIT License](LICENSE)
