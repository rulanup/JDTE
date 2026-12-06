package com.jdte.common.network.handler;

import com.jdte.common.containers.CreativeEnergyCellContainer;
import com.jdte.common.network.data.CreativeEnergyCellPayload;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;

public final class CreativeEnergyCellPacket {
    private CreativeEnergyCellPacket() {
    }

    public static void handle(CreativeEnergyCellPayload payload, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (!(context.player() instanceof ServerPlayer player)) return;
            if (player.containerMenu instanceof CreativeEnergyCellContainer container && container.stillValid(player)) {
                container.getCell().setOptions(payload.instantTransfer(), payload.ignoreTransferLimit());
                container.broadcastChanges();
            }
        });
    }
}
