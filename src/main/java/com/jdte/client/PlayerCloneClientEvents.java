package com.jdte.client;

import com.jdte.JDTE;
import com.jdte.common.network.data.OpenPlayerClonePayload;
import net.minecraft.client.Minecraft;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;

@EventBusSubscriber(modid = JDTE.MODID, value = Dist.CLIENT)
public final class PlayerCloneClientEvents {
    private PlayerCloneClientEvents() {
    }

    @SubscribeEvent
    public static void onClientTick(ClientTickEvent.Post event) {
        if (!JDTEKeyMappings.PLAYER_CLONE.consumeClick()) {
            return;
        }
        while (JDTEKeyMappings.PLAYER_CLONE.consumeClick()) {
            // A burst of input only needs one menu request.
        }
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.player != null && minecraft.screen == null) {
            PacketDistributor.sendToServer(OpenPlayerClonePayload.INSTANCE);
        }
    }
}
