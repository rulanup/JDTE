package com.jdte.common.network.data;

import com.jdte.common.manager.WarmLightSettings;
import com.jdte.JDTE;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

public record WarmLightPayload(ResourceLocation dimension, Map<BlockPos, WarmLightSettings> lights) implements CustomPacketPayload {
    public static final Type<WarmLightPayload> TYPE = new Type<>(JDTE.id("warm_lights"));
    public static final StreamCodec<RegistryFriendlyByteBuf, WarmLightPayload> CODEC = StreamCodec.composite(
            ResourceLocation.STREAM_CODEC, WarmLightPayload::dimension,
            ByteBufCodecs.map(HashMap::new, BlockPos.STREAM_CODEC, WarmLightSettings.CODEC, 512), WarmLightPayload::lights,
            WarmLightPayload::new);
    @Override public Type<WarmLightPayload> type() { return TYPE; }
}
