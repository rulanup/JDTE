package com.jdte.common.network.data;

import com.jdte.JDTE;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

public record ParasiteHostsPayload(ResourceLocation dimension, long section, List<BlockPos> hosts) implements CustomPacketPayload {
    public static final Type<ParasiteHostsPayload> TYPE = new Type<>(JDTE.id("parasite_hosts"));
    public static final StreamCodec<RegistryFriendlyByteBuf, ParasiteHostsPayload> CODEC = StreamCodec.composite(
            ResourceLocation.STREAM_CODEC, ParasiteHostsPayload::dimension, ByteBufCodecs.VAR_LONG, ParasiteHostsPayload::section,
            BlockPos.STREAM_CODEC.apply(ByteBufCodecs.list(4096)), ParasiteHostsPayload::hosts, ParasiteHostsPayload::new);

    @Override public Type<ParasiteHostsPayload> type() { return TYPE; }
}
