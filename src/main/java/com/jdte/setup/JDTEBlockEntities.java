package com.jdte.setup;

import com.jdte.JDTE;
import com.jdte.common.blockentities.*;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

import com.jdte.common.blockentities.CreativeEnergyCellBE;
public class JDTEBlockEntities {
    public static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES = DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, JDTE.MODID);

    // Keep the original block entity registry ID for existing Rockmarrow Goo.
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<CatalysisGooBE>> MINERAL_GOO =
            BLOCK_ENTITIES.register("rockmarrow_goo",
                    () -> BlockEntityType.Builder.of(CatalysisGooBE::new, JDTEBlocks.ROCKMARROW_GOO.get(),
                            JDTEBlocks.EMBERCALYX_GOO.get(), JDTEBlocks.STARPENDANT_GOO.get(),
                            JDTEBlocks.DUSKTIDE_GOO.get(), JDTEBlocks.MORPH_GOO.get()).build(null));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<MineralGrowthBE>> MINERAL_GROWTH =
            BLOCK_ENTITIES.register("mineral_growth", () -> BlockEntityType.Builder.of(MineralGrowthBE::new,
                    JDTEBlocks.MINERAL_MOTHER_ROCK.get(), JDTEBlocks.MINERAL_CRYSTAL_CLUSTER.get()).build(null));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<BioMotherRockBE>> BIO_MOTHER_ROCK =
            BLOCK_ENTITIES.register("bio_mother_rock",
                    () -> BlockEntityType.Builder.of(BioMotherRockBE::new, JDTEBlocks.BIO_MOTHER_ROCK.get()).build(null));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<CloneStationBE>> CLONE_STATION =
            BLOCK_ENTITIES.register("clone_station", () -> BlockEntityType.Builder.of(CloneStationBE::new,
                    JDTEBlocks.CLONE_CHAMBER.get(), JDTEBlocks.CLONE_LIFE_SUPPORT.get()).build(null));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<LifeGooBE>> LIFE_GOO =
            BLOCK_ENTITIES.register("life_goo", () -> BlockEntityType.Builder.of(LifeGooBE::new, JDTEBlocks.LIFE_GOO.get()).build(null));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<TerrainGooBE>> TERRAIN_GOO =
            BLOCK_ENTITIES.register("terrain_goo", () -> BlockEntityType.Builder.of(TerrainGooBE::new, JDTEBlocks.TERRAIN_GOO.get()).build(null));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<GooControllerBE>> GOO_CONTROLLER =
            BLOCK_ENTITIES.register("goo_controller", () -> BlockEntityType.Builder.of(GooControllerBE::new, JDTEBlocks.GOO_CONTROLLER.get()).build(null));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<GlowGooBE>> GLOW_GOO =
            BLOCK_ENTITIES.register("glow_goo", () -> BlockEntityType.Builder.of(GlowGooBE::new, JDTEBlocks.GLOW_GOO.get()).build(null));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<ParasiticGooBE>> PARASITIC_GOO =
            BLOCK_ENTITIES.register("parasitic_goo", () -> BlockEntityType.Builder.of(ParasiticGooBE::new, JDTEBlocks.PARASITIC_GOO.get()).build(null));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<PatternGooBE>> PATTERN_GOO =
            BLOCK_ENTITIES.register("pattern_goo",
                    () -> BlockEntityType.Builder.of(PatternGooBE::new, JDTEBlocks.PATTERN_GOO.get(), JDTEBlocks.PATTERN_RESTORE_GOO.get()).build(null));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<SampledStairsBE>> SAMPLED_STAIRS =
            BLOCK_ENTITIES.register("sampled_stairs",
                    () -> BlockEntityType.Builder.of(SampledStairsBE::new, JDTEBlocks.SAMPLED_STAIRS.get()).build(null));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<BasicTimeAcceleratorBE>> BASIC_TIME_ACCELERATOR = BLOCK_ENTITIES.register(
            "basic_time_accelerator", () -> BlockEntityType.Builder.of(BasicTimeAcceleratorBE::new, JDTEBlocks.BASIC_TIME_ACCELERATOR.get()).build(null));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<AdvancedTimeAcceleratorBE>> ADVANCED_TIME_ACCELERATOR = BLOCK_ENTITIES.register(
            "advanced_time_accelerator", () -> BlockEntityType.Builder.of(AdvancedTimeAcceleratorBE::new, JDTEBlocks.ADVANCED_TIME_ACCELERATOR.get()).build(null));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<ExtendedTimeAcceleratorBE>> EXTENDED_TIME_ACCELERATOR = BLOCK_ENTITIES.register(
            "extended_time_accelerator", () -> BlockEntityType.Builder.of(ExtendedTimeAcceleratorBE::new, JDTEBlocks.EXTENDED_TIME_ACCELERATOR.get()).build(null));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<AdvancedEntityAcceleratorBE>> ADVANCED_ENTITY_ACCELERATOR = BLOCK_ENTITIES.register(
            "advanced_entity_accelerator", () -> BlockEntityType.Builder.of(AdvancedEntityAcceleratorBE::new, JDTEBlocks.ADVANCED_ENTITY_ACCELERATOR.get()).build(null));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<ExtendedEntityAcceleratorBE>> EXTENDED_ENTITY_ACCELERATOR = BLOCK_ENTITIES.register(
            "extended_entity_accelerator", () -> BlockEntityType.Builder.of(ExtendedEntityAcceleratorBE::new, JDTEBlocks.EXTENDED_ENTITY_ACCELERATOR.get()).build(null));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<TimeFreezerBE>> TIME_FREEZER = BLOCK_ENTITIES.register(
            "time_freezer", () -> BlockEntityType.Builder.of(TimeFreezerBE::new, JDTEBlocks.TIME_FREEZER.get()).build(null));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<ChargedLightningRodBE>> CHARGED_LIGHTNING_ROD = BLOCK_ENTITIES.register(
            "charged_lightning_rod", () -> BlockEntityType.Builder.of(ChargedLightningRodBE::new, JDTEBlocks.CHARGED_LIGHTNING_ROD.get()).build(null));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<ExtendedTimeFreezerBE>> EXTENDED_TIME_FREEZER = BLOCK_ENTITIES.register(
            "extended_time_freezer", () -> BlockEntityType.Builder.of(ExtendedTimeFreezerBE::new, JDTEBlocks.EXTENDED_TIME_FREEZER.get()).build(null));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<ExtendedClickerBE>> EXTENDED_CLICKER = BLOCK_ENTITIES.register(
            "extended_clicker", () -> BlockEntityType.Builder.of(ExtendedClickerBE::new, JDTEBlocks.EXTENDED_CLICKER.get()).build(null));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<ExtendedGeneratorBE>> EXTENDED_GENERATOR = BLOCK_ENTITIES.register(
            "extended_generator", () -> BlockEntityType.Builder.of(ExtendedGeneratorBE::new, JDTEBlocks.EXTENDED_GENERATOR.get()).build(null));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<ExtendedExperienceHolderBE>> EXTENDED_EXPERIENCE_HOLDER = BLOCK_ENTITIES.register(
            "extended_experience_holder", () -> BlockEntityType.Builder.of(ExtendedExperienceHolderBE::new, JDTEBlocks.EXTENDED_EXPERIENCE_HOLDER.get()).build(null));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<ExtendedFluidGeneratorBE>> EXTENDED_FLUID_GENERATOR = BLOCK_ENTITIES.register(
            "extended_fluid_generator", () -> BlockEntityType.Builder.of(ExtendedFluidGeneratorBE::new, JDTEBlocks.EXTENDED_FLUID_GENERATOR.get()).build(null));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<ExtendedEnergyTransmitterBE>> EXTENDED_ENERGY_TRANSMITTER = BLOCK_ENTITIES.register(
            "extended_energy_transmitter", () -> BlockEntityType.Builder.of(ExtendedEnergyTransmitterBE::new, JDTEBlocks.EXTENDED_ENERGY_TRANSMITTER.get()).build(null));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<ExtendedBlockBreakerBE>> EXTENDED_BLOCK_BREAKER = BLOCK_ENTITIES.register(
            "extended_block_breaker", () -> BlockEntityType.Builder.of(ExtendedBlockBreakerBE::new, JDTEBlocks.EXTENDED_BLOCK_BREAKER.get()).build(null));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<ExtendedBlockPlacerBE>> EXTENDED_BLOCK_PLACER = BLOCK_ENTITIES.register(
            "extended_block_placer", () -> BlockEntityType.Builder.of(ExtendedBlockPlacerBE::new, JDTEBlocks.EXTENDED_BLOCK_PLACER.get()).build(null));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<ExtendedBlockSwapperBE>> EXTENDED_BLOCK_SWAPPER = BLOCK_ENTITIES.register(
            "extended_block_swapper", () -> BlockEntityType.Builder.of(ExtendedBlockSwapperBE::new, JDTEBlocks.EXTENDED_BLOCK_SWAPPER.get()).build(null));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<ExtendedDropperBE>> EXTENDED_DROPPER = BLOCK_ENTITIES.register(
            "extended_dropper", () -> BlockEntityType.Builder.of(ExtendedDropperBE::new, JDTEBlocks.EXTENDED_DROPPER.get()).build(null));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<ExtendedSensorBE>> EXTENDED_SENSOR = BLOCK_ENTITIES.register(
            "extended_sensor", () -> BlockEntityType.Builder.of(ExtendedSensorBE::new, JDTEBlocks.EXTENDED_SENSOR.get()).build(null));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<ExtendedFluidCollectorBE>> EXTENDED_FLUID_COLLECTOR = BLOCK_ENTITIES.register(
            "extended_fluid_collector", () -> BlockEntityType.Builder.of(ExtendedFluidCollectorBE::new, JDTEBlocks.EXTENDED_FLUID_COLLECTOR.get()).build(null));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<ExtendedFluidPlacerBE>> EXTENDED_FLUID_PLACER = BLOCK_ENTITIES.register(
            "extended_fluid_placer", () -> BlockEntityType.Builder.of(ExtendedFluidPlacerBE::new, JDTEBlocks.EXTENDED_FLUID_PLACER.get()).build(null));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<AdvancedItemCollectorBE>> ADVANCED_ITEM_COLLECTOR = BLOCK_ENTITIES.register(
            "advanced_item_collector", () -> BlockEntityType.Builder.of(AdvancedItemCollectorBE::new, JDTEBlocks.ADVANCED_ITEM_COLLECTOR.get()).build(null));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<EntitySuppressorBE>> ENTITY_SUPPRESSOR = BLOCK_ENTITIES.register(
            "entity_suppressor", () -> BlockEntityType.Builder.of(EntitySuppressorBE::new, JDTEBlocks.ENTITY_SUPPRESSOR.get()).build(null));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<RangeBlockerBE>> RANGE_BLOCKER = BLOCK_ENTITIES.register(
            "range_blocker", () -> BlockEntityType.Builder.of(RangeBlockerBE::new, JDTEBlocks.RANGE_BLOCKER.get()).build(null));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<FactoryPackerBE>> FACTORY_PACKER = BLOCK_ENTITIES.register(
            "factory_packer", () -> BlockEntityType.Builder.of(FactoryPackerBE::new, JDTEBlocks.FACTORY_PACKER.get()).build(null));

    // Glue Activator
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<BasicGlueActivatorBE>> BASIC_GLUE_ACTIVATOR = BLOCK_ENTITIES.register(
            "basic_glue_activator", () -> BlockEntityType.Builder.of(BasicGlueActivatorBE::new, JDTEBlocks.BASIC_GLUE_ACTIVATOR.get()).build(null));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<AdvancedGlueActivatorBE>> ADVANCED_GLUE_ACTIVATOR = BLOCK_ENTITIES.register(
            "advanced_glue_activator", () -> BlockEntityType.Builder.of(AdvancedGlueActivatorBE::new, JDTEBlocks.ADVANCED_GLUE_ACTIVATOR.get()).build(null));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<ExtendedGlueActivatorBE>> EXTENDED_GLUE_ACTIVATOR = BLOCK_ENTITIES.register(
            "extended_glue_activator", () -> BlockEntityType.Builder.of(ExtendedGlueActivatorBE::new, JDTEBlocks.EXTENDED_GLUE_ACTIVATOR.get()).build(null));

    // Gel Generator
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<AdvancedGelGeneratorBE>> ADVANCED_GEL_GENERATOR = BLOCK_ENTITIES.register(
            "advanced_gel_generator", () -> BlockEntityType.Builder.of(AdvancedGelGeneratorBE::new, JDTEBlocks.ADVANCED_GEL_GENERATOR.get()).build(null));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<ExtendedGelGeneratorBE>> EXTENDED_GEL_GENERATOR = BLOCK_ENTITIES.register(
            "extended_gel_generator", () -> BlockEntityType.Builder.of(ExtendedGelGeneratorBE::new, JDTEBlocks.EXTENDED_GEL_GENERATOR.get()).build(null));

    // Fluid Stabilizer
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<BasicFluidStabilizerBE>> BASIC_FLUID_STABILIZER = BLOCK_ENTITIES.register(
            "basic_fluid_stabilizer", () -> BlockEntityType.Builder.of(BasicFluidStabilizerBE::new, JDTEBlocks.BASIC_FLUID_STABILIZER.get()).build(null));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<AdvancedFluidStabilizerBE>> ADVANCED_FLUID_STABILIZER = BLOCK_ENTITIES.register(
            "advanced_fluid_stabilizer", () -> BlockEntityType.Builder.of(AdvancedFluidStabilizerBE::new, JDTEBlocks.ADVANCED_FLUID_STABILIZER.get()).build(null));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<ExtendedFluidStabilizerBE>> EXTENDED_FLUID_STABILIZER = BLOCK_ENTITIES.register(
            "extended_fluid_stabilizer", () -> BlockEntityType.Builder.of(ExtendedFluidStabilizerBE::new, JDTEBlocks.EXTENDED_FLUID_STABILIZER.get()).build(null));

    // Item Sender
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<BasicItemSenderBE>> BASIC_ITEM_SENDER = BLOCK_ENTITIES.register(
            "basic_item_sender", () -> BlockEntityType.Builder.of(BasicItemSenderBE::new, JDTEBlocks.BASIC_ITEM_SENDER.get()).build(null));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<AdvancedItemSenderBE>> ADVANCED_ITEM_SENDER = BLOCK_ENTITIES.register(
            "advanced_item_sender", () -> BlockEntityType.Builder.of(AdvancedItemSenderBE::new, JDTEBlocks.ADVANCED_ITEM_SENDER.get()).build(null));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<ExtendedItemSenderBE>> EXTENDED_ITEM_SENDER = BLOCK_ENTITIES.register(
            "extended_item_sender", () -> BlockEntityType.Builder.of(ExtendedItemSenderBE::new, JDTEBlocks.EXTENDED_ITEM_SENDER.get()).build(null));

    // Fluid Sender
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<BasicFluidSenderBE>> BASIC_FLUID_SENDER = BLOCK_ENTITIES.register(
            "basic_fluid_sender", () -> BlockEntityType.Builder.of(BasicFluidSenderBE::new, JDTEBlocks.BASIC_FLUID_SENDER.get()).build(null));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<AdvancedFluidSenderBE>> ADVANCED_FLUID_SENDER = BLOCK_ENTITIES.register(
            "advanced_fluid_sender", () -> BlockEntityType.Builder.of(AdvancedFluidSenderBE::new, JDTEBlocks.ADVANCED_FLUID_SENDER.get()).build(null));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<ExtendedFluidSenderBE>> EXTENDED_FLUID_SENDER = BLOCK_ENTITIES.register(
            "extended_fluid_sender", () -> BlockEntityType.Builder.of(ExtendedFluidSenderBE::new, JDTEBlocks.EXTENDED_FLUID_SENDER.get()).build(null));

    // Item Receiver
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<BasicItemReceiverBE>> BASIC_ITEM_RECEIVER = BLOCK_ENTITIES.register(
            "basic_item_receiver", () -> BlockEntityType.Builder.of(BasicItemReceiverBE::new, JDTEBlocks.BASIC_ITEM_RECEIVER.get()).build(null));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<AdvancedItemReceiverBE>> ADVANCED_ITEM_RECEIVER = BLOCK_ENTITIES.register(
            "advanced_item_receiver", () -> BlockEntityType.Builder.of(AdvancedItemReceiverBE::new, JDTEBlocks.ADVANCED_ITEM_RECEIVER.get()).build(null));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<ExtendedItemReceiverBE>> EXTENDED_ITEM_RECEIVER = BLOCK_ENTITIES.register(
            "extended_item_receiver", () -> BlockEntityType.Builder.of(ExtendedItemReceiverBE::new, JDTEBlocks.EXTENDED_ITEM_RECEIVER.get()).build(null));

    // Fluid Receiver
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<BasicFluidReceiverBE>> BASIC_FLUID_RECEIVER = BLOCK_ENTITIES.register(
            "basic_fluid_receiver", () -> BlockEntityType.Builder.of(BasicFluidReceiverBE::new, JDTEBlocks.BASIC_FLUID_RECEIVER.get()).build(null));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<AdvancedFluidReceiverBE>> ADVANCED_FLUID_RECEIVER = BLOCK_ENTITIES.register(
            "advanced_fluid_receiver", () -> BlockEntityType.Builder.of(AdvancedFluidReceiverBE::new, JDTEBlocks.ADVANCED_FLUID_RECEIVER.get()).build(null));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<ExtendedFluidReceiverBE>> EXTENDED_FLUID_RECEIVER = BLOCK_ENTITIES.register(
            "extended_fluid_receiver", () -> BlockEntityType.Builder.of(ExtendedFluidReceiverBE::new, JDTEBlocks.EXTENDED_FLUID_RECEIVER.get()).build(null));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<CrystalIncubatorBE>> CRYSTAL_INCUBATOR = BLOCK_ENTITIES.register(
            "crystal_incubator", () -> BlockEntityType.Builder.of(CrystalIncubatorBE::new, JDTEBlocks.CRYSTAL_INCUBATOR.get()).build(null));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<GreenhouseBE>> GREENHOUSE = BLOCK_ENTITIES.register(
            "greenhouse", () -> BlockEntityType.Builder.of(GreenhouseBE::new, JDTEBlocks.GREENHOUSE.get()).build(null));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<LargeGreenhouseBE>> LARGE_GREENHOUSE = BLOCK_ENTITIES.register(
            "large_greenhouse", () -> BlockEntityType.Builder.of(LargeGreenhouseBE::new, JDTEBlocks.LARGE_GREENHOUSE.get()).build(null));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<LifeSynthesisVatBE>> LIFE_SYNTHESIS_VAT = BLOCK_ENTITIES.register(
            "life_synthesis_vat", () -> BlockEntityType.Builder.of(LifeSynthesisVatBE::new, JDTEBlocks.LIFE_SYNTHESIS_VAT.get()).build(null));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<BioFactoryBE>> BIO_FACTORY = BLOCK_ENTITIES.register(
            "bio_factory", () -> BlockEntityType.Builder.of(BioFactoryBE::new, JDTEBlocks.BIO_FACTORY.get()).build(null));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<LifeBreederBE>> LIFE_BREEDER = BLOCK_ENTITIES.register(
            "life_breeder", () -> BlockEntityType.Builder.of(LifeBreederBE::new, JDTEBlocks.LIFE_BREEDER.get()).build(null));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<MineralExtractorBE>> MINERAL_EXTRACTOR = BLOCK_ENTITIES.register(
            "mineral_extractor", () -> BlockEntityType.Builder.of(MineralExtractorBE::new, JDTEBlocks.MINERAL_EXTRACTOR.get()).build(null));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<LargeMineralExtractorBE>> LARGE_MINERAL_EXTRACTOR = BLOCK_ENTITIES.register(
            "large_mineral_extractor", () -> BlockEntityType.Builder.of(LargeMineralExtractorBE::new, JDTEBlocks.LARGE_MINERAL_EXTRACTOR.get()).build(null));

    // Life Extractor
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<AdvancedLifeExtractorBE>> ADVANCED_LIFE_EXTRACTOR = BLOCK_ENTITIES.register(
            "advanced_life_extractor", () -> BlockEntityType.Builder.of(AdvancedLifeExtractorBE::new, JDTEBlocks.ADVANCED_LIFE_EXTRACTOR.get()).build(null));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<ExtendedLifeExtractorBE>> EXTENDED_LIFE_EXTRACTOR = BLOCK_ENTITIES.register(
            "extended_life_extractor", () -> BlockEntityType.Builder.of(ExtendedLifeExtractorBE::new, JDTEBlocks.EXTENDED_LIFE_EXTRACTOR.get()).build(null));

    // Bio Extractor
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<AdvancedBioExtractorBE>> ADVANCED_BIO_EXTRACTOR = BLOCK_ENTITIES.register(
            "advanced_bio_extractor", () -> BlockEntityType.Builder.of(AdvancedBioExtractorBE::new, JDTEBlocks.ADVANCED_BIO_EXTRACTOR.get()).build(null));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<ExtendedBioExtractorBE>> EXTENDED_BIO_EXTRACTOR = BLOCK_ENTITIES.register(
            "extended_bio_extractor", () -> BlockEntityType.Builder.of(ExtendedBioExtractorBE::new, JDTEBlocks.EXTENDED_BIO_EXTRACTOR.get()).build(null));

    // Infusion Machine
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<AdvancedInfusionMachineBE>> ADVANCED_INFUSION_MACHINE = BLOCK_ENTITIES.register(
            "advanced_infusion_machine", () -> BlockEntityType.Builder.of(AdvancedInfusionMachineBE::new, JDTEBlocks.ADVANCED_INFUSION_MACHINE.get()).build(null));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<ExtendedInfusionMachineBE>> EXTENDED_INFUSION_MACHINE = BLOCK_ENTITIES.register(
            "extended_infusion_machine", () -> BlockEntityType.Builder.of(ExtendedInfusionMachineBE::new, JDTEBlocks.EXTENDED_INFUSION_MACHINE.get()).build(null));

    // Potion Brewer
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<AdvancedPotionBrewerBE>> ADVANCED_POTION_BREWER = BLOCK_ENTITIES.register(
            "advanced_potion_brewer", () -> BlockEntityType.Builder.of(AdvancedPotionBrewerBE::new, JDTEBlocks.ADVANCED_POTION_BREWER.get()).build(null));

    // Bio Crusher
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<AdvancedBioCrusherBE>> ADVANCED_BIO_CRUSHER = BLOCK_ENTITIES.register(
            "advanced_bio_crusher", () -> BlockEntityType.Builder.of(AdvancedBioCrusherBE::new, JDTEBlocks.ADVANCED_BIO_CRUSHER.get()).build(null));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<ExtendedBioCrusherBE>> EXTENDED_BIO_CRUSHER = BLOCK_ENTITIES.register(
            "extended_bio_crusher", () -> BlockEntityType.Builder.of(ExtendedBioCrusherBE::new, JDTEBlocks.EXTENDED_BIO_CRUSHER.get()).build(null));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<LootFabricatorBE>> LOOT_FABRICATOR = BLOCK_ENTITIES.register(
            "loot_fabricator", () -> BlockEntityType.Builder.of(LootFabricatorBE::new, JDTEBlocks.LOOT_FABRICATOR.get()).build(null));

    // Advanced Energy Transmitter
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<CreativeEnergyCellBE>> CREATIVE_ENERGY_CELL = BLOCK_ENTITIES.register(
            "creative_energy_cell", () -> BlockEntityType.Builder.of(CreativeEnergyCellBE::new, JDTEBlocks.CREATIVE_ENERGY_CELL.get()).build(null));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<AdvancedEnergyTransmitterBE>> ADVANCED_ENERGY_TRANSMITTER = BLOCK_ENTITIES.register(
            "advanced_energy_transmitter", () -> BlockEntityType.Builder.of(AdvancedEnergyTransmitterBE::new, JDTEBlocks.ADVANCED_ENERGY_TRANSMITTER.get()).build(null));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<SolarPanelBE>> SOLAR_PANEL = BLOCK_ENTITIES.register(
            "solar_panel", () -> BlockEntityType.Builder.of(SolarPanelBE::new,
                    JDTEBlocks.CONCENTRATED_SOLAR_PANEL.get(), JDTEBlocks.SINGULARITY_SOLAR_PANEL.get(),
                    JDTEBlocks.STELLAR_FUSION_SOLAR_PANEL.get(), JDTEBlocks.DIMENSIONAL_COLLAPSE_SOLAR_PANEL.get(),
                    JDTEBlocks.CREATIVE_SOLAR_PANEL.get()).build(null));

    // Fluid Mixer
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<AdvancedFluidMixerBE>> ADVANCED_FLUID_MIXER = BLOCK_ENTITIES.register(
            "advanced_fluid_mixer", () -> BlockEntityType.Builder.of(AdvancedFluidMixerBE::new, JDTEBlocks.ADVANCED_FLUID_MIXER.get()).build(null));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<ExtendedFluidMixerBE>> EXTENDED_FLUID_MIXER = BLOCK_ENTITIES.register(
            "extended_fluid_mixer", () -> BlockEntityType.Builder.of(ExtendedFluidMixerBE::new, JDTEBlocks.EXTENDED_FLUID_MIXER.get()).build(null));
}
