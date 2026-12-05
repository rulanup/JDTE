package com.jdte.common.network.data;

import com.jdte.JDTE;
import com.jdte.common.containers.PlayerCloneContainer;
import com.jdte.common.manager.PlayerCloneAutomationManager;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;

public enum OpenPlayerClonePayload implements CustomPacketPayload {
    INSTANCE;

    public static final Type<OpenPlayerClonePayload> TYPE = new Type<>(JDTE.id("open_player_clone"));
    public static final StreamCodec<ByteBuf, OpenPlayerClonePayload> STREAM_CODEC = StreamCodec.unit(INSTANCE);

    @Override
    public Type<OpenPlayerClonePayload> type() {
        return TYPE;
    }

    public static void handle(OpenPlayerClonePayload payload, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (context.player() instanceof ServerPlayer player && player.containerMenu == player.inventoryMenu) {
                PlayerCloneAutomationManager.finishRecording(player);
                PlayerCloneContainer.open(player);
            }
        });
    }
}
