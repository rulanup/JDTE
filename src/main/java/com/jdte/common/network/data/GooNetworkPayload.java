package com.jdte.common.network.data;

import com.jdte.JDTE;
import com.jdte.common.blockentities.GooControllerBE.Row;
import com.jdte.common.blockentities.GooControllerBE.Status;
import com.jdte.common.blockentities.GooRoute;
import com.jdte.common.containers.GooControllerContainer;
import com.jdte.common.manager.GooLinkManager;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;

public final class GooNetworkPayload {
    private static final StreamCodec<RegistryFriendlyByteBuf, List<BlockPos>> POSITIONS =
            BlockPos.STREAM_CODEC.apply(ByteBufCodecs.list(GooLinkManager.MAX_LINKS)).cast();
    private static final StreamCodec<RegistryFriendlyByteBuf, Row> ROW = StreamCodec.of((buf, row) -> {
        buf.writeBlockPos(row.pos());
        buf.writeVarInt(BuiltInRegistries.BLOCK.getId(row.block()));
        row.route().write(buf);
        buf.writeByte(row.faces());
        buf.writeBoolean(row.canAccelerate());
        buf.writeBoolean(row.moving());
        buf.writeBoolean(row.inherit());
    }, buf -> new Row(buf.readBlockPos(), BuiltInRegistries.BLOCK.byId(buf.readVarInt()), GooRoute.read(buf),
            buf.readUnsignedByte(), buf.readBoolean(), buf.readBoolean(), buf.readBoolean()));
    private static final StreamCodec<RegistryFriendlyByteBuf, List<Row>> ROWS = ROW.apply(ByteBufCodecs.list(GooLinkManager.MAX_LINKS));

    // A complete snapshot on opening or reconfiguration. Later updates contain only changed rows.
    public record View(int menuId, int revision, Status status, int links, long peak, boolean full, List<Row> rows) implements CustomPacketPayload {
        public static final Type<View> TYPE = new Type<>(JDTE.id("goo_view"));
        public static final StreamCodec<RegistryFriendlyByteBuf, View> CODEC = StreamCodec.of((buf, view) -> {
            buf.writeVarInt(view.menuId);
            buf.writeVarInt(view.revision);
            buf.writeEnum(view.status);
            buf.writeVarInt(view.links);
            buf.writeVarLong(view.peak);
            buf.writeBoolean(view.full);
            ROWS.encode(buf, view.rows);
        }, buf -> new View(buf.readVarInt(), buf.readVarInt(), buf.readEnum(Status.class), buf.readVarInt(),
                buf.readVarLong(), buf.readBoolean(), ROWS.decode(buf)));

        @Override public Type<View> type() { return TYPE; }

        public static void handle(View view, IPayloadContext context) {
            context.enqueueWork(() -> {
                if (context.player().containerMenu instanceof GooControllerContainer menu && menu.containerId == view.menuId) {
                    menu.receive(view);
                }
            });
        }
    }

    public record Apply(int menuId, int revision, List<BlockPos> selection, GooRoute route, boolean inherit) implements CustomPacketPayload {
        public static final Type<Apply> TYPE = new Type<>(JDTE.id("goo_apply"));
        public static final StreamCodec<RegistryFriendlyByteBuf, Apply> CODEC = StreamCodec.of((buf, apply) -> {
            buf.writeVarInt(apply.menuId);
            buf.writeVarInt(apply.revision);
            POSITIONS.encode(buf, apply.selection);
            apply.route.write(buf);
            buf.writeBoolean(apply.inherit);
        }, buf -> new Apply(buf.readVarInt(), buf.readVarInt(), POSITIONS.decode(buf), GooRoute.read(buf), buf.readBoolean()));

        @Override public Type<Apply> type() { return TYPE; }

        public static void handle(Apply apply, IPayloadContext context) {
            context.enqueueWork(() -> {
                if (context.player() instanceof ServerPlayer player && player.containerMenu instanceof GooControllerContainer menu
                        && menu.containerId == apply.menuId && menu.stillValid(player)) menu.apply(player, apply);
            });
        }
    }
}
