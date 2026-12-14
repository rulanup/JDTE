package com.jdte.setup;

import com.direwolf20.justdirethings.common.blocks.resources.CoalBlock_T1;
import com.direwolf20.justdirethings.common.blocks.resources.CoalBlock_T2;
import com.direwolf20.justdirethings.common.blocks.resources.CoalBlock_T3;
import com.direwolf20.justdirethings.common.blocks.resources.CoalBlock_T4;
import com.direwolf20.justdirethings.common.blocks.baseblocks.BaseRawOre;
import com.jdte.JDTE;
import com.mojang.serialization.MapCodec;
import net.minecraft.core.registries.Registries;
import com.jdte.common.blocks.*;
import com.jdte.common.solar.SolarPanelTier;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public class JDTEBlocks {
    public static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(JDTE.MODID);
    public static final DeferredRegister<MapCodec<? extends Block>> BLOCK_TYPES =
            DeferredRegister.create(Registries.BLOCK_TYPE, JDTE.MODID);
    public static final DeferredHolder<MapCodec<? extends Block>, MapCodec<DecorativeFumoBlock>> DECORATIVE_FUMO_CODEC =
            BLOCK_TYPES.register("decorative_fumo", () -> DecorativeFumoBlock.CODEC);

    public static final DeferredHolder<Block, com.jdte.common.blocks.WarmLightTorchBlock> WARM_LIGHT_TORCH =
            BLOCKS.register("warm_light_torch", com.jdte.common.blocks.WarmLightTorchBlock::new);
    public static final DeferredHolder<Block, CatalysisGooBlock> ROCKMARROW_GOO =
            BLOCKS.register("rockmarrow_goo", () -> new CatalysisGooBlock(1));
    public static final DeferredHolder<Block, CatalysisGooBlock> EMBERCALYX_GOO =
            BLOCKS.register("embercalyx_goo", () -> new CatalysisGooBlock(2));
    public static final DeferredHolder<Block, CatalysisGooBlock> STARPENDANT_GOO =
            BLOCKS.register("starpendant_goo", () -> new CatalysisGooBlock(3));
    public static final DeferredHolder<Block, CatalysisGooBlock> DUSKTIDE_GOO =
            BLOCKS.register("dusktide_goo", () -> new CatalysisGooBlock(4));
    public static final DeferredHolder<Block, CatalysisGooBlock> MORPH_GOO =
            BLOCKS.register("morph_goo", () -> new CatalysisGooBlock(4));
    public static final DeferredHolder<Block, PhaseBlock> PHASE_BLOCK =
            BLOCKS.register("phase_block", PhaseBlock::new);
    public static final DeferredHolder<Block, TideGateBlock> TIDE_GATE =
            BLOCKS.register("tide_gate", TideGateBlock::new);
    public static final DeferredHolder<Block, Block> ROCKVEIN_IRON_BLOCK =
            BLOCKS.register("rockvein_iron_block", () -> new Block(Block.Properties.ofFullCopy(Blocks.IRON_BLOCK)));
    public static final DeferredHolder<Block, Block> ASHBLOOM_GOLD_BLOCK =
            BLOCKS.register("ashbloom_gold_block", () -> new Block(Block.Properties.ofFullCopy(Blocks.GOLD_BLOCK)));
    public static final DeferredHolder<Block, Block> STARPRISM_BLOCK =
            BLOCKS.register("starprism_block", () -> new Block(Block.Properties.ofFullCopy(Blocks.DIAMOND_BLOCK)));
    public static final DeferredHolder<Block, Block> TIDE_ETCHED_ALLOY_BLOCK =
            BLOCKS.register("tide_etched_alloy_block", () -> new Block(Block.Properties.ofFullCopy(Blocks.NETHERITE_BLOCK)));

    public static final DeferredHolder<Block, BaseRawOre> RAW_ROCKVEIN_IRON_CLUSTER =
            BLOCKS.register("raw_rockvein_iron_cluster",
                    () -> new BaseRawOre(mineralClusterProperties(4.0F)));
    public static final DeferredHolder<Block, BaseRawOre> RAW_ASHBLOOM_GOLD_CLUSTER =
            BLOCKS.register("raw_ashbloom_gold_cluster", () -> new BaseRawOre(mineralClusterProperties(4.0F)));
    public static final DeferredHolder<Block, BaseRawOre> RAW_STARPRISM_CLUSTER =
            BLOCKS.register("raw_starprism_cluster", () -> new BaseRawOre(mineralClusterProperties(5.0F)));
    public static final DeferredHolder<Block, BaseRawOre> RAW_TIDE_ETCHED_ALLOY_CLUSTER =
            BLOCKS.register("raw_tide_etched_alloy_cluster", () -> new BaseRawOre(mineralClusterProperties(6.0F)));

    public static final DeferredHolder<Block, Block> FLINTVEIN_COAL_BLOCK =
            BLOCKS.register("flintvein_coal_block", CoalBlock_T1::new);
    public static final DeferredHolder<Block, BaseRawOre> RAW_FLINTVEIN_COAL_CLUSTER =
            BLOCKS.register("raw_flintvein_coal_cluster", () -> new BaseRawOre(mineralClusterProperties(4.0F)));
    public static final DeferredHolder<Block, Block> SCARLET_EMBER_BLOCK =
            BLOCKS.register("scarlet_ember_block", CoalBlock_T2::new);
    public static final DeferredHolder<Block, BaseRawOre> RAW_SCARLET_EMBER_CLUSTER =
            BLOCKS.register("raw_scarlet_ember_cluster", () -> new BaseRawOre(mineralClusterProperties(4.0F)));
    public static final DeferredHolder<Block, Block> STARCROWN_COAL_BLOCK =
            BLOCKS.register("starcrown_coal_block", CoalBlock_T3::new);
    public static final DeferredHolder<Block, BaseRawOre> RAW_STARCROWN_COAL_CLUSTER =
            BLOCKS.register("raw_starcrown_coal_cluster", () -> new BaseRawOre(mineralClusterProperties(5.0F)));
    public static final DeferredHolder<Block, Block> DUSK_ECLIPSE_EMBER_BLOCK =
            BLOCKS.register("dusk_eclipse_ember_block", CoalBlock_T4::new);
    public static final DeferredHolder<Block, BaseRawOre> RAW_DUSK_ECLIPSE_EMBER_CLUSTER =
            BLOCKS.register("raw_dusk_eclipse_ember_cluster", () -> new BaseRawOre(mineralClusterProperties(6.0F)));

    private static Block.Properties mineralClusterProperties(float hardness) {
        return Block.Properties.of().strength(hardness, 6.0F).requiresCorrectToolForDrops().noOcclusion();
    }

    public static final DeferredHolder<Block, MineralMotherRockBlock> MINERAL_MOTHER_ROCK =
            BLOCKS.register("mineral_mother_rock", MineralMotherRockBlock::new);
    public static final DeferredHolder<Block, MineralCrystalClusterBlock> MINERAL_CRYSTAL_CLUSTER =
            BLOCKS.register("mineral_crystal_cluster", MineralCrystalClusterBlock::new);
    public static final DeferredHolder<Block, BioMotherRockBlock> BIO_MOTHER_ROCK =
            BLOCKS.register("bio_mother_rock", BioMotherRockBlock::new);
    public static final DeferredHolder<Block, BioPodBlock> BIO_POD =
            BLOCKS.register("bio_pod", BioPodBlock::new);
    public static final DeferredHolder<Block, CloneStationBlock> CLONE_CHAMBER = BLOCKS.register("clone_chamber", CloneStationBlock::new);
    public static final DeferredHolder<Block, CloneStationBlock> CLONE_LIFE_SUPPORT = BLOCKS.register("clone_life_support", CloneStationBlock::new);
    public static final DeferredHolder<Block, LifeGooBlock> LIFE_GOO = BLOCKS.register("life_goo", LifeGooBlock::new);
    public static final DeferredHolder<Block, TerrainGooBlock> TERRAIN_GOO =
            BLOCKS.register("terrain_goo", TerrainGooBlock::new);
    public static final DeferredHolder<Block, GooControllerBlock> GOO_CONTROLLER =
            BLOCKS.register("goo_controller", GooControllerBlock::new);
    public static final DeferredHolder<Block, GlowGooBlock> GLOW_GOO = BLOCKS.register("glow_goo", GlowGooBlock::new);
    public static final DeferredHolder<Block, ParasiticGooBlock> PARASITIC_GOO =
            BLOCKS.register("parasitic_goo", ParasiticGooBlock::new);
    public static final DeferredHolder<Block, PatternGooBlock> PATTERN_RESTORE_GOO =
            BLOCKS.register("pattern_restore_goo", PatternGooBlock::new);
    public static final DeferredHolder<Block, PatternGooBlock> PATTERN_GOO =
            BLOCKS.register("pattern_goo", PatternGooBlock::new);
    public static final DeferredHolder<Block, GooSoilBlock> ROCKMARROW_SOIL =
            BLOCKS.register("rockmarrow_soil", () -> new GooSoilBlock(1, Block.Properties.ofFullCopy(Blocks.FARMLAND)));
    public static final DeferredHolder<Block, GooSoilBlock> EMBERCALYX_SOIL =
            BLOCKS.register("embercalyx_soil", () -> new GooSoilBlock(2, Block.Properties.ofFullCopy(Blocks.FARMLAND)));
    public static final DeferredHolder<Block, GooSoilBlock> STARPENDANT_SOIL =
            BLOCKS.register("starpendant_soil", () -> new GooSoilBlock(3, Block.Properties.ofFullCopy(Blocks.FARMLAND)));
    public static final DeferredHolder<Block, GooSoilBlock> DUSKTIDE_SOIL =
            BLOCKS.register("dusktide_soil", () -> new GooSoilBlock(4, Block.Properties.ofFullCopy(Blocks.FARMLAND)));
    public static final DeferredHolder<Block, SampledStairsBlock> SAMPLED_STAIRS =
            BLOCKS.register("sampled_stairs", SampledStairsBlock::new);

    public static final DeferredHolder<Block, BasicTimeAcceleratorBlock> BASIC_TIME_ACCELERATOR = BLOCKS.register("basic_time_accelerator", BasicTimeAcceleratorBlock::new);
    public static final DeferredHolder<Block, AdvancedTimeAcceleratorBlock> ADVANCED_TIME_ACCELERATOR = BLOCKS.register("advanced_time_accelerator", AdvancedTimeAcceleratorBlock::new);
    public static final DeferredHolder<Block, ExtendedTimeAcceleratorBlock> EXTENDED_TIME_ACCELERATOR = BLOCKS.register("extended_time_accelerator", ExtendedTimeAcceleratorBlock::new);
    public static final DeferredHolder<Block, AdvancedEntityAcceleratorBlock> ADVANCED_ENTITY_ACCELERATOR = BLOCKS.register("advanced_entity_accelerator", AdvancedEntityAcceleratorBlock::new);
    public static final DeferredHolder<Block, ExtendedEntityAcceleratorBlock> EXTENDED_ENTITY_ACCELERATOR = BLOCKS.register("extended_entity_accelerator", ExtendedEntityAcceleratorBlock::new);
    public static final DeferredHolder<Block, TimeFreezerBlock> TIME_FREEZER = BLOCKS.register("time_freezer", TimeFreezerBlock::new);
    public static final DeferredHolder<Block, ExtendedTimeFreezerBlock> EXTENDED_TIME_FREEZER = BLOCKS.register("extended_time_freezer", ExtendedTimeFreezerBlock::new);
    public static final DeferredHolder<Block, ExtendedClickerBlock> EXTENDED_CLICKER = BLOCKS.register("extended_clicker", ExtendedClickerBlock::new);
    public static final DeferredHolder<Block, ExtendedGeneratorBlock> EXTENDED_GENERATOR = BLOCKS.register("extended_generator", ExtendedGeneratorBlock::new);
    public static final DeferredHolder<Block, ExtendedExperienceHolderBlock> EXTENDED_EXPERIENCE_HOLDER = BLOCKS.register("extended_experience_holder", ExtendedExperienceHolderBlock::new);
    public static final DeferredHolder<Block, ExtendedFluidGeneratorBlock> EXTENDED_FLUID_GENERATOR = BLOCKS.register("extended_fluid_generator", ExtendedFluidGeneratorBlock::new);
    public static final DeferredHolder<Block, ExtendedEnergyTransmitterBlock> EXTENDED_ENERGY_TRANSMITTER = BLOCKS.register("extended_energy_transmitter", ExtendedEnergyTransmitterBlock::new);
    public static final DeferredHolder<Block, ExtendedBlockBreakerBlock> EXTENDED_BLOCK_BREAKER = BLOCKS.register("extended_block_breaker", ExtendedBlockBreakerBlock::new);
    public static final DeferredHolder<Block, ExtendedBlockPlacerBlock> EXTENDED_BLOCK_PLACER = BLOCKS.register("extended_block_placer", ExtendedBlockPlacerBlock::new);
    public static final DeferredHolder<Block, ExtendedBlockSwapperBlock> EXTENDED_BLOCK_SWAPPER = BLOCKS.register("extended_block_swapper", ExtendedBlockSwapperBlock::new);
    public static final DeferredHolder<Block, ExtendedDropperBlock> EXTENDED_DROPPER = BLOCKS.register("extended_dropper", ExtendedDropperBlock::new);
    public static final DeferredHolder<Block, ExtendedSensorBlock> EXTENDED_SENSOR = BLOCKS.register("extended_sensor", ExtendedSensorBlock::new);
    public static final DeferredHolder<Block, ExtendedFluidCollectorBlock> EXTENDED_FLUID_COLLECTOR = BLOCKS.register("extended_fluid_collector", ExtendedFluidCollectorBlock::new);
    public static final DeferredHolder<Block, ExtendedFluidPlacerBlock> EXTENDED_FLUID_PLACER = BLOCKS.register("extended_fluid_placer", ExtendedFluidPlacerBlock::new);
    public static final DeferredHolder<Block, AdvancedItemCollectorBlock> ADVANCED_ITEM_COLLECTOR = BLOCKS.register("advanced_item_collector", AdvancedItemCollectorBlock::new);
    public static final DeferredHolder<Block, EntitySuppressorBlock> ENTITY_SUPPRESSOR = BLOCKS.register("entity_suppressor", EntitySuppressorBlock::new);
    public static final DeferredHolder<Block, RangeBlockerBlock> RANGE_BLOCKER = BLOCKS.register("range_blocker", RangeBlockerBlock::new);
    public static final DeferredHolder<Block, ChargedLightningRodBlock> CHARGED_LIGHTNING_ROD = BLOCKS.register("charged_lightning_rod", ChargedLightningRodBlock::new);
    public static final DeferredHolder<Block, CrystalIncubatorBlock> CRYSTAL_INCUBATOR = BLOCKS.register("crystal_incubator", CrystalIncubatorBlock::new);
    public static final DeferredHolder<Block, GreenhouseBlock> GREENHOUSE = BLOCKS.register("greenhouse", GreenhouseBlock::new);
    public static final DeferredHolder<Block, LargeGreenhouseBlock> LARGE_GREENHOUSE = BLOCKS.register("large_greenhouse", LargeGreenhouseBlock::new);
    public static final DeferredHolder<Block, LargeGreenhousePartBlock> LARGE_GREENHOUSE_PART = BLOCKS.register("large_greenhouse_part", LargeGreenhousePartBlock::new);
    public static final DeferredHolder<Block, LifeSynthesisVatBlock> LIFE_SYNTHESIS_VAT = BLOCKS.register("life_synthesis_vat", LifeSynthesisVatBlock::new);
    public static final DeferredHolder<Block, LifeSynthesisPartBlock> LIFE_SYNTHESIS_PART = BLOCKS.register("life_synthesis_part", LifeSynthesisPartBlock::new);
    public static final DeferredHolder<Block, BioFactoryBlock> BIO_FACTORY = BLOCKS.register("bio_factory", BioFactoryBlock::new);
    public static final DeferredHolder<Block, LifeBreederBlock> LIFE_BREEDER = BLOCKS.register("life_breeder", LifeBreederBlock::new);
    public static final DeferredHolder<Block, FactoryPackerBlock> FACTORY_PACKER = BLOCKS.register("factory_packer", FactoryPackerBlock::new);
    public static final DeferredHolder<Block, MineralExtractorBlock> MINERAL_EXTRACTOR = BLOCKS.register("mineral_extractor", MineralExtractorBlock::new);
    public static final DeferredHolder<Block, LargeMineralExtractorBlock> LARGE_MINERAL_EXTRACTOR = BLOCKS.register("large_mineral_extractor", LargeMineralExtractorBlock::new);
    public static final DeferredHolder<Block, LargeMineralExtractorPartBlock> LARGE_MINERAL_EXTRACTOR_PART = BLOCKS.register("large_mineral_extractor_part", LargeMineralExtractorPartBlock::new);
    public static final DeferredHolder<Block, DecorativeFumoBlock> XINGYE_FUMO = BLOCKS.register("xingye_fumo", DecorativeFumoBlock::new);
    public static final DeferredHolder<Block, DecorativeFumoBlock> CAINIAOYO_FUMO = BLOCKS.register("cainiaoyo_fumo", DecorativeFumoBlock::new);
    public static final DeferredHolder<Block, DecorativeFumoBlock> MAIQILIN_FUMO = BLOCKS.register("maiqilin_fumo", DecorativeFumoBlock::new);

    // Tiered Solar Panels
    public static final DeferredHolder<Block, SolarPanelBlock> CONCENTRATED_SOLAR_PANEL = BLOCKS.register(
            "concentrated_solar_panel", () -> new SolarPanelBlock(SolarPanelTier.CONCENTRATED));
    public static final DeferredHolder<Block, SolarPanelBlock> SINGULARITY_SOLAR_PANEL = BLOCKS.register(
            "singularity_solar_panel", () -> new SolarPanelBlock(SolarPanelTier.SINGULARITY));
    public static final DeferredHolder<Block, SolarPanelBlock> STELLAR_FUSION_SOLAR_PANEL = BLOCKS.register(
            "stellar_fusion_solar_panel", () -> new SolarPanelBlock(SolarPanelTier.STELLAR_FUSION));
    public static final DeferredHolder<Block, SolarPanelBlock> DIMENSIONAL_COLLAPSE_SOLAR_PANEL = BLOCKS.register(
            "dimensional_collapse_solar_panel", () -> new SolarPanelBlock(SolarPanelTier.DIMENSIONAL_COLLAPSE));
    public static final DeferredHolder<Block, SolarPanelBlock> CREATIVE_SOLAR_PANEL = BLOCKS.register(
            "creative_solar_panel", () -> new SolarPanelBlock(SolarPanelTier.CREATIVE));

    // Glue Activator
    public static final DeferredHolder<Block, BasicGlueActivatorBlock> BASIC_GLUE_ACTIVATOR = BLOCKS.register("basic_glue_activator", BasicGlueActivatorBlock::new);
    public static final DeferredHolder<Block, AdvancedGlueActivatorBlock> ADVANCED_GLUE_ACTIVATOR = BLOCKS.register("advanced_glue_activator", AdvancedGlueActivatorBlock::new);
    public static final DeferredHolder<Block, ExtendedGlueActivatorBlock> EXTENDED_GLUE_ACTIVATOR = BLOCKS.register("extended_glue_activator", ExtendedGlueActivatorBlock::new);

    // Gel Generator
    public static final DeferredHolder<Block, AdvancedGelGeneratorBlock> ADVANCED_GEL_GENERATOR = BLOCKS.register("advanced_gel_generator", AdvancedGelGeneratorBlock::new);
    public static final DeferredHolder<Block, ExtendedGelGeneratorBlock> EXTENDED_GEL_GENERATOR = BLOCKS.register("extended_gel_generator", ExtendedGelGeneratorBlock::new);

    // Fluid Stabilizer
    public static final DeferredHolder<Block, BasicFluidStabilizerBlock> BASIC_FLUID_STABILIZER = BLOCKS.register("basic_fluid_stabilizer", BasicFluidStabilizerBlock::new);
    public static final DeferredHolder<Block, AdvancedFluidStabilizerBlock> ADVANCED_FLUID_STABILIZER = BLOCKS.register("advanced_fluid_stabilizer", AdvancedFluidStabilizerBlock::new);
    public static final DeferredHolder<Block, ExtendedFluidStabilizerBlock> EXTENDED_FLUID_STABILIZER = BLOCKS.register("extended_fluid_stabilizer", ExtendedFluidStabilizerBlock::new);

    // Item Sender
    public static final DeferredHolder<Block, BasicItemSenderBlock> BASIC_ITEM_SENDER = BLOCKS.register("basic_item_sender", BasicItemSenderBlock::new);
    public static final DeferredHolder<Block, AdvancedItemSenderBlock> ADVANCED_ITEM_SENDER = BLOCKS.register("advanced_item_sender", AdvancedItemSenderBlock::new);
    public static final DeferredHolder<Block, ExtendedItemSenderBlock> EXTENDED_ITEM_SENDER = BLOCKS.register("extended_item_sender", ExtendedItemSenderBlock::new);

    // Fluid Sender
    public static final DeferredHolder<Block, BasicFluidSenderBlock> BASIC_FLUID_SENDER = BLOCKS.register("basic_fluid_sender", BasicFluidSenderBlock::new);
    public static final DeferredHolder<Block, AdvancedFluidSenderBlock> ADVANCED_FLUID_SENDER = BLOCKS.register("advanced_fluid_sender", AdvancedFluidSenderBlock::new);
    public static final DeferredHolder<Block, ExtendedFluidSenderBlock> EXTENDED_FLUID_SENDER = BLOCKS.register("extended_fluid_sender", ExtendedFluidSenderBlock::new);

    // Item Receiver
    public static final DeferredHolder<Block, BasicItemReceiverBlock> BASIC_ITEM_RECEIVER = BLOCKS.register("basic_item_receiver", BasicItemReceiverBlock::new);
    public static final DeferredHolder<Block, AdvancedItemReceiverBlock> ADVANCED_ITEM_RECEIVER = BLOCKS.register("advanced_item_receiver", AdvancedItemReceiverBlock::new);
    public static final DeferredHolder<Block, ExtendedItemReceiverBlock> EXTENDED_ITEM_RECEIVER = BLOCKS.register("extended_item_receiver", ExtendedItemReceiverBlock::new);

    // Fluid Receiver
    public static final DeferredHolder<Block, BasicFluidReceiverBlock> BASIC_FLUID_RECEIVER = BLOCKS.register("basic_fluid_receiver", BasicFluidReceiverBlock::new);
    public static final DeferredHolder<Block, AdvancedFluidReceiverBlock> ADVANCED_FLUID_RECEIVER = BLOCKS.register("advanced_fluid_receiver", AdvancedFluidReceiverBlock::new);
    public static final DeferredHolder<Block, ExtendedFluidReceiverBlock> EXTENDED_FLUID_RECEIVER = BLOCKS.register("extended_fluid_receiver", ExtendedFluidReceiverBlock::new);

    // Life Extractor
    public static final DeferredHolder<Block, AdvancedLifeExtractorBlock> ADVANCED_LIFE_EXTRACTOR = BLOCKS.register("advanced_life_extractor", AdvancedLifeExtractorBlock::new);
    public static final DeferredHolder<Block, ExtendedLifeExtractorBlock> EXTENDED_LIFE_EXTRACTOR = BLOCKS.register("extended_life_extractor", ExtendedLifeExtractorBlock::new);

    // Bio Extractor
    public static final DeferredHolder<Block, AdvancedBioExtractorBlock> ADVANCED_BIO_EXTRACTOR = BLOCKS.register("advanced_bio_extractor", AdvancedBioExtractorBlock::new);
    public static final DeferredHolder<Block, ExtendedBioExtractorBlock> EXTENDED_BIO_EXTRACTOR = BLOCKS.register("extended_bio_extractor", ExtendedBioExtractorBlock::new);

    // Infusion Machine
    public static final DeferredHolder<Block, AdvancedInfusionMachineBlock> ADVANCED_INFUSION_MACHINE = BLOCKS.register("advanced_infusion_machine", AdvancedInfusionMachineBlock::new);
    public static final DeferredHolder<Block, ExtendedInfusionMachineBlock> EXTENDED_INFUSION_MACHINE = BLOCKS.register("extended_infusion_machine", ExtendedInfusionMachineBlock::new);

    // Potion Brewer
    public static final DeferredHolder<Block, AdvancedPotionBrewerBlock> ADVANCED_POTION_BREWER = BLOCKS.register("advanced_potion_brewer", AdvancedPotionBrewerBlock::new);

    // Bio Crusher
    public static final DeferredHolder<Block, AdvancedBioCrusherBlock> ADVANCED_BIO_CRUSHER = BLOCKS.register("advanced_bio_crusher", AdvancedBioCrusherBlock::new);
    public static final DeferredHolder<Block, ExtendedBioCrusherBlock> EXTENDED_BIO_CRUSHER = BLOCKS.register("extended_bio_crusher", ExtendedBioCrusherBlock::new);
    public static final DeferredHolder<Block, LootFabricatorBlock> LOOT_FABRICATOR = BLOCKS.register("loot_fabricator", LootFabricatorBlock::new);

    // Advanced Energy Transmitter
    public static final DeferredHolder<Block, CreativeEnergyCellBlock> CREATIVE_ENERGY_CELL = BLOCKS.register("creative_energy_cell", CreativeEnergyCellBlock::new);
    public static final DeferredHolder<Block, AdvancedEnergyTransmitterBlock> ADVANCED_ENERGY_TRANSMITTER = BLOCKS.register("advanced_energy_transmitter", AdvancedEnergyTransmitterBlock::new);

    // Fluid Mixer
    public static final DeferredHolder<Block, AdvancedFluidMixerBlock> ADVANCED_FLUID_MIXER = BLOCKS.register("advanced_fluid_mixer", AdvancedFluidMixerBlock::new);
    public static final DeferredHolder<Block, ExtendedFluidMixerBlock> EXTENDED_FLUID_MIXER = BLOCKS.register("extended_fluid_mixer", ExtendedFluidMixerBlock::new);
}
