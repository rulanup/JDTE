package com.jdte.client;

import com.jdte.JDTE;
import com.jdte.common.fluid.FuelFluid;
import com.jdte.common.fluid.GooFluid;
import com.jdte.common.fluid.LifeFluidType;
import com.jdte.setup.JDTEFluids;
import net.neoforged.neoforge.client.extensions.common.IClientFluidTypeExtensions;
import net.neoforged.neoforge.client.extensions.common.RegisterClientExtensionsEvent;
import com.jdte.client.entityrenders.PlayerCloneRenderer;
import com.jdte.client.entityrenders.TimeAcceleratorEffectRenderer;
import com.jdte.client.entityrenders.UltimateTimeWandRenderer;
import com.jdte.client.renderers.AdvancedEnergyTransmitterBER;
import com.jdte.client.renderers.AdvancedItemCollectorBER;
import com.jdte.client.renderers.ExtendedExperienceHolderBER;
import com.jdte.client.renderers.MineralExtractorBER;
import com.jdte.client.renderers.MineralGrowthColors;
import com.jdte.client.renderers.BioGrowthColors;
import com.jdte.client.renderers.SampledStairsModel;
import com.jdte.client.renderers.TimeAcceleratorBER;
import com.jdte.client.screens.*;
import com.jdte.common.integrations.BotanyPotsGreenhouseIntegration;
import com.jdte.common.items.FactoryPackageItem;
import com.jdte.common.items.LargeFuelCanisterItem;
import com.jdte.common.items.LargePocketGeneratorItem;
import com.jdte.common.items.LargePotionCanisterItem;
import com.jdte.common.items.UltimateTimeWandData;
import com.jdte.common.utils.GuiUpgradeLayoutConfig;
import com.jdte.setup.JDTEBlockEntities;
import com.jdte.setup.JDTEEntities;
import com.jdte.setup.JDTEItems;
import com.jdte.setup.JDTEDataComponents;
import com.jdte.setup.JDTEConfig;
import com.jdte.setup.JDTEMenus;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.item.ItemProperties;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManagerReloadListener;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.ModList;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import net.neoforged.neoforge.client.event.RegisterMenuScreensEvent;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.ModelEvent;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.neoforge.client.event.RegisterClientReloadListenersEvent;
import net.neoforged.neoforge.client.event.RegisterColorHandlersEvent;
import net.neoforged.neoforge.client.event.RecipesUpdatedEvent;
import net.neoforged.neoforge.common.NeoForge;

@EventBusSubscriber(modid = JDTE.MODID, value = Dist.CLIENT)
public class JDTEClientSetup {
    private record FluidAppearance(ResourceLocation still, ResourceLocation flow, int tint) implements IClientFluidTypeExtensions {
        @Override public ResourceLocation getStillTexture() { return still; }
        @Override public ResourceLocation getFlowingTexture() { return flow; }
        @Override public int getTintColor() { return tint; }
    }

    @SubscribeEvent
    public static void registerFluidAppearance(RegisterClientExtensionsEvent event) {
        var waterStill = ResourceLocation.withDefaultNamespace("block/water_still");
        var waterFlow = ResourceLocation.withDefaultNamespace("block/water_flow");
        event.registerFluidType(new FluidAppearance(LifeFluidType.STILL_TEXTURE, LifeFluidType.FLOWING_TEXTURE,
                0xFFDC143C), JDTEFluids.LIFE_FLUID_TYPE.get());
        for (var entry : JDTEFluids.FLUID_TYPES.getEntries()) {
            if (entry.get() instanceof FuelFluid.Type fuel) {
                event.registerFluidType(new FluidAppearance(JDTE.id("block/fuel_still"), waterFlow, fuel.tint()), fuel);
            } else if (entry.get() instanceof GooFluid.Type goo) {
                event.registerFluidType(new FluidAppearance(waterStill, waterFlow, goo.tint()), goo);
            }
        }
    }

