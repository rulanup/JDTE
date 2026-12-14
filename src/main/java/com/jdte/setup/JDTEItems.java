package com.jdte.setup;

import com.direwolf20.justdirethings.common.items.resources.Coal_T1;
import com.direwolf20.justdirethings.common.items.resources.Coal_T2;
import com.direwolf20.justdirethings.common.items.resources.Coal_T3;
import com.direwolf20.justdirethings.common.items.resources.Coal_T4;
import com.jdte.JDTE;
import com.jdte.common.items.CloneLaborModuleItem;
import com.jdte.common.items.AdvancedMachineSettingsCopierItem;
import com.jdte.common.items.BossEssenceItem;
import com.jdte.common.items.CraftingPatternItem;
import com.jdte.common.items.TerrainGooItem;
import com.jdte.common.items.BlockSampleItem;
import com.jdte.common.items.EssenceConversionUpgradeItem;
import com.jdte.common.items.ChargedLightningRodItem;
import com.jdte.common.items.BigFluidTankItem;
import com.jdte.common.items.EnergyBrewingUpgradeItem;
import com.jdte.common.items.EnergyOverloadUpgradeItem;
import com.jdte.common.items.EntityAccelerationUpgradeItem;
import com.jdte.common.items.MixingUpgradeItem;
import com.jdte.common.items.UltimateMixingParallelUpgradeItem;
import com.jdte.common.items.EclipseAlloyWrenchItem;
import com.jdte.common.items.ExtendedUpgradeItem;
import com.jdte.common.items.FactoryPackageItem;
import com.jdte.common.items.LifeAppleItem;
import com.jdte.common.items.LargeFuelCanisterItem;
import com.jdte.common.items.LargePocketGeneratorItem;
import com.jdte.common.items.LargePotionCanisterItem;
import com.jdte.common.items.LootingUpgradeItem;
import com.jdte.common.items.MineralSurveyItem;
import com.jdte.common.items.PlayerCloneModuleItem;
import com.jdte.common.items.ConsciousnessCoreItem;
import com.jdte.common.items.MemoryChipItem;
import com.jdte.common.items.RepairTalismanItem;
import com.jdte.common.items.SharpnessUpgradeItem;
import com.jdte.common.items.TimeMultitoolItem;
import com.jdte.common.items.UltimateOverclockUpgradeItem;
import com.jdte.common.items.UltimateTimeWandItem;
import com.jdte.common.items.UpgradeCardItem;
import com.jdte.common.items.UpgradeStorageItem;
import com.jdte.common.items.AdvancedUpgradeStorageItem;
import com.jdte.common.items.AEOutputUpgradeItem;
import com.jdte.common.items.AdvancedAEOutputUpgradeItem;
import com.jdte.common.items.AEExtractionUpgradeItem;
import com.jdte.common.items.UltimatePortalGunItem;
import com.jdte.common.upgrades.UpgradeType;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.block.Block;
import net.neoforged.neoforge.common.DeferredSpawnEggItem;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

import java.util.List;

public class JDTEItems {
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(JDTE.MODID);

    public static final DeferredHolder<Item, com.jdte.common.items.EngineeringJournalItem> ENGINEERING_JOURNAL =
            ITEMS.register("engineering_journal", com.jdte.common.items.EngineeringJournalItem::new);

    public static final DeferredHolder<Item, Item> FLINTVEIN_COAL =
            ITEMS.register("flintvein_coal", Coal_T1::new);
    public static final DeferredHolder<Item, BlockItem> FLINTVEIN_COAL_BLOCK =
            blockItem("flintvein_coal_block", JDTEBlocks.FLINTVEIN_COAL_BLOCK);
    public static final DeferredHolder<Item, BlockItem> RAW_FLINTVEIN_COAL_CLUSTER =
            blockItem("raw_flintvein_coal_cluster", JDTEBlocks.RAW_FLINTVEIN_COAL_CLUSTER);
    public static final DeferredHolder<Item, Item> SCARLET_EMBER =
            ITEMS.register("scarlet_ember", Coal_T2::new);
    public static final DeferredHolder<Item, BlockItem> SCARLET_EMBER_BLOCK =
            blockItem("scarlet_ember_block", JDTEBlocks.SCARLET_EMBER_BLOCK);
    public static final DeferredHolder<Item, BlockItem> RAW_SCARLET_EMBER_CLUSTER =
            blockItem("raw_scarlet_ember_cluster", JDTEBlocks.RAW_SCARLET_EMBER_CLUSTER);
    public static final DeferredHolder<Item, Item> STARCROWN_COAL =
            ITEMS.register("starcrown_coal", Coal_T3::new);
    public static final DeferredHolder<Item, BlockItem> STARCROWN_COAL_BLOCK =
            blockItem("starcrown_coal_block", JDTEBlocks.STARCROWN_COAL_BLOCK);
    public static final DeferredHolder<Item, BlockItem> RAW_STARCROWN_COAL_CLUSTER =
            blockItem("raw_starcrown_coal_cluster", JDTEBlocks.RAW_STARCROWN_COAL_CLUSTER);
    public static final DeferredHolder<Item, Item> DUSK_ECLIPSE_EMBER =
            ITEMS.register("dusk_eclipse_ember", Coal_T4::new);
    public static final DeferredHolder<Item, BlockItem> DUSK_ECLIPSE_EMBER_BLOCK =
            blockItem("dusk_eclipse_ember_block", JDTEBlocks.DUSK_ECLIPSE_EMBER_BLOCK);
    public static final DeferredHolder<Item, BlockItem> RAW_DUSK_ECLIPSE_EMBER_CLUSTER =
            blockItem("raw_dusk_eclipse_ember_cluster", JDTEBlocks.RAW_DUSK_ECLIPSE_EMBER_CLUSTER);

