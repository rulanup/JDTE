package com.jdte.common.network.data;

import com.jdte.JDTE;
import com.jdte.common.blockentities.GlowGooBE;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.neoforged.neoforge.network.handling.IPayloadContext;

public record GlowSettingsPayload(BlockPos pos, int expected, int value) implements CustomPacketPayload {
    public static final Type<GlowSettingsPayload> TYPE = new Type<>(JDTE.id("glow_settings"));
    public static final StreamCodec<FriendlyByteBuf, GlowSettingsPayload> CODEC = StreamCodec.composite(
            BlockPos.STREAM_CODEC, GlowSettingsPayload::pos, ByteBufCodecs.VAR_INT, GlowSettingsPayload::expected,
            ByteBufCodecs.VAR_INT, GlowSettingsPayload::value, GlowSettingsPayload::new);
    @Override public Type<GlowSettingsPayload> type() { return TYPE; }

    public static void handle(GlowSettingsPayload packet, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (!(context.player() instanceof ServerPlayer player) || player.isSpectator() || !player.mayBuild()
                    || packet.value < 0 || packet.value > 15 || packet.expected == packet.value) return;
            var level = player.serverLevel();
            var pos = packet.pos;
            if (!player.canInteractWithBlock(pos, 1) || !level.hasChunkAt(pos) || !level.mayInteract(player, pos)
                    || !(level.getBlockEntity(pos) instanceof GlowGooBE goo)) return;
            var state = goo.getBlockState();
            if (state.getValue(BlockStateProperties.LEVEL) != packet.expected) return;
            level.setBlockAndUpdate(pos, state.setValue(BlockStateProperties.LEVEL, packet.value));
            goo.spread(level);
        });
    }
}
