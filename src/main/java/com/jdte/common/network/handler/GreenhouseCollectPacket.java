package com.jdte.common.network.handler;

import com.jdte.common.containers.BioFactoryContainer;
import com.jdte.common.containers.GreenhouseContainer;
import com.jdte.common.containers.LargeGreenhouseContainer;
import com.jdte.common.containers.LootFabricatorContainer;
import com.jdte.common.containers.MineralExtractorContainer;
import com.jdte.common.network.data.GreenhouseCollectPayload;
import com.jdte.common.utils.MachineOutputCollectHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.neoforged.neoforge.network.handling.IPayloadContext;

public final class GreenhouseCollectPacket {
    private GreenhouseCollectPacket() {
    }

    public static void handle(GreenhouseCollectPayload payload, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (!(context.player() instanceof ServerPlayer player)) return;
            AbstractContainerMenu menu = player.containerMenu;
            if (menu instanceof GreenhouseContainer container && container.stillValid(player)) {
                if (container.getGreenhouse().collectOutputsToPlayer(player)) {
                    container.broadcastChanges();
                }
            } else if (menu instanceof LargeGreenhouseContainer container && container.stillValid(player)) {
                if (container.getLargeGreenhouse().collectOutputsToPlayer(player)) {
                    container.broadcastChanges();
                }
            } else if (menu instanceof BioFactoryContainer container && container.stillValid(player)) {
                var factory = container.getFactory();
                if (MachineOutputCollectHelper.collectToPlayer(factory.getMachineHandler(),
                        com.jdte.common.blockentities.BioFactoryBE.OUTPUT_START_SLOT,
                        factory.getActiveOutputSlots(), player)) {
                    factory.setChanged();
                    factory.markDirtyClient();
                    container.broadcastChanges();
                }
            } else if (menu instanceof LootFabricatorContainer container && container.stillValid(player)) {
                if (container.baseMachineBE instanceof com.jdte.common.blockentities.LootFabricatorBE fabricator
                        && MachineOutputCollectHelper.collectToPlayer(fabricator.getMachineHandler(),
                        com.jdte.common.blockentities.LootFabricatorBE.INPUT_SLOTS,
                        fabricator.getActiveOutputSlots(), player)) {
                    fabricator.setChanged();
                    fabricator.markDirtyClient();
                    container.broadcastChanges();
                }
            } else if (menu instanceof MineralExtractorContainer container && container.stillValid(player)) {
                if (container.baseMachineBE instanceof com.jdte.common.blockentities.MineralExtractorBE extractor
                        && MachineOutputCollectHelper.collectToPlayer(extractor.getMachineHandler(),
                        extractor.outputStartSlot(),
                        extractor.getActiveOutputSlots(), player)) {
                    extractor.setChanged();
                    extractor.markDirtyClient();
                    container.broadcastChanges();
                }
            }
        });
    }
}
