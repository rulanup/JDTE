package com.jdte;

import com.jdte.setup.JDTEAttachments;
import com.jdte.setup.JDTEBlockEntities;
import com.jdte.setup.JDTEConfig;
import com.jdte.setup.JDTEBlocks;
import com.jdte.setup.JDTECreativeTabs;
import com.jdte.setup.JDTEDataComponents;
import com.jdte.setup.JDTEEntities;
import com.jdte.setup.JDTEFluids;
import com.jdte.setup.JDTEItems;
import com.jdte.setup.JDTEMenus;
import com.jdte.setup.JDTERecipes;
import com.jdte.common.commands.JDTECommands;
import com.jdte.setup.config.TimeAcceleratorIntegratedServerDefaults;
import com.jdte.common.manager.AdvancedItemCollectorManager;
import com.jdte.common.manager.EntitySuppressorManager;
import com.jdte.common.manager.ExtendedTimeAccelerationManager;
import com.jdte.common.manager.MachineOutputManager;
import com.jdte.common.manager.PlayerCloneManager;
import com.jdte.common.manager.AEOutputManager;
import com.jdte.common.manager.RangeBlockerManager;
import com.jdte.common.manager.TimeFreezerManager;
import com.jdte.common.capabilities.MachineCapabilities;
import com.jdte.common.content.JDTEContentControl;
import com.jdte.common.content.JDTEContentEvents;
import com.jdte.common.integrations.BotanyPotsGreenhouseIntegration;
import com.jdte.common.integrations.JDTEUltimineIntegration;
import com.jdte.common.items.UltimatePortalGunItem;
import com.jdte.common.items.RepairTalismanEvents;
import com.jdte.common.items.LargePocketGeneratorItem;
import com.jdte.common.items.TimeMultitoolMiningEvents;
import com.direwolf20.justdirethings.common.capabilities.EnergyStorageItemstack;
import com.direwolf20.justdirethings.setup.Registration;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.templates.FluidHandlerItemStack;
import com.jdte.common.integrations.ae2.AdvancedEnergyTransmitterEnergySources;
import com.jdte.common.integrations.ae2.AEExtractionNetwork;
import com.jdte.common.manager.AEExtractionPlayerManager;
import com.jdte.common.integrations.ae2.AEOutputNetwork;
import com.jdte.common.minerals.MineralSourceReloadListener;
import com.jdte.common.minerals.MineralSurveyIndex;
import com.jdte.common.network.JDTEPacketHandler;
import com.jdte.common.utils.BioCrusherDropEvents;
import com.jdte.common.utils.MobLootSpawnEggHelper;
import com.jdte.common.player.LifeAppleProgression;
import com.jdte.common.recipes.GreenhouseCropResolver;
import com.jdte.common.recipes.RecipeCacheSignal;
import com.jdte.common.network.data.SpawnEggRecipeSyncPayload;
import com.jdte.common.network.data.LootFabricatorLootSyncPayload;
import com.jdte.common.minerals.MineralCatalysisHelper;
import com.jdte.common.network.data.MineralCatalysisSyncPayload;
import com.jdte.common.network.data.MineralSurveySyncPayload;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import net.neoforged.neoforge.event.AddReloadListenerEvent;
import net.neoforged.neoforge.event.OnDatapackSyncEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent;

@Mod(JDTE.MODID)
public class JDTE {
    public static final String MODID = "jdte";

