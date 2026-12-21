package com.jdte.common.network.data;

import com.jdte.JDTE;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

public record TerrainBloomPayload(BlockPos carrier, int start, int color, List<Short> heights) implements CustomPacketPayload {
    public static final Type<TerrainBloomPayload> TYPE = new Type<>(JDTE.id("terrain_bloom"));
    public static final StreamCodec<RegistryFriendlyByteBuf, TerrainBloomPayload> CODEC = StreamCodec.composite(
            BlockPos.STREAM_CODEC, TerrainBloomPayload::carrier, ByteBufCodecs.VAR_INT, TerrainBloomPayload::start,
            ByteBufCodecs.INT, TerrainBloomPayload::color,
            ByteBufCodecs.SHORT.apply(ByteBufCodecs.list(8)), TerrainBloomPayload::heights, TerrainBloomPayload::new);
    public Type<TerrainBloomPayload> type() { return TYPE; }
}