    private static java.util.List<com.jdte.common.blocks.GooSoilBlock> soils() {
        return java.util.List.of(com.jdte.setup.JDTEBlocks.ROCKMARROW_SOIL.get(), com.jdte.setup.JDTEBlocks.EMBERCALYX_SOIL.get(),
                com.jdte.setup.JDTEBlocks.STARPENDANT_SOIL.get(), com.jdte.setup.JDTEBlocks.DUSKTIDE_SOIL.get());
    }

    @SubscribeEvent
    public static void registerMineralBlockColors(RegisterColorHandlersEvent.Block event) {
        for (var soil : soils()) event.register((state, level, pos, tint) -> soil.tint(), soil);
        MineralGrowthColors.registerBlocks(event);
        BioGrowthColors.registerBlocks(event);
        SampledStairsModel.registerBlockColor(event);
    }

    @SubscribeEvent
    public static void registerMineralItemColors(RegisterColorHandlersEvent.Item event) {
        var bucketColor = new net.neoforged.neoforge.client.model.DynamicFluidContainerModel.Colors();
        for (var goo : GooFluid.values()) event.register(bucketColor, goo.bucket.get());
        for (var fuel : com.jdte.setup.JDTEFluids.FUELS) event.register(bucketColor, fuel.bucket.get());
        for (var soil : soils()) event.register((stack, tint) -> soil.tint(), soil);
        MineralGrowthColors.registerItems(event);
        BioGrowthColors.registerItems(event);
        SampledStairsModel.registerItemColor(event);
    }

    @SubscribeEvent
    public static void installSampledStairsModel(ModelEvent.ModifyBakingResult event) {
        SampledStairsModel.install(event);
        com.jdte.client.renderers.ConnectedPhaseModel.install(event);
    }

    @SubscribeEvent
    public static void clientSetup(FMLClientSetupEvent event) {
        if (ModList.get().isLoaded("jei")) {
            NeoForge.EVENT_BUS.addListener((RecipesUpdatedEvent recipesEvent) ->
                    com.jdte.client.jei.JDTEJeiPlugin.refreshGelCatalysisRecipes());
        }
        // Guarded so the optional Botany Pots integration class never loads without the mod, and
        // registered here so the client-only event class never loads on the dedicated server.
        if (ModList.get().isLoaded("botanypots")) {
            NeoForge.EVENT_BUS.addListener((RecipesUpdatedEvent recipesEvent) ->
                    BotanyPotsGreenhouseIntegration.invalidateCrops());
        }
        event.enqueueWork(() -> LegacyTexturePackExporter.exportIfMissing(
                Minecraft.getInstance().gameDirectory.toPath(),
                () -> JDTE.class.getResourceAsStream(LegacyTexturePackExporter.PACK_RESOURCE)));
        event.enqueueWork(() -> ItemProperties.register(
                JDTEItems.FACTORY_PACKAGE.get(),
                ResourceLocation.fromNamespaceAndPath(JDTE.MODID, "filled"),
                (stack, level, entity, seed) -> FactoryPackageItem.isFilled(stack) ? 1.0F : 0.0F));
        event.enqueueWork(() -> {
            ItemProperties.register(
                    JDTEItems.ULTIMATE_PORTAL_GUN.get(),
                    ResourceLocation.fromNamespaceAndPath(JDTE.MODID, "fullness"),
                    (stack, level, entity, seed) -> com.jdte.common.items.UltimatePortalGunItem.getFullness(stack));
            ItemProperties.register(
                    JDTEItems.ULTIMATE_TIME_WAND.get(),
                    ResourceLocation.fromNamespaceAndPath(JDTE.MODID, "mode"),
                    (stack, level, entity, seed) -> UltimateTimeWandData.Mode.fromName(
                            stack.getOrDefault(JDTEDataComponents.ULTIMATE_TIME_WAND_MODE.get(),
                                    UltimateTimeWandData.Mode.NORMAL.serializedName())).ordinal());
            ItemProperties.register(
                    JDTEItems.ULTIMATE_TIME_WAND.get(),
                    ResourceLocation.fromNamespaceAndPath(JDTE.MODID, "fullness"),
                    (stack, level, entity, seed) -> {
                        var fluid = stack.getCapability(net.neoforged.neoforge.capabilities.Capabilities.FluidHandler.ITEM);
                        return fluid == null ? 0.0F : (float) fluid.getFluidInTank(0).getAmount()
                                / Math.max(1, JDTEConfig.COMMON.ultimateTimeWandFluidCapacity.get());
                    });
            ItemProperties.register(
                    JDTEItems.LARGE_POCKET_GENERATOR.get(),
                    ResourceLocation.fromNamespaceAndPath("justdirethings", "enabled"),
                    (stack, level, entity, seed) -> LargePocketGeneratorItem.getEnabledProperty(stack));
            ItemProperties.register(
                    JDTEItems.LARGE_POTION_CANISTER.get(),
                    ResourceLocation.fromNamespaceAndPath("justdirethings", "potion_fullness"),
                    (stack, level, entity, seed) -> LargePotionCanisterItem.getFullness(stack));
            ItemProperties.register(
                    JDTEItems.LARGE_FUEL_CANISTER.get(),
                    ResourceLocation.fromNamespaceAndPath("justdirethings", "fullness"),
                    (stack, level, entity, seed) -> LargeFuelCanisterItem.getFullness(stack));
        });
    }

