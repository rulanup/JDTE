package com.jdte.common.network.data;

import com.jdte.JDTE;
import com.jdte.common.containers.BioExtractorContainer;
import java.util.LinkedHashMap;
import java.util.Map;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.neoforged.neoforge.network.handling.IPayloadContext;

public record BioPreviewPayload(int menuId, Map<Integer, Integer> counts) implements CustomPacketPayload {
    public static final Type<BioPreviewPayload> TYPE = new Type<>(JDTE.id("bio_preview"));
    public static final StreamCodec<RegistryFriendlyByteBuf, BioPreviewPayload> CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, BioPreviewPayload::menuId,
            ByteBufCodecs.map(LinkedHashMap::new, ByteBufCodecs.VAR_INT, ByteBufCodecs.VAR_INT, 256),
            BioPreviewPayload::counts, BioPreviewPayload::new);
    @Override public Type<BioPreviewPayload> type() { return TYPE; }

    public static void handle(BioPreviewPayload packet, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (context.player().containerMenu instanceof BioExtractorContainer menu && menu.containerId == packet.menuId)
                menu.preview = packet.counts;
        });
    }
}