    public static final DeferredHolder<Item, BlockItem> WARM_LIGHT_TORCH =
            blockItem("warm_light_torch", JDTEBlocks.WARM_LIGHT_TORCH);
    public static final DeferredHolder<Item, BlockItem> ROCKMARROW_GOO =
            blockItem("rockmarrow_goo", JDTEBlocks.ROCKMARROW_GOO);
    public static final DeferredHolder<Item, Item> RAW_ROCKVEIN_IRON =
            ITEMS.register("raw_rockvein_iron", () -> new Item(new Item.Properties()));
    public static final DeferredHolder<Item, BlockItem> RAW_ROCKVEIN_IRON_CLUSTER =
            blockItem("raw_rockvein_iron_cluster", JDTEBlocks.RAW_ROCKVEIN_IRON_CLUSTER);
    public static final DeferredHolder<Item, Item> ROCKVEIN_IRON_INGOT =
            ITEMS.register("rockvein_iron_ingot", () -> new Item(new Item.Properties()));
    public static final DeferredHolder<Item, BlockItem> ROCKVEIN_IRON_BLOCK =
            blockItem("rockvein_iron_block", JDTEBlocks.ROCKVEIN_IRON_BLOCK);
    public static final DeferredHolder<Item, BlockItem> EMBERCALYX_GOO =
            blockItem("embercalyx_goo", JDTEBlocks.EMBERCALYX_GOO);
    public static final DeferredHolder<Item, Item> RAW_ASHBLOOM_GOLD =
            ITEMS.register("raw_ashbloom_gold", () -> new Item(new Item.Properties()));
    public static final DeferredHolder<Item, BlockItem> RAW_ASHBLOOM_GOLD_CLUSTER =
            blockItem("raw_ashbloom_gold_cluster", JDTEBlocks.RAW_ASHBLOOM_GOLD_CLUSTER);
    public static final DeferredHolder<Item, Item> ASHBLOOM_GOLD_INGOT =
            ITEMS.register("ashbloom_gold_ingot", () -> new Item(new Item.Properties()));
    public static final DeferredHolder<Item, BlockItem> ASHBLOOM_GOLD_BLOCK =
            blockItem("ashbloom_gold_block", JDTEBlocks.ASHBLOOM_GOLD_BLOCK);
    public static final DeferredHolder<Item, BlockItem> STARPENDANT_GOO =
            blockItem("starpendant_goo", JDTEBlocks.STARPENDANT_GOO);
    public static final DeferredHolder<Item, Item> RAW_STARPRISM =
            ITEMS.register("raw_starprism", () -> new Item(new Item.Properties()));
    public static final DeferredHolder<Item, BlockItem> RAW_STARPRISM_CLUSTER =
            blockItem("raw_starprism_cluster", JDTEBlocks.RAW_STARPRISM_CLUSTER);
    public static final DeferredHolder<Item, Item> STARPRISM_INGOT =
            ITEMS.register("starprism_ingot", () -> new Item(new Item.Properties()));
    public static final DeferredHolder<Item, BlockItem> STARPRISM_BLOCK =
            blockItem("starprism_block", JDTEBlocks.STARPRISM_BLOCK);
    public static final DeferredHolder<Item, BlockItem> DUSKTIDE_GOO =
            blockItem("dusktide_goo", JDTEBlocks.DUSKTIDE_GOO);
    public static final DeferredHolder<Item, Item> RAW_TIDE_ETCHED_ALLOY =
            ITEMS.register("raw_tide_etched_alloy", () -> new Item(new Item.Properties()));
    public static final DeferredHolder<Item, BlockItem> RAW_TIDE_ETCHED_ALLOY_CLUSTER =
            blockItem("raw_tide_etched_alloy_cluster", JDTEBlocks.RAW_TIDE_ETCHED_ALLOY_CLUSTER);
    public static final DeferredHolder<Item, Item> TIDE_ETCHED_ALLOY_INGOT =
            ITEMS.register("tide_etched_alloy_ingot", () -> new Item(new Item.Properties()));
    public static final DeferredHolder<Item, BlockItem> TIDE_ETCHED_ALLOY_BLOCK =
            blockItem("tide_etched_alloy_block", JDTEBlocks.TIDE_ETCHED_ALLOY_BLOCK);
    public static final DeferredHolder<Item, BlockItem> MORPH_GOO = blockItem("morph_goo", JDTEBlocks.MORPH_GOO);
    public static final DeferredHolder<Item, BlockItem> PHASE_BLOCK = blockItem("phase_block", JDTEBlocks.PHASE_BLOCK);
    public static final DeferredHolder<Item, BlockItem> TIDE_GATE = blockItem("tide_gate", JDTEBlocks.TIDE_GATE);
    public static final DeferredHolder<Item, BlockItem> MINERAL_MOTHER_ROCK =
            blockItem("mineral_mother_rock", JDTEBlocks.MINERAL_MOTHER_ROCK);
    public static final DeferredHolder<Item, BlockItem> BIO_MOTHER_ROCK =
            blockItem("bio_mother_rock", JDTEBlocks.BIO_MOTHER_ROCK);
    public static final DeferredHolder<Item, BlockItem> LIFE_GOO = blockItem("life_goo", JDTEBlocks.LIFE_GOO);
    public static final DeferredHolder<Item, TerrainGooItem> TERRAIN_GOO =
            ITEMS.register("terrain_goo", () -> new TerrainGooItem(JDTEBlocks.TERRAIN_GOO.get()));
    public static final DeferredHolder<Item, BlockItem> GOO_CONTROLLER = blockItem("goo_controller", JDTEBlocks.GOO_CONTROLLER);
    public static final DeferredHolder<Item, BlockItem> GLOW_GOO = blockItem("glow_goo", JDTEBlocks.GLOW_GOO);
    public static final DeferredHolder<Item, BlockItem> PARASITIC_GOO =
            ITEMS.register("parasitic_goo", com.jdte.common.items.ParasiticGooItem::new);
    public static final DeferredHolder<Item, com.jdte.common.items.GooTerminalItem> GOO_TERMINAL =
            ITEMS.register("goo_terminal", com.jdte.common.items.GooTerminalItem::new);
    public static final DeferredHolder<Item, com.jdte.common.items.GooBrushItem> GOO_BRUSH =
            ITEMS.register("goo_brush", () -> new com.jdte.common.items.GooBrushItem(false));
    public static final DeferredHolder<Item, com.jdte.common.items.GooBrushItem> GLOW_GOO_BRUSH =
            ITEMS.register("glow_goo_brush", () -> new com.jdte.common.items.GooBrushItem(true));
    public static final DeferredHolder<Item, BlockItem> PATTERN_GOO =
            blockItem("pattern_goo", JDTEBlocks.PATTERN_GOO);
    public static final DeferredHolder<Item, BlockItem> SAMPLED_STAIRS =
            blockItem("sampled_stairs", JDTEBlocks.SAMPLED_STAIRS);
    public static final DeferredHolder<Item, BlockSampleItem> BLOCK_SAMPLER =
            ITEMS.register("block_sampler", () -> new BlockSampleItem(new Item.Properties().stacksTo(1)));
    public static final DeferredHolder<Item, Item> PATTERN_RESTORE_GOO =
            ITEMS.register("pattern_restore_goo", () -> new Item(new Item.Properties()));
    public static final DeferredHolder<Item, BlockItem> ROCKMARROW_SOIL = blockItem("rockmarrow_soil", JDTEBlocks.ROCKMARROW_SOIL);
    public static final DeferredHolder<Item, BlockItem> EMBERCALYX_SOIL = blockItem("embercalyx_soil", JDTEBlocks.EMBERCALYX_SOIL);
    public static final DeferredHolder<Item, BlockItem> STARPENDANT_SOIL = blockItem("starpendant_soil", JDTEBlocks.STARPENDANT_SOIL);
    public static final DeferredHolder<Item, BlockItem> DUSKTIDE_SOIL = blockItem("dusktide_soil", JDTEBlocks.DUSKTIDE_SOIL);