    @SubscribeEvent
    public static void registerScreens(RegisterMenuScreensEvent event) {
        event.register(JDTEMenus.GOO_CONTROLLER.get(), GooControllerScreen::new);
        event.register(JDTEMenus.CRAFTING_PATTERN.get(), CraftingPatternScreen::new);
        event.register(JDTEMenus.PLAYER_CLONE.get(), PlayerCloneScreen::new);
        // Time Accelerators
        event.register(JDTEMenus.BASIC_TIME_ACCELERATOR.get(), BasicTimeAcceleratorScreen::new);
        event.register(JDTEMenus.ADVANCED_TIME_ACCELERATOR.get(), AdvancedTimeAcceleratorScreen::new);
        event.register(JDTEMenus.EXTENDED_TIME_ACCELERATOR.get(), ExtendedTimeAcceleratorScreen::new);
        event.register(JDTEMenus.ADVANCED_ENTITY_ACCELERATOR.get(), AdvancedEntityAcceleratorScreen::new);
        event.register(JDTEMenus.EXTENDED_ENTITY_ACCELERATOR.get(), ExtendedEntityAcceleratorScreen::new);
        event.register(JDTEMenus.TIME_FREEZER.get(), TimeFreezerScreen::new);
        event.register(JDTEMenus.CHARGED_LIGHTNING_ROD.get(), ChargedLightningRodScreen::new);
        event.register(JDTEMenus.SOLAR_PANEL.get(), SolarPanelScreen::new);
        event.register(JDTEMenus.EXTENDED_TIME_FREEZER.get(), ExtendedTimeFreezerScreen::new);

        // Extended Machines
        event.register(JDTEMenus.EXTENDED_CLICKER.get(), com.direwolf20.justdirethings.client.screens.ClickerT2Screen::new);
        event.register(JDTEMenus.EXTENDED_GENERATOR.get(), ExtendedGeneratorScreen::new);
        event.register(JDTEMenus.EXTENDED_EXPERIENCE_HOLDER.get(), ExtendedExperienceHolderScreen::new);
        event.register(JDTEMenus.EXTENDED_FLUID_GENERATOR.get(), ExtendedFluidGeneratorScreen::new);
        event.register(JDTEMenus.EXTENDED_BLOCK_BREAKER.get(), com.direwolf20.justdirethings.client.screens.BlockBreakerT2Screen::new);
        event.register(JDTEMenus.EXTENDED_BLOCK_PLACER.get(), com.direwolf20.justdirethings.client.screens.BlockPlacerT2Screen::new);
        event.register(JDTEMenus.EXTENDED_BLOCK_SWAPPER.get(), com.direwolf20.justdirethings.client.screens.BlockSwapperT2Screen::new);
        event.register(JDTEMenus.EXTENDED_DROPPER.get(), com.direwolf20.justdirethings.client.screens.DropperT2Screen::new);
        event.register(JDTEMenus.EXTENDED_SENSOR.get(), ExtendedSensorScreen::new);
        event.register(JDTEMenus.EXTENDED_FLUID_COLLECTOR.get(), com.direwolf20.justdirethings.client.screens.FluidCollectorT2Screen::new);
        event.register(JDTEMenus.EXTENDED_FLUID_PLACER.get(), com.direwolf20.justdirethings.client.screens.FluidPlacerT2Screen::new);
        event.register(JDTEMenus.ADVANCED_ITEM_COLLECTOR.get(), AdvancedItemCollectorScreen::new);
        event.register(JDTEMenus.ENTITY_SUPPRESSOR.get(), EntitySuppressorScreen::new);
        event.register(JDTEMenus.RANGE_BLOCKER.get(), RangeBlockerScreen::new);
        event.register(JDTEMenus.FACTORY_PACKER.get(), FactoryPackerScreen::new);
        event.register(JDTEMenus.LARGE_POCKET_GENERATOR.get(), LargePocketGeneratorScreen::new);
        event.register(JDTEMenus.LARGE_POTION_CANISTER.get(), LargePotionCanisterScreen::new);
        event.register(JDTEMenus.LARGE_FUEL_CANISTER.get(), LargeFuelCanisterScreen::new);
        event.register(JDTEMenus.UPGRADE_STORAGE.get(), UpgradeStorageScreen::new);
        event.register(JDTEMenus.ADVANCED_UPGRADE_STORAGE.get(), AdvancedUpgradeStorageScreen::new);

        // Glue Activators
        event.register(JDTEMenus.BASIC_GLUE_ACTIVATOR.get(), BasicGlueActivatorScreen::new);
        event.register(JDTEMenus.ADVANCED_GLUE_ACTIVATOR.get(), AdvancedGlueActivatorScreen::new);
        event.register(JDTEMenus.EXTENDED_GLUE_ACTIVATOR.get(), ExtendedGlueActivatorScreen::new);

        // Gel Generators
        event.register(JDTEMenus.ADVANCED_GEL_GENERATOR.get(), AdvancedGelGeneratorScreen::new);
        event.register(JDTEMenus.EXTENDED_GEL_GENERATOR.get(), ExtendedGelGeneratorScreen::new);

        // Fluid Stabilizer
        event.register(JDTEMenus.BASIC_FLUID_STABILIZER.get(), BasicFluidStabilizerScreen::new);
        event.register(JDTEMenus.ADVANCED_FLUID_STABILIZER.get(), AdvancedFluidStabilizerScreen::new);
        event.register(JDTEMenus.EXTENDED_FLUID_STABILIZER.get(), ExtendedFluidStabilizerScreen::new);

        // Item Senders
        event.register(JDTEMenus.BASIC_ITEM_SENDER.get(), BasicItemSenderScreen::new);
        event.register(JDTEMenus.ADVANCED_ITEM_SENDER.get(), AdvancedItemSenderScreen::new);
        event.register(JDTEMenus.EXTENDED_ITEM_SENDER.get(), ExtendedItemSenderScreen::new);

        // Fluid Senders
        event.register(JDTEMenus.BASIC_FLUID_SENDER.get(), BasicFluidSenderScreen::new);
        event.register(JDTEMenus.ADVANCED_FLUID_SENDER.get(), AdvancedFluidSenderScreen::new);
        event.register(JDTEMenus.EXTENDED_FLUID_SENDER.get(), ExtendedFluidSenderScreen::new);

        // Item Receivers
        event.register(JDTEMenus.BASIC_ITEM_RECEIVER.get(), BasicItemReceiverScreen::new);
        event.register(JDTEMenus.ADVANCED_ITEM_RECEIVER.get(), AdvancedItemReceiverScreen::new);
        event.register(JDTEMenus.EXTENDED_ITEM_RECEIVER.get(), DefaultExtendedItemReceiverScreen::new);
        event.register(JDTEMenus.CRYSTAL_INCUBATOR.get(), CrystalIncubatorScreen::new);
        event.register(JDTEMenus.GREENHOUSE.get(), GreenhouseScreen::new);
        event.register(JDTEMenus.LARGE_GREENHOUSE.get(), LargeGreenhouseScreen::new);
        event.register(JDTEMenus.BIO_FACTORY.get(), BioFactoryScreen::new);
        event.register(JDTEMenus.LIFE_BREEDER.get(), LifeBreederScreen::new);
        event.register(JDTEMenus.MINERAL_EXTRACTOR.get(), MineralExtractorScreen::new);
        event.register(JDTEMenus.LARGE_MINERAL_EXTRACTOR.get(), MineralExtractorScreen::new);
        event.register(JDTEMenus.LIFE_SYNTHESIS_VAT.get(), LifeSynthesisScreen::new);

        // Fluid Receivers
        event.register(JDTEMenus.BASIC_FLUID_RECEIVER.get(), BasicFluidReceiverScreen::new);
        event.register(JDTEMenus.ADVANCED_FLUID_RECEIVER.get(), AdvancedFluidReceiverScreen::new);
        event.register(JDTEMenus.EXTENDED_FLUID_RECEIVER.get(), ExtendedFluidReceiverScreen::new);

        // Life Extractor
        event.register(JDTEMenus.ADVANCED_LIFE_EXTRACTOR.get(), AdvancedLifeExtractorScreen::new);
        event.register(JDTEMenus.EXTENDED_LIFE_EXTRACTOR.get(), ExtendedLifeExtractorScreen::new);

        // Infusion Machine
        event.register(JDTEMenus.ADVANCED_INFUSION_MACHINE.get(), AdvancedInfusionMachineScreen::new);
        event.register(JDTEMenus.EXTENDED_INFUSION_MACHINE.get(), ExtendedInfusionMachineScreen::new);

        // Bio Crusher
        event.register(JDTEMenus.ADVANCED_BIO_CRUSHER.get(), AdvancedBioCrusherScreen::new);
        event.register(JDTEMenus.EXTENDED_BIO_CRUSHER.get(), ExtendedBioCrusherScreen::new);
        event.register(JDTEMenus.LOOT_FABRICATOR.get(), LootFabricatorScreen::new);

        // Potion Brewer
        event.register(JDTEMenus.ADVANCED_POTION_BREWER.get(), AdvancedPotionBrewerScreen::new);

        // Advanced Energy Transmitter
        event.register(JDTEMenus.ADVANCED_ENERGY_TRANSMITTER.get(), AdvancedEnergyTransmitterScreen::new);
        event.register(JDTEMenus.CREATIVE_ENERGY_CELL.get(), CreativeEnergyCellScreen::new);

        // Fluid Mixer
        event.register(JDTEMenus.ADVANCED_FLUID_MIXER.get(), AdvancedFluidMixerScreen::new);
        event.register(JDTEMenus.EXTENDED_FLUID_MIXER.get(), ExtendedFluidMixerScreen::new);

        // Bio Extractor
        event.register(JDTEMenus.ADVANCED_BIO_EXTRACTOR.get(), AdvancedBioExtractorScreen::new);
        event.register(JDTEMenus.EXTENDED_BIO_EXTRACTOR.get(), ExtendedBioExtractorScreen::new);
    }