    public JDTE(IEventBus modEventBus, ModContainer modContainer) {
        net.neoforged.neoforge.common.NeoForgeMod.enableMilkFluid();
        modContainer.registerConfig(ModConfig.Type.COMMON, JDTEConfig.COMMON_SPEC, JDTE.MODID + "/jdte.toml");
        modContainer.registerConfig(ModConfig.Type.CLIENT, JDTEConfig.LOCAL_SPEC, JDTE.MODID + "/time-accelerator-local.toml");
        modContainer.registerConfig(ModConfig.Type.SERVER, JDTEConfig.SERVER_SPEC, JDTE.MODID + "/time-accelerator-server.toml");
        JDTEBlocks.BLOCKS.register(modEventBus);
        modEventBus.addListener(com.jdte.datagen.JDTEDataGenerators::gatherData);
        JDTEBlocks.BLOCK_TYPES.register(modEventBus);
        JDTEItems.ITEMS.register(modEventBus);
        JDTEDataComponents.DATA_COMPONENTS.register(modEventBus);
        JDTEBlockEntities.BLOCK_ENTITIES.register(modEventBus);
        JDTEMenus.MENUS.register(modEventBus);
        JDTEAttachments.ATTACHMENT_TYPES.register(modEventBus);
        JDTECreativeTabs.CREATIVE_MODE_TABS.register(modEventBus);
        JDTEEntities.ENTITIES.register(modEventBus);
        com.jdte.common.fluid.GooFluid.register(modEventBus);
        JDTEFluids.FLUID_TYPES.register(modEventBus);
        JDTEFluids.FLUIDS.register(modEventBus);
        JDTEFluids.FLUID_BLOCKS.register(modEventBus);
        JDTEFluids.BUCKET_ITEMS.register(modEventBus);
        JDTERecipes.RECIPE_TYPES.register(modEventBus);
        JDTERecipes.RECIPE_SERIALIZERS.register(modEventBus);
        com.jdte.setup.JDTEStructures.register(modEventBus);
        modEventBus.addListener(JDTEContentEvents::onCreativeTab);
        modEventBus.addListener(this::registerCapabilities);
        modEventBus.addListener(this::commonSetup);
        modEventBus.addListener(JDTEPacketHandler::registerNetworking);
        NeoForge.EVENT_BUS.addListener(JDTECommands::register);
        NeoForge.EVENT_BUS.addListener(com.jdte.common.player.CloneLaborHelper::onPickup);
        NeoForge.EVENT_BUS.addListener(com.jdte.common.player.CloneLaborHelper::onHarvestDrops);
        NeoForge.EVENT_BUS.addListener(PlayerCloneManager::onClone);
        NeoForge.EVENT_BUS.addListener(PlayerCloneManager::onRespawn);
        NeoForge.EVENT_BUS.addListener(PlayerCloneManager::onLogin);
        NeoForge.EVENT_BUS.addListener(PlayerCloneManager::onTracking);
        NeoForge.EVENT_BUS.addListener(PlayerCloneManager::onDimensionChange);
        NeoForge.EVENT_BUS.addListener(PlayerCloneManager::onLogout);
        NeoForge.EVENT_BUS.addListener(PlayerCloneManager::onServerTick);
        NeoForge.EVENT_BUS.addListener(PlayerCloneManager::onServerStopping);
        NeoForge.EVENT_BUS.addListener(PlayerCloneManager::onServerStopped);
        NeoForge.EVENT_BUS.addListener(EventPriority.LOWEST, BioCrusherDropEvents::onLivingDrops);
        NeoForge.EVENT_BUS.addListener(EventPriority.LOWEST, TimeMultitoolMiningEvents::onBreakSpeed);
        NeoForge.EVENT_BUS.addListener(EventPriority.LOWEST, BioCrusherDropEvents::onLivingExperienceDrop);
        NeoForge.EVENT_BUS.addListener(this::syncSpawnEggRecipes);
        NeoForge.EVENT_BUS.addListener(this::addReloadListeners);
        NeoForge.EVENT_BUS.addListener(this::clearMineralIndex);
        if (ModList.get().isLoaded("botanypots")) {
            NeoForge.EVENT_BUS.addListener(BotanyPotsGreenhouseIntegration::onLevelUnload);
            NeoForge.EVENT_BUS.addListener(BotanyPotsGreenhouseIntegration::onServerStopped);
        }
        NeoForge.EVENT_BUS.addListener(LifeAppleProgression::onClone);
        NeoForge.EVENT_BUS.addListener(LifeAppleProgression::onLogin);
        NeoForge.EVENT_BUS.addListener(RepairTalismanEvents::onPlayerTick);
        NeoForge.EVENT_BUS.addListener(EventPriority.LOWEST, AdvancedItemCollectorManager::onBlockBreak);
        NeoForge.EVENT_BUS.addListener(EventPriority.LOWEST, AdvancedItemCollectorManager::onEntityJoin);
        NeoForge.EVENT_BUS.addListener(AdvancedItemCollectorManager::onServerTick);
        NeoForge.EVENT_BUS.addListener(AEExtractionPlayerManager::onPlayerTick);
        NeoForge.EVENT_BUS.addListener(AEExtractionPlayerManager::onTooltip);
        NeoForge.EVENT_BUS.addListener(AdvancedItemCollectorManager::onLevelUnload);
        NeoForge.EVENT_BUS.addListener(
                EventPriority.LOWEST,
                ExtendedTimeAccelerationManager::onServerTickPost);
        NeoForge.EVENT_BUS.addListener(ExtendedTimeAccelerationManager::onChunkSent);
        NeoForge.EVENT_BUS.addListener(ExtendedTimeAccelerationManager::onLevelUnload);
        NeoForge.EVENT_BUS.addListener(ExtendedTimeAccelerationManager::onServerStopped);
        NeoForge.EVENT_BUS.addListener(com.jdte.common.integrations.ae2.AE2CraftingReadNetwork::onServerStopped);
        NeoForge.EVENT_BUS.addListener(TimeAcceleratorIntegratedServerDefaults::onServerAboutToStart);
        NeoForge.EVENT_BUS.addListener(EventPriority.LOWEST, AEOutputManager::onServerTickPost);
        NeoForge.EVENT_BUS.addListener(EventPriority.LOWEST, MachineOutputManager::onServerTickPost);
        NeoForge.EVENT_BUS.addListener(AEOutputManager::onLevelUnload);
        NeoForge.EVENT_BUS.addListener(AEOutputManager::onServerStopped);
        NeoForge.EVENT_BUS.addListener(MachineOutputManager::onLevelUnload);
        NeoForge.EVENT_BUS.addListener(MachineOutputManager::onServerStopped);
        NeoForge.EVENT_BUS.addListener(TimeFreezerManager::onLevelUnload);
        NeoForge.EVENT_BUS.addListener(TimeFreezerManager::onServerStopped);
        NeoForge.EVENT_BUS.addListener(EntitySuppressorManager::onEntityTick);
        NeoForge.EVENT_BUS.addListener(EventPriority.HIGHEST, EntitySuppressorManager::onItemPickup);
        NeoForge.EVENT_BUS.addListener(EventPriority.HIGHEST, EntitySuppressorManager::onEntityJoin);
        NeoForge.EVENT_BUS.addListener(EventPriority.HIGHEST, EntitySuppressorManager::onMobSpawnPosition);
        NeoForge.EVENT_BUS.addListener(EntitySuppressorManager::onLevelUnload);
        NeoForge.EVENT_BUS.addListener(RangeBlockerManager::onEntityTickPre);
        NeoForge.EVENT_BUS.addListener(RangeBlockerManager::onEntityTickPost);
        NeoForge.EVENT_BUS.addListener(EventPriority.HIGHEST, RangeBlockerManager::onEntityJoin);
        NeoForge.EVENT_BUS.addListener(RangeBlockerManager::onEntityLeave);
        NeoForge.EVENT_BUS.addListener(EventPriority.HIGHEST, RangeBlockerManager::onTeleport);
        NeoForge.EVENT_BUS.addListener(EventPriority.HIGHEST, RangeBlockerManager::onExplosionDetonate);
        NeoForge.EVENT_BUS.addListener(EventPriority.HIGHEST, RangeBlockerManager::onPlaySoundAtPosition);
        NeoForge.EVENT_BUS.addListener(EventPriority.HIGHEST, RangeBlockerManager::onPlaySoundAtEntity);
        NeoForge.EVENT_BUS.addListener(RangeBlockerManager::onLevelUnload);
        NeoForge.EVENT_BUS.addListener(EventPriority.HIGHEST, com.jdte.common.factory.FactoryPermissionProbe::onBlockBreak);
        NeoForge.EVENT_BUS.addListener(EventPriority.HIGHEST, JDTEContentEvents::onBlockPlace);
        NeoForge.EVENT_BUS.addListener(EventPriority.HIGHEST, JDTEContentEvents::onRightClickBlock);
        NeoForge.EVENT_BUS.addListener(com.jdte.common.manager.EntityAccelerationManager::onEntityTickPost);
        NeoForge.EVENT_BUS.addListener(com.jdte.common.manager.EntityAccelerationManager::onEntityInteract);
        if (ModList.get().isLoaded("curios")) {
            NeoForge.EVENT_BUS.addListener(com.jdte.common.integrations.curios.BigFluidTankCuriosIntegration::onPlayerLoggedIn);
        }
        if (ModList.get().isLoaded("ftbultimine")) {
            JDTEUltimineIntegration.register();
        }
    }

