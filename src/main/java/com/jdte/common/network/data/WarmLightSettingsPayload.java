package com.jdte.common.network.data;

import com.jdte.JDTE;
import com.jdte.common.blocks.WarmLightTorchBlock;
import com.jdte.common.manager.WarmLightSettings;
import com.jdte.setup.JDTEBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;

public record WarmLightSettingsPayload(BlockPos pos, WarmLightSettings expected, WarmLightSettings settings) implements CustomPacketPayload {
    public static final Type<WarmLightSettingsPayload> TYPE = new Type<>(JDTE.id("warm_light_settings"));
    public static final StreamCodec<FriendlyByteBuf, WarmLightSettingsPayload> CODEC = StreamCodec.composite(
            BlockPos.STREAM_CODEC, WarmLightSettingsPayload::pos, WarmLightSettings.CODEC, WarmLightSettingsPayload::expected,
            WarmLightSettings.CODEC, WarmLightSettingsPayload::settings, WarmLightSettingsPayload::new);

    @Override public Type<WarmLightSettingsPayload> type() { return TYPE; }

    public static void handle(WarmLightSettingsPayload payload, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (!(context.player() instanceof ServerPlayer player) || player.isSpectator() || !player.mayBuild()) return;
            var pos = payload.pos();
            var level = player.serverLevel();
            var settings = payload.settings();
            if (!settings.valid() || !player.canInteractWithBlock(pos, 1) || !level.hasChunkAt(pos) || !level.mayInteract(player, pos)) return;
            var state = level.getBlockState(pos);
            if (!state.is(JDTEBlocks.WARM_LIGHT_TORCH.get()) || !WarmLightTorchBlock.settings(state).equals(payload.expected())) return;
            level.setBlockAndUpdate(pos, state.setValue(WarmLightTorchBlock.RANGE, settings.range())
                    .setValue(WarmLightTorchBlock.BRIGHTNESS, settings.brightness()).setValue(WarmLightTorchBlock.FALLOFF, settings.falloff()));
        });
    }
}