    @SubscribeEvent
    public static void registerClientReloadListeners(RegisterClientReloadListenersEvent event) {
        event.registerReloadListener((ResourceManagerReloadListener) GuiUpgradeLayoutConfig::reload);
    }

    @SubscribeEvent
    public static void registerAdditionalModels(ModelEvent.RegisterAdditional event) {
        event.register(MineralExtractorBER.DRILL);
    }

    @SubscribeEvent
    public static void journalReload(net.neoforged.neoforge.client.event.RegisterClientReloadListenersEvent event) {
        event.registerReloadListener((net.minecraft.server.packs.resources.ResourceManagerReloadListener)
                resources -> com.jdte.client.journal.JournalScreen.invalidate());
    }

    @net.neoforged.bus.api.SubscribeEvent
    public static void registerKeyMappings(RegisterKeyMappingsEvent event) {
        event.register(JDTEKeyMappings.WRENCH_AREA_MODIFIER);
        event.register(JDTEKeyMappings.LARGE_POCKET_GENERATOR);
        event.register(JDTEKeyMappings.LARGE_POTION_CANISTER);
        event.register(JDTEKeyMappings.LARGE_FUEL_CANISTER);
        event.register(JDTEKeyMappings.PLAYER_CLONE);
        event.register(JDTEKeyMappings.JOURNAL);
    }

