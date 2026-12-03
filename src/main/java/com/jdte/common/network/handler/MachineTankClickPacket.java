package com.jdte.common.network.handler;

import com.direwolf20.justdirethings.common.containers.basecontainers.BaseMachineContainer;
import com.jdte.common.network.data.MachineTankClickPayload;
import com.jdte.common.utils.MachineGuiTanks;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;

public final class MachineTankClickPacket {
    private MachineTankClickPacket() {
    }

    public static void handle(MachineTankClickPayload payload, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (!(context.player() instanceof ServerPlayer player)) return;
            if (player.containerMenu instanceof BaseMachineContainer container
                    && container.baseMachineBE != null && container.stillValid(player)) {
                MachineGuiTanks.transferWithCarried(player, container.baseMachineBE, payload.tankIndex());
            }
        });
    }
}
