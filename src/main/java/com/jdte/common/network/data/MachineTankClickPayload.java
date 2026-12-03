package com.jdte.common.network.data;

import com.jdte.JDTE;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/** The player clicked GUI tank {@code tankIndex} of the open machine while carrying a fluid container. */
public record MachineTankClickPayload(int tankIndex) implements CustomPacketPayload {
    public static final Type<MachineTankClickPayload> TYPE = new Type<>(JDTE.id("machine_tank_click"));
    public static final StreamCodec<FriendlyByteBuf, MachineTankClickPayload> STREAM_CODEC = StreamCodec.of(
            (buffer, payload) -> buffer.writeVarInt(payload.tankIndex()),
            buffer -> new MachineTankClickPayload(buffer.readVarInt()));

    @Override
    public Type<MachineTankClickPayload> type() {
        return TYPE;
    }
}