    @SubscribeEvent
    public static void registerRenderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerBlockEntityRenderer(JDTEBlockEntities.MINERAL_GOO.get(),
                com.direwolf20.justdirethings.client.blockentityrenders.baseber.GooBlockRender_Base::new);
        event.registerBlockEntityRenderer(JDTEBlockEntities.PATTERN_GOO.get(),
                com.direwolf20.justdirethings.client.blockentityrenders.baseber.GooBlockRender_Base::new);
        // Time Accelerators
        event.registerBlockEntityRenderer(JDTEBlockEntities.BASIC_TIME_ACCELERATOR.get(), TimeAcceleratorBER::new);
        event.registerBlockEntityRenderer(JDTEBlockEntities.ADVANCED_TIME_ACCELERATOR.get(), TimeAcceleratorBER::new);
        event.registerBlockEntityRenderer(JDTEBlockEntities.EXTENDED_TIME_ACCELERATOR.get(), TimeAcceleratorBER::new);
        event.registerBlockEntityRenderer(JDTEBlockEntities.ADVANCED_ENTITY_ACCELERATOR.get(), TimeAcceleratorBER::new);
        event.registerBlockEntityRenderer(JDTEBlockEntities.EXTENDED_ENTITY_ACCELERATOR.get(), TimeAcceleratorBER::new);
        event.registerEntityRenderer(JDTEEntities.TIME_ACCELERATOR_EFFECT.get(), TimeAcceleratorEffectRenderer::new);
        event.registerEntityRenderer(JDTEEntities.ULTIMATE_TIME_WAND.get(), UltimateTimeWandRenderer::new);
        event.registerEntityRenderer(JDTEEntities.PLAYER_CLONE.get(), PlayerCloneRenderer::new);

