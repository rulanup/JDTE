# Changelog

### English

#### v1.0.0.0 (Current) — 2026-12-21

[Upgrade notes and gameplay changes](docs/releases/1.0.0.0.md#english)

- Back up saves and recover installed upgrades before updating. Removed the Extended Energy Transmitter without automatic conversion. The Advanced Energy Transmitter uses Starprism Ingots.
- Added in-world Dusktide Goo recipes for Creative Upgrades (1% from an Extended Advanced Time Accelerator) and Creative Energy Cells (0.1% from an Advanced Energy Transmitter). Misses consume the input.
- Consolidated help in the Engineering Journal. Fixed lookup focus, combined the shortcut hint, removed inventory badges and used the journal as the creative tab icon.
- Connected trample-proof soils share adjacent inventories, harvest and replant. The four tiers advance ordinary crops by 2/4/8/16 stages per soil random tick.
- Added typed goo network ports, a bound terminal, clone labor and memory chips. JDTE ships five solar panel tiers. Large Greenhouses accept 12 plant templates.
- Matched upgrade hints to machine support, corrected pickaxe tags and updated client rendering and JEI scroll grids.
- Fixed lightning buildup in chunks without entity ticks (#40), Bio Extractor product delivery and empty rolls (#48), and saving and syncing more than three Ultimate Essence Conversion patterns (#51).

- Redrew the Greenhouse and Bio Factory in the Large Greenhouse and Life Synthesis Vat styles as JDT-style machines: a kerb with a dark band and light stripe, corner piers, bevelled posts and a framed roof plate, with glazing bars and joints that line up across connected blocks. The Bio Factory specimen now faces the block's front, and the block always takes a horizontal facing when placed.

- Rebuilt the Nether Gel Foundry and End Phase Orrery. Separated farm beds from structural supports, cleared stairs and vault approaches, and replaced the coarse dirt fallback with empty nursery racks.

- Furnished the ruins with a pump hall, laboratories and Pattern Goo finishes. Added permanent lighting, suppressed regular natural monster spawns inside the structure and tuned placement toward 5,000 blocks between neighboring sites.

- Added dimension-themed Gel Engineering Ruins with manual Pattern/Glow Goo experiments, Phase Blocks, Tide Gates, weighted mother rock specimens, randomized soils and ordinary/hidden chests. Each hidden chest rolls one exclusive 5% Creative Upgrade / 1% Creative Energy Cell / 94% ordinary valuables bonus. Generation is split by chunk and adds no persistent structure controller.

- Mineral and Pattern Goos have animated active skins and distinct dormant skins. Raw clusters use JDT's item presentation and crystal facets through the growth stages.
- Terrain Goo replaces the actual biome in its chunk and probabilistically converts the surface. Life Goo converts nearby mobs using Life Fluid. Pattern Goo coats existing blocks in place. Parasitic Goo accelerates up to 32 connected machines within four blocks of its first host.
- Machine recipes now use the four mineral ingots according to their function. The Crystal Incubator, Greenhouse and Life Breeder are available before the extended machine tier.

#### v0.6.6.0 — 2026-12-07

- Added the Player Clone and Clone Module: deploy a clone, swap bodies with it, move items between both inventories (including Curios accessories), trigger single actions or record up to five minutes of input and replay it once or in a loop. The clone acts through a full server-side player, and half of the damage it takes is shared with its owner through the `jdte:clone_link` damage type.
- Added the Creative Energy Cell, and machine screens now fill or drain a tank when clicked with a carried fluid container.
- Production machines share one screen layout with ghosted locked tiers and a collect button; the large greenhouse, life synthesis vat and large mineral extractor are redrawn in Blockbench with running animations.
- All 3x3x2 multiblocks share one hardened framework: breaking any cell drops one item with the saved data, parts resist pistons and movers, and orphaned parts clean themselves up.
- Updated JDTE and the matching optional JDTE-AE addon to 0.6.6.0.

Full details: [0.6.6.0 release notes](docs/releases/0.6.6.0.md).

#### v0.6.5.9 — 2026-12-05

- Fixed the Sunwell incompatibility: both mods used to `@Redirect` the same `Level#playLocalSound` invoke inside `LightningBolt#tick`, so whichever lost the redirector race threw a critical mixin injection failure at class load. The Charged Lightning Rod's sound gate now lives in a new client mixin at `ClientLevel#playLocalSound` entry instead, which cannot collide with a call-site redirect.
- Updated JDTE and the matching optional JDTE-AE addon to 0.6.5.9.

Full details: [0.6.5.9 release notes](docs/releases/0.6.5.9.md).

#### v0.6.5.8 — 2026-11-28

- Fixed the Fluid Mixer's catalyst slot: the visible slot frame and the real menu slot were 30 px / 26 px apart, so clicking the frame inserted nothing. The slot now uses the same top-section origin the screen draws with.
- Updated JDTE and the matching optional JDTE-AE addon to 0.6.5.8.

Full details: [0.6.5.8 release notes](docs/releases/0.6.5.8.md).

#### v0.6.5.7 — 2026-11-25

- Fixed the Advanced Item Collector ignoring the AE Output Upgrade: each collected stack is now offered to the upgrade's bound network first (whole-stack, atomic), falling back to the facing container and the existing ME direct-insertion path.
- Updated the collector's GuideME and Patchouli pages to list the AE Output upgrades and describe the insertion order.
- Added a CI compile gate for every push and pull request, and automatic CurseForge publishing on tags where the JDTE-AE addon is an additional file of the release.
- Updated JDTE and the matching optional JDTE-AE addon to 0.6.5.7.

Full details: [0.6.5.7 release notes](docs/releases/0.6.5.7.md).

#### v0.6.5.6 — 2026-11-23

- Brought the tiered solar panels back from JDTE-MoreContent and added JUnit plus NeoForge GameTest coverage to the release pipeline.
- Updated JDTE and the matching optional JDTE-AE addon to 0.6.5.6.

Full details: [0.6.5.6 release notes](docs/releases/0.6.5.6.md).

#### v0.6.5.5

- Fixed the Large Pocket Generator stalling when powered by a Large Fuel Canister filled with high-tier JDT fuels; the burn counter no longer rounds to zero and total FE per operation is unchanged.
- Updated JDTE and the matching optional JDTE-AE addon to 0.6.5.5.

Full details: [0.6.5.5 release notes](docs/releases/0.6.5.5.md).

#### v0.6.5.4

- Made Curios API an optional dependency rather than an undeclared hard requirement, resolving startup crashes when Curios is absent while preserving full Curios functionality when installed.
- Decoupled `BigFluidTankItem` from `ICurioItem` and dynamically register Curios behaviors at runtime when Curios is available.
- Isolated Curios API invocations for large portable container menus in `LargePortableContainerCuriosIntegration` with ModList guards to prevent class verification failure.
- Updated JDTE and the matching optional JDTE-AE addon to 0.6.5.4.

Full details: [0.6.5.4 release notes](docs/releases/0.6.5.4.md).

#### v0.6.5.3 — 2026-10-27

- Added Ultimate Essence Conversion Upgrade (`jdte:ultimate_essence_conversion_upgrade`): supports binding up to 2,147,483,647 Crafting Patterns, crafted via smithing table preserving bound patterns, and mutually exclusive with normal/advanced essence conversion cards.
- Enhanced Greenhouse essence pattern rotation handling and added tooltip folding indicator when patterns exceed tooltip limits.
- Updated JDTE and the matching optional JDTE-AE addon to 0.6.5.3.

Full details: [0.6.5.3 release notes](docs/releases/0.6.5.3.md).

#### v0.6.5.2 — 2026-10-27

- Clarified Mineral Extractor resource rules after [#24](https://github.com/rulanup/JDTE/issues/24): base 1x production uses FE only, fortune fluid optionally increases yield, and acceleration fluid pays only for extra accelerated batches. Added explicit GUI/JEI tooltips, config help, bilingual GuideME/Patchouli guidance and regression coverage.
- Updated JDTE and the matching optional JDTE-AE addon to 0.6.5.2.

Full details: [0.6.5.2 release notes](docs/releases/0.6.5.2.md).

#### v0.6.5.1 — 2026-10-21

- Fixed Fluid Mixer batches consuming inputs and FE without producing fluid: internal output storage now accepts generated fluids, and both normal and accelerated mixing commit the complete output before consuming resources. Added the missing dedicated Auto I/O and AE fluid output route; external fills remain limited to the two input tanks.
- Fixed the world-login mineral survey crash with Eternal Starlight 0.9.1 ([#22](https://github.com/rulanup/JDTE/issues/22)). Optional world-generation metadata now uses the server's live registry context, preserving named references instead of recursively expanding structure template pools. Missing registry context and excessive inline holder traversal are rejected before stack exhaustion. Non-ore features no longer serialize placement modifiers; unsupported metadata preserves other ore estimates.
- Updated JDTE and the matching optional JDTE-AE addon to 0.6.5.1.

Full details: [0.6.5.1 release notes](docs/releases/0.6.5.1.md).

#### v0.6.5.0 — 2026-10-21

- Fixed Advanced Machine Settings Copier upgrade loss by reusing matching installed cards, withdrawing only missing cards from inventory and both storage tiers, and returning surplus cards to the player. Equipped advanced storage cases are supported.
- Fixed common JDT fluid bar overflow when copied upgrades reduce tank capacity.
- Convert buffered greenhouse output before every AE export; retain incomplete conversion ingredients.
- Added Crafting Patterns with a server-validated 3×3 ghost recipe editor and anvil binding. Normal Essence Conversion Upgrades hold one pattern; Advanced Essence Conversion Upgrades hold three and share the original installation limit. Added recipes, persistent/synced components, crafting remainders, capacity checks, Jade status, tooltips and bilingual guides.
- Recipes sharing ingredients rotate by craft count and persist their position with the machine.
- Updated JDTE and the matching optional JDTE-AE addon to 0.6.5.0.

Full details: [0.6.5.0 release notes](docs/releases/0.6.5.0.md).

#### v0.6.4.6 — 2026-10-17

- Installed the supplied Ultimate Time Wand texture (`jdte:ultimate_time_wand`) and pointed its handheld item model to the JDTE texture.
- Added the previous JDT wand texture and item model to the optional legacy pack, preserving all existing pack entries.
- Updated JDTE and the matching optional JDTE-AE addon to 0.6.4.6.

Full details: [0.6.4.6 release notes](docs/releases/0.6.4.6.md).

#### v0.6.4.5 — 2026-10-17

- Installed 14 supplied item textures and updated models that previously used JDT or vanilla icons.
- Updated container fill-state and enabled-generator models to use the supplied icons in every state.
- Extended the optional legacy resource pack with displaced textures, embedded JDT textures, and previous state models; preserved the pack's earlier contents and non-overwriting export behavior.
- Updated JDTE and the matching optional JDTE-AE addon to 0.6.4.5.

Full details: [0.6.4.5 release notes](docs/releases/0.6.4.5.md).

#### v0.6.4.3 — 2026-10-14

- Added the Charged Lightning Rod with 10,000 FE strikes, thunderstorm gating, a dedicated Thunderstorm Upgrade, and full vanilla lightning tagged for AE2LT recognition.
- Added machine-specific Overclock (40,000 FE/strike, up to 5 strikes/tick) and Ultimate Overclock (100,000 FE/strike, up to 50 strikes/tick) rates, with independent synced lightning rendering and sound controls.
- Registered FE input and a 10,000,000 FE base buffer; retained per-strike charging, persistent settings, and a per-world-tick batch limit.

Full details: [0.6.4.3 release notes](docs/releases/0.6.4.3.md).

#### v0.6.4.2 — 2026-10-13

- Fixed world login failures with Infinity 2.7.3 when a runtime-only placement modifier reports an incompatible codec. Mineral analysis now skips unreadable placement metadata while preserving other count/height estimates, ore entries and disabled-feature checks. [#21](https://github.com/rulanup/JDTE/issues/21)

Full details: [0.6.4.2 release notes](docs/releases/0.6.4.2.md).

#### v0.6.4.1 — 2026-10-13

Texture and decoration release for Minecraft 1.21.1, NeoForge 21.1.216+, Just Dire Things 1.5.7+, and Java 21. Refreshes item textures, exports an optional legacy resource pack without enabling or overwriting it, and adds three decorative fumo blocks hidden by default behind `jdte.content.showFumoDolls`. Full details: [0.6.4.1 release notes](docs/releases/0.6.4.1.md).

#### v0.6.4.0 — 2026-10-12

Feature and maintenance release for Minecraft 1.21.1, NeoForge 21.1.216+, Just Dire Things 1.5.7+, and Java 21. Time Fluid mixing now uses water and a Time Fluid Catalyst; new mixing parallel upgrades provide up to 8 or 2,147,483,647 parallel operations. Fixed Ultimate Time Wand entity-upgrade smithing and AE pattern compatibility, and expanded Mineral Extractor output stacking to 6,400,000 under the Ultimate Capacity Upgrade. Full details: [0.6.4.0 release notes](docs/releases/0.6.4.0.md).

#### v0.6.3.3 — 2026-10-10

Feature and maintenance release expanding Bio Factory output product stacking to 6,400,000 under the Ultimate Capacity Upgrade and synchronizing Bio Factory Ultimate Overclock speed multipliers with the GUI, for Minecraft 1.21.1, NeoForge 21.1.216+, JDT 1.5.7+, and Java 21. Full details: [0.6.3.3 release notes](docs/releases/0.6.3.3.md).

- **Bio Factory Stacking Expanded to 6,400,000 (`jdte:bio_factory`)**: When equipped with the Ultimate Capacity Upgrade (`jdte:ultimate_capacity_upgrade`), the output slot stack limit for the Bio Factory is expanded from 64 to **6,400,000** items per slot with compact slot count rendering, preventing output stalls under high productivity and time acceleration.
- **Bio Factory Ultimate Overclock GUI & Multiplier Alignment**: Fixed an issue where the Bio Factory's displayed speed multiplier and selectable maximum in the GUI remained unchanged (1~64) when an Ultimate Overclock Upgrade was installed instead of locking to 640. Aligned `getMultiplier()`, `getMaxSelectableMultiplier()`, and `getSpeedMultiplier()` with Greenhouse behavior, locking the multiplier to 640 under Ultimate Overclock (and 64 under standard Overclock) and synchronizing directly to the screen's speed button.

#### v0.6.3.2 — 2026-10-07

Feature and throughput release introducing the Advanced AE Output Upgrade with extreme batch extraction and expanding Greenhouse single-slot product stacking to 6,400,000 under the Ultimate Capacity Upgrade, for Minecraft 1.21.1, NeoForge 21.1.216+, JDT 1.5.7+, and Java 21. Full details: [0.6.3.2 release notes](docs/releases/0.6.3.2.md).

- **Advanced AE Output Upgrade (`jdte:advanced_ae_output_upgrade`)**: High-tier ME export upgrade (limit 1, mutually exclusive with standard AE Output Upgrade). Binds to an AE2 Wireless Access Point to extract items and fluids directly to a linked ME network. Fluid extraction budget is expanded to `Integer.MAX_VALUE` (up from 64,000 mB). Performs up to 10 extraction passes per tick in server post-tick processing (1T 10 extractions), and interleaves flush operations between Ultimate Overclock machine execution cycles to clear buffers continuously and prevent throughput stalls under extreme speeds.
- **Greenhouse & Large Greenhouse Stacking Expanded to 6,400,000**: When equipped with the Ultimate Capacity Upgrade (`jdte:ultimate_capacity_upgrade`), the output slot stack limit for both the Greenhouse and Large Greenhouse is expanded from 64 to **6,400,000** items per slot, eliminating storage bottlenecks in massive-scale farming setups.

#### v0.6.3.1 — 2026-10-07

Performance and maintenance release optimizing JDTE machines for 32768X wand acceleration, resolving Crystal Incubator time acceleration, and adding Jade fluid capacity warnings for the Greenhouse and Large Greenhouse, for Minecraft 1.21.1, NeoForge 21.1.216+, JDT 1.5.7+, and Java 21. Full details: [0.6.3.1 release notes](docs/releases/0.6.3.1.md).

- **Native 32768X & Extreme Wand Acceleration Optimization**: Implemented and refined `CoalescedAcceleratedMachine` across all JDTE production and processing machines (Bio Crushers, Bio Extractors, Bio Factory, Fluid Mixer, Gel Generator, Infusion Machines, Life Breeder, Life Extractor, Loot Fabricator, Advanced Potion Brewer, and Crystal Incubator). Batches acceleration cycles, verifies resources, checks output space, and eliminates tick lag and stutter under 32768X wand speed; machines with Ultimate Overclock Upgrade smoothly receive 1-tick / 10-iteration acceleration benefits.
- **Crystal Incubator Time Acceleration Fix**: Resolved an issue where the Crystal Incubator could not be accelerated by Time Accelerators or Time Wands due to `TimeAcceleratorMachine` anti-nesting checks. The marker is now isolated to real time accelerators, and the incubator implements `CoalescedAcceleratedMachine` with up to 64 cycles/tick batch growth and harvest and 10x growth acceleration under Ultimate Overclock.
- **Greenhouse & Large Greenhouse Jade Fluid Warning**: Displays an in-game Jade HUD warning when an Ultimate Overclock Upgrade is installed without sufficient capacity upgrades, alerting players that Time Fluid capacity is too low to sustain accelerated operation.

#### v0.6.3.0 — 2026-10-06

Feature and maintenance release introducing Mineral Extractor JEI integration and network synchronization, modded ore world-generation recognition improvements, Ultimate Overclock Upgrade, Ultimate Capacity Upgrade, 32768X wand acceleration, and full GuideME and Patchouli in-game documentation, for Minecraft 1.21.1, NeoForge 21.1.216+, JDT 1.5.7+, and Java 21. Full details: [0.6.3.0 release notes](docs/releases/0.6.3.0.md).

- **Mineral Extractor JEI Integration & Network Sync (`jdte:mineral_extractor`)**: Added a dedicated JEI recipe category for the Mineral Extractor and Large Mineral Extractor, displaying surveyed biomes, extractable ores, base chances, and smelting outputs. Server-side biome ore survey index is automatically synchronized to clients on connect and `/reload` via network packets to ensure accurate JEI viewing in multiplayer.
- **Modded Ore Feature Detection & Compatibility**: Overhauled world-generation feature analysis to recognize modded ores including Mekanism (`ResizableOreFeatureConfig`), BiomeModifiers, and dynamic Codec fallbacks, ensuring all modded ore veins are reliably indexed and extractable.
- **Ultimate Overclock Upgrade (`jdte:ultimate_overclock_upgrade`)**: High-tier overclock upgrade (limit 1). Locks machine delay to 1 tick and executes 10 times per tick at 50x power consumption. Can also be applied to the Ultimate Time Wand via crafting or smithing to boost maximum acceleration up to 32768X.
- **Ultimate Capacity Upgrade (`jdte:ultimate_capacity_upgrade`)**: High-tier capacity upgrade (limit 1). Provides a 50x capacity upgrade multiplier, massively scaling machine FE capacity, fluid capacity, and maximizing output inventory space.
- **GuideME & Patchouli In-Game Documentation**: Added comprehensive documentation in both English and Simplified Chinese across GuideME and Patchouli guide books for the new upgrades and Ultimate Time Wand acceleration modes.

#### v0.6.2.0 — 2026-10-03

Feature and maintenance release introducing Bio Extractor machines, Fluid Mixer GUI redesign and documentation, Advanced Upgrade Storage multi-item pagination, and dependency decoupling fixes, for Minecraft 1.21.1, NeoForge 21.1.216+, JDT 1.5.7+, and Java 21. Full details: [0.6.2.0 release notes](docs/releases/0.6.2.0.md).

- **Bio Extractors (`jdte:advanced_bio_extractor`, `jdte:extended_bio_extractor`)**: Machines that consume FE to automatically extract drops and fluids from living entities within range (e.g., cow milking into internal tanks, sheep shearing retaining fleece dye colors, chicken eggs, squid ink), featuring entity cooldown tracking, ghost filter support, and overclock/underclock speed scaling.
- **Fluid Mixer UI & Recipe Overhaul (`jdte:fluid_mixer`)**: Completely redesigned machine screen with streamlined central progress arrow (`mixer_arrow.png`), top-centered catalyst slot at `(94, 14)`, clear tooltips for Input Tank A/B and Output Tank, updated JEI recipe viewer alignment, and full Patchouli and GuideME documentation entries.
- **Advanced Upgrade Storage Pagination**: Added interactive footer pager controls `[ < ]  X / Y  [ > ]` to the docked side-panel when carrying multiple Advanced Upgrade Storages across inventory and Curios slots, enabling quick switching between cases; Shift-clicking from machine slots cascades into subsequent storages when the current one is full.
- **Ultimate Time Wand DYNA Decoupling Fix**: Fixed an issue where the Ultimate Time Wand failed to function properly when JustDynaThings was not installed.

#### v0.6.1.0 — 2026-10-01

Feature release introducing the Advanced Upgrade Storage with interactive machine panel docking, Entity Acceleration Upgrade for the Ultimate Time Wand, and Advanced and Extended Entity Accelerators, for Minecraft 1.21.1, NeoForge 21.1.216+, JDT 1.5.7+, and Java 21. Full details: [0.6.1.0 release notes](docs/releases/0.6.1.0.md).

- **Advanced Upgrade Storage (`jdte:advanced_upgrade_storage`)**: Enhanced 36-slot (6×6) upgrade case for JDT and JDTE upgrade cards with 64-stacking, Curios slot support (`curios:curio`), and anti-nesting protection. While carried in player inventory or equipped in Curios, opening any JDT/JDTE machine menu automatically docks an interactive 6×6 upgrade panel, allowing direct 1-click and Shift-click transfers between storage and machine upgrade slots.
- **Entity Accelerators (`jdte:advanced_entity_accelerator`, `jdte:extended_entity_accelerator`)**: Advanced and Extended machines consuming Time Fluid and FE to accelerate living entities (`LivingEntity`) within their configured area. Automatically suspends entity AI pathfinding, navigation, and mob pushing collisions during accelerated extra ticks to enable smooth biological ticking without erratic movement. Features ghost spawn egg filtering and automatic player exclusion.
- **Entity Acceleration Upgrade (`jdte:entity_acceleration_upgrade`)**: Dedicated smithing/crafting upgrade for the Ultimate Time Wand, enabling direct right-click entity acceleration with AI suppression.

#### v0.6.0.3 — 2026-09-30

Feature release introducing the Upgrade Storage and Energy Overload Upgrade, along with greenhouse crop scaling improvements, for Minecraft 1.21.1, NeoForge 21.1.216+, JDT 1.5.7+, and Java 21. Full details: [0.6.0.3 release notes](docs/releases/0.6.0.3.md).

- **Upgrade Storage (`jdte:upgrade_storage`)**: Dedicated 20-slot (5×4) portable storage case exclusively for JDT and JDTE upgrade cards. Allows upgrades to stack up to 64 per slot, with custom GUI, anti-nesting protection, smart quick-move, and full item capability support.
- **Energy Overload Upgrade (`jdte:energy_overload_upgrade`)**: Dedicated upgrade for Advanced and Extended Energy Transmitters (limit 1) that lifts the per-tick transfer cap and ME extraction budget, enabling unlimited batch energy distribution.
- **Greenhouse crop growth uniformity**: Fixed inconsistent growth scaling between vanilla crops and Mystical Agriculture crops under speed and upgrade acceleration.

#### v0.6.0.2-fix1 — 2026-09-27

Hotfix release addressing Extended Experience Holder UI display issues for Minecraft 1.21.1, NeoForge 21.1.216+, JDT 1.5.7+, and Java 21. Full details: [0.6.0.2-fix1 release notes](docs/releases/0.6.0.2-fix1.md).

- **Extended Experience Holder**: Removed the redundant `FilterableBE` interface and unused filter data from `ExtendedExperienceHolderBE`. Fixed UI overlap between allowlist/NBT buttons and the owner-only / target level buttons, and eliminated unneeded filter slots that clashed with the experience progress bar.

#### v0.6.0.2 — 2026-09-27

Performance and stability optimization release for the 0.6.0 line, focused on Time Accelerators, for Minecraft 1.21.1, NeoForge 21.1.216+, JDT 1.5.7+, and Java 21. Full details: [0.6.0.2 release notes](docs/releases/0.6.0.2.md).

- **Time Accelerator performance**: `TimeAcceleratorBE` and `AdvancedTimeAcceleratorBE` now guard against submitting empty work when out of Time Fluid or FE power, eliminating all idle tick/chunk scans. Discovered machine targets are now cached in `MachineTargetCache` with periodic refresh (`timeAcceleratorMachineRefreshInterval`, default 20 ticks / 1 second) and instant invalidation on area resize, eliminating 95%+ of per-tick chunk and block entity iterations. Unfiltered accelerators pass blocks immediately in O(1) time without fake player lookups, and configured filters leverage a local `BlockState` decision cache.
- **Visual effect packet optimization & stability**: Particle overlay lifetimes in `TimeAcceleratorEffectEntity` are now managed locally on the client and renewed at intervals, removing per-tick server packet spam. Added `timeAcceleratorEffectsEnabled` config toggle to fully disable effect entities. Effect packet broadcasts are guarded against disconnect exceptions (`ReportedException: Sending packet`).

#### v0.6.0.1 — 2026-09-25

Naming and package-structure normalization release for the 0.6.0 line, for Minecraft 1.21.1, NeoForge 21.1.216+, JDT 1.5.7+, and Java 21. Full details: [0.6.0.1 release notes](docs/releases/0.6.0.1.md).

- **Naming conventions**: Unified the semantic suffixes of event-driven classes (`*Events` / `*Manager` / `*Helper` / `*Handler`), moved the runtime managers out of `common/blockentities` into a dedicated `common/manager` package, moved the JEI and Jade plugins under `client/`, aligned the `jdte-ae` addon on the uppercase `AE` abbreviation, unified screen lang keys under `jdte.screen.*`, renamed `fluidbar.png` to `fluid_bar.png`, fixed a Chinese character and a redundant "Entity" suffix in `en_us.json`, added the missing `entity.jdte.time_accelerator_effect` translation, and refreshed the mod description. Registry IDs and config field names are unchanged, so worlds, datapacks, and player configs stay fully compatible. The full conventions are codified in AGENTS.md.

#### v0.6.0-fix1 — 2026-09-25

Hotfix release for the 0.6.0 line, for Minecraft 1.21.1, NeoForge 21.1.216+, JDT 1.5.7+, and Java 21. Full details: [0.6.0-fix1 release notes](docs/releases/0.6.0-fix1.md).

- **Greenhouse JEI performance**: The Botany Pots crop enumeration is cached per RecipeManager and invalidated on recipe sync, `/reload`, client level unload, and server stop, so JEI rebuilds no longer re-resolve every Botany Pots crop on each world join or `/reload`. The custom-crop soil fallback memoizes every registered item each Soil accepts once per Soil, keeping the original first-match results while removing repeated registry-wide scans.
- **Fixed — Draconic Stabilized Spawner**: The `StabilizedSpawnerLogic` accessor now declares the exact `TileStabilizedSpawner` field type so the mixin applies; the previous `Object` descriptor matched no candidate, failed mixin application, and crashed on spawner placement. `SpawnerMixin$DraconicSpawnerMixin` is registered in `mixins.jdte.json`, reflection failures fall back to the default spawn count, and a contract test covers the metadata.
- **Easter egg artwork**: The hidden `2i` slot texture swap now ships the full 512x512 artwork rendered through `EasterEggMipmapTexture` (CPU mip chain 512→16 with trilinear filtering), replacing the 0.6.0 placeholder texture.

#### v0.6.0 — 2026-09-25

Formal release of the 0.6.0 feature set for Minecraft 1.21.1, NeoForge 21.1.216+, JDT 1.5.7+, and Java 21. Full details: [0.6.0 release notes](docs/releases/0.6.0.md).

- **AE2 full-grid acceleration**: Published the matching `jdte-ae` addon for complete Grid lifecycle acceleration, including Molecular Assemblers and compatible lifecycle-driven devices.
- **Hidden easter egg**: Typing exactly `2i` in the chat box (intercepted client-side, never sent) toggles a client-only texture swap that fills every JDTE machine slot interior with a dedicated 512x512 artwork rendered through `EasterEggMipmapTexture` (CPU mip chain 512→16 with trilinear filtering, so the image stays smooth instead of aliased at slot scale); slot borders keep their vanilla look. Sending `2i` again restores the normal slots. Purely visual, per-client, and scoped to menus of JDTE machine block entities; player inventory squares and inactive filter slots keep their vanilla look.
- **Bio Factory reliability**: Completed outputs are persisted transactionally until item and fluid capacity are available, preventing duplicated costs or lost results across blocked output and restart cases.
- **Machine compatibility**: Added Advanced Gel Generator to Extended Gel Generator conversion support.
- **Loot Fabricator stability**: Temporary loot entities are explicitly discarded after each roll, preventing accumulation during continuous or accelerated production.
- **Ultimate Portal Gun usability**: Replaced cyclic dimension switching with a dedicated paginated selector showing eight sorted dimensions per page while preserving unsaved coordinate and name input.
- **Documentation**: Updated current-version metadata and bilingual in-game guide references to 0.6.0; prerelease notes remain available as historical records.

#### v0.6.0-pre6 — 2026-09-09

Stability and automation prerelease for Minecraft 1.21.1, NeoForge 21.1.216+, JDT 1.5.7+, and Java 21. Full English details, before/after examples, and upgrade guidance: [pre6 release notes](docs/releases/0.6.0-pre6.md).

- **Fixed — AE acceleration and true multipliers**: Molecular Assemblers without a vanilla block-entity ticker are now recognized. Nominal `X` includes the native tick, so continuous accelerators request exactly `X - 1` additional cycles instead of multiplying the request by the configured duration. Full Grid work no longer becomes a fake 1024x behind the ordinary 4096-execution budget, and insufficient FE or Time Fluid rejects the whole batch without execution or charge instead of partially reducing it.
- **New — JDTE-AE full-grid addon**: The independent `jdte-ae` Jar repeats complete AE2 Server Start, Level Start, Level End, and Server End lifecycles, allowing Molecular Assemblers, crafting CPUs, Pattern Providers, and lifecycle-compatible addon devices to advance together. Any covered online, fully booted node selects its entire Grid; multiple covered nodes on that Grid do not duplicate one accelerator's contribution. Nominal 1024x executes exactly 1023 additional Grid lifecycles per real tick and may substantially increase MSPT. Matching JDTE-AE and JDTE versions plus AE2 19.2.17+ are required on both client and server. ExtendedAE is included only on the development verification runtime and is not a published hard dependency.
- **Fixed — AE virtual tick identity**: JDTE-AE now assigns thread-local monotonic logical tick stamps across native and virtual lifecycle observations. Adjacent real frames can no longer reuse the same AE crafting-change stamp, while AE2's global tick counter remains untouched and the logical clock is cleared when the server stops.
- **Generator Upgrade — #13**: Moved the runtime helper out of the reserved Mixin package and made its methods callable by the transformed JDT generator. Installing the card no longer triggers `IllegalClassLoadError` on the next fuel burn. Double ordinary fuel consumption and triple energy output are preserved and exercised through a real `doBurn` regression.
- **Extended Energy Transmitter — #17/#20**: The machine's own position resolves directly to its energy storage. Removed and non-transmitter targets return no handler before reaching JDT 1.5.7's null-cache path, preventing first-tick placement crashes and stale-target failures.
- **Machine drops — #11**: Preserve native custom data instead of deleting the whole component: experience, speed, offsets, energy, fluids, filters, Auto I/O, and unknown NBT survive restoration. Strip known inventories, dedicated upgrades, and the Factory Packer package slot only where those contents are separately dropped, preventing duplicate items.
- **Potion Brewer automation — #12**: New machines enable fuel input by default, and slot 4 accepts all six sides plus unspecified-side access. Saved disabled settings remain effective. Disabling insertion keeps stored fuel visible; bulk powder does not spill into empty ingredient steps. An explicitly locked Strength potion step can still receive powder, and normal ingredient use remains available with fuel input disabled or an Energy Brewing Upgrade installed. Built-in Auto I/O now uses the same validation and adjacent AE2 Pattern Provider protection as external insertion.
- **Loot Fabricator memory — #19**: Reuse `FakePlayerFactory` instances using one stable, dedicated JDTE identity per server level instead of a random new player for each roll. The temporary main-hand weapon is cleared in `finally`; NeoForge owns cache cleanup on level unload. This bounds connection creation during continuous production without borrowing the machine owner's identity.
- **Loot Fabricator JEI — #16**: Build previews from live compiled server loot tables on login and `/reload`, including LootJS table edits, nested references, and removals. Empty tables no longer resurrect original JSON drops. Cache encoded tables only within one synchronization, handle nested count providers safely, and replace old visible JEI recipes while retaining stable IDs. Arbitrary callbacks/global loot modifiers are not fully representable in static previews; non-serializable tables can fall back to resource JSON.
- **Botany Pots performance — #15**: Expand `BasicCrop`'s declared soil ingredients and use the public soil lookup instead of scanning every registered item for each soil/crop pair. Unmatched ordinary crops stop without an exhaustive fallback. Custom crop implementations retain compatibility lookup. This removes the reported expensive path; the older general loading report #7 still requires a complete reproduction environment.
- **Time Multitool — #18**: Short attacks stay on the first block, with a configurable 250 ms delay before switching to additional targets. Mouse/key release, focus loss, screens, world changes, and hotbar changes reset the client gate. Configure `jdte.timeMultitool.continuousMiningHoldDelayMillis` in `config/jdte/time-accelerator-local.toml` (0-2000; 0 disables the delay). Explicit JDT area abilities remain active. Added vanilla Fortune/Silk Touch eligibility through the mining-loot item tag.
- **Ultimate Portal Gun — #10**: Manual destinations now cost 25 mB/block, capped at 25,000 mB in the same dimension, or 500 mB across dimensions, down from 1000 mB/block, a 500,000 mB cap, and 1,000,000 mB cross-dimension. The default 1000 B tank remains. Quick-added and previous destinations use JDT pricing; previous-location shots no longer inherit a selected manual slot's cost. Portal Fluid configuration wording is corrected.
- **Documentation**: Updated current-version metadata, both READMEs, KubeJS guides, developer references, in-game versions, extended machine coverage, and generated bilingual Patchouli pages. Historical release entries remain available.
- **Validation**: 556 tests across the main mod and JDTE-AE addon, zero failures/skips; document validation of 932 language keys, 61 blocks, and 40 guide pages; JAR and source-JAR builds. No end-to-end claim is made for a full reporter modpack, long-running badpackets testing, or physical client input. #14's supplied Torchmaster crash remains unconfirmed as a JDTE defect.

#### v0.6.0-pre5
- **Changed — Ultimate Time Wand tooltip**: The Ultimate Time Wand now matches Just Dyna Things' Advanced Time Wand tooltip with its description, mode indicator, standard FE line, and standard Time Fluid line. The active mode is highlighted in green while inactive modes remain gray.
- **Changed — Potion Brewer JEI**: JEI now expands public brewing-recipe ingredients directly and limits probing to potion-container inputs, avoiding unbounded item Cartesian scans while retaining supported custom brewing outputs.
- **Compatibility — Inventory Profiles Next**: Mineral Extractor containers now declare their dynamic filter slots to Inventory Profiles Next so external inventory sorting does not rearrange or manage those slots.
- **Validation**: Added regression coverage for the Advanced Time Wand-compatible tooltip layout, resource ordering, mode components, and language/source contracts.

#### v0.6.0-pre4
- **Changed — complete machine configuration copying**: The Advanced Machine Settings Copier now saves a versioned, exact-block-entity snapshot and transfers every supported user-adjustable setting between matching machine types. It continues to honor its area, offset, filter, and redstone toggles while always copying tick speed, internal direction, six-side auto-I/O masks, and machine upgrades.
- **Changed — JDT machine settings**: Clicker, Dropper, Block Breaker, Block Swapper, Sensor (including block-state filter properties), Item Collector, Experience Holder, Energy Transmitter, Inventory Holder, Player Accessor, and Paradox Machine settings now copy with the machine. Inventories, stored experience, saved world snapshots, and Block Swapper partner coordinates remain local to the target machine.
- **Changed — JDTE machine settings**: Copier support now includes adjustable multipliers, modes, switches, filters, recipe locks, and player bindings across Time Accelerators, Crystal Incubator, Greenhouses, Bio Factory, Life Breeder, Life Extractor, Mineral Extractors, Life Synthesis Vat, Bio Crusher, Entity Suppressor, Range Blocker, Time Freezers, Gel Generators, Advanced Potion Brewer, Advanced Energy Transmitter, and Extended Experience Holder.
- **Changed — all upgrade handlers**: Standard and dedicated upgrade slots now round-trip together, including Bio Crusher Looting/Sharpness slots and machine-specific standard handlers used by Bio Factory, Loot Fabricator, and Advanced Potion Brewer. Every copied card must be present in the player's inventory before a paste can proceed.
- **Safety and compatibility**: Malformed, unsupported, or cross-type snapshots are rejected before the target or player inventory changes. Existing copier data without the new snapshot remains usable for its legacy parent settings, upgrades, and auto-I/O data.
- **Performance — Bio Factory**: Batched output and tank updates now coalesce client synchronization to at most one block update per server tick, and recipe-cache hits no longer allocate a temporary input list.
- **Performance — Loot Fabricator**: Per-template Life/Time Fluid, FE, and process-time calculations are cached until inputs, upgrades, or tick speed change. Active output-slot discovery is memoized per game tick, fluid-capacity syncing follows the normal 20-tick cadence, and the temporary Looting weapon is rebuilt only when its enchantment level changes.
- **Performance — upgrades**: Upgrade-type counts are cached by handler content version, avoiding repeated per-slot scans in energy-cost, capacity, speed, and GUI calculations.
- **Changed — Bio Factory layout**: Container and screen slot, tank, button, and paging coordinates now come from the shared `gui_layout.json`, using the standard machine-grid alignment. The empty upgrade-slot tooltip reads the Looting limit from the handler constant instead of a hardcoded value.
- **Fixed — Ultimate Time Wand**: Its render entity now anchors at the target block's base height instead of half a block above it.
- **Documentation**: Updated the developer reference for cached upgrade counts and Bio Factory/Loot Fabricator behavior, and added the complete Advanced Machine Settings Copier design and implementation plan.
- **Validation**: Added broad machine-settings codec and copier regression coverage, including exact-type rejection, legacy-data compatibility, dedicated upgrade slots, corrupted-snapshot safety, and non-copying runtime state; added Ultimate Time Wand height persistence coverage.

#### v0.6.0-pre3
- **Fixed**: Advanced Machine Settings Copier now copies installed machine upgrades and requires one matching upgrade item from the player's inventory for every copied card. Pasting is rejected atomically when any required card is missing, so partial consumption cannot occur.
- **Fixed**: Time Accelerator scheduling now limits each submitted batch to the largest amount affordable with the accelerator's current FE and Time Fluid, preventing resource shortages from discarding otherwise affordable work.
- **Fixed**: AE Extraction smithing recipe serialization now reuses a stable singleton codec instance for consistent recipe decoding and networking.
- **Validation**: Added regression coverage for upgrade persistence, inventory costs, atomic rejection, accelerator affordability, and recipe serialization.

#### v0.6.0-pre2
- **New**: Added modpack content controls. `jdte.content.disabledBlocks` and `disabledRecipes` disable arbitrary block/recipe IDs while preserving registry entries for old saves; disabled machines are hidden, cannot be placed or opened, do not tick, and expose no automation capabilities. Time Accelerator and Time Freezer families also have direct enable switches. Greenhouse, Loot Fabricator, and Bio Factory can independently skip their dynamic JEI recipe generation without disabling data-pack/KubeJS recipes or the machines themselves.
- **Docs**: Added bilingual `KUBEJS.md` and `KUBEJS_EN.md` guides with complete content-control, Greenhouse, Bio Factory, and Loot Fabricator KubeJS examples and reload guidance.
- **New**: Added the Repair Talisman (`jdte:repair_talisman`), an Equivalent Exchange-style repair item that works from anywhere in the inventory (main inventory, armor slots, or offhand): every damaged tool, weapon, and armor piece is repaired 5 durability per item per cycle, with a cycle every 4 ticks by default (25 durability/second — much faster than the EE original). Repairs cost FE — 10,000 per durability point by default — drawn from charged energy items in the player's inventory; rate, interval, and cost are configurable under `jdte.repairTalisman` (cost 0 = free), and the talisman carries an enchant glint. Crafted from an Eclipse Alloy block and Time Crystal blocks.

- **New**: Added the Energy Brewing Upgrade (`jdte:energy_brewing_upgrade`), a dedicated Advanced Potion Brewer upgrade (limit 1). While installed, brewing fuel is paid with FE instead of Blaze Powder: each fuel charge consumes the configurable `energyPerBlazePowder` FE (default 5,000) and provides the same 20 brews as one Blaze Powder, the Blaze Powder slot is disabled, and no external Blaze Powder supply is needed. The Creative Upgrade waives the fee.

- **Fixed**: Item Receivers no longer pull items whose item type is blacklisted even when component-level comparison would miss the match — blacklist entries now deny by item type as a fallback, fixing data models from Deep Mob Learning machines (whose stored components drift as they collect data) being extracted despite being blacklisted.
- **Changed**: The AE Output Upgrade now installs into any JDT/JDTE machine (previously only machines with configured item or fluid output routes) and returns products on a fixed 5-tick cadence by default, configurable with the new `jdte.aeOutput.returnInterval` config. Returned items are written through real AE2 ME storage inserts, so terminals, buses, and crafting providers detect them immediately.
- **New**: Bio Crushers now work with Draconic Evolution Stabilized Spawners. A crusher placed directly above a stabilized spawner consumes each of its native spawn cycles (respecting the tier's player requirement and delay timing), converts the spawn into drops and XP fluid scaled by the tier's spawn count, and re-arms the spawner timer without entities spawning. Gated behind the optional Draconic Evolution dependency like the existing Chaos Guardian support.
#### v0.5.9

- **New**: Added the AE Crafting Read Upgrade (`jdte:ae_crafting_read_upgrade`). Bind it by placing the card in an AE2 Wireless Access Point's linking input, then install it in a standard or extended upgrade slot on a compatible machine. The machine runs automatically while the linked AE2 network has an active crafting task, and pauses when the card is unbound, the access point is offline or unloaded, the network is booting, or no crafting task is active. AE2 remains an optional dependency.

- **New**: Added the AE Extraction Upgrade, an AE2-bound smithing upgrade that refills carried JDT/JDTE FE and fluid items, with optional Applied Flux support and conservative empty-universal-tank selection.

- **Split**: The Creative Greenhouse moved out of JDTE into the standalone **JDTE-Matrix** addon (`jdte_matrix`) as `jdte_matrix:creative_greenhouse` (`com.jdte.matrix`). JDTE keeps only the shared `ICreativeGreenhouse` marker interface plus the existing Greenhouse code paths, so cross-mod upgrades, auto I/O, AE output, FilterPage paging, and the reused slot renders keep working without JDTE referencing the matrix mod.
- **Removed**: Deleted the `jdte:creative_greenhouse` block, block entity, container, screen, catalog, registrations, assets, lang keys, tests, and GuideME/Patchouli pages from JDTE. The feature now lives entirely in JDTE-Matrix.
- **Changed**: The patchouli/guideme generator scripts no longer include the Creative Greenhouse entry.

#### v0.5.9-alpha4

- **Split**: The Greenhouse Matrix multiblock structure and the five Tiered Solar Panels moved out of JDTE into the standalone **JDTE-Matrix** addon (`jdte_matrix`). JDTE keeps only the member-side API its greenhouses need (`GreenhouseMatrixMember`, `GreenhouseMatrixProductionProfile`, `GreenhouseMatrixRuntime`, `GreenhouseMatrixRenderRegistry`, `GreenhouseMatrixMemberState`); every matrix block, the controller block entity, the structure scan, the simulation engine, the GUI, packets, recipes, assets, the solar panel blocks/block entities/storage logic, and the related tests now live in the new mod, which requires JDTE 0.5.9-alpha4+.
- **Changed**: Greenhouse and Large Greenhouse recipes can now select their required source fluid through datapack recipe data; Greenhouse Matrix production tracks and settles each recipe's fluid independently.
- **Changed**: Mineral Extractor and Large Mineral Extractor resource fluids are now selected by the `jdte:mineral_extractor_resources` recipe instead of hardcoded XP and Time Fluids, with dynamic tank routing and client labels.
- **Compatibility**: Modpack authors can replace the default greenhouse and mineral extractor fluids without Java changes.
- **Fixed**: Crystal Incubators no longer crash the server when growing Just Dyna Things Echoing Buddings (including `justdynathings:echoing_budding_time`). The Just Dyna Things integration now resolves Time Fluid through the fluid registry instead of JDT internals and guards every budding interaction so a Just Dyna Things version mismatch logs a warning instead of taking down the server.
- **Fixed**: Extended Block Breakers (and the other extended JDT machines with tool/consumable slots: Clicker, Block Placer, Block Swapper, Dropper, Sensor, Fluid Collector, Fluid Placer, Glue Activators, Fluid Stabilizers, and Item Senders) no longer let external automation — hoppers, pipes, or ME import/storage buses — pull the tool or consumable item out of the machine slot. Feeding a pickaxe into an Extended Block Breaker that is piped to an ME system no longer makes the pickaxe vanish seconds later; the tool stays in the slot and is only consumed by its normal durability use.
- **Changed**: Added an Infusion Machine spawn egg mod blacklist (`jdte.infusion.spawnEggModBlacklist`). Spawn eggs whose mod id is listed (fully qualified item/entity ids are also accepted) no longer generate dynamic spawn egg infusion recipes — the machine cannot produce them from mob loot and JEI no longer shows them. The Occultism mod (`occultism`) is included by default.
- **Validation**: Added regression coverage for custom fluid routing, matrix resource pooling, recipe validation, legacy profile migration, and client fluid displays.

#### v0.5.9-alpha3

- **Fixed**: Crystal Incubators no longer harvest Neo ECO AE Extension's small, medium, or large Energized Crystal buds imported through the broad `c:clusters` tag; only the fully grown Energized Crystal Cluster remains harvestable.
- **Fixed**: Advanced and Extended Gel Generators now allow gel blocks in conversion input slots when a matching Goo Spread recipe exists, including recipes injected by KubeJS.
- **Validation**: Added regression coverage for Neo ECO immature-crystal exclusions and dynamic Gel Generator inputs.

#### v0.5.9-alpha2

- **Documentation**: Added a complete optional Patchouli edition of the bilingual GuideME manual, generated from the canonical GuideME pages with 37 localized entries across six categories.
- **Documentation**: Added full GuideME and Patchouli coverage for the Ultimate Portal Gun, Big Fluid Tank, Time Multitool, all five Solar Panel tiers, Creative Greenhouse, and every Greenhouse Matrix component and enhancer.
- **Validation**: Added build-time checks that require every statically registered JDTE item to map to a GuideME page, keep Chinese and English item mappings identical, and keep generated Patchouli resources synchronized.
- **Fixed**: Greenhouse Essence Conversion now drains oversized source stacks correctly instead of leaving excess input behind.
- **Fixed**: GuideME-to-Patchouli conversion now preserves structured Markdown, long paragraphs, landing text, and fenced command examples.
- **Known limitation**: Some newly added items do not yet have their final textures because the artist has not finished the remaining artwork.

#### v0.5.9-alpha1

- **Merged**: Integrated the latest `lhy/v0.5.7` machine-scaling, balance, high-capacity UI synchronization, dedicated-server safety, and accelerator performance fixes.
- **Known limitation**: Some newly added items do not yet have their final textures because the artist has not finished the remaining artwork.

#### v0.5.8

- **New**: Added the powered Time Multitool, combining pickaxe, shovel, axe, and hoe actions with the full JDT Eclipse Alloy Paxel upgrade set. It stores 500,000 FE and 1000 B of Time Fluid and offers 1x/2x/4x/16x/256x/1024x mining modes; accelerated modes consume their multiplier in mB for each successfully broken block and fall back to 1x when fluid is insufficient.
- **Performance**: Formed Greenhouse Matrices now suspend per-machine production and merge identical planting lanes into bounded controller-side simulation groups. Products enter a persistent long-count central buffer used by item output, Auto I/O, and direct AE uploads; member FE and Time Fluid remain one pooled physical resource source.
- **New**: Added the AE Acceleration Upgrade. Each Basic, Advanced, or Extended Time Accelerator accepts at most one; only accelerators containing the card contribute to AE2 `IGridTickable` devices, and removing it clears that accelerator's retained AE2 work.
- **New**: Added the Time Freezer and Extended Time Freezer machines. They consume Time Fluid and FE to freeze the dimension's day/night cycle and (in the Overworld) the current weather. Two independent GUI toggles control time and weather freezing, redstone control is supported, the Creative upgrade waives all costs, and the permission-4 `/jdte timefreezer list` command reports every loaded machine with clickable teleport coordinates.
- **New**: Added the Ultimate Portal Gun, an enhanced version of the JDT Advanced Portal Gun. It uses Portal Fluid with a 1000 B single large tank, unlimited teleport slots managed by a paginated radial menu (V key), slot editing with manual coordinates and dimension selection across the full server registry (including mod dimensions), per-slot fluid pricing (manual coordinates cost 10 B per block up to 500 B same-dimension and 1000 B cross-dimension; quick-added slots keep the original JDT distance rules), and a configurable teleport dimension blacklist.
- **New**: Added the Big Fluid Tank with 1000 B capacity and the same behavior as the JDT Fluid Canister, plus a fourth fill mode (None / JDT / JDTE / All) for auto-filling inventory containers. A dedicated Curios "big_fluid_tank" slot is registered and auto-assigned to players.
- **Changed**: Bumped NeoForge to 21.1.216; the Enchantment Descriptions dependency was pinned to a compatible build.
- **Fixed**: Missing `justdirethings.fillmode.jdteonly` localization, JSON BOM corruption in the English language file, and a Crystal Incubator compile error on `ItemStack.is(TagKey)`.

#### v0.5.7

- **New**: Added Mineral Surveys and the Mineral Extractor with reload-cached biome ore profiles, normalized estimated weights, datapack overrides, Experience/Time Fluid, smelting, filtering, paged outputs, auto I/O, and coalesced production up to 64x.
- **New**: Added the 3×3×2 Large Mineral Extractor with four merged Mineral Survey slots and four times the standard machine's base throughput. Its 17 stateless structure parts provide O(1) controller routing, while capabilities and auto I/O are restricted to the structure's outer boundary.
- **Architecture**: Standard ore placement is analyzed through public codecs without reflection; machine ticks only query the server index, and custom features can be declared through `jdte/mineral_sources` datapack entries.
- **Safety**: Production simulates complete output batches before charging resources, while stale surveys stop until recorded again.
- **New**: Added the Advanced Energy Transmitter with eight upgrade slots, configurable 3D FE delivery, filtering, player binding, and JDT-style rendering and controls.
- **Performance**: Added bounded incremental target scans, persistent capability caching, fair round-robin demand batching, and overclock-scaled throughput without additional scans or target attempts.
- **Compatibility**: Added public-API Applied Flux ME energy extraction, cross-dimensional charging for bound players' vanilla and Curios equipment, and Jade network/player status.
- **GUI/Models**: JEI and EMI now avoid JDTE extension panels; Advanced Energy Transmitter status text was refined; Mineral Survey and both extractor interfaces were redesigned; and the Large Mineral Extractor now uses an open industrial drilling-platform model with a complete inventory/GuideME preview.
- **Fixed**: Time Wand acceleration no longer leaves temporary Mineral Extractor work running on later normal ticks.
- **Fixed**: Large multiblock controllers and parts now expose and invalidate item, fluid, and energy capabilities correctly; bucket interaction also works through their parts and on the Crystal Incubator.
- **Fixed**: Fluid-capacity reductions preserve over-capacity contents until consumed, and container/Clicker transfers return any amount not accepted by the destination.
- **Fixed**: Client-only loot and spawn-egg sync handlers no longer risk loading client classes on dedicated servers.

#### v0.5.6

- **New**: Added the 3×3×2 Life Synthesis Vat with plant, protein, and enriched recipe tiers for producing Life Fluid.
- **New**: Added the 3×3×2 Large Greenhouse, which operates nine times faster than the Greenhouse.
- **New**: Added the optional Productive Bees Life Fluid Bee production chain.
- **New**: Greenhouses now natively support Botany Pots crop discovery and per-cycle randomized drop generation.
- **Performance**: Improved Greenhouse performance under acceleration.
- **Changed**: Capacity Upgrades now increase Greenhouse output-slot stack limits.
- **Changed**: Simplified some machine guide and tooltip descriptions.
- **Changed**: Updated several item models and textures.
- **Removed**: Removed the Time Accelerator MSPT pause logic and target MSPT configuration; load is now controlled by fixed execution and scan budgets.
- **Fixed**: Extended Block Breakers can now use machine energy to charge their tools.
- **Fixed**: Bio Crushers now correctly complete Ender Dragon kills and combat state handling.
- **Fixed**: Bio Factories now preserve gene NBT stored in bee cages.
- **Fixed**: Bio Factories are now compatible with bee extraction from Productive Bees.

#### v0.5.5

- **New**: Added the Crystal Incubator with adjustable 1-512x growth acceleration or 1024x with Overclock/Creative, automatic nine-slot harvesting, eight upgrade slots, Fortune VIII, and broad budding-block support for vanilla, JDT, AE2, Data Energistics, AE2 add-ons, and Just Dyna Things.
- **New**: Added the Crystal Incubator-only Precision Upgrade, which applies vanilla Silk Touch behavior and conflicts with Fortune Upgrades.
- **New**: Added the Greenhouse with four reusable stackable plant templates, four rendered plants, 16-64 paged output slots, generic crop/flower/sapling support, Fortune III, JEI recipes, and Mystical Agriculture/Agradditions integration.
- **New**: Added the Bio Factory with reusable animal or Productive Bees specimens, three material inputs, four isolated fluid routes, 8-32 item outputs, adjustable 1-32x or 64x operation, data-driven animal products, JEI recipes, and cached client-only creature rendering.
- **New**: Added the Life Breeder with three breeding/growth modes, four feed inputs, eight collected-product outputs, adjustable 1-32x biological acceleration, instant Overclock/Creative age settlement, range/redstone/auto-I/O support, standard `Animal` compatibility, and bounded entity/drop processing.
- **Life Breeder**: Added Villager breeding and growth support, spawn-egg entity allowlist/denylist filters, JDT-native energy rendering, a compact 2x2 feed and aligned 4x2 output layout, and time-derived Life Fluid costs. Fixed the Shift-transfer crash caused by JDT's private container helper, blocked automation from extracting feed, corrected Capacity-upgraded energy-bar rendering, set the fluid multiplier to 10x, and skipped unnecessary entity/drop scans, filter walks, dirty saves, and client syncs.
- **Life Extractor**: Health above 100 now uses configurable marginal yield decay for each additional 100-health band, defaulting to a 10% reduction per band while preserving continuous total output at boundaries.
- **New**: Added the Factory Packer and portable Factory Packages for transactional area relocation. UUID-backed compressed world records preserve blocks, populated block entities, non-player entity trees, and scheduled block/fluid ticks. Packages provide a cached actual-block model preview, right-click anchoring, Alt-scroll horizontal rotation, internal absolute-coordinate remapping, public AE2 move strategies, bounded rollback/restart recovery, and asynchronous I/O.
- **Factory Packer**: Increased the configurable base X/Y/Z radius from 5 to 10; Range Upgrades now extend it from that larger baseline. New defaults allow 128 blocks per axis and a 1,000,000-block selected volume.
- **Time Accelerators**: Reworked all three tiers around a shared managed scheduler with additive overlap, chunk-based target discovery, retained virtual ticks, fixed per-tick execution and scan budgets that do not pause under high MSPT, and public AE2 `IGridTickable` acceleration. Basic runs at 16x/32x, Advanced at up to 64x/128x, and Extended at up to 512x/1024x, with fixed 1x/2x/5x Time Fluid cost tiers.
- **Crystal Incubator**: Ordinary budding blocks use bounded AE2 Growth Accelerator-style forced random ticks, while resource-consuming Just Dyna Things targets receive their exact required FE and Time Fluid. Separate caches and round-robin budgets keep mixed target areas fair and low-overhead.
- **Greenhouse**: Supports 1-32x or 64x operation, mature-block loot tables with primary products and byproducts, stack-density scaling, direct generation into adjacent inventories, automatic I/O, native four-direction connected models, and bounded batch processing.
- **Bio Factory**: Productive Bees compatibility follows Advanced Beehive outputs, productivity and operation genes, all four Productivity Upgrade tiers, Omega comb-block output, and exact item/block/fluid/entity flowering rules. Entity-type bees such as Ribbeet accept component-correct Amber specimens, including inverse-tag semantics.
- **Machine Updates**: Added the Advanced Potion Brewer Blaze Powder Input toggle with an optional AE2 pattern-provider safeguard. Gel Generators now fully support Just Dyna Things energy-powered and Creative Goo behavior while exposing only valid output slots to external extraction. Range Blocker Containment now provides six target modes, and its new public-event-based Silence mode blocks server and client-local positional sounds without mixins or reflection. Live block-entity validation prevents dismantled fields from remaining active; Demagnetization and Silence default to 1 FE/tick.
- **GuideME**: Expanded the bilingual in-game guide with missing machines, upgrades, recipes, images, and structured resource tables.
- **Fixed**: Range previews now use their actual affected and offset areas for render culling, preventing large Entity Suppressor and Range Blocker previews from disappearing after world re-entry or when the machine block is outside the camera frustum.
- **Fixed**: Added the missing Jade installed-upgrades config translation and corrected AE2 add-on acceleration paths that exposed maintenance-only block entity tickers.
- **Fixed**: Restored configured-area execution and mutable target queues for Extended Block Breakers, Block Swappers, Fluid Collectors, Fluid Placers, and Sensors. Advanced Item Collectors now collect existing drops through bounded round-robin scans and bypass an ME Interface buffer only when it cannot accept the complete stack.
- **Fixed**: Moved shared GUI slot-layout loading out of client-only code and read the packaged layout through the classpath, preventing dedicated-server crashes when opening Item Sender, Item Receiver, Greenhouse, or Loot Fabricator menus.
- **Usability**: Completed Eclipse Alloy Wrench selections can now be resized one face at a time by looking at a boundary and using Ctrl-scroll, with one-block minimum dimensions and Create-style reversed controls from inside the selection.

#### v0.5.4

- **Recipe**: Added a crafting recipe for the Eclipse Alloy Wrench.
- **New/Balance**: Added the Fortune Upgrade for Gel Generators.
- **New**: Added the Entity Suppressor with five modes: suppress entity updates, prevent entity spawning/world insertion, disable entity rendering, disable block entity rendering, and disable client particles. Entity modes support hostile mobs, passive mobs, all living entities, selected entity types, non-living entities, and all entity types.
- **New**: Added the Range Blocker with Containment and Demagnetization modes. Containment keeps mobs inside its configured area; Demagnetization blocks player magnets while allowing machine collection.
- **New**: Added the Advanced Item Collector with eight standard upgrade slots. It intercepts drops before they enter the world and inserts them into the adjacent inventory on its facing side. It supports oversized Sophisticated Storage drops and direct writes to ME Interfaces, ExtendedAE Extended Interfaces, and Oversize Interfaces.
- **New**: Sneak-right-clicking a JDT or JDTE machine with an Upgrade Card now fills as many valid standard or dedicated upgrade slots as the held stack permits. With FTB Ultimine enabled, eligible machines in the current selection are filled in order.
- **New**: The Eclipse Alloy Wrench can define an area with two left-clicked corners, preview it with JDT's area effect and live X/Y/Z dimensions, then write it to an adjustable-area machine. Shift-left-click clears the selection. Completed selections remain locked after being applied so the same area can be copied to multiple machines.
- **Jade**: Machine tooltips now display installed standard and dedicated upgrades with item icons, localized names, and aggregated counts.
- **Compatibility**: The Eclipse Alloy Wrench can rotate or safely quick-dismantle blocks that expose compatible wrench behavior.
- **Compatibility**: Item Senders and Receivers query sided item capabilities before falling back to unsided capabilities, allowing interaction with configured Mekanism machine input/output faces. Available-mode tooltip hints are now gray.
- **Auto I/O**: Direction buttons now cycle through Disabled, Auto Input/Output (default color), Auto Input (orange), and Auto Output (blue), skipping modes unsupported by the machine's actual routes.
- **Performance**: Auto I/O now transfers up to 10,000 items or 1,000,000 mB per tick. Item and Fluid Senders/Receivers default to 64 items or 20,000 mB per tick and become faster with an Overclock or Creative Upgrade.
- **Naming**: Renamed the Basic, Advanced, and Extended Fluid Placers to Fluid Senders.
- **Fixed**: Advanced Item Collector upgrade slots now accept and advertise only Range and Filter Upgrades.
- **Performance**: Reduced the rendering cost of machine area previews.
- **Fixed**: Fixed incompatibility with newer FTB Ultimine versions that prevented Eclipse Alloy Wrench range adjustment.

#### v0.5.3

- **GUI**: Machine GUIs now use fixed embedded upgrade panels instead of draggable popups. Four-slot machines use a right-side 1x4 panel, while eight-slot machines use left/right 1x4 panels. Empty upgrade slots now show valid upgrade types, current counts, limits, machine incompatibilities, and overclock/underclock conflicts. Most machine layouts were adjusted.
- **New**: Added an absolute-direction auto input/output side panel for machines with real item or fluid I/O.
- **New**: Added the Loot Fabricator. It uses reusable spawn eggs as entity templates, consumes Life Fluid, Time Fluid, and FE, and produces matching mob loot. It supports redstone control, automatic I/O, four spawn-egg inputs, paged outputs, eight standard upgrade slots, Capacity Upgrades, and up to three Looting Upgrades.
- Loot Fabricator can process all inserted spawn eggs in parallel during one progress cycle. Costs scale with participating eggs, and completion consumes Life Fluid, Time Fluid, and FE only for successful outputs.
- Looting Upgrades now apply a configurable extra-copy roll after loot-table rolls and increase Life/Time Fluid costs by a configurable percentage, defaulting to +50% per installed Looting Upgrade.
- Boss and compatibility handling: Wither and Elder Guardian eggs cost 10x fluid, Ender Dragon eggs cost 100x, Wither recipes include the Nether Star, and Draconic Evolution Ender Dragon fabrication includes Dragon Heart plus configured Draconium Dust.
- **New**: Advanced Bio Crusher now emits captured loot through the vanilla item-drop path at the killed entity's position. Extended Bio Crusher stores generated loot in its paged output inventory when space is available and can expand effective output capacity with Capacity Upgrades.
- Bio Crusher experience fluid is now based on the entity's final adjusted XP reward, including Apothic Spawners Echoing effects, and does not spawn XP orbs.
- Bio Crusher spawner integration now takes over the spawn cycle before entity creation, preserves vanilla/Apothic spawn data and delay logic, captures complete virtual deaths, and lets the original spawner continue when the machine cannot process the cycle.
- Bio Crusher and Life Extractor hostile/friendly modes now classify targets by hostile entity type instead of the current AI aggression state.
- **New**: Added optional Bio Crusher compatibility for Draconic Evolution Chaos Guardian fights, with server config toggles for crystal destruction and FakePlayer-attributed lethal attacks.
- **New**: Infusion Machines can automatically craft matching spawn eggs from a full stack of a uniquely identifying mob drop, 64 B of Life Fluid, and 100,000 FE.
- Added dedicated JDTE Wither, Ender Dragon, and Elder Guardian Spawn Egg infusion recipes using the matching Boss Essence and 64 B of Life Fluid. Generic scanning excludes Wither to avoid creating a duplicate Nether Star recipe.
- Spawn egg infusion recipes now register through one JEI path, no longer duplicate, and are shown before other Infusion Machine recipes. Gel Generator, Infusion Machine, and Potion Brewer recipes expose stable IDs so JEI recipe bookmarking works.
- Infusion Machines can fill compatible fluid containers through NeoForge item-fluid capabilities, including buckets, modded containers, water bottles from glass bottles, and honey bottles from honey-like fluids.
- Life Apples now permanently and cumulatively increase maximum health, armor, and armor toughness without a cap. Tooltip, JEI information, and GuideME documentation were updated; the tooltip text is red and the GuideME growth explanation is table-based.
- **New**: Added the Advanced Potion Brewer with three bottle inputs, six ordered ingredient steps, blaze-powder fuel, three product outputs, water tank, Time Fluid tank, energy bar, redstone control, speed control, and slot tooltips.
- Brewing advances every server tick like a vanilla brewing stand, supports ordered multi-step chains, server-confirmed ingredient-slot locking, one-stack bottle/product GUI slots, and restricted automation semantics for bottle/material/fuel inputs and product outputs.
- Advanced Potion Brewer Time Fluid cost is based on ticks saved versus the vanilla 400-tick brewing step, and vanilla-speed operation consumes no Time Fluid.
- Advanced Potion Brewer JEI pages prefer complete brewing chains starting from glass bottles and water, merge equivalent ingredients for the same stage, support water-filling recipes, register the catalyst, and open from the progress arrow.
- **New**: Added the Eclipse Alloy Wrench. Normal right-click rotates machines like JDT's Ferricore Wrench, while sneak right-click picks up supported machines with saved machine data. Optional FTB Ultimine support can rotate or pick up selected machines in bulk.
- Eclipse Alloy Wrench scroll-wheel range adjustment now requires holding the wrench and the Wrench Area Modifier key, can adjust area-machine X/Y/Z radius together, shows a green current/max range overlay, and is documented in GuideME.
- **Fixed**: Added right-click fluid container interaction to JDTE fluid machines.
- **Fixed**: Fixed filter pagination logic, including dynamic slot indices, automatic reset when available pages shrink, page label styling, and page-button size/position.
- **Fixed**: Bio Crusher kills now use a cached FakePlayer, real weapon/looting context, and final NeoForge drop events, preserving mod-adjusted drops while preventing normal Sharpness kills from spilling duplicate items into the world. Unknown modded entities no longer receive fabricated fallback drops.
- **Fixed**: Life Extractor now directly removes targets and produces only Life Fluid, with no normal drops or experience. Output is based on target current health through configurable conversion, and larger batches improve throughput without extra range scans.
- Advanced/Extended Life Extractors and Bio Crushers keep normal mining hardness but are Wither-proof against explosions.
- Wither Essence has a 5% base drop chance, and Ender Dragon Essence has a 10% base drop chance. Looting affects quantity only after a successful essence roll. JEI information pages explain Boss Essences and their current infusion uses.
- **Fixed**: Fixed Extended Dropper and Extended Clicker settings display initialization.
- **Fixed**: Fixed Extended Sensor crash when opening its GUI.
- **Fixed**: Added Gel Generator and Infusion Machine JEI categories and progress-arrow navigation. Gel Generator reads JDT goo spread recipes, marks gel as a non-consumed catalyst, and displays compact item/fluid recipe pages with an energy bar.
- **New**: Looting and Sharpness upgrades now appear in the JDTE creative tab. Bio Crusher dedicated Sharpness/Looting upgrade slots and target-mode controls were redesigned.
- **Balance**: Time Accelerator Time Fluid consumption now matches JDT Time Wand efficiency by default and is tunable through `timeAcceleratorFluidCostMultiplier` and `/jdte timeaccelerator fluidCostMultiplier <value>`.

#### v0.5.2
- **Fixed**: Extended Dropper GUI crash — `MACHINE_SLOTS` set to 9 in constructor, `getMachineHandler()` auto-expands old 1-slot handler to 9-slot.
- **Fixed**: Registered `Capabilities.ItemHandler.BLOCK` for all JDTE machines, enabling external pipe interaction (Mekanism, etc.).

#### v0.5.1
- **GuideME**: Fixed bilingual page display — default language pages moved to root, English pages moved to `_en_us` directory.
- **GuideME**: Added documentation for Life Extractor and Infusion Machine (EN/CN).
- **Fixed**: Missing blockstate/model warnings for `life_fluid_block`.
- **Fixed**: `basic_glue_activator` recipe pattern — undefined `L` symbol.
- **Fixed**: GuideME `item_ids` conflicts for 5 entries.
- **Fluid bar**: Unified all machine fluid bars to right side (offset=204).
- **Filter system**: Reverted filter slot position to JDT default (8,54); added pagination (prev/next buttons + page number) for FILTER upgrade.
- **Filter state**: Sync via `FilterPagePayload` network packet.
- **Fixed**: Time accelerator filter logic — empty filter slots no longer match all blocks in whitelist mode.
- **Mode button**: Replaced vanilla Button with custom texture-rendered button for hostile/passive/all modes.

#### v0.5.0
- **Fixed**: Global filter slot bug — one machine's config no longer causes all machines to lose filter slots.
- **Fixed**: Missing rotation transforms in blockstate JSON for 12 machines — wrench rotation now works visually.
- **GUI**: Added vanilla `container/slot` slot border rendering to upgrade and filter popups.
- **GuideME**: Added English translation (14 pages), Chinese pages moved to `zh_cn/` directory.
- **Fixed**: `fluid-stabilizer.md` navigation position conflict.

#### v0.4.0
- **New**: Bio Crusher (Advanced & Extended) — kills mobs for drops and XP fluid, supports Looting and Sharpness upgrades.
- **New**: Bio Crusher can be placed above mob spawners to intercept spawn logic.
- **New**: Boss essence items — Wither Essence, Ender Dragon Essence, Elder Guardian Essence.
- **New**: Looting upgrade and Sharpness upgrade cards.
- **New**: SpawnerMixin — intercepts spawner logic for Bio Crusher.
- **New**: Config system — game-accessible via Mods > Config menu.
- **New**: Life Extractor (Advanced & Extended) — extracts life fluid from entities in range.
- **New**: Infusion Machine (Advanced & Extended) — infusion processing using gel and items.

#### v0.3.0
- *(Details not recorded)*

#### v0.2.0
- **New**: 9 upgrade card types — extended to include Filter and Creative upgrades.
- **New**: 3 time accelerator tiers — Basic, Advanced, Extended Advanced.
- **New**: Extended Advanced Time Accelerator with 8 upgrade slots.
- **New**: 6 new automation machine families — Glue Activator, Gel Generator, Fluid Stabilizer, Item/Fluid Sender, Item/Fluid Receiver.
- **New**: Upgrade and filter popup windows — independently displayed, draggable, position-persistent.
- **New**: Dynamic filter slots — expandable based on FILTER upgrade count.
- **Docs**: README and AGENTS.md synced to current code.

#### v0.1.0
- **Initial release**: Core upgrade system.
- **New**: Basic/Advanced Time Accelerator.
- **New**: 8 Extended JDT T2 machines.
- **New**: GuideME in-game documentation pages.

---

### 中文

#### v1.0.0.0（当前）— 2026-12-21

[存档升级说明与玩法变化](docs/releases/1.0.0.0.md#中文)

- 扩展能量传输器已移除，不会自动替换。请先备份存档并在旧版取回升级卡。高级能量传输器改用星棱锭。
- 晦潮凝胶在世界中感染扩展高级时间加速器，有 1% 概率掉落创造升级。感染高级能量传输器，有 0.1% 概率生成创造能量单元。失败消耗机器。
- 游戏内说明统一到凝胶工程手记。修复跳转后玩家仍能移动的问题，合并快捷键提示，取消物品角标，创造栏改用手记图标。
- 四档防踩踏土壤可自动收获补种，面相连的田地共用紧邻容器。每次土壤随机刻分别推进普通作物 2、4、8、16 个生长阶段。
- 凝胶网络按资源类型连接端口，支持绑定终端。克隆体支持劳工模块与记忆芯片。主模组包含五档太阳能板。大型温室可放 12 个植物模板。
- 升级槽按机器能力提示，补齐镐挖掘标签，更新客户端渲染与 JEI 产物滚动网格。重绘温室和生物工厂，生物样本跟随机器朝向。
- 修复带电引雷针在不更新实体的区块堆积闪电（#40）、生物提取机产物入槽和空抽扣费（#48）、顶级精华转化升级无法存取和同步超过三个样板（#51）。

- 重构下界熔胶铸炉与末地折相星仪，拆分育苗床，移开侵入农田、楼梯和密室入口的支柱。无耕地时改为废弃育苗架。

- 遗城新增地下泵房、实验室内饰、纹铸饰面和永久照明，限制结构内的常规怪物自然生成。按相邻遗城约 5000 格的目标重新调整三维度分布。

- 新增主世界、下界和末地的凝胶工程遗城，包含纹铸与荧光凝胶试验、折相门、潮幕水闸、按稀有度加权的母岩样本、概率农田及普通和隐藏宝箱。隐藏箱单次互斥奖励为 5% 创造升级、1% 创造能量单元和 94% 普通珍贵物资。结构按区块分段生成，无常驻结构控制器。

- 矿化凝胶和纹铸凝胶区分活跃动画与休眠外观，矿簇各生长阶段和手持视角沿用 JDT 的晶面与陈列角度。
- 地貌凝胶永久转化本区块的群系并概率转化地表。生命凝胶消耗生命流体感染生物，纹铸凝胶就地伪装已有方块。寄生凝胶可为首台宿主四格范围内最多 32 台相接机器提速。
- 四档矿簇锭按设备用途进入合成配方，水晶培育机、温室和生命繁育器在扩展机器之前即可制作。

#### v0.6.6.0— 2026-12-07

- 新增玩家克隆体与克隆模块：可部署克隆体、切换身体、在两份背包（含 Curios 饰品）间互传物品、执行单个动作，或录制最长五分钟的操作并单次或循环回放。克隆体通过完整的服务端玩家执行动作，受到的伤害有一半通过 `jdte:clone_link` 伤害类型传给本体。
- 新增创造能量单元；手持流体容器点击机器界面储罐即可注入或抽取。
- 生产类机器改用统一界面布局（锁定档位预览加一键收取）；大型温室、生命合成缸和大型矿物提取器在 Blockbench 中重绘并加入运行动画。
- 所有 3x3x2 多方块共用一套加固框架：破坏任意格子只掉落一个带存档数据的物品，部件不能被活塞推动，孤立部件会自动清理。
- 主模组与配套可选 JDTE-AE 附属版本统一升级为 0.6.6.0。

完整说明：[0.6.6.0 发布说明](docs/releases/0.6.6.0.md)。

#### v0.6.5.4

- 将 Curios API 依赖全面改为可选依赖，明确在 `neoforge.mods.toml` 中声明 `curios` 为可选依赖，彻底解决未安装 Curios 时的崩溃问题。
- 大型流体储罐（`BigFluidTankItem`）解除对 `ICurioItem` 接口的直接依赖，改为在检测到 Curios 时动态注册饰品行为。
- 大型便携容器界面的 Curios API 调用隔离至独立集成类 `LargePortableContainerCuriosIntegration`，未安装 Curios 时安全回退，防止类验证崩溃。
- 主模组与配套可选 JDTE-AE 附属版本统一升级为 0.6.5.4。

完整说明：[0.6.5.4 发布说明](docs/releases/0.6.5.4.md)。

#### v0.6.5.3 — 2026-10-27

- 新增顶级精华转化升级（`jdte:ultimate_essence_conversion_upgrade`）：可在锻造台中使用下界合金升级锻造模板 + 高级精华转化升级 + 时间水晶制作并保留已绑定样板，支持绑定至多 2,147,483,647 个合成样板，与普通/高级版共享 1 张升级限制。
- 优化温室精华样板轮转逻辑，修复多样板轮转安全索引；样板列表超出界面显示上限时显示折叠提示。
- 主模组与配套可选 JDTE-AE 附属版本统一升级为 0.6.5.3。

完整说明：[0.6.5.3 发布说明](docs/releases/0.6.5.3.md)。

#### v0.6.5.2 — 2026-10-27

- 根据 [#24](https://github.com/rulanup/JDTE/issues/24) 明确矿物提取机资源规则：基础 1x 生产只耗 FE，时运流体用于可选增产，加速流体只支付额外加速批次。补充机器与 JEI 提示、配置说明、中英文 GuideME/Patchouli 指南及回归测试。
- 主模组与配套可选 JDTE-AE 附属版本统一升级为 0.6.5.2。

完整说明：[0.6.5.2 发布说明](docs/releases/0.6.5.2.md)。

#### v0.6.5.1 — 2026-10-21

- 修复混合器扣除原料和 FE 后不产出流体的问题：允许机器内部向输出罐写入产物，普通及加速混合均先完整存入产物再扣除资源。补齐自动 I/O 与 AE 的独立流体输出路由，外部灌入仍只进入两个输入罐。
- 修复与永恒星光 0.9.1 同装时，登录世界构建矿物清单导致栈溢出的崩溃（[#22](https://github.com/rulanup/JDTE/issues/22)）。世界生成元数据编码改用服务器注册表上下文，保留引用 ID，避免递归展开结构模板池；注册表上下文缺失或内联引用遍历超限时提前退出。非矿物特征不再编码放置条件，不支持的元数据仍保留其余矿物估算。
- 主模组与配套可选 JDTE-AE 附属版本统一升级为 0.6.5.1。

完整说明：[0.6.5.1 发布说明](docs/releases/0.6.5.1.md)。

#### v0.6.5.0 — 2026-10-21

- 修复高级配置复制器丢失升级：复用机器已有匹配卡，只从背包、普通/高级升级存储器补齐缺卡，并退还多余升级；支持 Curios 中的高级存储器。
- 修复复制配置导致流体容量下降后，公共 JDT 流体条绘制出界的问题。
- 每次 AE 输出前先转化温室缓冲区，保留尚未凑齐的转化原料。
- 新增合成样板的服务端校验 3×3 样品配方编辑界面及铁砧绑定。普通精华转化升级支持 1 个样板，高级版支持 3 个，共用原安装限制；补齐配方、持久化及同步组件、合成返还物与容量检查、Jade 状态、物品提示和中英文游戏内说明。
- 共享材料的配方按合成次数轮流执行，轮转位置随机器保存。
- 主模组与配套可选 JDTE-AE 附属版本统一升级为 0.6.5.0。

完整说明：[0.6.5.0 发布说明](docs/releases/0.6.5.0.md)。

#### v0.6.4.6 — 2026-10-17

- 为顶级时间手杖（`jdte:ultimate_time_wand`）安装用户提供的新材质，并将手持物品模型改为引用 JDTE 材质。
- 将原先借用的 JDT 手杖材质和物品模型加入可选旧版资源包，保留原有包内资源。
- 主模组与配套可选 JDTE-AE 附属版本统一升级为 0.6.4.6。

完整说明：[0.6.4.6 发布说明](docs/releases/0.6.4.6.md)。

#### v0.6.4.5 — 2026-10-17

- 安装 14 张用户提供的物品材质，并修改原先借用 JDT 或原版图标的模型引用。
- 容器的装填状态和发电机的启用状态均使用对应的新图标。
- 将被替换的材质、原先借用的 JDT 材质和状态模型合并到可选旧版资源包，保留旧包原有内容及不覆盖已导出文件的行为。
- 主模组及配套可选 JDTE-AE 附属版本统一升级为 0.6.4.5。

完整说明：[0.6.4.5 发布说明](docs/releases/0.6.4.5.md)。

#### v0.6.4.3 — 2026-10-14

- 新增带电引雷针：每道闪电消耗 10,000 FE，默认要求雷暴天气，支持专用雷暴升级，生成带 AE2LT 识别标记的完整原版闪电。
- 新增机器专用超频规则：普通超频 40,000 FE/道、每 tick 最多 5 道；顶级超频 100,000 FE/道、每 tick 最多 50 道。界面支持独立、同步的闪电渲染和声音开关。
- 注册 FE 输入和 10,000,000 FE 基础储能，按成功生成的闪电逐次扣电，并保存设置、限制每个世界 tick 的工作批次。

完整说明：[0.6.4.3 发布说明](docs/releases/0.6.4.3.md)。

#### v0.6.4.2 — 2026-10-13

- 修复与 Infinity 2.7.3 同时使用时，自定义放置修饰器的 Codec 类型不匹配导致玩家无法进入世界的问题。矿物分析会跳过无法读取的放置元数据，保留其它次数和高度估算、矿石条目及禁用特征检查。[#21](https://github.com/rulanup/JDTE/issues/21)

完整说明：[0.6.4.2 发布说明](docs/releases/0.6.4.2.md)。

#### v0.6.4.1 — 2026-10-13

适用于 Minecraft 1.21.1、NeoForge 21.1.216+、Just Dire Things 1.5.7+ 和 Java 21 的材质与装饰内容更新。更新物品材质，并自动释放默认不启用、不覆盖已有文件的旧版材质包；新增三种玩偶方块，默认隐藏，通过 `jdte.content.showFumoDolls` 配置开启显示。完整说明：[0.6.4.1 Release Notes](docs/releases/0.6.4.1.md)。

#### v0.6.4.0 — 2026-10-12

功能与维护更新版本：时间流体改为使用水和时间流体催化剂制作；新增最多 8 并行的混合升级和最多 2,147,483,647 并行的顶级混合并行升级；修复顶级时间手杖实体加速升级锻造配方及 AE 样板兼容；顶级容量升级下矿物提取机产物堆叠上限提升至 6,400,000。适用于 Minecraft 1.21.1、NeoForge 21.1.216+、JDT 1.5.7+ 和 Java 21。完整说明：[0.6.4.0 发布说明](docs/releases/0.6.4.0.md)。

- **流体混合器配方与并行升级**：时间流体配方改为水加时间流体催化剂；普通混合并行升级上限为 8，顶级混合并行升级上限为 2,147,483,647。
- **顶级时间手杖锻造与 AE 样板修复**：修复实体加速升级的锻造配方定义，支持 AE 合成样板正确识别。
- **矿物提取机顶级容量**：安装顶级容量升级后，单槽产物堆叠上限为 6,400,000，并修复矿物缓存空结果处理。

#### v0.6.3.3 — 2026-10-10

将生物工厂在顶级容量升级下的单槽产物堆叠上限大幅提升至 6,400,000，并对齐修复生物工厂顶级超频倍率与 GUI 界面同步的功能与维护更新版本，适用于 Minecraft 1.21.1、NeoForge 21.1.216+、JDT 1.5.7+ 和 Java 21。完整说明：[0.6.3.3 发布说明](docs/releases/0.6.3.3.md)。

- **生物工厂单槽产物堆叠拉升至 6,400,000 (`jdte:bio_factory`)**：安装顶级容量升级（`jdte:ultimate_capacity_upgrade`）后，生物工厂单槽产物堆叠上限扩展至 **6,400,000** 并支持紧凑数字显示，彻底解决高生产力与极速加速下的产物槽堆满停机瓶颈。
- **生物工厂顶级超频界面与倍率同步修复**：修复生物工厂安装顶级超频升级后，界面（GUI）中显示的倍率与最大可选倍率未锁定为 640（仍显示为 1~64）导致界面显示与内部实际运行速率不一致的问题。将 `getMultiplier()`、`getMaxSelectableMultiplier()` 与 `getSpeedMultiplier()` 对齐温室标准，安装顶级超频时将倍率锁定为 640（普通超频锁定为 64）并实时同步至界面按钮。

#### v0.6.3.2 — 2026-10-07

引入高级 AE 输出升级与极速批处理抽取机制，并将温室与大型温室在顶级容量升级下的单槽堆叠上限大幅提升至 6,400,000 的功能与吞吐优化更新版本，适用于 Minecraft 1.21.1、NeoForge 21.1.216+、JDT 1.5.7+ 和 Java 21。完整说明：[0.6.3.2 发布说明](docs/releases/0.6.3.2.md)。

- **高级 AE 输出升级 (`jdte:advanced_ae_output_upgrade`)**：全新高级 ME 输出升级卡（限装 1 张，与标准 AE 输出互斥）。绑定 AE2 无线访问点后直接抽取产物至 ME 网络，单次流体抽取预算提升至 21.47 亿 mB（`Integer.MAX_VALUE`）；服务端每 Tick 执行最多 10 次抽取迭代（1T 抽 10 次），并在顶级超频机器执行循环中即时交替刷新抽取，彻底解决极限自动化下的产物堆积与停机瓶颈。
- **温室大棚与大型温室单槽堆叠拉升至 6,400,000**：安装顶级容量升级（`jdte:ultimate_capacity_upgrade`）后，温室大棚与大型温室大棚的单槽产物堆叠上限飞跃扩展至 **6,400,000**，完美匹配顶级超频与极端时间加速下的超大规模自动化农业生产。

#### v0.6.3.1 — 2026-10-07

为 JDTE 机器提供原生 32768X 极速加速优化与合并加速引擎、修复水晶培育机时间加速问题、并在 Jade 中为大棚提供流体供给容量预警的性能与维护更新版本，适用于 Minecraft 1.21.1、NeoForge 21.1.216+、JDT 1.5.7+ 和 Java 21。完整说明：[0.6.3.1 发布说明](docs/releases/0.6.3.1.md)。

- **JDTE 机器原生 32768X 极速加速优化与合并加速引擎**：为全部 JDTE 生产与处理机器（生物粉碎机、生物提取机、生物反应厂、流体混合器、凝胶发生器、注魔机、生命繁殖器、生命提取机、战利品制造机、高级炼药机、水晶培育机等）完善 `CoalescedAcceleratedMachine` 合并加速队列处理体系。在接收顶级时间法杖（最高 32768X）极速加速时，通过合并 Tick 循环、资源预检、产物槽容量探测及批次平滑消费，避免海量微小调用造成的卡顿掉帧；安装顶级超频升级时，在 1 Tick / 10 次执行的基础上平滑享受极速加速收益。
- **水晶培育机时间加速修复与防递归保护拆分**：修复水晶培育机无法被时间加速器和时间法杖加速的问题。将防递归套娃标记 `TimeAcceleratorMachine` 精确限定于时间加速器本体，水晶培育机接入合并加速管道并支持单 Tick 最多 64 循环批处理与顶级超频 10x 催熟。
- **温室大棚 / 大型温室大棚 Jade 提示与流体供给预警**：当大棚安装顶级超频升级但未安装足够容量升级时，在 Jade HUD 中提供直观提示（时间流体容量不足以支撑顶级超频的高额流体消耗），方便玩家排查停机原因。

#### v0.6.3.0 — 2026-10-06

引入矿物提取机 JEI 集成与网络同步、模组矿物世界生成特征识别与兼容增强、顶级超频升级、顶级容量升级、时间手杖 32768X 加速、以及 GuideME 与 Patchouli 游戏内向导手册完整文档的功能与维护更新版本，适用于 Minecraft 1.21.1、NeoForge 21.1.216+、JDT 1.5.7+ 和 Java 21。完整说明：[0.6.3.0 发布说明](docs/releases/0.6.3.0.md)。

- **矿物提取机 JEI 集成与网络同步 (`jdte:mineral_extractor`)**：新增矿物提取机 JEI 配方分类，支持查阅所有生物群系中可提取的矿物、基础生成概率与烧炼产物。服务端群系矿物清单在数据包加载与 `/reload` 时自动通过网络包同步至客户端，确保多人联机环境下 JEI 显示完全准确。
- **模组矿物特征识别与兼容增强**：重构矿物特征解析引擎，全面兼容识别 Mekanism（`ResizableOreFeatureConfig`）等各类模组矿脉配置，结合反射解析与动态 JSON Codec 兜底，完美识别模组生成的深层与稀有矿脉。
- **顶级超频升级 (`jdte:ultimate_overclock_upgrade`)**：全新顶级升级卡（限装 1 张）。放入机器时将工作延迟锁定为 1 tick，单 tick 内高速运行 10 次，耗电倍率提升至 50 倍；亦可通过合成或锻造打在顶级时间手杖上，将手杖最大加速倍率提升至 32768X。
- **顶级容量升级 (`jdte:ultimate_capacity_upgrade`)**：全新顶级升级卡（限装 1 张）。提供等同于 50 倍容量升级效果，极大扩充机器 FE 能量上限、流体存储上限，并解锁最大产物槽位容量。
- **GuideME 与 Patchouli 游戏内向导手册文档补全**：全面完善升级卡与顶级时间手杖的中文和英文版游戏内向导与手册条目。

#### v0.6.2.0 — 2026-10-03

引入生物提取器系列、流体混合器界面与文档重构、高级升级存储器多物品翻页支持与依赖解耦修复的功能与维护更新版本，适用于 Minecraft 1.21.1、NeoForge 21.1.216+、JDT 1.5.7+ 和 Java 21。完整说明：[0.6.2.0 发布说明](docs/releases/0.6.2.0.md)。

- **生物提取器与扩展生物提取器 (`jdte:advanced_bio_extractor`, `jdte:extended_bio_extractor`)**：消耗 FE 能量对设定范围内的生物实体（如牛挤奶、剪羊毛保留染色、鸡产蛋、鱿鱼墨囊等）进行生物产物与流体提取，内置实体冷却机制与幽灵刷怪蛋过滤支持，可用扩展升级卡进行方块升级。
- **流体混合器界面与配方重构 (`jdte:fluid_mixer`)**：重绘混合器 GUI 界面与进度指示箭头（`mixer_arrow.png`），将催化剂槽位优化至中心正上方垂直对齐，提供明确的左右输入罐与产物罐悬停提示，同步对齐 JEI 配方显示与点击区域，并补全 Patchouli 与 GuideME 手册条目。
- **高级升级存储器多物品翻页支持**：当玩家背包或饰品栏中携带多个高级升级存储器时，机器侧栏面板底部新增翻页控制控件 `[ < ]  X / Y  [ > ]`，支持即时切换不同存储器；机器升级槽 Shift-点击向存储器转移升级卡时，当前存储器满载会自动顺延存入下一个未满的存储器。
- **顶级时间手杖 DYNA 解耦修复**：修复在未安装 JustDynaThings 时顶级时间手杖无法正常使用的依赖问题。

#### v0.6.1.0 — 2026-10-01

引入高级升级存储器与机器面板侧栏吸附、时间手杖实体加速升级、以及高级与扩展实体加速器的功能更新版本，适用于 Minecraft 1.21.1、NeoForge 21.1.216+、JDT 1.5.7+ 和 Java 21。完整说明：[0.6.1.0 发布说明](docs/releases/0.6.1.0.md)。

- **高级升级存储器 (`jdte:advanced_upgrade_storage`)**：专为 JDT 及 JDTE 升级卡设计的 36 格（6×6）增强型便携存储容器，支持单格最高 64 堆叠、防嵌套保护与 Curios 饰品栏穿戴。玩家背包或饰品栏携带时，打开任意 JDT/JDTE 机器界面会自动在界面旁吸附展开 6×6 升级管理面板，支持左键、Shift-左键等方式在存储器与机器升级槽之间直接无缝双向转移升级卡。
- **实体加速器与扩展实体加速器 (`jdte:advanced_entity_accelerator`, `jdte:extended_entity_accelerator`)**：新增高级与扩展实体加速器，消耗时间流体与 FE 能量直接加速设定范围内的生物实体（LivingEntity）。加速子 tick 期间自动挂起抑制实体的 AI 寻路、位移和碰撞推挤，使实体平稳加速内部成长、繁殖、药效等生物 tick 而不发生狂躁乱窜。支持幽灵刷怪蛋黑白名单过滤，并自动排除玩家。
- **实体加速升级 (`jdte:entity_acceleration_upgrade`)**：时间手杖（顶级）专属锻造/合成升级卡，安装后可右键直接加速生物实体，加速期间目标生物 AI 自动静止挂起。

#### v0.6.0.3 — 2026-09-30

引入升级存储器与能量过载升级、并统一温室作物生长缩放的功能更新版本，适用于 Minecraft 1.21.1、NeoForge 21.1.216+、JDT 1.5.7+ 和 Java 21。完整说明：[0.6.0.3 发布说明](docs/releases/0.6.0.3.md)。

- **升级存储器 (`jdte:upgrade_storage`)**：专为 JDT 及 JDTE 升级卡设计的便携式存储容器，提供 20 格（5×4），内部升级卡支持单格最高 64 堆叠，具备独立定制 GUI、防嵌套保护、智能快速移动与完整的物品 Capability 支持。
- **能量过载升级 (`jdte:energy_overload_upgrade`)**：高级与扩展能量传输器专属升级（限装 1 张），彻底取消单 tick 传输上限与 ME 提取配额限制，支持单 tick 内无上限瞬时倾泻能量。
- **温室作物生长速率一致性修复**：修复温室大棚中原版作物与神秘农业作物在加速与升级加成下生长速率不一致的问题，统一了二者的推进尺度与倍率计算。

#### v0.6.0.2-fix1 — 2026-09-27

修复扩展经验存储器界面显示问题的热修复版本，适用于 Minecraft 1.21.1、NeoForge 21.1.216+、JDT 1.5.7+ 和 Java 21。完整说明：[0.6.0.2-fix1 发布说明](docs/releases/0.6.0.2-fix1.md)。

- **扩展经验存储器**：移除了 `ExtendedExperienceHolderBE` 中多余的 `FilterableBE` 接口及过滤数据。修复了白名单与 NBT 对比按钮与“仅主人”和“目标等级”按钮重叠的问题，并移除了横穿经验进度条的多余过滤槽位。

#### v0.6.0.2 — 2026-09-27

0.6.0 系列的时间加速器性能与稳定性优化版本，适用于 Minecraft 1.21.1、NeoForge 21.1.216+、JDT 1.5.7+ 和 Java 21。完整说明：[0.6.0.2 发布说明](docs/releases/0.6.0.2.md)。

- **时间加速器性能优化**：重写 `TimeAcceleratorBE` 与 `AdvancedTimeAcceleratorBE` 的 `canRun()` 资源就绪检查，在无时间流体或 FE 能量时不再向调度器提交工作，彻底消除空转时的区块扫描与方块实体遍历开销。引入方块实体机器目标缓存 `MachineTargetCache`（由 `timeAcceleratorMachineRefreshInterval` 控制刷新，默认 20 tick / 1 秒，区域变化即刻失效），消除 95% 以上的每 tick 区块迭代。未配置过滤卡的加速器走 O(1) 极速放行，不再调用虚假玩家与 `getCloneItemStack`；已配置过滤卡的加速器增加 `BlockState` 判定缓存。
- **视觉特效网络包优化与断连防崩**：移除 `TimeAcceleratorEffectEntity` 服务端每 tick 数据包广播，改为客户端本地平滑衰减、服务端按需续期，并提供 `timeAcceleratorEffectsEnabled` 开关可完全禁用特效实体；为特效广播增加安全保护，避免客户端断开连接时的网络异常（`ReportedException: Sending packet`）导致机器停摆或服务端崩溃。

#### v0.6.0.1 — 2026-09-25

0.6.0 系列的命名与包结构规范化版本，适用于 Minecraft 1.21.1、NeoForge 21.1.216+、JDT 1.5.7+ 和 Java 21。完整说明：[0.6.0.1 发布说明](docs/releases/0.6.0.1.md)。

- **命名规范**：统一事件驱动类的语义后缀（`*Events` / `*Manager` / `*Helper` / `*Handler`），把运行时 Manager 从 `common/blockentities` 迁入独立的 `common/manager` 包，JEI 与 Jade 插件归位到 `client/`，`jdte-ae` 附属统一大写 `AE` 缩写，屏幕类 lang key 统一为 `jdte.screen.*` 前缀，`fluidbar.png` 更名 `fluid_bar.png`，修复 `en_us.json` 中混入的中文字符与冗余的 "Entity" 后缀，补充缺失的 `entity.jdte.time_accelerator_effect` 翻译，并更新模组描述。注册表 ID 与 config 字段名保持不变，存档、数据包与玩家配置完全兼容。完整规范已固化到 AGENTS.md。

#### v0.6.0-fix1 — 2026-09-25

0.6.0 系列热修复版本，适用于 Minecraft 1.21.1、NeoForge 21.1.216+、JDT 1.5.7+ 和 Java 21。完整说明：[0.6.0-fix1 发布说明](docs/releases/0.6.0-fix1.md)。

- **温室 JEI 性能**：Botany Pots 作物枚举按 RecipeManager 缓存，并在配方同步、`/reload`、客户端关卡卸载和服务器停止时失效，JEI 重建不再在每次进世界或 `/reload` 时全量重算 Botany Pots 作物。自定义作物的土壤兜底查找改为按 Soil 备忘录化（每个 Soil 只全量扫描一次注册表），保持原首个匹配结果不变。
- **修复 — Draconic 稳定刷怪笼**：`StabilizedSpawnerLogic` 访问器改为声明确切的 `TileStabilizedSpawner` 字段类型以使 mixin 正常应用；此前 `Object` 描述符匹配不到候选成员，导致 mixin 应用失败、放置刷怪笼即崩溃。`SpawnerMixin$DraconicSpawnerMixin` 已注册进 `mixins.jdte.json`，反射失败时回退默认生成数量，并由契约测试覆盖元数据。
- **彩蛋材质**：隐藏的 `2i` 槽位贴图切换升级为正式 512x512 材质，经 `EasterEggMipmapTexture`（CPU mipmap 链 512→16 + 三线性过滤）渲染，替换 0.6.0 的占位贴图。

#### v0.6.0 — 2026-09-25

正式发布 0.6.0，适用于 Minecraft 1.21.1、NeoForge 21.1.216+、JDT 1.5.7+ 和 Java 21。完整说明：[0.6.0 发布说明](docs/releases/0.6.0.md)。

- **AE2 完整 Grid 加速**：正式发布匹配版本的 `jdte-ae` 附属，为分子装配室及兼容生命周期设备提供完整 Grid 加速。
- **生物工厂可靠性**：输出会在物品和流体容量满足前持久化等待，避免输出受阻或重启时重复扣费、丢失产物。
- **机器兼容**：补充高级凝胶发生器到扩展凝胶发生器的转换支持。
- **战利品制造机稳定性**：每次战利品生成完成后显式清理临时生物实体，避免连续运行或时间加速时对象持续累积。
- **顶级传送枪易用性**：维度切换改为独立分页选择页面，每页显示 8 个排序后的维度，并保留未保存的名称和坐标输入。
- **文档**：当前版本和双语游戏内指南统一更新为 0.6.0，pre6 说明继续作为历史记录保留。

#### v0.6.0-pre6— 2026-09-09

详细英文说明、兼容性和升级指南：[pre6 release notes](docs/releases/0.6.0-pre6.md)。

- **修复 — AE 加速与真实倍率**：现在可以识别没有原版方块实体 ticker 的分子装配室。标称 `X` 倍包含原生 tick，持续加速器只请求 `X - 1` 个额外周期，不再错误乘以配置持续秒数；完整 Grid 工作也不再受普通 4096 次执行预算限制而形成“假 1024x”。FE 或时间流体不足时整批不执行且不扣费，不再部分缩小倍率。
- **新增 — JDTE-AE 完整 Grid 附属**：独立 `jdte-ae` Jar 重复执行完整的 AE2 Server Start、Level Start、Level End 和 Server End 生命周期，使分子装配室、合成 CPU、样板供应器及遵循该生命周期的附属设备共同推进。范围命中任一在线且已启动的节点即可选择整个 Grid，同 Grid 多节点不会重复计算同一台加速器；标称 1024x 每真实 tick 恰好执行 1023 个额外 Grid 生命周期，并可能显著提高 MSPT。客户端和服务端都必须安装相互匹配的 JDTE-AE 与 JDTE，以及 AE2 19.2.17+。ExtendedAE 只用于开发验证运行时，不是发布硬依赖。
- **修复 — 发电机升级**：辅助类移出 Mixin 专用包，避免煤炭发电器安装发电机升级后在燃烧燃料时崩溃。
- **修复 — 机器掉落**：保留 JDT 原生的经验、速度、偏移等设置，同时避免将已单独掉出的物品与升级重复保存在方块物品中。
- **修复 — 扩展无线传电器**：自身能量查询直接使用内部存储；已移除的目标安全返回空值。
- **修复 — 炼药机自动化**：新机器默认开启燃料输入，索引 4 支持无方向访问；批量烈焰粉不会进入无关材料槽，锁定的力量药水材料仍可补充。内置自动输入遵守燃料开关和升级规则，旧存档的开关设置继续有效。
- **性能 — Botany Pots**：普通作物仅遍历声明的土壤材料，保留自定义作物兼容后备逻辑，消除普通作物的全物品注册表扫描。
- **修复 — 战利品 JEI**：数据包同步时读取当前运行时战利品表，支持 LootJS 修改条目后通过 `/reload` 刷新预览及嵌套战利品表。
- **调整 — 顶级传送枪**：手动坐标同维度为 25 mB/格，上限 25,000 mB；跨维度为 500 mB。快捷保存与返回上一位置继续使用 JDT 计费。
- **修复 — 战利品制造机内存增长**：通过 NeoForge 假玩家工厂复用每个维度的专用身份，避免每次生产都创建新的假玩家连接。
- **新增 — 时间工具输入**：短按保持在首个目标，长按默认 250 毫秒后允许转向后续目标；松开绑定的鼠标或键盘按键后重置，可配置等待时间。工具加入原版时运/精准采集适用标签。
- **文档**：补齐扩展机器指南条目，同步中英文说明和生成的 Patchouli 页面。

#### v0.6.0-pre3
- **修复**：高级机器复制器现在会复制机器内已安装的升级，并要求玩家背包中每张升级卡都有一张匹配物品。缺少任意升级时会原子拒绝粘贴，不会发生部分扣除。
- **修复**：时间加速器调度现在会根据当前 FE 与时间流体余额，将每批工作限制在可负担的最大数量，避免资源不足时丢弃本可执行的工作。
- **修复**：AE 提取锻造升级配方序列化现在复用稳定的单例编解码器，确保配方解码与网络同步一致。
- **验证**：新增升级持久化、背包消耗、原子拒绝、加速器资源负担和配方序列化回归测试。

#### v0.6.0-pre2

- **新增**：添加能量酿造升级（`jdte:energy_brewing_upgrade`），高级炼药机专属升级（最多 1 张）。安装后酿造燃料改由 FE 支付：每次充能消耗可配置的 `energyPerBlazePowder` FE（默认 5,000），提供与一个烈焰粉相同的 20 次酿造，烈焰粉槽随之停用，无需再外接烈焰粉。创造升级会豁免该费用。
- **文档**：新增中英文 `KUBEJS.md` 与 `KUBEJS_EN.md`，包含内容开关、温室、生物工厂、战利品制造机的完整 KubeJS 示例与重载说明。
- **新增**：添加修复护符（`jdte:repair_talisman`），一件等价交换风格的修复物品：放在背包任意位置（主背包、盔甲栏或副手）即可工作，全部受损工具、武器与盔甲每件每周期修复 5 点耐久，默认每 4 刻一个周期（每秒 25 点——远快于等价交换原版）。修复消耗 FE——默认每点耐久 10,000 FE，从玩家背包中已充能的能量物品抽取；速率、周期与费用均可在 `jdte.repairTalisman` 配置中调整（费用设 0 为免费），护符自带附魔光效。配方为蚀空合金块与时间水晶块。

- **修复**：物品接收器不再抽取物品类型已被列入黑名单的物品——即使组件级比对无法命中也会按物品类型兜底拒绝。修复了深度怪物学习机器的数据模型（组件随数据积累持续变化）在黑名单中仍被抽走的问题。
- **变更**：AE 输出升级现可安装到任意 JDT/JDTE 机器（此前仅限已配置物品或流体输出路由的机器），并按默认 5 刻的固定节奏回流产物，可通过新配置 `jdte.aeOutput.returnInterval` 调整。回流物品通过真实 AE2 ME 存储写入，终端、总线与合成供应器都能立即检测到。

- **新增**：生物粉碎机现已兼容龙之研究的稳定刷怪笼。粉碎机放在稳定刷怪笼正上方时，会消费其原生生成周期（尊重档位的玩家需求与延迟时序），按档位生成数量换算掉落与经验流体，并重置刷怪笼计时而不生成实体。与现有的混沌守护者支持一样，依赖可选的龙之研究模组。

#### v0.5.9

- **新增**：加入 AE 合成读取升级（`jdte:ae_crafting_read_upgrade`）。将卡片放入 AE2 无线访问点的 linking 输入槽完成绑定，再安装到兼容机器的标准或扩展升级槽。绑定的 AE2 网络存在活动合成任务时机器自动运行；未绑定、访问点离线或未加载、网络启动中或没有进行中的合成任务时暂停，网络恢复且出现任务后自动继续。AE2 仍为可选依赖。

- 见上方英文发布说明。

#### v0.5.9-alpha4

- See the English release notes above.

#### v0.5.9-alpha3

- See the English release notes above.

#### v0.5.9-alpha2

- **文档**：加入完整的可选 Patchouli 双语手册版本，以 GuideME 页面为唯一来源生成，每种语言包含 6 个分类与 37 个条目。
- **文档**：补齐顶级传送枪、大型流体储罐、时间多功能工具、五级太阳能板、创造温室大棚及全部温室矩阵部件和增强的 GuideME/Patchouli 说明。
- **校验**：构建时检查全部 JDTE 静态注册物品均能映射到 GuideME 页面、中英文物品映射一致，并确保生成的 Patchouli 资源没有漂移。
- **修复**：温室精华转换现在能正确排空超大来源堆栈，不再残留超出普通堆叠上限的输入。
- **修复**：GuideME 转换到 Patchouli 时会保留结构化 Markdown、长段落、首页文本和围栏命令示例。
- **已知情况**：部分新增物品尚无最终贴图，因为画师还未完成剩余美术资源。

#### v0.5.9-alpha1

- **合并**：整合 `lhy/v0.5.7` 分支最新的机器数值缩放、平衡性、大容量界面同步、专用服务器安全与高倍率加速性能修复。
- **已知情况**：部分新增物品尚无最终贴图，因为画师还未完成剩余美术资源。

#### v0.5.8

- **新增**：加入需要 FE 运行的多功能时间工具，自动兼具镐、铲、斧和锄的交互，并支持蚀空合金组合工具的全部 JDT 升级。内部可存储 500,000 FE 和 1000 B 时间流体，提供 1/2/4/16/256/1024 倍挖掘档位；加速档每成功破坏一个方块消耗与倍率相同的 mB，流体不足时整次降为 1 倍且不部分扣液。
- **新增**：加入 AE 加速升级。初级、高级和扩展高级时间加速器每台最多安装 1 张；只有安装此卡的加速器会向 AE2 `IGridTickable` 设备贡献倍率，取出卡片会清除该机器保留的 AE2 加速工作。
- **新增**：加入时间定格器与扩展时间定格器。消耗时间流体与 FE 定格所在维度的昼夜时间（主世界同时定格当前天气），界面提供两个独立开关分别控制时间与天气定格，支持红石控制，创造升级免除全部消耗；权限 4 的 `/jdte timefreezer list` 指令列出所有已加载机器并提供可点击传送坐标。
- **新增**：加入顶级传送枪，为 JDT 高级传送枪的增强版。使用传送流体并配备 1000 B 单个大型储罐；传送槽位无上限，通过按 V 打开的分页轮盘管理；槽位编辑支持手动坐标与服务器注册表内全部维度（含模组维度）选择；按槽位计费（手动坐标槽同维度 10 B/米上限 500 B、跨维度 1000 B；快捷添加槽沿用 JDT 原距离规则）；并提供可配置的传送维度黑名单。
- **新增**：加入大型流体储罐，容量 1000 B，操作逻辑与 JDT 原版流体罐一致，并新增第四档填充模式（关闭 / 仅 JDT / 仅 JDTE / 全部）自动填充背包容器；注册独立 Curios 饰品槽位 `big_fluid_tank` 并自动分配给玩家。
- **变更**：NeoForge 升级到 21.1.216；附魔描述依赖固定为兼容版本。
- **修复**：缺失的 `justdirethings.fillmode.jdteonly` 本地化、英文语言文件 BOM 损坏、水晶培育机 `ItemStack.is(TagKey)` 编译错误。

#### v0.5.7

- **新增**：加入矿物清单与矿物提取机。群系矿物配置在数据包重载时缓存，支持归一化估算权重、数据包覆盖、经验/时间双流体、烧炼、过滤、分页输出、自动 I/O 和最高 64x 的合并式生产。
- **新增**：加入 3×3×2 大型矿物提取机，提供 4 个合并权重的矿物清单槽，基础产能为普通矿机 4 倍。17 个无状态结构部件以 O(1) 方式定位控制器，能力与自动 I/O 仅通过结构外边界提供。
- **架构**：标准矿石放置仅通过公开 Codec 分析，不使用反射；机器 Tick 只查询服务器索引，自定义 Feature 可通过 `jdte/mineral_sources` 数据包条目声明。
- **安全**：生产前模拟完整输出批次，成功后才扣除资源；过期清单会停机，重新记录后方可继续。
- **新增**：加入高级能量传输器，提供 8 个升级槽，支持可配置三维 FE 输送、过滤、玩家绑定及 JDT 风格的渲染和操作。
- **性能**：采用有界增量目标扫描、能力缓存、公平轮询和批量需求处理；超频仅提高传输预算，不增加扫描或目标尝试次数。
- **兼容**：加入可选的 Applied Flux ME 网络取电、绑定玩家跨维度原版与 Curios 装备充电，以及 Jade 网络和玩家状态显示。
- **界面/模型**：JEI 与 EMI 现在会避让 JDTE 扩展面板；优化高级能量传输器状态文字；重做矿物清单及两种矿机界面；大型矿物提取机改用开放式工业钻探平台模型，并提供完整的物品栏/GuideME 整机预览。
- **修复**：时间手杖的临时加速工作不再残留到矿物提取机后续正常 Tick。
- **修复**：大型多方块控制器与部件现在会正确提供并刷新物品、流体和能量能力；其结构部件及水晶培育机也支持流体桶交互。
- **修复**：流体容量降低时保留超出容量的已有流体，容器与点击器流体转移会回填目标未接收的余量。
- **修复**：战利品与刷怪蛋客户端同步处理不再导致专用服务器加载客户端类。

#### v0.5.6

- **新增**：加入 3×3×2 生命合成舱，提供植物、蛋白和富集三档配方，用于生产生命流体。
- **新增**: 加入 3×3×2 大型温室大棚, 相较于温室大棚 9 倍工作速率。
- **新增**: 加入可选的 Productive Bees 生命流体蜜蜂生产链。
- **新增**: 温室大棚原生支持 Botany Pots 作物发现及逐次随机掉落生成。
- **性能**: 优化温室大棚加速时性能。
- **更改**: 容量升级放入温室大棚后可提高输出槽堆叠数量。
- **更改**: 简化部分机器指南/tooltip描述。
- **更改**: 更改部分物品模型和贴图。
- **移除**：移除时间加速器按 MSPT 暂停的逻辑及目标 MSPT 配置，改由固定执行与扫描预算限制负载。
- **修复**：扩展破坏器可用机器电量为工具充电；
- **修复**：生物粉碎机可正确完成末影龙击杀与战斗状态；
- **修复**：生物工厂会保留蜜蜂笼的基因 NBT。
- **修复**：生物工厂兼容资源蜜蜂模组的抽蜂。

#### v0.5.5

- **新增**：加入水晶培育机，可调 1-512x 催生或通过超频/创造升级达到 1024x，支持 9 槽自动采收、8 个升级槽、时运 VIII，并通用兼容原版、JDT、AE2、Data Energistics、AE2 附属和 Just Dyna Things 母岩。
- **新增**：加入水晶培育机专用精准升级，沿用原版精准采集逻辑，并与时运升级互斥。
- **新增**：加入温室大棚，提供 4 个可复用且可堆叠的植物模板、4 株植物渲染、16-64 个分页输出槽、通用作物/花朵/树苗支持、时运 III、JEI 配方及 Mystical Agriculture/Agradditions 兼容。
- **新增**：加入生物工厂，支持可复用动物或 Productive Bees 样本、3 个材料输入、4 条独立流体路线、8-32 个物品输出槽、可调 1-32x 或 64x 运行、数据驱动物产物、JEI 配方及客户端缓存生物渲染。
- **新增**：加入生命繁育器，提供繁殖与成长、仅繁殖、仅成长三种模式，4 格饲料输入、8 格掉落物回收输出、可调 1-32x 生物时间推进、超频/创造瞬间结算，并支持范围、红石、自动 I/O、标准 `Animal` 模组生物及有界实体/掉落物处理。
- **生命繁育器**：新增村民繁殖与成长支持、按刷怪蛋实体类型生效的黑白名单过滤、JDT 原生能量条、紧凑的 2x2 饲料和对齐的 4x2 输出布局，并按繁育时间换算生命流体成本；修复调用 JDT 私有容器方法导致的 Shift 崩溃，禁止管道抽取饲料，修复容量升级后的能量条比例，将流体倍率设为 10 倍，并跳过不必要的实体/掉落物扫描、过滤遍历、脏数据保存和客户端同步。
- **生命提取器**：超过 100 生命值后，每增加一个 100 点生命值区间都会应用可配置的边际产率衰减，默认每档降低 10%，同时保持档位边界处总产量连续增长。
- **新增**：加入工厂打包机和便携工厂包裹，可事务化迁移范围内容。UUID 世界压缩记录会保留方块、含物品的方块实体、非玩家实体树及方块/流体计划 Tick；包裹支持缓存式真实方块模型预览、右键定位、Alt 滚轮水平旋转、内部绝对坐标重写、AE2 公开移动策略、有界回滚/重启续作及异步 I/O。
- **工厂打包机**：可配置基础 X/Y/Z 半径由 5 提高到 10，范围升级从新的基础值继续扩展；单轴长度和范围体积的新默认上限分别提高到 128 格与 1,000,000 格。
- **时间加速器**：三档加速器改用共享调度器，支持重叠倍率累加、按区块发现目标、保留虚拟 Tick、不因 MSPT 过高暂停的每 tick 固定执行/扫描预算，以及 AE2 `IGridTickable` 加速。初级为 16x/32x，高级最高 64x/128x，扩展最高 512x/1024x，时间流体成本固定为 1x/2x/5x 档位。
- **水晶培育机**：普通母岩使用有界的 AE2 晶体催生器式强制随机刻；Just Dyna Things 耗资源母岩会获得其实际所需的 FE 与时间流体。独立缓存与轮询预算保证混合范围公平运行并降低开销。
- **温室大棚**：支持 1-32x 或 64x 运行、成熟方块掉落表主副产物、堆叠密度消耗、产物直接生成到相邻容器、自动 I/O、原生四方向连接模型和有界批量结算。
- **生物工厂**：Productive Bees 兼容遵循高级蜂箱产出、产量与工作条件基因、四档产量升级、Omega 蜜脾块产出，以及精确物品/方块/流体/实体授粉规则。Ribbeet 等实体型蜜蜂可识别带正确组件的琥珀块，并支持反向实体标签。
- **机器调整**：高级炼药机新增烈焰粉输入开关及可选 AE2 样板供应器保护。凝胶发生器完整支持 Just Dyna Things 能量凝胶与创造凝胶，并仅向外部开放有效产物槽抽取。范围屏蔽器围困模式新增六种目标模式，并加入基于公开事件、无需 Mixin 或反射的消音模式，可屏蔽服务端及客户端本地定位声音；实时方块实体校验可防止拆除后旧消音场残留，退磁与消音默认耗能均为 1 FE/tick。
- **GuideME**：补充中英文指南缺失的机器、升级、配方、图片和结构化资源表格。
- **修复**：范围预览现在使用实际作用范围与偏移范围进行渲染裁剪，避免大型实体抑制器和范围屏蔽器的预览在重进世界后或机器方块位于视锥外时消失。
- **修复**：补充 Jade 已安装升级配置翻译，并修正仅暴露维护型方块实体 Ticker 的 AE2 附属机器加速路径。
- **修复**：恢复扩展高级方块破坏器、方块替换器、流体收集器、流体放置器和传感器的设定范围执行及可修改目标队列；高级物品拾取器新增有界轮询收集已有掉落物，并仅在 ME 接口缓冲无法完整接收时绕过缓冲直传网络。
- **修复**：将共享 GUI 槽位布局加载从客户端专用代码迁移到共通代码，并通过 classpath 读取模组内置布局，修复专用服务器打开物品发送器、物品接收器、温室大棚或战利品制造机菜单时崩溃的问题。
- **易用性**：完成双角点框选后，蚀空合金扳手可对准边界面使用 Ctrl+滚轮单独扩大或缩小该面，范围最小保持 1 格，并沿用 Create 在选区内部反转滚轮方向的交互。


#### v0.5.4

- **配方**：新增蚀空合金扳手合成配方。
- **新增/平衡**：新增凝胶发生器专用的时运升级。
- **新增**：加入实体抑制器。提供抑制实体更新、禁止实体生成/加入世界、禁用实体渲染、禁用方块实体渲染和禁用客户端粒子五种模式。实体模式支持敌对生物、被动生物、所有生物、指定实体类型、非生物实体和所有类型。
- **新增**：新增范围屏蔽器，提供围困与退磁两种模式。围困模式下生物仅可在范围内活动，退磁模式可屏蔽玩家磁铁但允许机器收集。
- **新增**：新增高级物品拾取器，提供 8 个标准升级槽。机器在掉落物加入世界前将其拦截，直接写入朝向一侧的相邻容器。支持拾取精妙存储超大掉落物，以及ME 接口、ExtendedAE 扩展接口和超大接口直接写入ME 网络。
- **新增**：手持升级卡蹲下右键 JDT 或 JDTE 机器，可在手中数量允许时尽量填充所有有效普通或专用升级槽。启用 FTB Ultimine 时，会按顺序为当前选区中的合格机器尽量填充。
- **新增**：蚀空合金扳手可通过两次左键设置角点框选区域，使用 JDT 范围效果预览并实时显示 X/Y/Z 尺寸，随后左键可调范围机器即可精确写入。Shift+左键取消框选，服务端会校验机器半径与偏移上限。两个角点选定后框选会保持锁定，成功应用后仍保留预览，可将同一范围复制到多台机器；只有 Shift+左键才能清空。
- **Jade**：机器信息栏现在会显示已安装的普通和专用升级，包括物品图标、本地化名称及合并后的数量。
- **兼容性**：蚀空合金扳手可旋转或安全快捷拆除其支持的方块。
- **兼容**：物品发送器和接收器现在会优先查询带方向的物品能力，再回退到无方向能力，可按 Mekanism 机器配置的输入/输出面正常交互；tooltip 中的可用模式提示已改为灰色。
- **自动 I/O**：方向按钮现在按“关闭、自动输入输出（默认颜色）、自动输入（橙色）、自动输出（蓝色）”循环，机器实际路由不支持的模式会被跳过。
- **性能**：自动 I/O 单次传输量更改为 10,000 件物品或 1,000,000 mB/tick；物品/流体发送器和接收器默认更改为64 件或 20,000 mB/tick，安装超频或创造升级后传输速度加快。
- **命名**：初级、高级和扩展“流体放置器”改为“流体发送器”。
- **修复**：高级物品拾取器升级槽现在只接受并提示范围升级和过滤升级。
- **性能**：降低机器范围预览性能损耗。
- **修复**：修复蚀空合金扳手新版 FTB Ultimine 不兼容，导致范围调整失效。

#### v0.5.3

- **GUI**：机器 GUI 改为固定嵌入式升级面板，不再使用可拖动弹窗。4 槽机器使用右侧 1x4 面板，8 槽机器使用左右两个 1x4 面板；空升级槽现在显示可用升级类型、当前数量、上限、机器不兼容状态，以及超频/降频互斥提示。调整大部分机器布局。
- **新增**：为具备真实物品或流体 I/O 的机器加入绝对方向自动输入输出面板。
- **新增**：新增战利品制造机。它使用可复用刷怪蛋作为生物模板，消耗生命流体、时间流体和 FE，生产对应生物战利品。支持红石控制、自动输入输出、4 个刷怪蛋输入、分页输出、8 个标准升级槽、容量升级和最多 3 张抢夺升级。
- 可在同一轮进度中并行处理所有已放入的刷怪蛋。消耗按参与刷怪蛋计算，完成后只按成功产出的项目扣除对应生命流体、时间流体和 FE。
- 抢夺升级现在会在战利品表随机后应用可配置额外复制掉落，并按可配置百分比提高生命/时间流体消耗，默认每张抢夺升级 +50%。
- Boss 与兼容处理：凋灵和远古守卫者刷怪蛋流体消耗为 10 倍，末影龙为 100 倍；凋灵配方包含下界之星；龙之研究末影龙制造结果包含龙心和按配置计算的龙尘。
- **新增**：高级生物粉碎机通过原版物品掉落路径在被击杀实体位置生成捕获的战利品；扩展生物粉碎机会在有空间时写入分页输出库存，并可通过容量升级扩展有效输出容量。
- 生物粉碎机经验流体改为按实体最终修正后的经验奖励计算，包含神化刷怪笼“回响”等效果，且不会生成经验球。
- 生物粉碎机刷怪笼集成会在实体创建前接管刷怪周期，保留原版/神化刷怪数据和延迟逻辑，捕获完整虚拟死亡；机器无法处理时仍由原刷怪笼逻辑继续执行。
- 生物粉碎机和生命提取器敌对/友好模式现在按敌对实体类型判断，不再依赖当前 AI 攻击状态。
- **新增**：新增生物粉碎机可选龙之研究混沌守卫兼容，通过服务端配置分别控制破坏水晶和假玩家归因致命攻击。
- **新增**：灌注机可使用能唯一标识生物的一整组掉落物、64 B 生命流体和 100,000 FE 自动合成对应刷怪蛋。
- 新增 JDTE 凋灵、末影龙、远古守卫者刷怪蛋灌注配方，使用对应 Boss 精华和 64 B 生命流体。通用扫描排除凋灵，避免重复生成下界之星配方。
- 刷怪蛋灌注配方只通过单一路径注册到 JEI，不再重复，并优先显示在灌注机配方列表中。凝胶发生器、灌注机和炼药机配方提供稳定 ID，JEI 书签按钮可正常使用。
- 灌注机现在可通过 NeoForge 物品流体能力填充兼容流体容器，包括桶、其它模组容器、玻璃瓶装水，以及蜂蜜类流体制作蜂蜜瓶。
- 生命苹果现在可无上限永久累计提升最大生命值、护甲和护甲韧性；tooltip、JEI 信息页和 GuideME 已更新，tooltip 为红色，GuideME 使用表格说明成长计算。
- **新增**：新增高级炼药机，包含 3 个瓶子输入、6 个有序材料步骤、烈焰粉燃料、3 个产物输出、水槽、时间流体槽、能量条、红石控制、速度控制和槽位 tooltip。
- 酿造流程像原版炼药台一样每个服务端 tick 推进，支持有序多步链路、服务端确认的材料槽锁定、瓶子/产物槽 GUI 单堆叠限制，以及面向瓶子/材料/燃料输入和产物输出的受限自动化语义。
- 高级炼药机时间流体费用按相对原版 400 tick 酿造步骤节省的 tick 计算，原版速度不消耗时间流体。
- 高级炼药机 JEI 配方页尽量显示从玻璃瓶和水开始的完整酿造链路，合并同一阶段的等价材料，支持装水配方、催化剂注册和点击进度箭头跳转。
- **新增**：新增蚀空合金扳手。普通右键像 JDT 核源铁扳手一样旋转机器，蹲下右键可搬运支持的机器并保留机器数据；可选 FTB Ultimine 支持批量旋转或搬运选区机器。
- 蚀空合金扳手滚轮调节范围现在要求手持扳手并按住“扳手范围修饰”键，可同时调节范围机器 X/Y/Z 半径，显示绿色当前/最大范围提示，并已写入 GuideME。
- **修复**：为 JDTE 流体机器加入右键流体容器交互。
- **修复**：修复过滤翻页逻辑，包括动态槽位索引、可用页数减少时自动回到有效页、页码样式和翻页按钮尺寸/位置。
- **修复**：生物粉碎机击杀现在使用缓存假玩家、真实武器/抢夺上下文和最终 NeoForge 掉落事件，保留其它模组调整后的掉落，同时避免锋利直接击杀把重复掉落物生成到世界中。未知模组实体不再生成伪造兜底掉落。
- **修复**：生命提取器现在直接移除目标，只产生生命流体，不产生普通掉落物或经验；产量依据目标当前生命并走可配置换算，通过扩大单次批处理提高速度，不额外增加范围扫描次数。
- 高级/扩展生命提取器和生物粉碎机保留正常挖掘硬度，但设为凋灵级不可爆破。
- 凋灵精华基础掉落概率为 5%，末影龙精华基础掉落概率为 10%；抢夺只在成功触发精华后影响数量。JEI 信息页说明了 Boss 精华和当前灌注用途。
- **修复**：修复扩展高级投掷器、扩展高级点击器设置显示初始化。
- **修复**：修复扩展传感器打开时游戏崩溃。
- **修复**：新增凝胶发生器和灌注机 JEI 分类及进度箭头跳转。凝胶发生器读取 JDT 凝胶扩散配方，凝胶槽标记为不消耗，并显示紧凑物品/流体配方页和能耗条。
- **新增**：抢夺升级和锋利升级现在会显示在 JDTE 创造标签页；生物粉碎机专用锋利/抢夺升级槽和目标模式控件重新布局。
- **平衡**：时间加速器时间流体消耗默认按 JDT 时间手杖效率折算，并可通过 `timeAcceleratorFluidCostMultiplier` 和 `/jdte timeaccelerator fluidCostMultiplier <value>` 调整。


#### v0.5.2
- **修复**：扩展投掷器 GUI 崩溃 — 构造函数设置 `MACHINE_SLOTS=9`，`getMachineHandler()` 自动扩展旧存档的 1 槽 handler 到 9 槽。
- **修复**：为所有 JDTE 机器注册 `Capabilities.ItemHandler.BLOCK`，使外部管道（如 Mekanism）可以交互。

#### v0.5.1
- **GuideME**：修复中英文双语页面显示 — 默认语言页面移至根目录，英文页面移至 `_en_us` 目录。
- **GuideME**：新增生命提取器和灌注机的中英文文档。
- **修复**：`life_fluid_block` 缺少 blockstate 和 model 导致的警告。
- **修复**：`basic_glue_activator` 配方中未定义的 `L` 符号。
- **修复**：GuideME 中 5 个 `item_ids` 冲突警告。
- **流体条**：统一所有机器的流体条到右侧（偏移量 204）。
- **过滤系统**：过滤槽位置恢复为 JDT 默认（8,54）；安装过滤升级后增加翻页功能（上一页/下一页按钮和页码显示）。
- **过滤状态**：通过 `FilterPagePayload` 网络包同步到服务端。
- **修复**：时间加速器过滤逻辑 — 空过滤槽时白名单模式不再加速所有方块。
- **模式按钮**：用自绘贴图按钮替换原版 Button，支持敌对/友好/全部三种模式。

#### v0.5.0
- **修复**：全局过滤槽 bug — 一台机器的配置不再导致所有机器的过滤槽消失。
- **修复**：12 台机器的 blockstate JSON 缺少旋转变换 — 扳手旋转现在视觉生效。
- **GUI**：升级弹窗和过滤弹窗增加原版 `container/slot` 槽位边框渲染。
- **GuideME**：新增英文翻译（14 页），中文页面移至 `zh_cn/` 目录。
- **修复**：`fluid-stabilizer.md` 导航位置冲突。

#### v0.4.0
- **新增**：生物粉碎机（高级和扩展） — 杀死生物产生掉落物和经验流体，支持抢夺和锋利升级。
- **新增**：生物粉碎机可放置在刷怪笼上方拦截刷怪逻辑。
- **新增**：BOSS 精华物品 — 凋灵精华、末影龙精华、远古守卫者精华。
- **新增**：抢夺升级和锋利升级卡。
- **新增**：SpawnerMixin — 拦截刷怪笼逻辑。
- **新增**：可配置系统 — 支持游戏内 Mods > Config 编辑。
- **新增**：生命提取器（高级和扩展） — 从范围内生物提取生命流体。
- **新增**：灌注机（高级和扩展） — 使用凝胶和物品进行灌注加工。

#### v0.3.0
- *（未记录详细内容）*

#### v0.2.0
- **新增**：9 种升级卡 — 扩展到包含过滤升级和创造升级。
- **新增**：3 种时间加速器等级 — 初级、高级、扩展高级。
- **新增**：扩展高级时间加速器支持 8 个升级槽。
- **新增**：6 种自动化机器族 — 粘胶激活器、凝胶发生器、流体稳定器、物品/流体发送器、物品/流体接收器。
- **新增**：升级和过滤悬浮弹窗 — 可独立显示、拖动、位置持久化。
- **新增**：动态过滤槽 — 根据过滤升级数量动态增加。
- **文档**：同步更新 README 和 AGENTS.md。

#### v0.1.0
- **初始发布**：核心升级系统。
- **新增**：初级/高级时间加速器。
- **新增**：8 种扩展 JDT T2 机器。
- **新增**：GuideME 游戏内文档页面。
