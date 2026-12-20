# JDT Extras Developer Guide

After implementing and verifying each feature, create a local Git commit for that feature.

## Project Overview

JDT Extras (`jdte`) is a NeoForge extension for Just Dire Things (JDT). It adds upgrade cards, time accelerators, extended machines, automation devices, and optional cross-mod integrations.

| Property | Value |
|----------|-------|
| Mod ID | `jdte` |
| Mod name | `JDT Extras` |
| Current version | `0.6.6.0` |
| Minecraft | `1.21.1` |
| NeoForge | `21.1.216+` |
| Just Dire Things | `1.5.7+` |
| Java | `21` |

Major features:

- Terrain Goo samples registry biome IDs and a bounded local surface palette. Its one-shot infection changes eight columns per pulse, writes the entire loaded chunk's real biome container once and resends biome data to tracking clients.
- Pattern Goo stores sparse position-to-material mappings as chunk attachments. Its baked-model appearance uses neighbor-aware sampled model data. Life Goo consumes Life Fluid based on base maximum health and attack damage and converts nearby mobs into loot-bearing mother rocks.
- Mineral and biological mother rocks grow by vanilla-style random ticks. The four fixed mineral clusters drop raw minerals (3–4) or a Silk Touch cluster. The Extended Gel Generator also accepts the four JDTE mineral goos. These conversions are displayed in JDT's recipe viewer categories.
- Parasitic Goo discovers face-connected block-entity tickers, bounded to four blocks per axis and 32 hosts. Tags under `jdte:parasite_families/` group compatible types. It shares the time acceleration work queue, retains the JDT deny list, and applies one bonus tick per covered host across overlapping colonies.

- Crafting Pattern (`jdte:crafting_pattern`): server-validated 3×3 ghost recipe editor, one-XP anvil binding, one pattern per Essence Conversion Upgrade, three per Advanced Essence Conversion Upgrade (`jdte:advanced_essence_conversion_upgrade`), or 2,147,483,647 per Ultimate Essence Conversion Upgrade (`jdte:ultimate_essence_conversion_upgrade`). All three cards share `UpgradeType.ESSENCE_CONVERSION` and its one-card limit. Recipes sharing ingredients run round-robin with exact component matching, batch counts, crafting remainders and capacity checks. Every AE flush converts buffered output first and retains pending ingredients. Jade/tooltips expose patterns and validity; smithing the advanced/ultimate card preserves bound components.
- Advanced Machine Settings Copier upgrades are exchanged transactionally: reuse matching installed cards, withdraw only missing cards from inventory/basic/advanced cases (including equipped advanced cases), and return surplus cards through the player's inventory/drop path. The common JDT fluid bar uses clamped long arithmetic when capacity shrinks.