        // Extended Machines
        event.registerBlockEntityRenderer(JDTEBlockEntities.EXTENDED_CLICKER.get(), com.direwolf20.justdirethings.client.blockentityrenders.ClickerT2BER::new);
        event.registerBlockEntityRenderer(JDTEBlockEntities.EXTENDED_EXPERIENCE_HOLDER.get(), ExtendedExperienceHolderBER::new);
        event.registerBlockEntityRenderer(JDTEBlockEntities.EXTENDED_BLOCK_BREAKER.get(), com.direwolf20.justdirethings.client.blockentityrenders.BlockBreakerT2BER::new);
        event.registerBlockEntityRenderer(JDTEBlockEntities.EXTENDED_BLOCK_PLACER.get(), com.direwolf20.justdirethings.client.blockentityrenders.BlockPlacerT2BER::new);
        event.registerBlockEntityRenderer(JDTEBlockEntities.EXTENDED_BLOCK_SWAPPER.get(), com.direwolf20.justdirethings.client.blockentityrenders.BlockSwapperT2BER::new);
        event.registerBlockEntityRenderer(JDTEBlockEntities.EXTENDED_DROPPER.get(), com.direwolf20.justdirethings.client.blockentityrenders.DropperT2BER::new);
        event.registerBlockEntityRenderer(JDTEBlockEntities.EXTENDED_SENSOR.get(), com.direwolf20.justdirethings.client.blockentityrenders.SensorT2BER::new);
        event.registerBlockEntityRenderer(JDTEBlockEntities.EXTENDED_FLUID_COLLECTOR.get(), com.direwolf20.justdirethings.client.blockentityrenders.FluidCollectorT2BER::new);
        event.registerBlockEntityRenderer(JDTEBlockEntities.EXTENDED_FLUID_PLACER.get(), com.direwolf20.justdirethings.client.blockentityrenders.FluidPlacerT2BER::new);
        event.registerBlockEntityRenderer(JDTEBlockEntities.ADVANCED_ITEM_COLLECTOR.get(), AdvancedItemCollectorBER::new);
        event.registerBlockEntityRenderer(JDTEBlockEntities.ENTITY_SUPPRESSOR.get(), com.jdte.client.renderers.AreaAffectingBER::new);
        event.registerBlockEntityRenderer(JDTEBlockEntities.RANGE_BLOCKER.get(), com.jdte.client.renderers.AreaAffectingBER::new);
        event.registerBlockEntityRenderer(JDTEBlockEntities.FACTORY_PACKER.get(), com.jdte.client.renderers.AreaAffectingBER::new);