    public static final DeferredHolder<Item, UpgradeCardItem> CAPACITY_UPGRADE = ITEMS.register("capacity_upgrade", () -> new UpgradeCardItem(UpgradeType.CAPACITY));
    public static final DeferredHolder<Item, UpgradeCardItem> OVERCLOCK_UPGRADE = ITEMS.register("overclock_upgrade", () -> new UpgradeCardItem(UpgradeType.OVERCLOCK));
    public static final DeferredHolder<Item, UpgradeCardItem> THUNDERSTORM_UPGRADE = ITEMS.register("thunderstorm_upgrade", () -> new UpgradeCardItem(UpgradeType.THUNDERSTORM));
    public static final DeferredHolder<Item, UpgradeCardItem> UNDERCLOCK_UPGRADE = ITEMS.register("underclock_upgrade", () -> new UpgradeCardItem(UpgradeType.UNDERCLOCK));
    public static final DeferredHolder<Item, UpgradeCardItem> FLUID_UPGRADE = ITEMS.register("fluid_upgrade", () -> new UpgradeCardItem(UpgradeType.FLUID));
    public static final DeferredHolder<Item, UpgradeCardItem> FLUID_STORAGE_UPGRADE = ITEMS.register("fluid_storage_upgrade", () -> new UpgradeCardItem(UpgradeType.FLUID_STORAGE));
    public static final DeferredHolder<Item, UpgradeCardItem> GENERATOR_UPGRADE = ITEMS.register("generator_upgrade", () -> new UpgradeCardItem(UpgradeType.GENERATOR));
    public static final DeferredHolder<Item, UpgradeCardItem> RANGE_UPGRADE = ITEMS.register("range_upgrade", () -> new UpgradeCardItem(UpgradeType.RANGE));
    public static final DeferredHolder<Item, UpgradeCardItem> FILTER_UPGRADE = ITEMS.register("filter_upgrade", () -> new UpgradeCardItem(UpgradeType.FILTER));
    public static final DeferredHolder<Item, UpgradeCardItem> CREATIVE_UPGRADE = ITEMS.register("creative_upgrade", () -> new UpgradeCardItem(UpgradeType.CREATIVE));
    public static final DeferredHolder<Item, UpgradeCardItem> FORTUNE_UPGRADE = ITEMS.register("fortune_upgrade", () -> new UpgradeCardItem(UpgradeType.FORTUNE));
    public static final DeferredHolder<Item, UpgradeCardItem> PRECISION_UPGRADE = ITEMS.register("precision_upgrade", () -> new UpgradeCardItem(UpgradeType.PRECISION));
    public static final DeferredHolder<Item, UpgradeCardItem> AE_ACCELERATION_UPGRADE = ITEMS.register("ae_acceleration_upgrade", () -> new UpgradeCardItem(UpgradeType.AE_ACCELERATION));
    public static final DeferredHolder<Item, UpgradeCardItem> AE_CRAFTING_READ_UPGRADE = ITEMS.register("ae_crafting_read_upgrade", () -> new UpgradeCardItem(UpgradeType.AE_CRAFTING_READ));
    public static final DeferredHolder<Item, UpgradeCardItem> AE_OUTPUT_UPGRADE = ITEMS.register("ae_output_upgrade", AEOutputUpgradeItem::new);
    public static final DeferredHolder<Item, UpgradeCardItem> ADVANCED_AE_OUTPUT_UPGRADE = ITEMS.register("advanced_ae_output_upgrade", AdvancedAEOutputUpgradeItem::new);
    public static final DeferredHolder<Item, EssenceConversionUpgradeItem> ESSENCE_CONVERSION_UPGRADE = ITEMS.register(
            "essence_conversion_upgrade", () -> new EssenceConversionUpgradeItem(1));
    public static final DeferredHolder<Item, EssenceConversionUpgradeItem> ADVANCED_ESSENCE_CONVERSION_UPGRADE = ITEMS.register(
            "advanced_essence_conversion_upgrade", () -> new EssenceConversionUpgradeItem(3));
    public static final DeferredHolder<Item, EssenceConversionUpgradeItem> ULTIMATE_ESSENCE_CONVERSION_UPGRADE = ITEMS.register(
            "ultimate_essence_conversion_upgrade", () -> new EssenceConversionUpgradeItem(Integer.MAX_VALUE));
    public static final DeferredHolder<Item, CraftingPatternItem> CRAFTING_PATTERN = ITEMS.register(
            "crafting_pattern", CraftingPatternItem::new);
    public static final DeferredHolder<Item, UpgradeCardItem> ULTIMATE_CAPACITY_UPGRADE = ITEMS.register("ultimate_capacity_upgrade", () -> new UpgradeCardItem(UpgradeType.ULTIMATE_CAPACITY));
    public static final DeferredHolder<Item, UltimateOverclockUpgradeItem> ULTIMATE_OVERCLOCK_UPGRADE = ITEMS.register("ultimate_overclock_upgrade", UltimateOverclockUpgradeItem::new);
    public static final DeferredHolder<Item, AEExtractionUpgradeItem> AE_EXTRACTION_UPGRADE =
            ITEMS.register("ae_extraction_upgrade", AEExtractionUpgradeItem::new);
    public static final DeferredHolder<Item, UpgradeCardItem> SEED_CONVERSION_UPGRADE = ITEMS.register("seed_conversion_upgrade", () -> new UpgradeCardItem(UpgradeType.SEED_CONVERSION));
    public static final DeferredHolder<Item, ExtendedUpgradeItem> EXTENDED_UPGRADE = ITEMS.register("extended_upgrade", ExtendedUpgradeItem::new);
    public static final DeferredHolder<Item, UpgradeStorageItem> UPGRADE_STORAGE = ITEMS.register("upgrade_storage", UpgradeStorageItem::new);
    public static final DeferredHolder<Item, AdvancedUpgradeStorageItem> ADVANCED_UPGRADE_STORAGE = ITEMS.register("advanced_upgrade_storage", AdvancedUpgradeStorageItem::new);
    public static final DeferredHolder<Item, EclipseAlloyWrenchItem> ECLIPSEALLOY_WRENCH = ITEMS.register("eclipsealloy_wrench", EclipseAlloyWrenchItem::new);
    public static final DeferredHolder<Item, AdvancedMachineSettingsCopierItem> ADVANCED_MACHINE_SETTINGS_COPIER =
            ITEMS.register("advanced_machine_settings_copier", AdvancedMachineSettingsCopierItem::new);
    public static final DeferredHolder<Item, Item> TIME_FLUID_CATALYST = ITEMS.register("time_fluid_catalyst", () -> new Item(new Item.Properties()));
    public static final DeferredHolder<Item, UltimatePortalGunItem> ULTIMATE_PORTAL_GUN = ITEMS.register("ultimate_portal_gun", UltimatePortalGunItem::new);
    public static final DeferredHolder<Item, BigFluidTankItem> BIG_FLUID_TANK = ITEMS.register("big_fluid_tank", BigFluidTankItem::new);
    public static final DeferredHolder<Item, TimeMultitoolItem> TIME_MULTITOOL = ITEMS.register("time_multitool", TimeMultitoolItem::new);
    public static final DeferredHolder<Item, UltimateTimeWandItem> ULTIMATE_TIME_WAND =
            ITEMS.register("ultimate_time_wand", UltimateTimeWandItem::new);
    public static final DeferredHolder<Item, LargePocketGeneratorItem> LARGE_POCKET_GENERATOR = ITEMS.register("large_pocket_generator", LargePocketGeneratorItem::new);
    public static final DeferredHolder<Item, LargePotionCanisterItem> LARGE_POTION_CANISTER = ITEMS.register("large_potion_canister", LargePotionCanisterItem::new);
    public static final DeferredHolder<Item, LargeFuelCanisterItem> LARGE_FUEL_CANISTER = ITEMS.register("large_fuel_canister", LargeFuelCanisterItem::new);
    public static final DeferredHolder<Item, FactoryPackageItem> FACTORY_PACKAGE = ITEMS.register("factory_package", FactoryPackageItem::new);
    public static final DeferredHolder<Item, MineralSurveyItem> MINERAL_SURVEY = ITEMS.register("mineral_survey", MineralSurveyItem::new);
    public static final DeferredHolder<Item, BlockItem> CLONE_CHAMBER = blockItem("clone_chamber", JDTEBlocks.CLONE_CHAMBER);
    public static final DeferredHolder<Item, BlockItem> CLONE_LIFE_SUPPORT = blockItem("clone_life_support", JDTEBlocks.CLONE_LIFE_SUPPORT);
    public static final DeferredHolder<Item, ConsciousnessCoreItem> CONSCIOUSNESS_CORE = ITEMS.register(
            "consciousness_core", () -> new ConsciousnessCoreItem(1));
    public static final DeferredHolder<Item, ConsciousnessCoreItem> ADVANCED_CONSCIOUSNESS_CORE = ITEMS.register(
            "advanced_consciousness_core", () -> new ConsciousnessCoreItem(2));
    public static final DeferredHolder<Item, MemoryChipItem> MEMORY_CHIP = ITEMS.register("memory_chip", MemoryChipItem::new);
    public static final DeferredHolder<Item, Item> LIFE_SUPPORT_MODULE = ITEMS.register("life_support_module", () -> new Item(new Item.Properties().stacksTo(1)));
    public static final DeferredHolder<Item, Item> RECOVERY_MODULE = ITEMS.register("recovery_module", CloneLaborModuleItem::new);
    public static final DeferredHolder<Item, Item> HARVEST_MODULE = ITEMS.register("harvest_module", CloneLaborModuleItem::new);
    public static final DeferredHolder<Item, PlayerCloneModuleItem> PLAYER_CLONE_MODULE = ITEMS.register(
            "player_clone_module", PlayerCloneModuleItem::new);

