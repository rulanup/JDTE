package com.jdte.common.network.data;

import com.jdte.JDTE;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/** Toggles on the Creative Energy Cell: per-second transfer and ignoring the transfer limit. */
public record CreativeEnergyCellPayload(boolean instantTransfer, boolean ignoreTransferLimit)
        implements CustomPacketPayload {
    public static final Type<CreativeEnergyCellPayload> TYPE = new Type<>(JDTE.id("creative_energy_cell"));
    public static final StreamCodec<FriendlyByteBuf, CreativeEnergyCellPayload> STREAM_CODEC = StreamCodec.of(
            (buffer, payload) -> {
                buffer.writeBoolean(payload.instantTransfer());
                buffer.writeBoolean(payload.ignoreTransferLimit());
            },
            buffer -> new CreativeEnergyCellPayload(buffer.readBoolean(), buffer.readBoolean()));

    @Override
    public Type<CreativeEnergyCellPayload> type() {
        return TYPE;
    }
}
