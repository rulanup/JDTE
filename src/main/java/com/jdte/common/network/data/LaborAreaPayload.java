package com.jdte.common.network.data;

import com.jdte.JDTE;
import com.jdte.common.items.CloneLaborModuleItem;
import com.jdte.common.items.CloneLaborModuleItem.Action;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;

public record LaborAreaPayload(Action action, BlockPos point, Direction side) implements CustomPacketPayload {
    public static final Type<LaborAreaPayload> TYPE = new Type<>(JDTE.id("labor_area"));
    public static final StreamCodec<FriendlyByteBuf, LaborAreaPayload> CODEC = StreamCodec.of(
            (buf, value) -> buf.writeEnum(value.action).writeBlockPos(value.point).writeEnum(value.side),
            buf -> new LaborAreaPayload(buf.readEnum(Action.class), buf.readBlockPos(), buf.readEnum(Direction.class)));

    @Override public Type<LaborAreaPayload> type() { return TYPE; }

    public static void handle(LaborAreaPayload payload, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (context.player() instanceof ServerPlayer player) {
                CloneLaborModuleItem.select(player, payload.action, payload.point, payload.side);
            }
        });
    }
}