    private void syncSpawnEggRecipes(OnDatapackSyncEvent event) {
        if (event.getPlayer() == null) {
            MineralSurveyIndex.rebuild(event.getPlayerList().getServer());
            invalidateProductionCaches(event.getPlayerList().getServer());
        }
        SpawnEggRecipeSyncPayload payload = new SpawnEggRecipeSyncPayload(
                MobLootSpawnEggHelper.getRecipeIds(event.getPlayerList().getServer().getResourceManager()));
        JDTEContentControl content = JDTEContentControl.current();
        boolean lootFabricatorEnabled = content.isDynamicRecipeGenerationEnabled(
                JDTEContentControl.DynamicRecipeFamily.LOOT_FABRICATOR)
                && content.isBlockEnabled(id("loot_fabricator"))
                && content.isRecipeEnabled(id("loot_fabricator"));
        LootFabricatorLootSyncPayload lootPayload = new LootFabricatorLootSyncPayload(
                lootFabricatorEnabled
                        ? MobLootSpawnEggHelper.getLootDropsBySpawnEgg(
                        event.getPlayerList().getServer().overworld())
                        : java.util.Map.of());
        boolean mineralExtractorEnabled = content.isBlockEnabled(id("mineral_extractor"))
                || content.isBlockEnabled(id("large_mineral_extractor"));
        MineralSurveySyncPayload mineralPayload = new MineralSurveySyncPayload(
                mineralExtractorEnabled
                        ? MineralSurveyIndex.surveys(event.getPlayerList().getServer())
                        : java.util.List.of());
        MineralCatalysisSyncPayload catalysisPayload = new MineralCatalysisSyncPayload(
                MineralCatalysisHelper.universalSamples(event.getPlayerList().getServer().overworld()));
        if (event.getPlayer() != null) {
            PacketDistributor.sendToPlayer(event.getPlayer(), payload);
            PacketDistributor.sendToPlayer(event.getPlayer(), lootPayload);
            PacketDistributor.sendToPlayer(event.getPlayer(), mineralPayload);
            PacketDistributor.sendToPlayer(event.getPlayer(), catalysisPayload);
        } else {
            PacketDistributor.sendToAllPlayers(payload);
            PacketDistributor.sendToAllPlayers(lootPayload);
            PacketDistributor.sendToAllPlayers(mineralPayload);
            PacketDistributor.sendToAllPlayers(catalysisPayload);
        }
    }