    public static final DeferredHolder<Item, BlockItem> BASIC_TIME_ACCELERATOR = ITEMS.register("basic_time_accelerator", () -> new BlockItem(JDTEBlocks.BASIC_TIME_ACCELERATOR.get(), new Item.Properties()));
    public static final DeferredHolder<Item, BlockItem> ADVANCED_TIME_ACCELERATOR = ITEMS.register("advanced_time_accelerator", () -> new BlockItem(JDTEBlocks.ADVANCED_TIME_ACCELERATOR.get(), new Item.Properties()));
    public static final DeferredHolder<Item, BlockItem> EXTENDED_TIME_ACCELERATOR = ITEMS.register("extended_time_accelerator", () -> new BlockItem(JDTEBlocks.EXTENDED_TIME_ACCELERATOR.get(), new Item.Properties()));
    public static final DeferredHolder<Item, BlockItem> ADVANCED_ENTITY_ACCELERATOR = ITEMS.register("advanced_entity_accelerator", () -> new BlockItem(JDTEBlocks.ADVANCED_ENTITY_ACCELERATOR.get(), new Item.Properties()));
    public static final DeferredHolder<Item, BlockItem> EXTENDED_ENTITY_ACCELERATOR = ITEMS.register("extended_entity_accelerator", () -> new BlockItem(JDTEBlocks.EXTENDED_ENTITY_ACCELERATOR.get(), new Item.Properties()));
    public static final DeferredHolder<Item, BlockItem> TIME_FREEZER = ITEMS.register("time_freezer", () -> new BlockItem(JDTEBlocks.TIME_FREEZER.get(), new Item.Properties()));
    public static final DeferredHolder<Item, BlockItem> EXTENDED_TIME_FREEZER = ITEMS.register("extended_time_freezer", () -> new BlockItem(JDTEBlocks.EXTENDED_TIME_FREEZER.get(), new Item.Properties()));
    public static final DeferredHolder<Item, BlockItem> EXTENDED_CLICKER = ITEMS.register("extended_clicker", () -> new BlockItem(JDTEBlocks.EXTENDED_CLICKER.get(), new Item.Properties()));
    public static final DeferredHolder<Item, BlockItem> EXTENDED_GENERATOR = ITEMS.register("extended_generator", () -> new BlockItem(JDTEBlocks.EXTENDED_GENERATOR.get(), new Item.Properties()));
    public static final DeferredHolder<Item, BlockItem> EXTENDED_EXPERIENCE_HOLDER = ITEMS.register("extended_experience_holder", () -> new BlockItem(JDTEBlocks.EXTENDED_EXPERIENCE_HOLDER.get(), new Item.Properties()));
    public static final DeferredHolder<Item, BlockItem> EXTENDED_FLUID_GENERATOR = ITEMS.register("extended_fluid_generator", () -> new BlockItem(JDTEBlocks.EXTENDED_FLUID_GENERATOR.get(), new Item.Properties()));
    public static final DeferredHolder<Item, BlockItem> EXTENDED_ENERGY_TRANSMITTER = ITEMS.register("extended_energy_transmitter", () -> new BlockItem(JDTEBlocks.EXTENDED_ENERGY_TRANSMITTER.get(), new Item.Properties()));
    public static final DeferredHolder<Item, BlockItem> EXTENDED_BLOCK_BREAKER = ITEMS.register("extended_block_breaker", () -> new BlockItem(JDTEBlocks.EXTENDED_BLOCK_BREAKER.get(), new Item.Properties()));
    public static final DeferredHolder<Item, BlockItem> EXTENDED_BLOCK_PLACER = ITEMS.register("extended_block_placer", () -> new BlockItem(JDTEBlocks.EXTENDED_BLOCK_PLACER.get(), new Item.Properties()));
    public static final DeferredHolder<Item, BlockItem> EXTENDED_BLOCK_SWAPPER = ITEMS.register("extended_block_swapper", () -> new BlockItem(JDTEBlocks.EXTENDED_BLOCK_SWAPPER.get(), new Item.Properties()));
    public static final DeferredHolder<Item, BlockItem> EXTENDED_DROPPER = ITEMS.register("extended_dropper", () -> new BlockItem(JDTEBlocks.EXTENDED_DROPPER.get(), new Item.Properties()));
    public static final DeferredHolder<Item, BlockItem> EXTENDED_SENSOR = ITEMS.register("extended_sensor", () -> new BlockItem(JDTEBlocks.EXTENDED_SENSOR.get(), new Item.Properties()));
    public static final DeferredHolder<Item, BlockItem> EXTENDED_FLUID_COLLECTOR = ITEMS.register("extended_fluid_collector", () -> new BlockItem(JDTEBlocks.EXTENDED_FLUID_COLLECTOR.get(), new Item.Properties()));
    public static final DeferredHolder<Item, BlockItem> EXTENDED_FLUID_PLACER = ITEMS.register("extended_fluid_placer", () -> new BlockItem(JDTEBlocks.EXTENDED_FLUID_PLACER.get(), new Item.Properties()));
    public static final DeferredHolder<Item, BlockItem> ADVANCED_ITEM_COLLECTOR = ITEMS.register("advanced_item_collector", () -> new BlockItem(JDTEBlocks.ADVANCED_ITEM_COLLECTOR.get(), new Item.Properties()));
    public static final DeferredHolder<Item, BlockItem> ENTITY_SUPPRESSOR = ITEMS.register("entity_suppressor", () -> new BlockItem(JDTEBlocks.ENTITY_SUPPRESSOR.get(), new Item.Properties()));
    public static final DeferredHolder<Item, BlockItem> RANGE_BLOCKER = ITEMS.register("range_blocker", () -> new BlockItem(JDTEBlocks.RANGE_BLOCKER.get(), new Item.Properties()));
    public static final DeferredHolder<Item, ChargedLightningRodItem> CHARGED_LIGHTNING_ROD = ITEMS.register("charged_lightning_rod", () -> new ChargedLightningRodItem(JDTEBlocks.CHARGED_LIGHTNING_ROD.get()));
    public static final DeferredHolder<Item, BlockItem> CRYSTAL_INCUBATOR = ITEMS.register("crystal_incubator", () -> new BlockItem(JDTEBlocks.CRYSTAL_INCUBATOR.get(), new Item.Properties()));
    public static final DeferredHolder<Item, BlockItem> GREENHOUSE = ITEMS.register("greenhouse", () -> new BlockItem(JDTEBlocks.GREENHOUSE.get(), new Item.Properties()));
    public static final DeferredHolder<Item, BlockItem> LARGE_GREENHOUSE = ITEMS.register("large_greenhouse",
            () -> new BlockItem(JDTEBlocks.LARGE_GREENHOUSE.get(), new Item.Properties()));
    public static final DeferredHolder<Item, BlockItem> LIFE_SYNTHESIS_VAT = ITEMS.register("life_synthesis_vat",
            () -> new BlockItem(JDTEBlocks.LIFE_SYNTHESIS_VAT.get(), new Item.Properties()));
    public static final DeferredHolder<Item, BlockItem> BIO_FACTORY = ITEMS.register("bio_factory", () -> new BlockItem(JDTEBlocks.BIO_FACTORY.get(), new Item.Properties()));
    public static final DeferredHolder<Item, BlockItem> LIFE_BREEDER = ITEMS.register("life_breeder", () -> new BlockItem(JDTEBlocks.LIFE_BREEDER.get(), new Item.Properties()));
    public static final DeferredHolder<Item, BlockItem> FACTORY_PACKER = ITEMS.register("factory_packer", () -> new BlockItem(JDTEBlocks.FACTORY_PACKER.get(), new Item.Properties()));
    public static final DeferredHolder<Item, BlockItem> MINERAL_EXTRACTOR = ITEMS.register("mineral_extractor", () -> new BlockItem(JDTEBlocks.MINERAL_EXTRACTOR.get(), new Item.Properties()));
    public static final DeferredHolder<Item, BlockItem> LARGE_MINERAL_EXTRACTOR = ITEMS.register("large_mineral_extractor",
            () -> new BlockItem(JDTEBlocks.LARGE_MINERAL_EXTRACTOR.get(), new Item.Properties()));

