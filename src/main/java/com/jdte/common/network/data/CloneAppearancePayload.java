package com.jdte.common.network.data;

import com.jdte.JDTE;
import com.jdte.common.items.EntitySample;
import io.netty.buffer.ByteBuf;
import net.minecraft.core.UUIDUtil;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

import java.util.Optional;
import java.util.UUID;

public record CloneAppearancePayload(UUID player, Optional<EntitySample> sample) implements CustomPacketPayload {
    public static final Type<CloneAppearancePayload> TYPE = new Type<>(JDTE.id("clone_appearance"));
    public static final StreamCodec<ByteBuf, CloneAppearancePayload> CODEC = StreamCodec.composite(
            UUIDUtil.STREAM_CODEC, CloneAppearancePayload::player,
            ByteBufCodecs.optional(EntitySample.STREAM_CODEC), CloneAppearancePayload::sample,
            CloneAppearancePayload::new);

    @Override public Type<CloneAppearancePayload> type() { return TYPE; }
}
