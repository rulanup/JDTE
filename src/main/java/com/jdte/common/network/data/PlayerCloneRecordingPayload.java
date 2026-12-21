package com.jdte.common.network.data;

import com.jdte.JDTE;
import com.jdte.client.PlayerCloneClientEvents;
import com.jdte.common.manager.PlayerCloneAutomationManager;
import com.jdte.common.player.PlayerCloneRecording;
import net.minecraft.network.FriendlyByteBuf;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;

public final class PlayerCloneRecordingPayload {
    private PlayerCloneRecordingPayload() {}

    public record State(int session) implements CustomPacketPayload {
        public static final Type<State> TYPE = new Type<>(JDTE.id("clone_recording_state"));
        public static final StreamCodec<ByteBuf, State> CODEC = StreamCodec.composite(
                ByteBufCodecs.VAR_INT, State::session, State::new);

        @Override
        public Type<State> type() {
            return TYPE;
        }

        public static void handle(State state, IPayloadContext context) {
            context.enqueueWork(() -> PlayerCloneClientEvents.recordingChanged(state.session()));
        }
    }

    public record Playback(int menuId, int button, int delay, long[] frames) implements CustomPacketPayload {
        public static final Type<Playback> TYPE = new Type<>(JDTE.id("clone_playback"));
        public static final StreamCodec<FriendlyByteBuf, Playback> CODEC = StreamCodec.of((buffer, value) -> {
            buffer.writeVarInt(value.menuId());
            buffer.writeVarInt(value.button());
            buffer.writeVarInt(value.delay());
            buffer.writeLongArray(value.frames());
        }, buffer -> new Playback(buffer.readVarInt(), buffer.readVarInt(), buffer.readVarInt(),
                buffer.readLongArray(null, PlayerCloneRecording.MAX_TICKS * PlayerCloneRecording.CLIPS)));

        @Override
        public Type<Playback> type() {
            return TYPE;
        }

        public static void handle(Playback playback, IPayloadContext context) {
            context.enqueueWork(() -> PlayerCloneClientEvents.play(playback));
        }
    }

    public record Sample(int session, long input) implements CustomPacketPayload {
        public static final Type<Sample> TYPE = new Type<>(JDTE.id("clone_recording_sample"));
        public static final StreamCodec<ByteBuf, Sample> CODEC = StreamCodec.composite(
                ByteBufCodecs.VAR_INT, Sample::session, ByteBufCodecs.VAR_LONG, Sample::input, Sample::new);

        @Override
        public Type<Sample> type() {
            return TYPE;
        }

        public static void handle(Sample sample, IPayloadContext context) {
            context.enqueueWork(() -> {
                if (context.player() instanceof ServerPlayer player) {
                    PlayerCloneAutomationManager.sample(player, sample.session(), sample.input());
                }
            });
        }
    }
}