    public static final DeferredHolder<Item, BlockItem> XINGYE_FUMO = ITEMS.register("xingye_fumo", () -> new BlockItem(JDTEBlocks.XINGYE_FUMO.get(), new Item.Properties()));
    public static final DeferredHolder<Item, BlockItem> CAINIAOYO_FUMO = ITEMS.register("cainiaoyo_fumo", () -> new BlockItem(JDTEBlocks.CAINIAOYO_FUMO.get(), new Item.Properties()));
    public static final DeferredHolder<Item, BlockItem> MAIQILIN_FUMO = ITEMS.register("maiqilin_fumo", () -> new BlockItem(JDTEBlocks.MAIQILIN_FUMO.get(), new Item.Properties()));

    // Glue Activator
    public static final DeferredHolder<Item, BlockItem> BASIC_GLUE_ACTIVATOR = ITEMS.register("basic_glue_activator", () -> new BlockItem(JDTEBlocks.BASIC_GLUE_ACTIVATOR.get(), new Item.Properties()));
    public static final DeferredHolder<Item, BlockItem> ADVANCED_GLUE_ACTIVATOR = ITEMS.register("advanced_glue_activator", () -> new BlockItem(JDTEBlocks.ADVANCED_GLUE_ACTIVATOR.get(), new Item.Properties()));
    public static final DeferredHolder<Item, BlockItem> EXTENDED_GLUE_ACTIVATOR = ITEMS.register("extended_glue_activator", () -> new BlockItem(JDTEBlocks.EXTENDED_GLUE_ACTIVATOR.get(), new Item.Properties()));

