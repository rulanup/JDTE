package com.jdte.common.network.data;

import com.jdte.JDTE;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

public record GreenhouseCollectPayload() implements CustomPacketPayload {
    public static final Type<GreenhouseCollectPayload> TYPE = new Type<>(JDTE.id("greenhouse_collect"));
    public static final StreamCodec<FriendlyByteBuf, GreenhouseCollectPayload> STREAM_CODEC = StreamCodec.of(
            (buffer, payload) -> { }, buffer -> new GreenhouseCollectPayload());

    @Override
    public Type<GreenhouseCollectPayload> type() {
        return TYPE;
    }
}