    private void addReloadListeners(AddReloadListenerEvent event) {
        event.addListener(new MineralSourceReloadListener());
    }

    private static void invalidateProductionCaches(net.minecraft.server.MinecraftServer server) {
        GreenhouseCropResolver.invalidateCaches();
        RecipeCacheSignal.invalidate();
        if (ModList.get().isLoaded("botanypots")) BotanyPotsGreenhouseIntegration.invalidateCrops();
        MobLootSpawnEggHelper.invalidate(server.getResourceManager());
    }

    private void clearMineralIndex(ServerStoppedEvent event) {
        MineralSurveyIndex.clear(event.getServer());
        invalidateProductionCaches(event.getServer());
    }

    private void registerCapabilities(RegisterCapabilitiesEvent event) {
        event.registerBlockEntity(Capabilities.FluidHandler.BLOCK, JDTEBlockEntities.CLONE_STATION.get(), (station, side) -> station.tank);
        event.registerBlockEntity(Capabilities.EnergyStorage.BLOCK, JDTEBlockEntities.CLONE_STATION.get(),
                (station, side) -> station.getBlockState().is(JDTEBlocks.CLONE_LIFE_SUPPORT.get()) ? station.energy : null);
        MachineCapabilities.register(event);
        event.registerBlockEntity(Capabilities.FluidHandler.BLOCK, JDTEBlockEntities.LIFE_GOO.get(), (goo, side) -> goo.tank);
        event.registerItem(Capabilities.FluidHandler.ITEM,
                (stack, context) -> new FluidHandlerItemStack(
                        com.direwolf20.justdirethings.common.items.datacomponents.JustDireDataComponents.FLUID_CONTAINER,
                        stack, JDTEConfig.COMMON.ultimatePortalGun.ultimatePortalGunFluidCapacity.get()) {
                    @Override
                    public boolean isFluidValid(int tank, FluidStack fluid) {
                        return fluid.is(Registration.PORTAL_FLUID_TYPE.get());
                    }

                    @Override
                    public boolean canFillFluidType(FluidStack fluid) {
                        return fluid.is(Registration.PORTAL_FLUID_TYPE.get());
                    }
                },
                JDTEItems.ULTIMATE_PORTAL_GUN.get());
        event.registerItem(Capabilities.EnergyStorage.ITEM,
                (stack, context) -> new EnergyStorageItemstack(
                        JDTEConfig.COMMON.ultimatePortalGun.ultimatePortalGunEnergyCapacity.get(), stack),
                JDTEItems.ULTIMATE_PORTAL_GUN.get());
        event.registerItem(Capabilities.FluidHandler.ITEM,
                (stack, context) -> new FluidHandlerItemStack(
                        com.direwolf20.justdirethings.common.items.datacomponents.JustDireDataComponents.FLUID_CONTAINER,
                        stack, com.jdte.common.items.BigFluidTankItem.MAX_MB),
                JDTEItems.BIG_FLUID_TANK.get());
        event.registerItem(Capabilities.EnergyStorage.ITEM,
                (stack, context) -> new EnergyStorageItemstack(
                        com.jdte.common.items.TimeMultitoolItem.MAX_ENERGY, stack),
                JDTEItems.TIME_MULTITOOL.get());
        event.registerItem(Capabilities.EnergyStorage.ITEM,
                (stack, context) -> new EnergyStorageItemstack(
                        JDTEConfig.COMMON.ultimateTimeWandEnergyCapacity.get(), stack),
                JDTEItems.ULTIMATE_TIME_WAND.get());
        event.registerItem(Capabilities.EnergyStorage.ITEM,
                (stack, context) -> LargePocketGeneratorItem.createEnergyStorage(stack),
                JDTEItems.LARGE_POCKET_GENERATOR.get());
        event.registerItem(Capabilities.FluidHandler.ITEM,
                (stack, context) -> new FluidHandlerItemStack(
                        com.direwolf20.justdirethings.common.items.datacomponents.JustDireDataComponents.FLUID_CONTAINER,
                        stack, com.jdte.common.items.TimeMultitoolItem.MAX_TIME_FLUID) {
                    @Override
                    public boolean isFluidValid(int tank, FluidStack fluid) {
                        return fluid.is(Registration.TIME_FLUID_TYPE.get());
                    }

                    @Override
                    public boolean canFillFluidType(FluidStack fluid) {
                        return fluid.is(Registration.TIME_FLUID_TYPE.get());
                    }
                },
                JDTEItems.TIME_MULTITOOL.get());
        event.registerItem(Capabilities.FluidHandler.ITEM,
                (stack, context) -> new FluidHandlerItemStack(
                        com.direwolf20.justdirethings.common.items.datacomponents.JustDireDataComponents.FLUID_CONTAINER,
                        stack, JDTEConfig.COMMON.ultimateTimeWandFluidCapacity.get()) {
                    @Override
                    public boolean isFluidValid(int tank, FluidStack fluid) {
                        return fluid.is(Registration.TIME_FLUID_TYPE.get());
                    }

                    @Override
                    public boolean canFillFluidType(FluidStack fluid) {
                        return fluid.is(Registration.TIME_FLUID_TYPE.get());
                    }
                },
                JDTEItems.ULTIMATE_TIME_WAND.get());
        event.registerItem(Capabilities.ItemHandler.ITEM,
                (stack, context) -> new com.jdte.common.containers.handlers.UpgradeStorageHandler(stack),
                JDTEItems.UPGRADE_STORAGE.get());
        event.registerItem(Capabilities.ItemHandler.ITEM,
                (stack, context) -> new com.jdte.common.containers.handlers.AdvancedUpgradeStorageHandler(stack),
                JDTEItems.ADVANCED_UPGRADE_STORAGE.get());
    }

    private void commonSetup(FMLCommonSetupEvent event) {
        event.enqueueWork(() -> {
            com.jdte.common.fluid.GooBucketItem.registerDispensers();
            AEOutputNetwork.registerLinkable();
            com.jdte.common.integrations.ae2.AE2CraftingReadNetwork.registerLinkable();
            AEExtractionNetwork.registerLinkable();
            if (ModList.get().isLoaded("curios")) {
                com.jdte.common.integrations.curios.BigFluidTankCuriosIntegration.registerCurioBehaviors();
            }
        });
    }

    public static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath(MODID, path);
    }
}