    // Gel Generator
    public static final DeferredHolder<Item, BlockItem> ADVANCED_GEL_GENERATOR = ITEMS.register("advanced_gel_generator", () -> new BlockItem(JDTEBlocks.ADVANCED_GEL_GENERATOR.get(), new Item.Properties()));
    public static final DeferredHolder<Item, BlockItem> EXTENDED_GEL_GENERATOR = ITEMS.register("extended_gel_generator", () -> new BlockItem(JDTEBlocks.EXTENDED_GEL_GENERATOR.get(), new Item.Properties()));

    // Fluid Stabilizer
    public static final DeferredHolder<Item, BlockItem> BASIC_FLUID_STABILIZER = ITEMS.register("basic_fluid_stabilizer", () -> new BlockItem(JDTEBlocks.BASIC_FLUID_STABILIZER.get(), new Item.Properties()));
    public static final DeferredHolder<Item, BlockItem> ADVANCED_FLUID_STABILIZER = ITEMS.register("advanced_fluid_stabilizer", () -> new BlockItem(JDTEBlocks.ADVANCED_FLUID_STABILIZER.get(), new Item.Properties()));
    public static final DeferredHolder<Item, BlockItem> EXTENDED_FLUID_STABILIZER = ITEMS.register("extended_fluid_stabilizer", () -> new BlockItem(JDTEBlocks.EXTENDED_FLUID_STABILIZER.get(), new Item.Properties()));

    // Item Sender
    public static final DeferredHolder<Item, BlockItem> BASIC_ITEM_SENDER = ITEMS.register("basic_item_sender", () -> new BlockItem(JDTEBlocks.BASIC_ITEM_SENDER.get(), new Item.Properties()));
    public static final DeferredHolder<Item, BlockItem> ADVANCED_ITEM_SENDER = ITEMS.register("advanced_item_sender", () -> new BlockItem(JDTEBlocks.ADVANCED_ITEM_SENDER.get(), new Item.Properties()));
    public static final DeferredHolder<Item, BlockItem> EXTENDED_ITEM_SENDER = ITEMS.register("extended_item_sender", () -> new BlockItem(JDTEBlocks.EXTENDED_ITEM_SENDER.get(), new Item.Properties()));

