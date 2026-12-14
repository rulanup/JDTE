package com.jdte.common.network;

import com.jdte.JDTE;
import com.jdte.common.network.data.WorkshopPayload;
import com.jdte.common.network.data.AdvancedEnergyTransmitterPayload;
import com.jdte.common.network.data.AdvancedEnergyTransmitterBindingPayload;
import com.jdte.common.network.data.AdvancedUpgradeStorageActionPayload;
import com.jdte.common.network.data.AutoIoConfigPayload;
import com.jdte.common.network.data.AutoIoConfigSyncPayload;
import com.jdte.common.network.data.BioCrusherPayload;
import com.jdte.common.network.data.FilterPagePayload;
import com.jdte.common.network.data.CreativeEnergyCellPayload;
import com.jdte.common.network.data.GreenhouseCollectPayload;
import com.jdte.common.network.data.MachineTankClickPayload;
import com.jdte.common.network.data.GelGeneratorPayload;
import com.jdte.common.network.data.LifeExtractorPayload;
import com.jdte.common.network.data.PotionBrewerRecipeLockPayload;
import com.jdte.common.network.data.PotionBrewerRecipeLockSyncPayload;
import com.jdte.common.network.data.PotionBrewerFuelInputPayload;
import com.jdte.common.network.data.TimeAcceleratorPayload;
import com.jdte.common.network.data.TimeFreezerPayload;
import com.jdte.common.network.data.UltimatePortalGunPayload;
import com.jdte.common.network.data.WrenchAreaAdjustPayload;
import com.jdte.common.network.data.WrenchAreaAdjustResultPayload;
import com.jdte.common.network.data.WrenchAreaSelectionPayload;
import com.jdte.common.network.data.SpawnEggRecipeSyncPayload;
import com.jdte.common.network.data.LootFabricatorLootSyncPayload;
import com.jdte.common.network.data.MineralCatalysisSyncPayload;
import com.jdte.common.network.data.MineralSurveySyncPayload;
import com.jdte.common.network.data.MineralExtractorOutputPagePayload;
import com.jdte.common.network.data.MineralSurveyOpenPayload;
import com.jdte.common.network.data.OpenLargePortableContainerPayload;
import com.jdte.common.network.data.OpenPlayerClonePayload;
import com.jdte.common.network.data.GooNetworkPayload;
import com.jdte.common.network.data.PlayerCloneRecordingPayload;
import com.jdte.common.network.data.CloneAppearancePayload;
import com.jdte.common.network.data.EntitySuppressorPayload;
import com.jdte.common.network.data.EntitySuppressorSyncPayload;
import com.jdte.common.network.data.ExtendedExperienceHolderPayload;
import com.jdte.common.network.data.ExtendedExperienceHolderSettingsPayload;
import com.jdte.common.network.data.ExtendedEnergyTransmitterSettingPayload;
import com.jdte.common.network.data.RangeBlockerPayload;
import com.jdte.common.network.data.RangeBlockerSyncPayload;
import com.jdte.common.network.data.FactoryPackerStartPayload;
import com.jdte.common.network.data.FactoryPackageRotatePayload;
import com.jdte.common.network.data.FactoryPackagePreviewRequestPayload;
import com.jdte.common.network.data.FactoryPackagePreviewChunkPayload;
import com.jdte.common.network.data.LifeBreederModePayload;
import com.jdte.common.network.data.LifeSynthesisRunningPayload;
import com.jdte.common.network.handler.AdvancedEnergyTransmitterPacket;
import com.jdte.common.network.handler.AdvancedEnergyTransmitterBindingPacket;
import com.jdte.common.network.handler.AdvancedUpgradeStorageActionPacket;
import com.jdte.common.network.handler.EntitySuppressorPacket;
import com.jdte.common.network.handler.EntitySuppressorSyncPacket;
import com.jdte.common.network.handler.ExtendedExperienceHolderPacket;
import com.jdte.common.network.handler.ExtendedExperienceHolderSettingsPacket;
import com.jdte.common.network.handler.ExtendedEnergyTransmitterPacket;
import com.jdte.common.network.handler.RangeBlockerPacket;
import com.jdte.common.network.handler.RangeBlockerSyncPacket;
import com.jdte.common.network.handler.FactoryPackerStartPacket;
import com.jdte.common.network.handler.FactoryPackageRotatePacket;
import com.jdte.common.network.handler.FactoryPackagePreviewRequestPacket;
import com.jdte.common.network.handler.FactoryPackagePreviewChunkPacket;
import com.jdte.common.network.handler.LifeBreederModePacket;
import com.jdte.common.network.handler.LifeSynthesisRunningPacket;
import com.jdte.common.network.handler.AutoIoConfigPacket;
import com.jdte.common.network.handler.BioCrusherPacket;
import com.jdte.common.network.handler.FilterPagePacket;
import com.jdte.common.network.handler.CreativeEnergyCellPacket;
import com.jdte.common.network.handler.GreenhouseCollectPacket;
import com.jdte.common.network.handler.MachineTankClickPacket;
import com.jdte.common.network.handler.GelGeneratorPacket;
import com.jdte.common.network.handler.LifeExtractorPacket;
import com.jdte.common.network.handler.PotionBrewerRecipeLockPacket;
import com.jdte.common.network.handler.PotionBrewerFuelInputPacket;
import com.jdte.common.network.handler.TimeAcceleratorPacket;
import com.jdte.common.network.handler.TimeFreezerPacket;
import com.jdte.common.network.handler.UltimatePortalGunPacket;
import com.jdte.common.network.handler.WrenchAreaAdjustPacket;
import com.jdte.common.network.handler.WrenchAreaAdjustResultPacket;
import com.jdte.common.network.handler.WrenchAreaSelectionPacket;
import com.jdte.common.network.data.LaborAreaPayload;
import com.jdte.common.network.handler.SpawnEggRecipeSyncPacket;
import com.jdte.common.network.handler.LootFabricatorLootSyncPacket;
import com.jdte.common.network.handler.MineralSurveySyncPacket;
import com.jdte.common.network.handler.MineralExtractorOutputPagePacket;
import com.jdte.common.network.handler.MineralSurveyOpenPacket;
import com.jdte.common.network.handler.OpenLargePortableContainerPacket;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;