        // Glue Activators - 使用AreaAffectingBER渲染区域
        event.registerBlockEntityRenderer(JDTEBlockEntities.BASIC_GLUE_ACTIVATOR.get(), com.jdte.client.renderers.AreaAffectingBER::new);
        event.registerBlockEntityRenderer(JDTEBlockEntities.ADVANCED_GLUE_ACTIVATOR.get(), com.jdte.client.renderers.AreaAffectingBER::new);
        event.registerBlockEntityRenderer(JDTEBlockEntities.EXTENDED_GLUE_ACTIVATOR.get(), com.jdte.client.renderers.AreaAffectingBER::new);

        // Fluid Stabilizer - 使用AreaAffectingBER渲染区域
        event.registerBlockEntityRenderer(JDTEBlockEntities.BASIC_FLUID_STABILIZER.get(), com.jdte.client.renderers.AreaAffectingBER::new);
        event.registerBlockEntityRenderer(JDTEBlockEntities.ADVANCED_FLUID_STABILIZER.get(), com.jdte.client.renderers.AreaAffectingBER::new);
        event.registerBlockEntityRenderer(JDTEBlockEntities.EXTENDED_FLUID_STABILIZER.get(), com.jdte.client.renderers.AreaAffectingBER::new);

        // Item Senders - 使用AreaAffectingBER渲染区域
        event.registerBlockEntityRenderer(JDTEBlockEntities.BASIC_ITEM_SENDER.get(), com.jdte.client.renderers.AreaAffectingBER::new);
        event.registerBlockEntityRenderer(JDTEBlockEntities.ADVANCED_ITEM_SENDER.get(), com.jdte.client.renderers.AreaAffectingBER::new);
        event.registerBlockEntityRenderer(JDTEBlockEntities.EXTENDED_ITEM_SENDER.get(), com.jdte.client.renderers.AreaAffectingBER::new);

        // Fluid Senders - 使用AreaAffectingBER渲染区域
        event.registerBlockEntityRenderer(JDTEBlockEntities.BASIC_FLUID_SENDER.get(), com.jdte.client.renderers.AreaAffectingBER::new);
        event.registerBlockEntityRenderer(JDTEBlockEntities.ADVANCED_FLUID_SENDER.get(), com.jdte.client.renderers.AreaAffectingBER::new);
        event.registerBlockEntityRenderer(JDTEBlockEntities.EXTENDED_FLUID_SENDER.get(), com.jdte.client.renderers.AreaAffectingBER::new);