    // Fluid Sender
    public static final DeferredHolder<Item, BlockItem> BASIC_FLUID_SENDER = ITEMS.register("basic_fluid_sender", () -> new BlockItem(JDTEBlocks.BASIC_FLUID_SENDER.get(), new Item.Properties()));
    public static final DeferredHolder<Item, BlockItem> ADVANCED_FLUID_SENDER = ITEMS.register("advanced_fluid_sender", () -> new BlockItem(JDTEBlocks.ADVANCED_FLUID_SENDER.get(), new Item.Properties()));
    public static final DeferredHolder<Item, BlockItem> EXTENDED_FLUID_SENDER = ITEMS.register("extended_fluid_sender", () -> new BlockItem(JDTEBlocks.EXTENDED_FLUID_SENDER.get(), new Item.Properties()));

    // Item Receiver
    public static final DeferredHolder<Item, BlockItem> BASIC_ITEM_RECEIVER = ITEMS.register("basic_item_receiver", () -> new BlockItem(JDTEBlocks.BASIC_ITEM_RECEIVER.get(), new Item.Properties()));
    public static final DeferredHolder<Item, BlockItem> ADVANCED_ITEM_RECEIVER = ITEMS.register("advanced_item_receiver", () -> new BlockItem(JDTEBlocks.ADVANCED_ITEM_RECEIVER.get(), new Item.Properties()));
    public static final DeferredHolder<Item, BlockItem> EXTENDED_ITEM_RECEIVER = ITEMS.register("extended_item_receiver", () -> new BlockItem(JDTEBlocks.EXTENDED_ITEM_RECEIVER.get(), new Item.Properties()));

    // Fluid Receiver
    public static final DeferredHolder<Item, BlockItem> BASIC_FLUID_RECEIVER = ITEMS.register("basic_fluid_receiver", () -> new BlockItem(JDTEBlocks.BASIC_FLUID_RECEIVER.get(), new Item.Properties()));
    public static final DeferredHolder<Item, BlockItem> ADVANCED_FLUID_RECEIVER = ITEMS.register("advanced_fluid_receiver", () -> new BlockItem(JDTEBlocks.ADVANCED_FLUID_RECEIVER.get(), new Item.Properties()));
    public static final DeferredHolder<Item, BlockItem> EXTENDED_FLUID_RECEIVER = ITEMS.register("extended_fluid_receiver", () -> new BlockItem(JDTEBlocks.EXTENDED_FLUID_RECEIVER.get(), new Item.Properties()));

    // Life Extractor
    public static final DeferredHolder<Item, BlockItem> ADVANCED_LIFE_EXTRACTOR = ITEMS.register("advanced_life_extractor", () -> new BlockItem(JDTEBlocks.ADVANCED_LIFE_EXTRACTOR.get(), new Item.Properties()));
    public static final DeferredHolder<Item, BlockItem> EXTENDED_LIFE_EXTRACTOR = ITEMS.register("extended_life_extractor", () -> new BlockItem(JDTEBlocks.EXTENDED_LIFE_EXTRACTOR.get(), new Item.Properties()));
    public static final DeferredHolder<Item, LifeAppleItem> LIFE_APPLE = ITEMS.register("life_apple", LifeAppleItem::new);

    // Bio Extractor
    public static final DeferredHolder<Item, BlockItem> ADVANCED_BIO_EXTRACTOR = ITEMS.register("advanced_bio_extractor", () -> new BlockItem(JDTEBlocks.ADVANCED_BIO_EXTRACTOR.get(), new Item.Properties()));
    public static final DeferredHolder<Item, BlockItem> EXTENDED_BIO_EXTRACTOR = ITEMS.register("extended_bio_extractor", () -> new BlockItem(JDTEBlocks.EXTENDED_BIO_EXTRACTOR.get(), new Item.Properties()));

    // Infusion Machine
    public static final DeferredHolder<Item, BlockItem> ADVANCED_INFUSION_MACHINE = ITEMS.register("advanced_infusion_machine", () -> new BlockItem(JDTEBlocks.ADVANCED_INFUSION_MACHINE.get(), new Item.Properties()));
    public static final DeferredHolder<Item, BlockItem> EXTENDED_INFUSION_MACHINE = ITEMS.register("extended_infusion_machine", () -> new BlockItem(JDTEBlocks.EXTENDED_INFUSION_MACHINE.get(), new Item.Properties()));

    // Potion Brewer
    public static final DeferredHolder<Item, BlockItem> ADVANCED_POTION_BREWER = ITEMS.register("advanced_potion_brewer", () -> new BlockItem(JDTEBlocks.ADVANCED_POTION_BREWER.get(), new Item.Properties()));

    // Bio Crusher
    public static final DeferredHolder<Item, BlockItem> ADVANCED_BIO_CRUSHER = ITEMS.register("advanced_bio_crusher", () -> new BlockItem(JDTEBlocks.ADVANCED_BIO_CRUSHER.get(), new Item.Properties()));
    public static final DeferredHolder<Item, BlockItem> EXTENDED_BIO_CRUSHER = ITEMS.register("extended_bio_crusher", () -> new BlockItem(JDTEBlocks.EXTENDED_BIO_CRUSHER.get(), new Item.Properties()));
    public static final DeferredHolder<Item, BlockItem> LOOT_FABRICATOR = ITEMS.register("loot_fabricator", () -> new BlockItem(JDTEBlocks.LOOT_FABRICATOR.get(), new Item.Properties()));

    // Advanced Energy Transmitter
    public static final DeferredHolder<Item, BlockItem> CREATIVE_ENERGY_CELL = blockItem(
            "creative_energy_cell", JDTEBlocks.CREATIVE_ENERGY_CELL);
    public static final DeferredHolder<Item, BlockItem> ADVANCED_ENERGY_TRANSMITTER = ITEMS.register("advanced_energy_transmitter", () -> new BlockItem(JDTEBlocks.ADVANCED_ENERGY_TRANSMITTER.get(), new Item.Properties()));

