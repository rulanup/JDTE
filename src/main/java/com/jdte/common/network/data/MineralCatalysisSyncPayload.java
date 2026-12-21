package com.jdte.common.network.data;

import com.jdte.JDTE;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

import java.util.List;

public record MineralCatalysisSyncPayload(List<ResourceLocation> ores) implements CustomPacketPayload {
    public static final Type<MineralCatalysisSyncPayload> TYPE = new Type<>(JDTE.id("mineral_catalysis_sync"));
    public static final StreamCodec<RegistryFriendlyByteBuf, MineralCatalysisSyncPayload> STREAM_CODEC =
            ResourceLocation.STREAM_CODEC.apply(ByteBufCodecs.list())
                    .map(MineralCatalysisSyncPayload::new, MineralCatalysisSyncPayload::ores).cast();

    public MineralCatalysisSyncPayload {
        ores = List.copyOf(ores);
    }

    @Override
    public Type<MineralCatalysisSyncPayload> type() {
        return TYPE;
    }
}