public class JDTEPacketHandler {
    public static void registerNetworking(RegisterPayloadHandlersEvent event) {
        PayloadRegistrar registrar = event.registrar(JDTE.MODID);
        registrar.playBidirectional(WorkshopPayload.TYPE, WorkshopPayload.CODEC, (packet, context) ->
                context.enqueueWork(() -> {
                    if (context.flow().isClientbound()) com.jdte.client.journal.ClassroomEvents.receive(packet);
                    else if (context.player() instanceof net.minecraft.server.level.ServerPlayer player)
                        com.jdte.common.manager.WorkshopManager.request(player, packet);
                }));
        registrar.playToServer(GooNetworkPayload.Nodes.TYPE, GooNetworkPayload.Nodes.CODEC, GooNetworkPayload.Nodes::handle);
        registrar.playToServer(GooNetworkPayload.Plan.TYPE, GooNetworkPayload.Plan.CODEC, GooNetworkPayload.Plan::handle);
        registrar.playToServer(GooNetworkPayload.Connect.TYPE, GooNetworkPayload.Connect.CODEC, GooNetworkPayload.Connect::handle);
        registrar.playToServer(GooNetworkPayload.Channel.TYPE, GooNetworkPayload.Channel.CODEC, GooNetworkPayload.Channel::handle);
        registrar.playToServer(GooNetworkPayload.Apply.TYPE, GooNetworkPayload.Apply.CODEC, GooNetworkPayload.Apply::handle);
        registrar.playToClient(com.jdte.common.network.data.BioPreviewPayload.TYPE,
                com.jdte.common.network.data.BioPreviewPayload.CODEC, com.jdte.common.network.data.BioPreviewPayload::handle);
        registrar.playToClient(GooNetworkPayload.View.TYPE, GooNetworkPayload.View.CODEC, GooNetworkPayload.View::handle);
        registrar.playToClient(com.jdte.common.network.data.WarmLightPayload.TYPE, com.jdte.common.network.data.WarmLightPayload.CODEC,
                (payload, context) -> context.enqueueWork(() -> com.jdte.client.WarmLightClient.apply(payload)));
        registrar.playToServer(com.jdte.common.network.data.GlowBrushPayload.TYPE,
                com.jdte.common.network.data.GlowBrushPayload.CODEC, com.jdte.common.network.data.GlowBrushPayload::handle);
        registrar.playToServer(com.jdte.common.network.data.GlowSettingsPayload.TYPE,
                com.jdte.common.network.data.GlowSettingsPayload.CODEC, com.jdte.common.network.data.GlowSettingsPayload::handle);
        registrar.playToServer(com.jdte.common.network.data.WarmLightSettingsPayload.TYPE, com.jdte.common.network.data.WarmLightSettingsPayload.CODEC,
                com.jdte.common.network.data.WarmLightSettingsPayload::handle);
        registrar.playToServer(com.jdte.common.network.data.WarmLightRangePayload.TYPE, com.jdte.common.network.data.WarmLightRangePayload.CODEC,
                com.jdte.common.network.data.WarmLightRangePayload::handle);
        registrar.playToClient(com.jdte.common.network.data.ParasiteHostsPayload.TYPE, com.jdte.common.network.data.ParasiteHostsPayload.CODEC,
                (payload, context) -> context.enqueueWork(() -> com.jdte.client.GooSpreadRenderer.update(payload)));
        registrar.playToClient(com.jdte.common.network.data.TerrainBloomPayload.TYPE, com.jdte.common.network.data.TerrainBloomPayload.CODEC,
                (payload, context) -> context.enqueueWork(() -> com.jdte.client.TerrainBloomEffects.show(payload)));
        registrar.playToServer(LaborAreaPayload.TYPE, LaborAreaPayload.CODEC, LaborAreaPayload::handle);
        registrar.playToServer(OpenPlayerClonePayload.TYPE, OpenPlayerClonePayload.STREAM_CODEC, OpenPlayerClonePayload::handle);
        registrar.playToClient(CloneAppearancePayload.TYPE, CloneAppearancePayload.CODEC,
                (payload, context) -> context.enqueueWork(() -> com.jdte.client.entityrenders.CloneAppearanceEvents.update(payload)));
        registrar.playToServer(PlayerCloneRecordingPayload.Sample.TYPE, PlayerCloneRecordingPayload.Sample.CODEC,
                PlayerCloneRecordingPayload.Sample::handle);
        registrar.playToClient(PlayerCloneRecordingPayload.Playback.TYPE, PlayerCloneRecordingPayload.Playback.CODEC,
                PlayerCloneRecordingPayload.Playback::handle);
        registrar.playToClient(PlayerCloneRecordingPayload.State.TYPE, PlayerCloneRecordingPayload.State.CODEC,
                PlayerCloneRecordingPayload.State::handle);
        registrar.playToServer(AdvancedEnergyTransmitterPayload.TYPE, AdvancedEnergyTransmitterPayload.STREAM_CODEC,
                AdvancedEnergyTransmitterPacket::handle);
        registrar.playToServer(AdvancedEnergyTransmitterBindingPayload.TYPE,
                AdvancedEnergyTransmitterBindingPayload.STREAM_CODEC,
                AdvancedEnergyTransmitterBindingPacket::handle);
        registrar.playToServer(TimeAcceleratorPayload.TYPE, TimeAcceleratorPayload.STREAM_CODEC, TimeAcceleratorPacket.get()::handle);
        registrar.playToServer(TimeFreezerPayload.TYPE, TimeFreezerPayload.STREAM_CODEC, TimeFreezerPacket.get()::handle);
        registrar.playToServer(ExtendedExperienceHolderPayload.TYPE,
                ExtendedExperienceHolderPayload.STREAM_CODEC, ExtendedExperienceHolderPacket::handle);
        registrar.playToServer(ExtendedExperienceHolderSettingsPayload.TYPE,
                ExtendedExperienceHolderSettingsPayload.STREAM_CODEC,
                ExtendedExperienceHolderSettingsPacket::handle);
        registrar.playToServer(ExtendedEnergyTransmitterSettingPayload.TYPE,
                ExtendedEnergyTransmitterSettingPayload.STREAM_CODEC,
                ExtendedEnergyTransmitterPacket::handle);
        registrar.playToServer(UltimatePortalGunPayload.TYPE, UltimatePortalGunPayload.STREAM_CODEC, UltimatePortalGunPacket.get()::handle);
        registrar.playToServer(GelGeneratorPayload.TYPE, GelGeneratorPayload.STREAM_CODEC, GelGeneratorPacket.get()::handle);
        registrar.playToServer(LifeExtractorPayload.TYPE, LifeExtractorPayload.STREAM_CODEC, LifeExtractorPacket.get()::handle);
        registrar.playToServer(BioCrusherPayload.TYPE, BioCrusherPayload.STREAM_CODEC, BioCrusherPacket.get()::handle);
        registrar.playToServer(FilterPagePayload.TYPE, FilterPagePayload.STREAM_CODEC, FilterPagePacket.get()::handle);
        registrar.playToServer(AutoIoConfigPayload.TYPE, AutoIoConfigPayload.STREAM_CODEC, AutoIoConfigPacket.get()::handleServer);
        registrar.playToClient(AutoIoConfigSyncPayload.TYPE, AutoIoConfigSyncPayload.STREAM_CODEC, AutoIoConfigPacket.get()::handleClient);
        registrar.playToServer(PotionBrewerRecipeLockPayload.TYPE, PotionBrewerRecipeLockPayload.STREAM_CODEC, PotionBrewerRecipeLockPacket.get()::handleServer);
        registrar.playToClient(PotionBrewerRecipeLockSyncPayload.TYPE, PotionBrewerRecipeLockSyncPayload.STREAM_CODEC, PotionBrewerRecipeLockPacket.get()::handleClient);
        registrar.playToServer(PotionBrewerFuelInputPayload.TYPE, PotionBrewerFuelInputPayload.STREAM_CODEC, PotionBrewerFuelInputPacket::handle);
        registrar.playToServer(WrenchAreaAdjustPayload.TYPE, WrenchAreaAdjustPayload.STREAM_CODEC, WrenchAreaAdjustPacket.get()::handle);
        registrar.playToClient(WrenchAreaAdjustResultPayload.TYPE, WrenchAreaAdjustResultPayload.STREAM_CODEC, WrenchAreaAdjustResultPacket.get()::handle);
        registrar.playToServer(WrenchAreaSelectionPayload.TYPE, WrenchAreaSelectionPayload.STREAM_CODEC, WrenchAreaSelectionPacket.get()::handleServer);
        registrar.playToClient(SpawnEggRecipeSyncPayload.TYPE, SpawnEggRecipeSyncPayload.STREAM_CODEC, SpawnEggRecipeSyncPacket::handle);
        registrar.playToClient(LootFabricatorLootSyncPayload.TYPE, LootFabricatorLootSyncPayload.STREAM_CODEC, LootFabricatorLootSyncPacket::handle);
        registrar.playToClient(MineralSurveySyncPayload.TYPE, MineralSurveySyncPayload.STREAM_CODEC, MineralSurveySyncPacket::handle);
        registrar.playToClient(MineralCatalysisSyncPayload.TYPE, MineralCatalysisSyncPayload.STREAM_CODEC,
                MineralSurveySyncPacket::handleCatalysis);
        registrar.playToServer(MineralExtractorOutputPagePayload.TYPE,
                MineralExtractorOutputPagePayload.STREAM_CODEC, MineralExtractorOutputPagePacket::handle);
        registrar.playToClient(MineralSurveyOpenPayload.TYPE, MineralSurveyOpenPayload.STREAM_CODEC,
                MineralSurveyOpenPacket::handle);
        registrar.playToServer(OpenLargePortableContainerPayload.TYPE, OpenLargePortableContainerPayload.STREAM_CODEC,
                OpenLargePortableContainerPacket::handle);
        registrar.playToServer(EntitySuppressorPayload.TYPE, EntitySuppressorPayload.STREAM_CODEC, EntitySuppressorPacket::handle);
        registrar.playToClient(EntitySuppressorSyncPayload.TYPE, EntitySuppressorSyncPayload.STREAM_CODEC, EntitySuppressorSyncPacket::handle);
        registrar.playToServer(RangeBlockerPayload.TYPE, RangeBlockerPayload.STREAM_CODEC, RangeBlockerPacket::handle);
        registrar.playToClient(RangeBlockerSyncPayload.TYPE, RangeBlockerSyncPayload.STREAM_CODEC, RangeBlockerSyncPacket::handle);
        registrar.playToServer(FactoryPackerStartPayload.TYPE, FactoryPackerStartPayload.STREAM_CODEC, FactoryPackerStartPacket::handle);
        registrar.playToServer(FactoryPackageRotatePayload.TYPE, FactoryPackageRotatePayload.STREAM_CODEC, FactoryPackageRotatePacket::handle);
        registrar.playToServer(FactoryPackagePreviewRequestPayload.TYPE, FactoryPackagePreviewRequestPayload.STREAM_CODEC,
                FactoryPackagePreviewRequestPacket::handle);
        registrar.playToClient(FactoryPackagePreviewChunkPayload.TYPE, FactoryPackagePreviewChunkPayload.STREAM_CODEC,
                FactoryPackagePreviewChunkPacket::handle);
        registrar.playToServer(LifeBreederModePayload.TYPE, LifeBreederModePayload.STREAM_CODEC,
                LifeBreederModePacket::handle);
        registrar.playToClient(LifeSynthesisRunningPayload.TYPE, LifeSynthesisRunningPayload.STREAM_CODEC,
                LifeSynthesisRunningPacket::handle);
        registrar.playToServer(AdvancedUpgradeStorageActionPayload.TYPE,
                AdvancedUpgradeStorageActionPayload.STREAM_CODEC,
                AdvancedUpgradeStorageActionPacket::handle);
        registrar.playToServer(GreenhouseCollectPayload.TYPE,
                GreenhouseCollectPayload.STREAM_CODEC,
                GreenhouseCollectPacket::handle);
        registrar.playToServer(CreativeEnergyCellPayload.TYPE,
                CreativeEnergyCellPayload.STREAM_CODEC,
                CreativeEnergyCellPacket::handle);
        registrar.playToServer(MachineTankClickPayload.TYPE,
                MachineTankClickPayload.STREAM_CODEC,
                MachineTankClickPacket::handle);
    }
}