    // Tiered Solar Panels
    public static final DeferredHolder<Item, BlockItem> CONCENTRATED_SOLAR_PANEL = blockItem(
            "concentrated_solar_panel", JDTEBlocks.CONCENTRATED_SOLAR_PANEL);
    public static final DeferredHolder<Item, BlockItem> SINGULARITY_SOLAR_PANEL = blockItem(
            "singularity_solar_panel", JDTEBlocks.SINGULARITY_SOLAR_PANEL);
    public static final DeferredHolder<Item, BlockItem> STELLAR_FUSION_SOLAR_PANEL = blockItem(
            "stellar_fusion_solar_panel", JDTEBlocks.STELLAR_FUSION_SOLAR_PANEL);
    public static final DeferredHolder<Item, BlockItem> DIMENSIONAL_COLLAPSE_SOLAR_PANEL = blockItem(
            "dimensional_collapse_solar_panel", JDTEBlocks.DIMENSIONAL_COLLAPSE_SOLAR_PANEL);
    public static final DeferredHolder<Item, BlockItem> CREATIVE_SOLAR_PANEL = blockItem(
            "creative_solar_panel", JDTEBlocks.CREATIVE_SOLAR_PANEL);

    // Fluid Mixer
    public static final DeferredHolder<Item, BlockItem> ADVANCED_FLUID_MIXER = ITEMS.register("advanced_fluid_mixer", () -> new BlockItem(JDTEBlocks.ADVANCED_FLUID_MIXER.get(), new Item.Properties()));
    public static final DeferredHolder<Item, BlockItem> EXTENDED_FLUID_MIXER = ITEMS.register("extended_fluid_mixer", () -> new BlockItem(JDTEBlocks.EXTENDED_FLUID_MIXER.get(), new Item.Properties()));

    // Boss Essences
    public static final DeferredHolder<Item, BossEssenceItem> WITHER_ESSENCE = ITEMS.register("wither_essence", BossEssenceItem::new);
    public static final DeferredHolder<Item, BossEssenceItem> ENDER_DRAGON_ESSENCE = ITEMS.register("ender_dragon_essence", BossEssenceItem::new);
    public static final DeferredHolder<Item, BossEssenceItem> ELDER_GUARDIAN_ESSENCE = ITEMS.register("elder_guardian_essence", BossEssenceItem::new);
    public static final DeferredHolder<Item, DeferredSpawnEggItem> WITHER_SPAWN_EGG = ITEMS.register(
            "wither_spawn_egg",
            () -> new DeferredSpawnEggItem(() -> EntityType.WITHER, 0x2B2B2B, 0x737373, new Item.Properties()));
    public static final DeferredHolder<Item, DeferredSpawnEggItem> ENDER_DRAGON_SPAWN_EGG = ITEMS.register(
            "ender_dragon_spawn_egg",
            () -> new DeferredSpawnEggItem(() -> EntityType.ENDER_DRAGON, 0x161616, 0xE079FA, new Item.Properties()));

    // Bio Crusher Upgrades
    public static final DeferredHolder<Item, LootingUpgradeItem> LOOTING_UPGRADE = ITEMS.register("looting_upgrade", LootingUpgradeItem::new);
    public static final DeferredHolder<Item, SharpnessUpgradeItem> SHARPNESS_UPGRADE = ITEMS.register("sharpness_upgrade", SharpnessUpgradeItem::new);
    public static final DeferredHolder<Item, EnergyBrewingUpgradeItem> ENERGY_BREWING_UPGRADE = ITEMS.register("energy_brewing_upgrade", EnergyBrewingUpgradeItem::new);
    public static final DeferredHolder<Item, EnergyOverloadUpgradeItem> ENERGY_OVERLOAD_UPGRADE = ITEMS.register("energy_overload_upgrade", EnergyOverloadUpgradeItem::new);
    public static final DeferredHolder<Item, MixingUpgradeItem> MIXING_UPGRADE = ITEMS.register("mixing_upgrade", MixingUpgradeItem::new);
    public static final DeferredHolder<Item, UltimateMixingParallelUpgradeItem> ULTIMATE_MIXING_PARALLEL_UPGRADE =
            ITEMS.register("ultimate_mixing_parallel_upgrade", UltimateMixingParallelUpgradeItem::new);
    public static final DeferredHolder<Item, EntityAccelerationUpgradeItem> ENTITY_ACCELERATION_UPGRADE = ITEMS.register("entity_acceleration_upgrade", EntityAccelerationUpgradeItem::new);
    public static final DeferredHolder<Item, RepairTalismanItem> REPAIR_TALISMAN = ITEMS.register("repair_talisman",
            () -> new RepairTalismanItem(new Item.Properties()));

    public static List<DeferredHolder<Item, ? extends UpgradeCardItem>> upgrades() {
        return List.of(CAPACITY_UPGRADE, OVERCLOCK_UPGRADE, UNDERCLOCK_UPGRADE, FLUID_UPGRADE, FLUID_STORAGE_UPGRADE,
                GENERATOR_UPGRADE, RANGE_UPGRADE, FILTER_UPGRADE, CREATIVE_UPGRADE, FORTUNE_UPGRADE, PRECISION_UPGRADE,
                AE_ACCELERATION_UPGRADE, AE_CRAFTING_READ_UPGRADE, AE_OUTPUT_UPGRADE, ADVANCED_AE_OUTPUT_UPGRADE,
                ESSENCE_CONVERSION_UPGRADE, ADVANCED_ESSENCE_CONVERSION_UPGRADE, ULTIMATE_ESSENCE_CONVERSION_UPGRADE, SEED_CONVERSION_UPGRADE,
                ULTIMATE_CAPACITY_UPGRADE, ULTIMATE_OVERCLOCK_UPGRADE, THUNDERSTORM_UPGRADE);
    }

    private static DeferredHolder<Item, BlockItem> blockItem(String name, DeferredHolder<Block, ? extends Block> block) {
        return ITEMS.register(name, () -> new BlockItem(block.get(), new Item.Properties()));
    }
}
