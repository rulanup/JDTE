package com.jdte.common.network.data;

import com.jdte.JDTE;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/** The client can only request its own visit. Only the server chooses the dimension and validates the wall. */
public record WorkshopPayload(int visit, int action) implements CustomPacketPayload {
    public static final int ENTER = 0, LEAVE = 1, READY = 2, VERIFIED = 3, FAILED = 4, CLOSED = 5;
    public static final Type<WorkshopPayload> TYPE = new Type<>(JDTE.id("brush_workshop"));
    public static final StreamCodec<FriendlyByteBuf, WorkshopPayload> CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, WorkshopPayload::visit, ByteBufCodecs.VAR_INT, WorkshopPayload::action,
            WorkshopPayload::new);

    @Override public Type<WorkshopPayload> type() { return TYPE; }
}