        // Item Receivers - 使用AreaAffectingBER渲染区域
        event.registerBlockEntityRenderer(JDTEBlockEntities.BASIC_ITEM_RECEIVER.get(), com.jdte.client.renderers.AreaAffectingBER::new);
        event.registerBlockEntityRenderer(JDTEBlockEntities.ADVANCED_ITEM_RECEIVER.get(), com.jdte.client.renderers.AreaAffectingBER::new);
        event.registerBlockEntityRenderer(JDTEBlockEntities.EXTENDED_ITEM_RECEIVER.get(), com.jdte.client.renderers.AreaAffectingBER::new);
        event.registerBlockEntityRenderer(JDTEBlockEntities.CRYSTAL_INCUBATOR.get(), com.jdte.client.renderers.AreaAffectingBER::new);
        event.registerBlockEntityRenderer(JDTEBlockEntities.GREENHOUSE.get(), com.jdte.client.renderers.GreenhouseBER::new);
        event.registerBlockEntityRenderer(JDTEBlockEntities.LARGE_GREENHOUSE.get(), com.jdte.client.renderers.LargeGreenhouseBER::new);
        event.registerBlockEntityRenderer(JDTEBlockEntities.BIO_FACTORY.get(), com.jdte.client.renderers.BioFactoryBER::new);
        event.registerBlockEntityRenderer(JDTEBlockEntities.MINERAL_EXTRACTOR.get(), MineralExtractorBER::new);
        event.registerBlockEntityRenderer(JDTEBlockEntities.LARGE_MINERAL_EXTRACTOR.get(), MineralExtractorBER::new);
        event.registerBlockEntityRenderer(JDTEBlockEntities.LIFE_BREEDER.get(), com.jdte.client.renderers.AreaAffectingBER::new);
        event.registerBlockEntityRenderer(JDTEBlockEntities.LIFE_SYNTHESIS_VAT.get(), com.jdte.client.renderers.LifeSynthesisVatBER::new);

        // Fluid Receivers - 使用AreaAffectingBER渲染区域
        event.registerBlockEntityRenderer(JDTEBlockEntities.BASIC_FLUID_RECEIVER.get(), com.jdte.client.renderers.AreaAffectingBER::new);
        event.registerBlockEntityRenderer(JDTEBlockEntities.ADVANCED_FLUID_RECEIVER.get(), com.jdte.client.renderers.AreaAffectingBER::new);
        event.registerBlockEntityRenderer(JDTEBlockEntities.EXTENDED_FLUID_RECEIVER.get(), com.jdte.client.renderers.AreaAffectingBER::new);

        // Life Extractor - 使用AreaAffectingBER渲染区域
        event.registerBlockEntityRenderer(JDTEBlockEntities.ADVANCED_LIFE_EXTRACTOR.get(), com.jdte.client.renderers.AreaAffectingBER::new);
        event.registerBlockEntityRenderer(JDTEBlockEntities.EXTENDED_LIFE_EXTRACTOR.get(), com.jdte.client.renderers.AreaAffectingBER::new);

        // Bio Crusher - 使用AreaAffectingBER渲染区域
        event.registerBlockEntityRenderer(JDTEBlockEntities.ADVANCED_BIO_CRUSHER.get(), com.jdte.client.renderers.AreaAffectingBER::new);
        event.registerBlockEntityRenderer(JDTEBlockEntities.EXTENDED_BIO_CRUSHER.get(), com.jdte.client.renderers.AreaAffectingBER::new);

        // Advanced Energy Transmitter
        event.registerBlockEntityRenderer(JDTEBlockEntities.ADVANCED_ENERGY_TRANSMITTER.get(), AdvancedEnergyTransmitterBER::new);

        // Bio Extractor - 使用AreaAffectingBER渲染区域
        event.registerBlockEntityRenderer(JDTEBlockEntities.ADVANCED_BIO_EXTRACTOR.get(), com.jdte.client.renderers.AreaAffectingBER::new);
        event.registerBlockEntityRenderer(JDTEBlockEntities.EXTENDED_BIO_EXTRACTOR.get(), com.jdte.client.renderers.AreaAffectingBER::new);
    }
}