- Fluid Mixer (jdte:fluid_mixer) supports water plus Time Fluid Catalyst recipes and dedicated Mixing Parallel Upgrades (up to 8, or 2,147,483,647 with the Ultimate tier).
- 20 standard UpgradeType categories: Capacity, Overclock, Underclock, Fluid, Fluid Storage, Generator, Range, Filter, Creative, Fortune, Precision, Essence Conversion, Seed Conversion, AE Acceleration, AE Crafting Read, AE Output, Advanced AE Output, Ultimate Overclock, Ultimate Capacity, and Thunderstorm. Advanced AE Output Upgrade (`jdte:advanced_ae_output_upgrade`, limit 1) extracts up to Integer.MAX_VALUE items and fluids directly to a linked AE2 network, running up to 10 extractions per tick and interleaving flushes during Ultimate Overclock execution. Ultimate Overclock Upgrade (`jdte:ultimate_overclock_upgrade`, limit 1) locks machine delay to 1 tick, runs 10 times per tick at 50x power, and can be applied to the Ultimate Time Wand to increase maximum acceleration up to 32768X. Ultimate Capacity Upgrade (`jdte:ultimate_capacity_upgrade`, limit 1) provides 50x capacity upgrade multiplier, scaling machine energy/fluid capacity, maximizing output slots, and expanding Greenhouse/Large Greenhouse/Bio Factory output slot stacking to 6,400,000. Looting and Sharpness are dedicated upgrade items outside UpgradeType. Energy Overload Upgrade (`jdte:energy_overload_upgrade`, limit 1) dedicated to Energy Transmitters removes all single-batch and per-tick transfer limits.
- Charged Lightning Rod (`jdte:charged_lightning_rod`): full vanilla lightning carrying AE2LT's natural-weather marker, thunderstorm gating with a dedicated Thunderstorm Upgrade, 10,000 FE strikes every 200 ticks, machine-specific Overclock (40,000 FE, 5 strikes/tick) and Ultimate Overclock (100,000 FE, 50 strikes/tick), and synced independent rendering and sound controls. Its per-game-time guard and common ticker exclusion preserve these batch limits.
- Upgrade Storage (`jdte:upgrade_storage`): a handheld 4×5 (20 slot) upgrade case dedicated to JDTE and JDT upgrades that allows storing up to 64 per slot, with real-time component persistence, Shift-click transfers, and `ItemHandler.ITEM` capability.
- Advanced Upgrade Storage (`jdte:advanced_upgrade_storage`): an enhanced 6×6 (36 slot) upgrade case for JDTE and JDT upgrades (stacking up to 64 per slot) with real-time component persistence, Curios slot support, `ItemHandler.ITEM` capability, and an in-screen side panel on all JDT/JDTE machine menus enabling direct upgrade insertion, withdrawal, cursor transfers, and bidirectional Shift-click machine synchronization.
- AE Extraction Upgrade (`jdte:ae_extraction_upgrade`): an AE2 Wireless Access Point-bound smithing upgrade that refills carried JDT/JDTE FE and fluid items, with optional Applied Flux integration and conservative empty-universal-tank selection.
- Basic, Advanced, and Extended Advanced Time Accelerators with strict native-tick-inclusive multipliers.
- Advanced Entity Accelerator (`jdte:advanced_entity_accelerator`) and Extended Entity Accelerator (`jdte:extended_entity_accelerator`): machines that consume Time Fluid and FE to directly accelerate living entities in a configured area, suppressing entity AI, navigation, and pushing physics during extra ticks, with ghost spawn egg filtering and selective upgrade support.
- Optional independent JDTE-AE (`jdte_ae`) addon for complete AE2 Grid lifecycle acceleration, including Molecular Assemblers, crafting services, and compatible AE addons.
- Time Freezer and Extended Time Freezer machines that consume Time Fluid to freeze a dimension's day/night cycle and weather, plus the permission-4 `/jdte timefreezer list` command for server operators.
- Ultimate Portal Gun (`jdte:ultimate_portal_gun`): a JDT Advanced Portal Gun enhancement with a 1000 B single large Portal Fluid tank, unlimited teleport slots in a paginated radial menu (V key), manual coordinate editing with full server dimension selection, and per-slot fluid pricing.
- Big Fluid Tank (`jdte:big_fluid_tank`): a 1000 B fluid tank with JDT Fluid Canister behavior, a fourth fill mode (None / JDT / JDTE / All), and a dedicated Curios `big_fluid_tank` slot.
- Time Multitool (`jdte:time_multitool`): a 500,000 FE powered Eclipse Alloy Paxel derivative with pickaxe, shovel, axe, and hoe actions, JDT tool upgrades, a 1000 B Time Fluid tank, and 1x/2x/4x/16x/256x/1024x per-block mining modes.
- Eight extended variants of JDT T2 machines, each with eight standard upgrade slots.
- Glue Activators, Gel Generators, Fluid Stabilizers, and item/fluid sender and receiver families.
- Advanced Item Collector with eight upgrade slots, event-driven pre-spawn collection, bounded existing-drop scans, and capacity-triggered direct ME insertion without item-flow particles.
- Advanced Energy Transmitter with eight upgrade slots, configurable 3D FE distribution, batched target discovery, a persistent capability cache, bounded round-robin demand planning, overclock-scaled transfer budgets, public-API Applied Flux ME energy extraction without storage scans, Jade status reporting, and UUID-bound cross-dimensional charging for vanilla and Curios-equipped player items.
- Creative Energy Cell (`jdte:creative_energy_cell`, `CreativeEnergyCellBE`): creative-only infinite FE source pushing into all six neighbours at 64,000 FE/t per side, with GUI toggles for per-second transfer and ignoring the transfer limit (`CreativeEnergyCellPayload`); no recipe.
- Entity Suppressor with entity-tick suppression, entity spawn/join blocking, entity and block entity rendering suppression, client particle suppression, and six entity target modes.
- Range Blocker with six-target event-driven containment, projectile boundary protection, player-magnet suppression, and public-event positional sound suppression.
- Crystal Incubator with generic budding-block discovery, Time Fluid growth acceleration, Fortune harvesting, and batched area caching.
- Original horizontally connectable Greenhouse with four reusable stackable plant templates, single-screen output store, bounded batch production, generic plant support, and public-API Mystical Agriculture/Agradditions support.
- Glass-framed 3×3×2 Large Greenhouse with one controller, 17 stateless structure parts, nine client-rendered plants, nine reusable stackable plant templates, and a unified single-screen output store.
- Blazegold-framed Bio Factory with cached client-only creature rendering, data-driven animal products, four isolated fluid routes, eight default outputs, and public-API Productive Bees cages, flowering rules, hive products, Productivity Upgrades, and a non-self-breeding Life Fluid Bee production chain.
- Life Breeder with three breeding/growth modes, 2x2 feed inputs, 4x2 collected-product outputs, direct biological-age advancement, standard `Animal` and Villager compatibility, spawn-egg entity filters, and bounded area processing.
- Red-windowed 3×3×2 Life Synthesis Vat with one controller, 17 stateless structure parts, three data-driven recipe tiers, pending-queue backpressure, direct-neighbor distillation priority, Time Fluid doubling boost, and a client-rendered progress liquid column.
- Factory Packer with UUID-backed portable packages, populated block entities, entity trees, scheduled ticks, horizontal rotation, internal-link remapping, cached actual-block previews, public AE2 move strategies, Logistics Networks node recovery, Mekanism fission-reactor quiescing and radioactive-transmitter preservation, dependent multiblock teardown handling, bounded live-source recapture, asynchronous compressed storage, rollback, restart recovery, and actionable blacklist reports.
- Advanced and Extended Bio Crushers, Life Extractors, and Infusion Machines.
- Advanced Bio Extractor (`jdte:advanced_bio_extractor`) and Extended Bio Extractor (`jdte:extended_bio_extractor`): machines that scan for living entities in a configured area and extract fluids (e.g. milk) and item drops (e.g. wool sheared with color retention, feathers, eggs, ink sacs) with entity cooldown tracking, optional entity damage, upgrade support, and data-driven recipes.
- Advanced Potion Brewer with ordered six-step brewing, recipe locking, auto I/O, and JEI brewing chains, plus the dedicated Energy Brewing Upgrade (`jdte:energy_brewing_upgrade`, limit 1) that replaces Blaze Powder fuel with FE (`energyPerBlazePowder` per 20-brew charge, Creative-waived) and disables the fuel slot while installed.
- Loot Fabricator using spawn egg templates, Life Fluid, Time Fluid, and FE to produce mob loot.
- Mineral Survey snapshots, the Mineral Extractor, and the 3×3×2 Large Mineral Extractor, backed by a reload-built biome ore index, NeoForge BiomeModifier evaluation, multi-step world-generation feature analysis supporting modded ore configs (such as Mekanism's `ResizableOreFeatureConfig` and JSON codec fallbacks), datapack overrides, fixed-point weighted batch production, dual fluids, smelting, filtering, paged outputs, network-synced surveys, JEI category integration, and coalesced work up to 64x. The large tier merges four surveys and accumulates base work four times faster through one shared production pipeline.
- Eclipse Alloy Wrench for rotation, NBT-preserving machine pickup, reusable two-corner selection, Ctrl-scroll face resizing, and optional FTB Ultimine bulk operations.
- Repair Talisman (`jdte:repair_talisman`): an Equivalent Exchange-style talisman that repairs every damaged item on the player (inventory, armor, offhand) by a configurable amount per cycle (default 5 durability every 4 ticks), drawing FE from charged energy items in the player's inventory at a configurable cost per durability (default 10,000 FE, 0 = free), with `jdte.repairTalisman` config controls.
- Permanent Life Apple progression and JEI categories for machine recipes.
- The Large Mineral Extractor controller occupies the front-center bottom position and owns all state; its other 17 blocks have no block entities and resolve the controller in O(1) from coordinate state. The controller exposes no FE, fluid, or item capability; pipes and active auto I/O are restricted to the structure's outer boundary.
- Absolute-direction auto I/O configuration for machines with real item or fluid interfaces.
- Wither, Ender Dragon, and Elder Guardian essences.
- Hidden client-only easter egg: typing exactly `2i` in chat (message cancelled, never sent) toggles filling every JDTE machine slot interior with the 512x512 `assets/jdte/textures/gui/easter_egg_2i_slot.png` through `SlotTextureEasterEgg` and `EasterEggMipmapTexture` (mip chain + trilinear filtering; `ContainerScreenEvent.Render.Background` overlay; no mixin). Player inventory squares and inactive filter slots are skipped; only menus of `com.jdte.*` block entities are affected.

## pre6 maintenance contracts

- `MachineDropDataHelper` removes only the known item-storage keys and attachments dropped separately by `onRemove`; retain native settings, experience, energy, fluids, filters, Auto I/O, and unknown machine NBT. Do not strip the entire `CUSTOM_DATA_1` component.
- Runtime helpers called by transformed mixins belong outside `com.jdte.mixin`. `GeneratorUpgradeHelper` is public in `common/items` so the transformed JDT generator can call it.
- `ExtendedEnergyTransmitterBE` resolves its own position directly to its energy storage and ignores removed/non-transmitter targets before entering JDT's cache path.
- Potion Brewer external and built-in Auto I/O share fuel validation. Slot 4 accepts six-sided and unspecified-side access; saved toggle values and Energy Brewing Upgrades remain authoritative. Fuel-mode Blaze Powder only enters an ingredient slot when that step explicitly locks it.
- Loot Fabricator uses `FakePlayerFactory` with a stable, dedicated JDTE profile per server level, never an owner's identity. Always clear the temporary main-hand weapon in `finally`.
- Loot JEI synchronization reads the live reloadable loot registry through public codecs, with an encoding cache scoped to one synchronization. `/reload` must refresh edits and nested tables, including removals. Arbitrary runtime callbacks are not a complete static preview.
- Botany Pots `BasicCrop` soil lookup expands declared soil ingredients; only custom crop implementations use the exhaustive fallback.
- Botany Pots JEI crop enumeration is cached per RecipeManager and invalidated through `BotanyPotsGreenhouseIntegration.invalidateCrops()` on recipe sync, `/reload`, client level unload, and server stop. The fallback soil-item memo assumes soil matching never depends on the seed item. Reference the integration class only under `ModList.get().isLoaded("botanypots")` guards — it is an optional-dependency class and crashes mod loading otherwise.
- Mineral survey analysis must pass the server's live registry provider to `MineralFeatureAnalyzer.analyze`. All optional codec inspection uses `MineralRegistryOps`, which preserves registry references, rejects missing registries and limits holder traversal per encode. Plain `JsonOps` recursively expands structure filters into self-referencing template pools; catching stack overflow is not the fix. Inspect placement modifiers only after finding ore targets. See [issue #22 diagnosis](docs/fixes/issue-22.md).
- Fluid Mixer output tanks accept internal production; external fills are restricted by the combined fluid capability. Both normal and accelerated mixing store the complete batch before consuming resources and restore the prior tank contents on an incomplete fill. Auto I/O and AE output use the dedicated output tank, not input A.
- Mineral Extractor base 1x production intentionally needs only FE. Fortune fluid is optional bonus yield, and acceleration fluid pays only for extra accelerated batches; both extractor sizes share this policy. Keep GUI/JEI and guides explicit about these optional roles. A zero configured fluid cost or Creative upgrade waives the corresponding cost.
- Time Multitool attack gating is client-only. `jdte.timeMultitool.continuousMiningHoldDelayMillis` defaults to 250 in the existing local CLIENT config, allows 0-2000, and resets on release, focus loss, screen/world changes, and hotbar changes. Existing explicitly enabled JDT area abilities remain active.
- Manual Ultimate Portal Gun destinations cost 25 mB/block up to 25,000 mB in the same dimension, or 500 mB across dimensions. Quick-added and previous destinations keep JDT pricing.

Detailed release notes: [0.6.6.0](docs/releases/0.6.6.0.md).

## Naming conventions

- Event listener classes end in `*Events` (pure static NeoForge handlers), stateful runtime subsystems in `*Manager` (they live under `common/manager`), stateless static utilities in `*Helper`, and input/IO processors in `*Handler`. `common/blockentities` holds only block entities and their direct collaborators; recipe viewer (JEI/EMI) and Jade plugins live under `client/`.
- Two-letter abbreviations stay uppercase (`AE`, `BE`); new interfaces carry no `I` prefix — `ICreativeGreenhouse` is exempt because it is shared cross-mod API with the JDTE-Matrix addon. `Base*` prefixes mirror upstream JDT naming, and `*ScreenBase` is the established client counterpart.
- Registry IDs are snake_case with word separators. `eclipsealloy_wrench` and `big_fluid_tank` are grandfathered for save compatibility — do not add new glued or `big_`-prefixed IDs.
- Lang keys use the `jdte.<domain>.*` namespace-style prefix (`jdte.screen.*`, `jdte.slot.*`); never the reversed `screen.jdte.*` form.
- Mixin injected members use the `jdte$` prefix in the main mod and `jdteAe$` in the `jdte-ae` addon — one prefix per mod.
- New JEI display recipe IDs use the `jdte:jei/<machine>/<namespace>/<path>[/page]` item-path scheme; the per-recipe hash scheme in the Infusion, Potion Brewer, and Gel Generator categories is grandfathered.
- `JDTEContentControl` is the established name of the content-control feature (see the KubeJS guides), not a generic controller.

## Build and Run

The project uses Gradle with NeoForge ModDev. JDT is resolved through CurseMaven file `7463040`; no machine-specific local jar path is required.

Common commands:

```bash
./gradlew compileJava
./gradlew jar
./gradlew runClient
./gradlew runServer
./gradlew :jdte-ae:build
./gradlew :jdte-ae:runServer
```

If dependency resolution fails, verify CurseMaven access and the coordinates in `dependencies.gradle` before changing source code.

The Productive Bees JEI bridge uses its public `AdvancedBeehiveRecipe` and ProductiveLib output types. `extractProductiveLib` copies the embedded ProductiveLib JarJar from the resolved Productive Bees dependency into `build/generated/productiveLib` for `compileOnly` use. It is a generated build artifact and is not packaged into JDTE.

## Core Dependencies

| Dependency | Version | Purpose |
|------------|---------|---------|
| NeoForge | `21.1.216+`; dev `21.1.238` | Mod loader and API |
| Just Dire Things | `1.5.7` | Base machines, interfaces, config, and Time Fluid |
| Applied Energistics 2 | `19.2.17+` | Optional main-mod integrations; required by the matching JDTE-AE full-grid addon |
| ExtendedAE | CurseForge `8025439` | Development verification runtime only; never a published JDTE or JDTE-AE hard dependency |
| GuideME | `21.1.16` | Development runtime dependency of AE2 and its addons |
| JEI | `19.27.0.340 API / 19.76.1.484 runtime` | Recipe categories, catalysts, information pages, and GUI click areas |
| Apothic Spawners | CurseForge `7492121` | Optional spawner cycle and XP compatibility |
| Draconic Evolution | CurseForge `7584459` | Optional Chaos Guardian, dragon loot, and Stabilized Spawner crushing compatibility |
| FTB Ultimine | CurseForge `8231400` | Optional bulk wrench and Upgrade Card operations |
| Mystical Agriculture | CurseForge `8344249` | Optional Greenhouse crop registry integration |
| Mystical Agradditions | CurseForge `7802027` | Optional high-tier Greenhouse crop integration through the shared registry |
| Productive Bees | CurseForge `8022994` | Optional Bio Factory bee cages, flowering validation, hive products, Productivity Upgrades, and Life Fluid Bee content |
| Mekanism | `10.7.19.85` | Optional Factory Packer fission-reactor shutdown and radioactive transmitter-content preservation through public APIs |
| Parchment | `2024.11.17` | Minecraft mappings |

Important JDT packages:

- `com.direwolf20.justdirethings`
- `com.direwolf20.justdirethings.setup.Registration`
- `com.direwolf20.justdirethings.setup.Config`

## Project Layout

```text
src/main/
|-- java/com/jdte/
|   |-- JDTE.java                         # Mod entry point, capabilities, networking hook
|   |-- client/                           # Client setup, screens, rendering, client caches
|   |-- common/
|   |   |-- autoioconfig/                 # Absolute-direction auto I/O state and transfers
|   |   |-- blockentities/                # Block entities and machine logic
|   |   |-- blocks/                       # Block definitions
|   |   |-- containers/                   # Menus, containers, and custom slots
|   |   |-- entities/                     # Time accelerator visual entities
|   |   |-- integrations/                 # Apothic, Draconic Evolution, FTB Ultimine
|   |   |-- items/                        # Upgrade cards, wrench, and conversion items
|   |   |-- jei/                          # JEI plugin, recipe wrappers, and categories
|   |   |-- minerals/                      # Reload-built biome mineral index, surveys, and batch production
|   |   |-- network/                      # Payloads and packet handlers
|   |   |-- player/                       # Life Apple attachment and progression
|   |   |-- recipes/                      # Machine recipe models
|   |   |-- upgrades/                     # Upgrade system core
|   |   `-- utils/                        # Shared utilities
|   |-- mixin/                            # Mixins, accessors, and invokers
|   `-- setup/                            # DeferredRegister setup classes
`-- resources/
    |-- assets/jdte/
    |   |-- blockstates/
    |   |-- journal/
    |   |-- lang/
    |   |-- models/
    |   |-- textures/
    |   `-- gui_layout.json               # Embedded upgrade panel and machine layouts
    |-- data/jdte/                        # Recipes, loot tables, and tags
    `-- META-INF/neoforge.mods.toml
```

The independent `jdte-ae/` Gradle subproject builds `jdte-ae-<version>.jar`. It owns the AE2-specific Grid resolver, lifecycle executor, and `TickHandler#getCurrentTick()` Mixin; the main source set exposes only an AE-neutral acceleration backend SPI.

## Registration Flow

Core registration is performed from the `JDTE` constructor in this order:

1. `JDTEBlocks`
2. `JDTEItems`
3. `JDTEBlockEntities`
4. `JDTEMenus`
5. `JDTEAttachments`
6. `JDTECreativeTabs`
7. `JDTEEntities`
8. `JDTEFluids` fluid types, fluids, blocks, and buckets
9. `JDTERecipes` recipe types and serializers
10. `JDTE.registerCapabilities()`
11. `JDTEPacketHandler.registerNetworking()`

Adding a machine usually requires coordinated changes to `JDTEBlocks`, `JDTEItems`, `JDTEBlockEntities`, `JDTEMenus`, `JDTECreativeTabs`, `JDTEClientSetup`, and `JDTE.registerCapabilities()`.

## Upgrade System

### Upgrade Types

`UpgradeType` defines the serialized name and per-machine limit for standard upgrades.

| Type | Serialized name | Limit | Effect |
|------|-----------------|-------|--------|
| `CAPACITY` | `capacity` | 3 | Multiplies FE and fluid capacity by powers of two |
| `OVERCLOCK` | `overclock` | 1 | Locks operation to one tick, allows extra execution, and triples energy use |
| `UNDERCLOCK` | `underclock` | 1 | Locks operation to 40 ticks and reduces energy use to 20% |
| `FLUID` | `fluid` | 3 | Multiplies fluid capacity only |
| `FLUID_STORAGE` | `fluid_storage` | 1 | Adds an internal tank to Clickers |
| `GENERATOR` | `generator` | 1 | Uses twice the fuel input for three times the generation |
| `RANGE` | `range` | 2 | Raises configurable area limits |
| `FILTER` | `filter` | 2 | Adds nine filter slots per card |
| `CREATIVE` | `creative` | 1 | Removes FE cost, removes Time Fluid cost for accelerators, and includes overclock behavior |
| `FORTUNE` | `fortune` | 8 | Gel Generator, Crystal Incubator, and Greenhouse; Greenhouse uses a machine-specific limit of 3 |
| `PRECISION` | `precision` | 1 | Crystal Incubator only; applies vanilla Silk Touch loot behavior and conflicts with Fortune |
| `AE_ACCELERATION` | `ae_acceleration` | 1 | Basic, Advanced, and Extended Time Accelerators only; enables the optional AE2 per-device fallback or JDTE-AE full-grid acceleration |
| `AE_CRAFTING_READ` | `ae_crafting_read` | 1 | Compatible machines run only while a linked AE2 network has an active crafting task; optional AE2 integration |
| `AE_OUTPUT` | `ae_output` | 1 | Flushes machine output items and fluids directly to a linked AE2 network; conflicts with Advanced AE Output |
| `ADVANCED_AE_OUTPUT` | `advanced_ae_output` | 1 | Flushes up to Integer.MAX_VALUE items and fluids directly to a linked AE2 network 10 times per tick; conflicts with standard AE Output |
| `ESSENCE_CONVERSION` | `essence_conversion` | 1 | Converts generated mob essences |
| `SEED_CONVERSION` | `seed_conversion` | 1 | Converts seed outputs |
| `ULTIMATE_OVERCLOCK` | `ultimate_overclock` | 1 | Locks machine delay to 1 tick and runs 10 times per tick at 50x power |
| `ULTIMATE_CAPACITY` | `ultimate_capacity` | 1 | 50x capacity multiplier for machine energy and fluid; expands Greenhouse and Bio Factory stacking to 6,400,000 |
| `THUNDERSTORM` | `thunderstorm` | 1 | Charged Lightning Rod only; removes its weather requirement |

Fortune and Precision are standard `UpgradeType` values restricted to supported production machines; they conflict on the Crystal Incubator like vanilla Fortune and Silk Touch. Looting and Sharpness are dedicated upgrade items and are not members of `UpgradeType`. Bio Crushers accept up to six of each in dedicated slots. The Loot Fabricator uses `LootFabricatorUpgradeItemStackHandler` to allow up to three Looting Upgrades alongside eight standard slots.

### Upgrade Handlers

- `UpgradeItemStackHandler` provides four standard slots.
- `ExtendedUpgradeItemStackHandler` provides eight standard slots.
- Each upgrade slot has a stack limit of one.
- `UpgradeItemStackHandler.isItemValid()` checks item type, machine compatibility, aggregate limits, and Overclock/Underclock conflicts.
- `UpgradeHelper.getUpgradeHandler()` selects the standard or extended attachment through the `ExtendedUpgradeMachine` marker.
- Shared `GuiUpgradeLayoutConfig` reads the packaged `assets/jdte/gui_layout.json` through the classpath without client-only classes, so server menus and client screens use identical slot coordinates on dedicated servers. Machine screens use fixed embedded panels instead of draggable upgrade popups.

### Capacity and Cost

- `UpgradeHelper.adjustEnergyCapacity()` applies `CAPACITY`.
- `UpgradeHelper.adjustFluidCapacity()` applies both `CAPACITY` and `FLUID`.
- `UpgradeHelper.adjustEnergyCost()` applies Creative, Underclock, and Overclock rules.
- `UpgradeHelper.getEffectiveTickSpeed()` calculates locked machine speed.
- `UpgradeHelper.getMaxAreaRadius()` and `getMaxAreaOffset()` apply Range upgrades.
- `UpgradeHelper.getActiveFilterSlots()` calculates active paged filter slots.
- `UpgradeHelper.fillClickerItemFromTank()` transfers a Clicker's internal fluid into its slotted item.
- `AE_CRAFTING_READ` cards are bound through an AE2 Wireless Access Point linking input and are inactive when unbound, unloaded/offline, booting, or idle; AE2 classes remain behind the optional integration boundary.

## Time Accelerators

`TimeAcceleratorBE` extends JDT `BaseMachineBE` and implements `RedstoneControlledBE`, `AreaAffectingBE`, `FluidMachineBE`, `FilterableBE`, and `TimeAcceleratorMachine`.

Core behavior:

- The base tank holds `1000 mB` and accepts JDT Time Fluid only.
- Each server tick checks redstone state and machine state before submitting work to the shared scheduler.
- Other `TimeAcceleratorMachine` instances are skipped to prevent recursive acceleration.
- Only blocks accepted by `MiscTools.isValidTickAccelBlock()` are accelerated.
- Block entity tickers and random block ticks are invoked repeatedly according to the effective multiplier.
- FE and Time Fluid are consumed only when the entire requested batch is admitted; insufficient resources reject the batch without charging or silently reducing its multiplier.
- Filter pages restrict eligible targets.

| Block entity | Inheritance | Default behavior |
|--------------|-------------|------------------|
| `BasicTimeAcceleratorBE` | `TimeAcceleratorBE` | 16x by default, 32x with Overclock/Creative, base Time Fluid cost |
| `AdvancedTimeAcceleratorBE` | `TimeAcceleratorBE`, `PoweredMachineBE` | Adjustable 1-64x, 128x with Overclock/Creative, Time Fluid at 2x the Basic rate plus FE |
| `ExtendedTimeAcceleratorBE` | `AdvancedTimeAcceleratorBE`, `ExtendedUpgradeMachine` | Managed eight-slot tier, adjustable 1-512x and 1024x with Overclock/Creative, Time Fluid at 5x the Basic rate |

Advanced defaults include `BASE_ENERGY_CAPACITY = 200000`, `MAX_MULTIPLIER = 64`, and `OVERCLOCK_MULTIPLIER = 128`. FE cost derives from `Config.TIMEWAND_RF_COST`; fluid cost derives from `Config.TIMEWAND_FLUID_COST` and `JDTEConfig.COMMON.timeAcceleratorFluidCostMultiplier`, then applies fixed Basic/Advanced/Extended tier factors of 1x/2x/5x. The base fluid multiplier can be changed with `/jdte timeaccelerator fluidCostMultiplier <value>`.

All three tiers use the shared `ExtendedTimeAccelerationManager`. Nominal `X` includes the native target tick, so each accelerator submits `X - 1` additional cycles and overlaps resolve to `1 + sum(X_i - 1)`; two 16x accelerators therefore produce 31x. Ordinary block entities and random-tick targets are discovered through chunk maps, rotate through bounded batches under fixed per-tick execution and scan budgets, and retain paid virtual ticks only while their contributors remain active. High server MSPT does not pause acceleration; excess ordinary work remains queued. `TimeAcceleratorBE.accelerateArea()` remains the fallback/reference implementation.

The main `jdte` artifact keeps AE2 optional. When no external backend is registered, an AE Acceleration Upgrade uses the public per-device `IGridTickable` fallback, including targets such as a `MolecularAssemblerBlockEntity` that has no vanilla block-entity ticker. `ExternalTimeAccelerationBackend` and `ExternalTimeAccelerationBackends` must remain free of `appeng.*` references. External target resolution is tri-state: an offline or booting AE node is an inactive external target and must not fall through to ordinary ticking.

Full-grid mode requires matching JDTE-AE and JDTE versions plus AE2 19.2.17+ on both client and server. The addon promotes any covered online, booted node to its owning `appeng.me.Grid`, deduplicates multiple covered nodes by Grid identity and contributor identity, and executes `X - 1` synchronous Server Start, Level Start, Level End, and Server End lifecycles per real tick. Thus nominal 1024x executes exactly 1023 extra complete Grid lifecycles. Grid work intentionally bypasses the ordinary default 4096-execution budget and can raise MSPT substantially. The addon must not write AE2's tick counter. Its `TickHandler.getCurrentTick()` Mixin uses a server-thread-local monotonic logical clock: explicit virtual stamps exist only inside lifecycle scopes, while subsequent native observations remain mapped so timestamps never move backward or collide across adjacent frames. The clock resets when its server stops. Grid handles must not survive a frame, and the addon must not access worlds asynchronously or force chunks. Frame ownership, reentry guards, unload/stop cleanup, and temporary scope state must be cleared in `finally`. ExtendedAE is present only on development test/runtime classpaths to verify its assemblers follow this lifecycle; it is not a hard dependency.

## Extended Machines

`ExtendedUpgradeMachine` grants eight upgrade slots. Using `ExtendedUpgradeItem` on a supported JDT T2 machine converts it while preserving and restoring block entity NBT.

| Source | Extended block | Block entity | Base class |
|--------|----------------|--------------|------------|
| JDT Clicker T2 | `extended_clicker` | `ExtendedClickerBE` | `ClickerT1BE` |
| JDT Block Breaker T2 | `extended_block_breaker` | `ExtendedBlockBreakerBE` | `BlockBreakerT1BE` |
| JDT Block Placer T2 | `extended_block_placer` | `ExtendedBlockPlacerBE` | `BlockPlacerT1BE` |
| JDT Block Swapper T2 | `extended_block_swapper` | `ExtendedBlockSwapperBE` | `BlockSwapperT1BE` |
| JDT Dropper T2 | `extended_dropper` | `ExtendedDropperBE` | `DropperT1BE` |
| JDT Sensor T2 | `extended_sensor` | `ExtendedSensorBE` | `SensorT1BE` |
| JDT Fluid Collector T2 | `extended_fluid_collector` | `ExtendedFluidCollectorBE` | `FluidCollectorT1BE` |
| JDT Fluid Placer T2 | `extended_fluid_placer` | `ExtendedFluidPlacerBE` | `FluidPlacerT1BE` |
| JDTE Advanced Time Accelerator | `extended_time_accelerator` | `ExtendedTimeAcceleratorBE` | `AdvancedTimeAcceleratorBE` |

Rules:

- Constructors must pass their own `JDTEBlockEntities` type, not a parent type.
- Container `stillValid()` checks must recognize the actual extended block.
- Every required capability must be registered explicitly in `JDTE.registerCapabilities()`.
- Add conversion targets to `ExtendedUpgradeItem.UPGRADE_MAP`.

### Tiered machine families

JDTE machine families (Item/Fluid Sender and Receiver, Fluid Stabilizer, Glue Activator, Gel Generator, Bio Crusher, Infusion Machine, Life Extractor) share a sunk-logic pattern: the Advanced/Extended tier bodies live in an abstract `Powered<Family>BE` middle class that composes `MachineEnergySupport` (`common/machines/`), and tier shells are ~14-line classes that pass their own `BlockEntityType`, energy constants, and (for Extended) the `ExtendedUpgradeMachine` marker. Containers sink `addMachineSlots`/`stillValid` into `<Family>ContainerBase` or `SimpleMachineContainer`; screens with real bodies use `<Family>ScreenBase`. Shell class names, constructor signatures, registrations, and NBT keys must stay unchanged for save and network compatibility. Note `BaseMachineContainer` calls `addMachineSlots()` from its constructor, so layout choices in container bases must come from overridden methods returning constants, not constructor-assigned fields.

## Automation Machines

| Family | Tiers | Base block entity | Purpose |
|--------|-------|-------------------|---------|
| Glue Activator | Basic, Advanced, Extended | `GlueActivatorBE` | Automates JDT glue operations |
| Gel Generator | Advanced, Extended | `GelGeneratorBE` | Converts input into gel-related output using fluid and FE |
| Fluid Stabilizer | Basic, Advanced, Extended | `FluidStabilizerBE` | Applies JDT FluidDrop recipes to source fluids in an area |
| Item Sender | Basic, Advanced, Extended | `ItemSenderBE` | Sends items to configured targets |
| Fluid Sender | Basic, Advanced, Extended | `FluidSenderBE` | Sends internal fluid to configured targets |
| Item Receiver | Basic, Advanced, Extended | `ItemReceiverBE` | Pulls items from configured targets |
| Fluid Receiver | Basic, Advanced, Extended | `FluidReceiverBE` | Pulls fluid from configured targets |
| Time Freezer | Basic, Extended | `TimeFreezerBE` | Freezes the dimension's day/night cycle and weather while consuming configurable Time Fluid per tick (default 100 mB); Creative upgrade waives the cost; `/jdte timefreezer list` (permission 4) reports every machine |
| Advanced Item Collector | Single eight-slot tier | `AdvancedItemCollectorBE` | Intercepts item entities before world insertion and sends them to its facing inventory |
| Advanced Energy Transmitter | Single eight-slot tier | `AdvancedEnergyTransmitterBE` | Discovers FE receivers in bounded scan batches, serves the persistent target cache through fair bounded round-robin delivery, and independently fast-charges UUID-bound online player equipment through vanilla and optional Curios APIs |
| Entity Suppressor | Single eight-slot tier | `EntitySuppressorBE` | Suppresses entity ticks or client rendering, blocks entity creation, or disables particles in a filtered area |
| Range Blocker | Single eight-slot tier | `RangeBlockerBE` | Contains six selectable entity categories, prevents player magnets, or suppresses positional sounds in a configured area |
| Crystal Incubator | Single eight-slot tier | `CrystalIncubatorBE` | Accelerates tagged budding blocks with Time Fluid and FE, then Fortune- or Precision-harvests mature neighboring clusters |
| Greenhouse | Single eight-slot tier | `GreenhouseBE` | Runs four stackable crop/flower/sapling templates in the original horizontally connectable machine |
| Large Greenhouse | Single eight-slot tier | `LargeGreenhouseBE` | Runs nine stackable plant templates in one 3×3×2 controller-owned structure with 17 stateless parts |
| Bio Factory | Single eight-slot tier | `BioFactoryBE` | Produces animal or Productive Bees resources at adjustable 1-32x or 64x with Overclock/Creative from reusable specimens and food/flower inputs without spawning server entities |
| Life Breeder | Single eight-slot tier | `LifeBreederBE` | Feeds compatible `Animal` or Villager pairs, advances baby age and adult breeding cooldowns, filters by spawn-egg entity type, and collects real item drops through bounded area batches |
| Life Synthesis Vat | Single eight-slot tier | `LifeSynthesisVatBE` | Grows tissue from organic media and nutrient fluid, then distills Life Fluid with direct-neighbor export priority and a bounded pending queue |
| Factory Packer | Single eight-slot tier | `FactoryPackerBE` | Transactionally relocates blocks, populated block entities, non-player entity trees, and scheduled ticks through portable UUID packages |
| Bio Crusher | Advanced, Extended | `BioCrusherBE` | Produces mob loot and XP fluid, including spawner integration |
| Life Extractor | Advanced, Extended | `LifeExtractorBE` | Converts target health into Life Fluid without normal drops |
| Infusion Machine | Advanced, Extended | `InfusionMachineBE` | Performs gel/item and dynamic spawn egg infusion |
| Advanced Potion Brewer | Advanced | `AdvancedPotionBrewerBE` | Ordered brewing using water, Time Fluid, fuel, and FE |
| Loot Fabricator | Single eight-slot tier | `LootFabricatorBE` | Produces mob loot from reusable spawn egg templates |
| Mineral Extractor | Single eight-slot tier | `MineralExtractorBE` | Produces weighted ore-block batches from a reload-cached local biome profile or one inserted Mineral Survey |
| Large Mineral Extractor | Single eight-slot 3×3×2 tier | `LargeMineralExtractorBE` | Reuses the standard production pipeline, merges four Mineral Surveys, and accumulates base work four times faster through one controller and 17 stateless parts |

Capability summary:

- Time Accelerators expose fluid; Advanced and Extended variants also expose energy.
- The Crystal Incubator exposes energy, Time Fluid input, and an extraction-only nine-slot item inventory; Auto I/O supports fluid input and item output.
- The Greenhouse controller exposes the original four plant-template inventory and keeps its horizontally connected placement behavior.
- The Large Greenhouse controller independently exposes energy, Time Fluid input, nine plant-template insertion slots, and 16-64 extraction-only output slots shown on one screen. Its 17 stateless `LargeGreenhousePartBlock` instances forward interactions and capabilities only to `LargeGreenhouseBE`; the renderer displays nine cached plant states without real world crops.
- The Bio Factory exposes energy, one specimen plus three unordered material inputs, 8-32 item outputs shown on one screen, isolated Life/Time/culture fluid inputs, and a product-fluid-only output through capabilities and absolute-side auto I/O. Its old output indices remain stable and 34-slot saves expand without moving stored items. Its renderer caches one reduced-scale non-world entity per specimen and never runs server AI; native horizontal multipart connections update only on placement or neighbor changes. Dynamic external recipes default to 10x Time Fluid and 5x Life Fluid costs. Productive Bees compatibility stays in optional integration classes and uses public cage, flowering, gene, config, and production APIs; exact flowering items/fluids replace breeding-food fallback, while `flowerBlock` and block-tag-first `flowerTag` semantics support addon-defined flowering blocks. `entity_types` flowering reads the Amber item's vanilla entity-data component, applies Productive Bees entity-tag/inverse-tag semantics, and generates component-correct Amber variants for JEI. Bee Productivity and operation-condition genes follow Advanced Beehive semantics, the four Productivity tiers share a four-card limit, Omega enables comb-block output, and JEI expands active Advanced Beehive recipe data without reflection. Built-in JDTE recipes accept up to four Looting Upgrades.
- The Life Breeder exposes energy, Life Fluid input, four insertion-only feed inputs, and eight extraction-only collected-product outputs. It queries loaded entity sections at a configurable interval, advances `AgeableMob` age values directly, creates animal offspring through `Animal.spawnChildFromBreeding()`, and adapts Villagers through their public offspring API plus vanilla food values. Spawn-egg filters are fingerprint-cached and select entity types using the shared allowlist state. Life Fluid derives from skipped biological ticks with a configurable 10x default multiplier; standard breeding costs 3000 mB by default. Empty-resource/feed states and full outputs skip their scans, and only real work dirties the block entity. Overclock/Creative settles remaining age or cooldown immediately, while Creative removes costs.
- The Life Synthesis Vat exposes energy, nine insertion-only media inputs, and a combined fluid capability: the nutrient tank only accepts the recipe-matched fluid, the Time Fluid tank only accepts Time Fluid, and the Life Fluid tank is extraction-only. Production resolves one cached recipe per input composition via `level.getRecipeManager()` with generation-based invalidation, accumulates `cultureWork` in configurable settlements (default 20 ticks) at `elapsed × baseWorkRate × speedMultiplier × (Time Fluid boost ? 2 : 1)`, and completes batches while FE, nutrient, and the pending queue allow. Distillation fills boundary neighbors in cached most-recent-success order first, then the internal Life Fluid tank. Media and nutrient are consumed even with Creative, but FE and Time Fluid costs are waived.
- The Factory Packer exposes energy and one package slot. Empty packages capture; filled packages restore. Its configurable base X/Y/Z radius defaults to 10 and Range Upgrades extend it to 20/40. Package items carry UUID, dimensions, entity/block summaries, rotation, and an optional dimension-aware placement origin; compressed v2 records under `data/jdte_factory_packages` store blocks, complete block entity NBT, root entity trees, scheduled block/fluid ticks, and source transform metadata. Held packages request capped block positions plus runtime block-state IDs once by UUID and cache four rotated actual-model previews client-side; right-click anchors, sneaking use clears, and Alt-scroll rotates in 90-degree horizontal steps. Capture, source removal, destination validation, block/entity placement, tick restoration, rollback, lighting, and neighbor updates use configurable bounded budgets; disk access and preview reads use the I/O pool. Snapshot capture is side-effect free. Fully selected Mekanism fission reactors are validated and stopped through public APIs before an authoritative recapture; partial reactor selections are rejected and restored reactors remain inactive. Before a Mekanism transmitter block entity is removed, its public save-share path moves the network allocation into the transmitter's own saved buffer so radioactive chemical networks cannot disperse their remaining contents. Mekanism bounding blocks and Immersive Engineering parts changed by an already-cut multiblock owner are consumed as dependent teardown rather than triggering a destructive recapture loop. Other source topology changes retain configurable bounded recapture attempts plus post-cut empty-area verification. Horizontal rotation applies a direction-property fallback only when a block's native rotation leaves the property unchanged. Mekanism bounding-block `main` positions and transmitter connection arrays are transformed explicitly, and transient connection caches are omitted so MoreMachine interfaces and pipes rebuild normally. Integrated Dynamics multipart installation sides, target sides, and directional cable caches rotate with the package. After prepared data is persisted, saved entities are detached before bounded `BreakEvent` permission probes and supporting-block removal; denied probes restore prepared block entities and entities in reverse transactional order. Placement finalizes block neighbors, lighting, and a final client block-state broadcast before entities are inserted, allowing Fusion connected textures and multipart models to rebuild from the complete structure; scheduled ticks are restored only after entities succeed. Internal absolute positions are remapped only inside source bounds, while public `AreaAffectingBE` radius and offset data is rotated geometrically. AE2 uses public `BlockEntityMoveStrategies`; AE2 Crystal Science broadcasters run their public unload lifecycle and migrate frequency-band declarations; ExtendedAE Plus Wireless Transceivers detach their non-world links after their original frequency is snapshotted; Logistics Networks nodes derive their transformed attachment from their restored position before explicit network registration; other networks rebuild through standard block entity load and neighbor updates. Players, cross-dimension tickets, and private unknown global-manager state remain excluded.
- `LargeGreenhouseBlock` is the sole block entity in the 3x3x3 structure and occupies the front-center of the bottom layer. One placement atomically creates 26 `LargeGreenhousePartBlock` instances across a loaded, replaceable area. Parts encode horizontal position, depth, layer, and facing in blockstate, forward interaction and capabilities without storing machine state, and remove the complete structure without duplicate drops when any part is broken. The original `GreenhouseBlock` remains independently registered as `jdte:greenhouse`.
- Extended JDT machines expose item and energy capabilities where supported.
- Glue Activators expose items; powered tiers also expose energy.
- Gel Generators, Bio Crushers, Infusion Machines, Potion Brewers, and Loot Fabricators expose energy, fluid, and item capabilities as appropriate.
- Fluid Stabilizers expose catalyst items and powered-tier energy, but no fluid capability.
- Item sender/receiver tiers expose items; powered tiers expose energy.
- Fluid sender/receiver tiers expose fluid; powered tiers expose energy.
- Life Extractors expose energy and fluid.
- JDT Clickers expose fluid when `FLUID_STORAGE` is installed.
- The Advanced Item Collector exposes no internal item capability. New drops use a chunk-indexed event path; existing drops use a configurable bounded round-robin scan. It first offers each collected stack to the network bound to an installed AE Output Upgrade (whole-stack, atomic), then writes to the adjacent inventory, and bypasses an ME Interface buffer only when the normal item handler cannot accept the complete stack and ME storage can.
- Extended Block Breakers, Block Swappers, Fluid Collectors, Fluid Placers, Clickers, Block Placers, and Sensors must override their T1 single-target discovery methods so configured `AreaAffectingBE` bounds reach the actual execution path.

Machines with real I/O persist absolute side settings through `AutoIoConfigData`; `AutoIoTransferHelper` executes transfers on the server. Any slot-layout change must also verify auto-I/O mappings, directional capability exposure, and the client cache.

## Mixins

Mixin configuration: `src/main/resources/mixins.jdte.json`.

Common/server mixins:

| Mixin | Purpose |
|-------|---------|
| `BaseMachineBEMixin` | Upgrade attachments, capacity synchronization, and persistence |
| `BaseMachineBlockMixin` | Overclock extra execution and wrench behavior hooks |
| `BaseMachineContainerMixin` | Injects standard upgrade slots into JDT menus |
| `BaseMachineContainerFilterMixin` | Provides dynamic filter slots and pagination |
| `ClickerFluidMixin` | Clicker tank upgrade behavior |
| `AreaAffectingBEMixin` | Applies Range upgrade limits |
| `EnergyCostMixin`, `ParadoxEnergyCostMixin` | Adjust machine energy costs |
| `FluidCapacityMixin` | Adjusts fluid capacity |
| `GeneratorT1UpgradeMixin`, `GeneratorFluidUpgradeMixin` | Generator upgrade behavior |
| `PoweredMachineDefaultMaxEnergyMixin`, `PoweredMachineOverrideMaxEnergyMixin` | Energy-capacity adjustment entry points |
| `SpawnerMixin` | Intercepts spawner cycles for Bio Crushers (vanilla, Apothic, and Draconic Evolution stabilized spawners) |
| `BaseSpawnerInvoker`, `ApothSpawnerInvoker` | Invoke vanilla and Apothic spawner internals |
| `TickSpeedPacketMixin` | Keeps tick-speed packets compatible with upgrades |
| Accessor mixins | Update JDT/NeoForge energy, fluid, filter, screen, and slot internals |

Client mixins:

| Mixin | Purpose |
|-------|---------|
| `BaseMachineScreenMixin` | Embedded upgrade panels, filter pages, auto I/O, fluid bars, and slot layout |
| `BaseMachineScreenAccessor` | Exposes JDT base screen state to custom screens |
| `ScreenMixin`, `AbstractContainerScreenMixin` | Expose screen layout fields |
| `SlotAccessor` | Repositions menu slots dynamically |
| `ParticleEngineMixin` | Rejects particles at the final client particle-engine insertion point for Entity Suppressor areas |
| `ClientLevelSoundMixin` | Honours `Entity#isSilent()` for vanilla lightning thunder/impact at `ClientLevel#playLocalSound` entry, so the Charged Lightning Rod's sound toggle no longer claims a `LightningBolt#tick` redirect another mod may want |
| `ItemEntityRendererMixin` | Freezes render interpolation for suppressed item entities |
| `EntityRenderDispatcherMixin` | Skips filtered entity rendering in active Entity Suppressor areas |
| `BlockEntityRenderDispatcherMixin` | Skips dynamic block entity rendering in active Entity Suppressor areas while preserving baked block models and suppressor rendering |
| `MekanismMagneticAttractionMixin` | Optionally excludes demagnetized items from Mekanism's existing attraction candidates |

Mixin conventions:

- Do not explicitly extend the target class.
- Mark custom fields and methods `@Unique` and prefix them with `jdte$`.
- Prefer `@Shadow` for mapped target fields and verify names against the active JDT jar.
- Never `@Redirect` a call site another mod is likely to redirect (`Level#playLocalSound`, `LightningBolt#tick`, `Level#setSkyFlashTime`). Redirectors are first-come-first-served across mods and the loser fails its injection check at load, so gate the callee with `@Inject` instead. The `setSkyFlashTime` redirect in `LightningBoltEffectsMixin` is the one remaining call-site redirect; convert it to a callee-side gate before shipping if another mod starts redirecting it.
- Prefer `@Invoker`/`@Accessor` mixins (e.g. `AbstractContainerMenuInvoker`, `FilterBasicHandlerAccessor`) over reflection when a method or field is not declared on the target type.
- Move GUI slots only when state or layout changes, not every frame.
- Declare new GUI layout in `gui_layout.json` and verify upgrade panels, filter pagination, auto I/O, and JEI click areas together.

## Resources

New items usually require an item model, texture, recipe, English and Chinese translations, and an Engineering Journal entry. New blocks additionally require blockstate, block model, block texture, block loot table, and BlockItem model resources.

Engineering Journal resources

- Article order and item pages are defined in `journal/chapters.json` and `journal/items.json`.
- Pages: `src/main/resources/assets/jdte/journal/`
- English translations: `src/main/resources/assets/jdte/journal/_en_us/`
- Current feature pages include `advanced-potion-brewer.md`, `loot-fabricator.md`, and `eclipsealloy-wrench.md` in addition to the machine, upgrade, essence, and automation pages.

Greenhouse data recipes live under `data/jdte/recipe/greenhouse/`. Each recipe declares a reusable `seed` ingredient, an `outputs` list for JEI and explicit harvest results, `display_block`, `growth_work`, and the unreduced base `time_fluid` cost. Optional `harvest_block` selects the mature state used for loot simulation. Set `use_loot_table` to `true` to harvest that state through its real loot table, or to `false` to use `outputs` directly. Runtime applies the configured 100x fluid divisor and the input stack-density multiplier.

Bio Factory data recipes live under `data/jdte/recipe/bio_factory/`. They declare a reusable `specimen`, up to three unordered `inputs` with an `ingredient` and optional positive consumed `count`, probabilistic `outputs`, optional culture and product fluids, process ticks, and FE cost. Zero or omitted input counts are reusable catalysts; legacy `food`/`food_count` remains decode-compatible. Suspicious Stew effects, random valid Goat Horn instruments, and dye-selected wool are applied through vanilla public APIs. Productive Bees recipes are resolved through its public advanced-hive production helper only when the optional mod is loaded.

Factory Packer v2 records use block-state NBT, mod-aware block entity move data, recursively saved root entities, scheduled block/fluid ticks, and source transform metadata. The v1 decoder remains supported without coordinate remapping. The `data/jdte/tags/block/factory_packer_blacklist.json` tag rejects unsafe blocks and can be extended by datapacks. Rejections are collected within the existing bounded capture pass and report up to 16 localized names, registry IDs, and source or transformed destination positions; players with command level 2 can click coordinates to teleport.

## Common Development Workflows

### Adding an Upgrade

1. Add its type, serialized name, and limit to `UpgradeType` when it is a standard upgrade.
2. Register the item in `JDTEItems`.
3. Add compatibility validation to `UpgradeItemStackHandler.isItemValid()` or a dedicated handler.
4. Implement the behavior in `UpgradeHelper`, the relevant mixin, or the block entity.
5. Add it to `JDTEItems.upgrades()` when it belongs in the creative tab.
6. Add model, texture, recipe, translations, and tooltip.
7. Update the Engineering Journal, README, changelog, and developer documentation.
8. Run `./gradlew compileJava`.

### Adding a Machine

1. Create the block, block entity, container, and any client screen or renderer.
2. Register it in `JDTEBlocks`, `JDTEItems`, `JDTEBlockEntities`, and `JDTEMenus`.
3. Add it to `JDTECreativeTabs` and register the screen in `JDTEClientSetup`.
4. Register all energy, fluid, and item capabilities in `JDTE.registerCapabilities()`.
5. Add blockstate, models, textures, translations, loot table, recipe, and an Engineering Journal page.
6. Implement `ExtendedUpgradeMachine` for eight-slot machines and update `ExtendedUpgradeItem.UPGRADE_MAP` when conversion is supported.
7. Define auto-I/O item/fluid semantics and test all six absolute directions when supported.
8. Update `JDTEJeiPlugin`, recipe categories, catalysts, and progress-arrow click areas when recipes are displayed. Dynamic recipes need stable IDs.
9. Add the menu layout to `gui_layout.json` and test standard, Filter, and Capacity upgrade states.
10. Run `./gradlew compileJava`, then use `./gradlew runClient` for in-game validation.

### Adding a Mixin

1. Create the class with `@Mixin(TargetClass.class)`.
2. Use the smallest practical `@Inject`, `@ModifyConstant`, accessor, or invoker.
3. Mark custom members `@Unique` with the `jdte$` prefix.
4. Register it under `mixins` or `client` in `mixins.jdte.json`.
5. Compile to validate mappings and refmap generation.
6. Run the client or server to verify that the mixin applies.

## Debugging and Validation

Recommended order:

```bash
./gradlew compileJava
./gradlew jar
./gradlew runClient
```

| Problem | Common cause | Check |
|---------|--------------|-------|
| `JDT jar not found` | Missing local dependency | Verify the configured JDT 1.5.7 jar path |
| Mixin apply failure | Target method or field changed | Inspect the active JDT jar with `javap` or source |
| `InvalidAccessor` | Wrong mapped field name or type | Compare the accessor with the actual target field |
| GUI crash | Invalid block check or slot injection | Inspect `stillValid()`, menu type, and slot indices |
| GUI panel misalignment | Missing or incorrect layout entry | Check `assets/jdte/gui_layout.json` and menu keys |
| Auto I/O uses the wrong side | World direction, facing, or slot mapping mismatch | Check `AutoIoConfigHelper` and capability exposure |
| JEI dynamic recipe cannot be bookmarked | Recipe has no stable UID | Check the recipe wrapper ID implementation |
| Capacity does not synchronize | Accessor or capability registration missing | Check `UpgradeHelper.syncCapacities()` and capability setup |
| Purple/black block model | Missing model, texture, or blockstate | Check asset paths and resource IDs |
| Recipe is unavailable | Invalid recipe path or JSON | Check `data/jdte/recipe/{name}.json` |

## Version History

### v0.5.8

- Time Freezer machines now consume FE alongside Time Fluid, and their GUI exposes two independent toggles (time freeze / weather freeze); the Creative upgrade waives both costs.
- Added the Ultimate Portal Gun (`jdte:ultimate_portal_gun`): an enhanced JDT Advanced Portal Gun with a 1000 B single large Portal Fluid tank, unlimited teleport slots in a paginated radial menu (V key, pages auto-create/auto-recycle), manual coordinate editing with dimension selection across the full server registry, per-slot fluid pricing (manual slots: 10 B/block same-dimension capped at 500 B, 1000 B cross-dimension; quick-added slots keep JDT distance rules), and a configurable teleport dimension blacklist.
- Added the Big Fluid Tank (`jdte:big_fluid_tank`): 1000 B capacity with JDT Fluid Canister behavior plus a fourth fill mode (None / JDT / JDTE / All), a dedicated Curios `big_fluid_tank` slot auto-assigned to players, and login fallback that ensures the slot exists on legacy saves.
- Bumped NeoForge to 21.1.216; pinned Enchantment Descriptions to a compatible build.
- Fixed the missing `justdirethings.fillmode.jdteonly` localization, an English language file BOM corruption, and a Crystal Incubator compile error on `ItemStack.is(TagKey)`.

### v0.5.6

- Added the Time Freezer and Extended Time Freezer machines: they consume configurable Time Fluid per tick (default 100 mB) to freeze their dimension's day/night cycle and weather through a global freeze-target coordinator, support redstone control, 4/8 standard upgrade slots, Creative upgrade waivers, pipe and bucket fluid input, and the permission-4 `/jdte timefreezer list` server command that reports every machine with clickable teleport coordinates.

### v0.5.5

- Reworked all Time Accelerators to use a shared managed stacking scheduler with retained virtual ticks, chunk-based target discovery, fixed per-tick execution and scan budgets without MSPT pausing, and AE2 `IGridTickable` support.
- Balanced tier limits and Time Fluid costs: Basic runs at 16x or 32x with Overclock/Creative, Advanced is adjustable to 64x or runs at 128x with Overclock/Creative, Extended remains adjustable to 512x or runs at 1024x, and Basic/Advanced/Extended use 1x/2x/5x Time Fluid cost rates.
- Added the Crystal Incubator with adjustable 1-512x or overclocked 1024x Time Fluid growth acceleration, nine-slot automatic mature-cluster harvesting, Fortune VIII, common/extension tags, batched caching, and public-API Just Dyna Things support.
- Added Crystal Incubator FE usage, automatic item output, AE2 Growth Accelerator-style ordinary budding ticks with six equivalent accelerators at 8x, exact Dyna target FE/Time Fluid provisioning and target-side charging, and the mutually exclusive Precision Upgrade backed by vanilla Silk Touch loot behavior.
- Added the Greenhouse with a transparent Eclipse Alloy frame and Shadowpulse Soil base, four client-rendered plants, four reusable stackable plant templates, 16-64 paged output slots, a former-512-work 1x baseline adjustable to 32x or overclocked 64x, fair bounded settlements, mature crop loot sampling, generic crops/flowers/saplings, Fortune III, JEI recipes, and public Crop Registry support for Mystical Agriculture and Mystical Agradditions.
- Added the Blazegold-framed Bio Factory with reusable animal/bee specimens, food and culture inputs, independent Life/Time/product fluids, adjustable 1-32x or 64x Overclock/Creative speed, auto I/O, 8-32 paged item outputs, data and loaded Productive Bees JEI recipes, reduced cached client-only entity display, and Productivity Upgrade support.
- Added the Life Breeder with standard-animal automatic feeding and mating, direct 1-32x baby/cooldown advancement, instant Overclock/Creative settlement, three operating modes, eight collected-product outputs, area/redstone/auto-I/O support, and bounded processing budgets.
- Added the 3×3×2 Life Synthesis Vat with nine media inputs, three fluid tanks, generation-invalidated recipe caching, batched culture settlements, Time Fluid doubling boost, bounded pending queue, and direct-neighbor distillation priority.
- Added the Factory Packer and portable UUID packages with asynchronous compressed storage, bounded transactional relocation of populated block entities/entities/scheduled ticks, cached structure previews, horizontal rotation, internal-link remapping, AE2 move strategies, rollback, and restart recovery.
- Factory Package rotation now remaps AE2 cable-bus parts and facades by side and rotates public AE2 orientation and Pattern Provider push-direction state.
- Factory Packer cutting now removes captured entities before supporting blocks, and package rotation transforms public `AreaAffectingBE` radius and offset data.
- Factory Packer permission probes now run after entity detachment, preventing simulated break events from destructively removing Logistics Networks nodes before capture.
- Factory Packer base X/Y/Z radius now defaults to 10, running source topology receives up to three bounded recaptures, and fully selected Mekanism fission reactors are safely stopped before authoritative capture while partial selections are rejected with their full bounds.
- Refined the Bio Factory GUI into a compact aligned layout with a specimen-backed four-slot input column, an always-visible production icon with JEI time tooltip, and three reusable-or-consumed material inputs. Expanded built-in production to vanilla bees, Mooshroom milk, Snow Golems, all wool colors, all Froglights, balanced Goat Horns, Suspicious Stew, Cat gifts, and Panda slime, and added native horizontal connected models.
- Replaced the Advanced Potion Brewer's directional fuel setting with a binary external Blaze Powder input toggle while preserving the configurable AE2 pattern-provider guard.
- Added AE2 Crystal Science file `8112039`, AE2 Lightning Tech, and Data Energistics to the local runtime test environment.
- Fixed configured-area execution for the Extended Block Breaker, Block Swapper, Fluid Collector, Fluid Placer, and Sensor; added bounded existing-drop collection and capacity-triggered ME Interface bypass to the Advanced Item Collector.
- Added the Entity Suppressor's six target modes to Range Blocker Containment and a public-event Silence mode with bounded active-loop cleanup; Demagnetization and Silence default to 1 FE/tick.

### v0.5.4

- Added the Eclipse Alloy Wrench crafting recipe.
- Added the Gel Generator Fortune Upgrade.
- Added the Entity Suppressor with entity update, spawn, entity-render, block-entity-render, and particle suppression modes plus six entity target modes.
- Added the Range Blocker with Containment and Demagnetization modes.
- Added the Advanced Item Collector with eight standard slots, pre-spawn collection, oversized Sophisticated Storage handling, and direct AE2/ExtendedAE interface insertion.
- Added direct and FTB Ultimine bulk Upgrade Card insertion.
- Added reusable two-corner Eclipse Alloy Wrench area selection with JDT-style preview and live dimensions.
- Added Jade display for installed standard and dedicated upgrades.
- Registered the Eclipse Alloy Wrench through conventional wrench tags for native rotation and dismantling support.
- Added sided Mekanism capability interaction for Item Senders and Receivers.
- Expanded absolute-direction Auto I/O to Disabled, Input/Output, Input, and Output states while skipping unsupported routes.
- Increased Auto I/O and Sender/Receiver transfer batches, including Overclock and Creative behavior.
- Renamed the Fluid Placer automation family to Fluid Sender.
- Restricted Advanced Item Collector upgrade slots to Range and Filter Upgrades.
- Batched machine area previews to reduce client rendering cost.
- Updated FTB Ultimine compatibility for Eclipse Alloy Wrench range adjustment.

### v0.5.3

- Replaced draggable upgrade popups with fixed embedded panels. Four-slot machines use a right-side 1x4 panel; eight-slot machines use left and right 1x4 panels. `GuiUpgradeLayoutConfig` and `assets/jdte/gui_layout.json` centralize layout data and upgrade tooltips.
- Added absolute-direction auto input/output state, networking, client caching, and server transfer helpers.
- Added the Loot Fabricator with reusable spawn egg templates, parallel processing, paged output, Capacity and Looting upgrades, Boss multipliers, and Draconic Evolution compatibility.
- Reworked Bio Crusher loot capture, FakePlayer attribution, spawner integration, adjusted XP handling, paged Extended output, and optional Chaos Guardian support.
- Added dynamic spawn egg infusion, dedicated Wither/Dragon/Elder Guardian recipes, stable JEI IDs, and fluid-container filling.
- Added the Advanced Potion Brewer with ordered six-step chains, server-authoritative recipe locking, restricted automation, and JEI chain display.
- Added the Eclipse Alloy Wrench, NBT-preserving pickup, optional FTB Ultimine integration, and scroll-wheel range adjustment.
- Changed Life Apples to uncapped permanent health, armor, and armor-toughness progression stored in player attachments.
- Added JEI categories and progress-arrow navigation for the Gel Generator, Infusion Machine, Potion Brewer, and Loot Fabricator.
- Fixed filter pagination, Extended Dropper/Clicker initialization, Extended Sensor GUI startup, fluid-container interaction, and Life Extractor drops/XP.
- Balanced Time Accelerator fluid cost against the JDT Time Wand and added a runtime multiplier command.

### v0.5.2

- Fixed the Extended Dropper GUI crash by restoring nine machine slots and migrating old one-slot handlers.
- Registered item capabilities for JDTE machines so external transport systems can insert and extract items.
- Fixed Extended Sensor screen registration and compatibility with JDT 1.5.7, restored nine filter slots, and corrected dynamic filter indices and page controls.
- Added Gel Generator slot tooltips and refined filter pagination visuals.

### v0.5.1

- Corrected GuideME bilingual page layout and added Life Extractor and Infusion Machine pages.
- Fixed missing Life Fluid block assets, an invalid Glue Activator recipe symbol, and duplicate GuideME item IDs.
- Standardized fluid bar placement, added filter pagination and network synchronization, and fixed empty whitelist behavior.

### v0.5.0

- Fixed global filter-slot state leakage and missing rotation transforms for 12 machines.
- Added vanilla slot borders to upgrade/filter popups and English GuideME translations.

### v0.4.0

- Added Advanced and Extended Bio Crushers, Boss Essences, Looting and Sharpness upgrades, spawner interception, configuration support, Life Extractors, and Infusion Machines.

### v0.3.0

- Detailed changes were not recorded.

### v0.2.0

- Expanded the upgrade set, added all three Time Accelerator tiers and six automation families, introduced draggable upgrade/filter popups, dynamic filter slots, and synchronized documentation.

### v0.1.0

- Initial upgrade system, Basic and Advanced Time Accelerators, eight extended JDT T2 machines, and initial GuideME pages.

## Configuration

JDTE uses NeoForge `ModConfigSpec` with COMMON settings. The config is available through Mods > Config and takes effect after restart where required.

Config class: `src/main/java/com/jdte/setup/JDTEConfig.java`

| Category | Path | Purpose |
|----------|------|---------|
| Upgrade system | `jdte.upgrades` | Filter slots, energy multipliers, tick speed, and area limits |
| Time Accelerator | `jdte.timeAccelerator` | Fluid capacity, tier multipliers, energy/fluid costs, and shared scheduler execution, scan, queue, batch, refresh, and AE2 controls |
| Bio Crusher | `jdte.bioCrusher` | Fluid, energy, damage, range, output scaling, and integrations |
| Life Extractor | `jdte.lifeExtractor` | Life Fluid capacity, health conversion, and batch size |
| Loot Fabricator | `jdte.lootFabricator` | Processing costs, Boss multipliers, Looting copies, and compatibility loot |
| Sender/Receiver | `jdte.senderReceiver` | Storage, transfer rates, delays, and energy |
| Advanced Item Collector | `jdte.advancedItemCollector` | Pre-break oversized-container protection, capacity-triggered AE2 ME transfer, and bounded existing-drop scan interval/limit |
| Advanced Energy Transmitter | `jdte.advancedEnergyTransmitter` | FE capacity, transmit delay, cache refresh and scan budgets, attempted targets, per-target throughput, loop exclusion, and particle defaults/budget |
| Entity Suppressor | `jdte.entitySuppressor` | Energy use, named/tamed/Boss protection, and optional removal of existing blocked entities |
| Range Blocker | `jdte.rangeBlocker` | Three mode energy costs, six containment targets, sound suppression, entity safety, projectile/explosion boundaries, and optional Mekanism compatibility |
| Repair Talisman | `jdte.repairTalisman` | Repair amount per cycle, cycle interval, and the FE cost per durability point drawn from inventory energy items |
| AE Output | `jdte.aeOutput` | Tick interval between AE return flushes for machines with the AE Output Upgrade |
| Crystal Incubator | `jdte.crystalIncubator` | FE/Time Fluid capacity and cost, 512x/1024x rates, cache scanning, bounded growth/harvest batches, and Dyna growth attempts |
| Greenhouse | `jdte.greenhouse` | FE/Time Fluid capacity, 1-32x/64x speed, 10 FE harvest cost, 100x fluid divisor, settlement interval, generic/Mystical costs, and batch cap |
| Bio Factory | `jdte.bioFactory` | FE/fluid capacity, cycle timing, settlement interval, default/1-32x/64x Time Fluid speed, Life Fluid yield, and culture-fluid cost |
| Life Breeder | `jdte.lifeBreeder` | FE/Life Fluid capacity and costs, biological-tick conversion, fluid multiplier, breeding cooldown basis, processing interval, entity/pair/growth/drop budgets, population guard, and 1-32x speed |
| Life Synthesis Vat | `jdte.lifeSynthesisVat` | FE/fluid capacity, base culture work rate, default/1-32x/64x speed, settlement interval, Time Fluid cost per boosted batch, pending queue cap, and batch budget |
| Factory Packer | `jdte.factoryPacker` | Base radius, FE block/entity costs, batch budget, source recapture retries, chat notifications, axis/volume/entity/preview limits, migration toggles, link remapping, mod move strategies, and compressed/uncompressed package limits |
| Advanced Potion Brewer | `jdte.advancedPotionBrewer` | Optional rejection of adjacent AE2 crafting providers for Blaze Powder automation, and the Energy Brewing Upgrade FE cost per blaze-powder-equivalent charge |
| Gel Generator | `jdte.gelGenerator` | Slots, capacity, conversion, and fuel use |
| Generator upgrade | `jdte.generatorUpgrade` | Energy multiplier and fluid consumption |
| Upgrade items | `jdte.upgradeItems` | Limits and damage values |

Config translations use `config.jdte.<category>.<key>` in `en_us.json` and `zh_cn.json`.

Factory Packer's temporary detailed server diagnostics are gated by the JVM property `-Djdte.factoryPackerDebug=true`. They are disabled by default and log phase transitions, source mismatches, recapture package IDs, and operation results with the `[FactoryPacker/Debug]` prefix.
