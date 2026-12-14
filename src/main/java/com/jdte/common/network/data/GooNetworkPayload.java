package com.jdte.common.network.data;

import com.jdte.JDTE;
import com.jdte.common.blockentities.GooControllerBE;
import com.jdte.common.blockentities.GooControllerBE.Label;
import com.jdte.common.blockentities.GooControllerBE.Row;
import com.jdte.common.blockentities.GooControllerBE.Status;
import com.jdte.common.blockentities.GooRoute;
import com.jdte.common.blockentities.GooWire;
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
        buf.writeVarInt(row.faces());
        buf.writeBoolean(row.canAccelerate());
        buf.writeBoolean(row.moving());
        buf.writeBoolean(row.inherit());
        buf.writeVarInt(row.label().number());
        buf.writeUtf(row.label().alias(), GooControllerBE.NAME_LENGTH);
        buf.writeByte(row.label().color());
        buf.writeVarInt(row.activity());
        row.profile().write(buf);
    }, buf -> new Row(buf.readBlockPos(), BuiltInRegistries.BLOCK.byId(buf.readVarInt()), GooRoute.read(buf),
            buf.readVarInt(), buf.readBoolean(), buf.readBoolean(), buf.readBoolean(),
            new Label(buf.readVarInt(), buf.readUtf(GooControllerBE.NAME_LENGTH), buf.readUnsignedByte()), buf.readVarInt(), com.jdte.common.blockentities.GooProfile.read(buf)));
    private static final StreamCodec<RegistryFriendlyByteBuf, List<Row>> ROWS = ROW.apply(ByteBufCodecs.list(GooLinkManager.MAX_LINKS));

    private static final StreamCodec<RegistryFriendlyByteBuf, GooWire> WIRE =
            StreamCodec.of((buf, wire) -> wire.write(buf), GooWire::read);
    private static final StreamCodec<RegistryFriendlyByteBuf, List<GooWire>> WIRES = WIRE.apply(ByteBufCodecs.list(GooWire.LIMIT));

    public record Nodes(int menuId, int revision, List<BlockPos> selection, boolean restore, BlockPos source) implements CustomPacketPayload {
        public static final Type<Nodes> TYPE = new Type<>(JDTE.id("goo_nodes"));
        private static final StreamCodec<RegistryFriendlyByteBuf, BlockPos> POSITIONS_SOURCE = StreamCodec.of(
                (buf, pos) -> buf.writeNullable(pos, RegistryFriendlyByteBuf::writeBlockPos),
                buf -> buf.readNullable(RegistryFriendlyByteBuf::readBlockPos));
        public static final StreamCodec<RegistryFriendlyByteBuf, Nodes> CODEC = StreamCodec.composite(
                ByteBufCodecs.VAR_INT, Nodes::menuId, ByteBufCodecs.VAR_INT, Nodes::revision,
                POSITIONS, Nodes::selection, ByteBufCodecs.BOOL, Nodes::restore,
                POSITIONS_SOURCE, Nodes::source, Nodes::new);

        @Override public Type<Nodes> type() { return TYPE; }

        public static void handle(Nodes packet, IPayloadContext context) {
            context.enqueueWork(() -> {
                if (context.player() instanceof ServerPlayer player && player.containerMenu instanceof GooControllerContainer menu
                        && menu.containerId == packet.menuId && menu.stillValid(player)) menu.nodes(player, packet);
            });
        }
    }

    /** Unlike a marquee drag each planned link has its own medium, faces and filter. */
    public record Plan(int menuId, int revision, List<GooWire> links, java.util.Map<BlockPos,GooRoute> routes) implements CustomPacketPayload {
        public Plan(int menuId,int revision,List<GooWire> links) {
            this(menuId,revision,links,java.util.Map.of());
        }
        public static final int LIMIT = 128;
        // Check the actual encoded payload once on Apply, including long modded tags.
        public boolean fits(net.minecraft.core.RegistryAccess registries) {
            var buffer=new RegistryFriendlyByteBuf(io.netty.buffer.Unpooled.buffer(),registries);
            try {
                CODEC.encode(buffer,this);
                return buffer.readableBytes()<=30*1024;
            } finally { buffer.release(); }
        }
        public static final Type<Plan> TYPE = new Type<>(JDTE.id("goo_plan"));
        public static final StreamCodec<RegistryFriendlyByteBuf, Plan> CODEC = StreamCodec.of((buf, plan) -> {
            buf.writeVarInt(plan.menuId);
            buf.writeVarInt(plan.revision);
            buf.writeCollection(plan.links, (b,w) -> w.write(b));
            buf.writeVarInt(plan.routes.size());
            plan.routes.forEach((pos,route)-> { buf.writeBlockPos(pos); route.write(buf); });
        }, buf -> {
            int menu=buf.readVarInt(), revision=buf.readVarInt(), count=buf.readVarInt();
            if (count<0 || count>LIMIT) throw new IllegalArgumentException("Invalid plan size");
            var links=new java.util.ArrayList<GooWire>(count);
            for (int i=0;i<count;i++) links.add(GooWire.read(buf));
            int size=buf.readVarInt();
            if (size<0 || size>64 || count+size==0) throw new IllegalArgumentException("Invalid route count");
            var routes=new java.util.HashMap<BlockPos,GooRoute>();
            for (int i=0;i<size;i++) routes.put(buf.readBlockPos(),GooRoute.read(buf));
            return new Plan(menu,revision,List.copyOf(links),java.util.Map.copyOf(routes));
        });
        @Override public Type<Plan> type() { return TYPE; }
        public static void handle(Plan packet, IPayloadContext context) {
            context.enqueueWork(() -> {
                if (context.player() instanceof ServerPlayer player && player.containerMenu instanceof GooControllerContainer menu
                        && menu.containerId == packet.menuId && menu.stillValid(player)) menu.plan(player,packet);
            });
        }
    }

    public record Connect(int menuId, int revision, List<GooWire> changes, boolean remove, boolean bundle) implements CustomPacketPayload {
        public static final Type<Connect> TYPE = new Type<>(JDTE.id("goo_connect"));
        // A drag operation applies the same filter and faces to every selected pair.
        public static final StreamCodec<RegistryFriendlyByteBuf, Connect> CODEC = StreamCodec.of((buf, packet) -> {
            buf.writeVarInt(packet.menuId);
            buf.writeVarInt(packet.revision);
            buf.writeBoolean(packet.remove);
            buf.writeBoolean(packet.bundle);
            buf.writeVarInt(packet.changes.size());
            packet.changes.getFirst().write(buf);
            for (int i = 1; i < packet.changes.size(); i++) {
                var wire = packet.changes.get(i);
                buf.writeBlockPos(wire.from());
                buf.writeBlockPos(wire.to());
            }
        }, buf -> {
            int menu = buf.readVarInt();
            int revision = buf.readVarInt();
            boolean remove = buf.readBoolean();
            boolean bundle = buf.readBoolean();
            int size = buf.readVarInt();
            if (size < 1 || size > (remove ? GooWire.LIMIT : GooLinkManager.MAX_LINKS)) throw new IllegalArgumentException("Invalid link count");
            var first = GooWire.read(buf);
            var changes = new java.util.ArrayList<GooWire>(size);
            changes.add(first);
            for (int i = 1; i < size; i++) {
                changes.add(new GooWire(buf.readBlockPos(), buf.readBlockPos(), first.medium(), first.exit(), first.entry(), first.filter()));
            }
            return new Connect(menu, revision, changes, remove, bundle);
        });

        @Override public Type<Connect> type() { return TYPE; }

        public static void handle(Connect packet, IPayloadContext context) {
            context.enqueueWork(() -> {
                if (context.player() instanceof ServerPlayer player && player.containerMenu instanceof GooControllerContainer menu
                        && menu.containerId == packet.menuId && menu.stillValid(player)) menu.connect(player, packet);
            });
        }
    }

    // A complete snapshot on opening or reconfiguration. Later updates contain only changed rows.
    public record View(int menuId, int revision, Status status, int links, long peak, boolean full, List<Row> rows, List<GooWire> wires, List<BlockPos> removed, java.util.Map<Integer,Long> rates) implements CustomPacketPayload {
        public static final Type<View> TYPE = new Type<>(JDTE.id("goo_view"));
        public static final StreamCodec<RegistryFriendlyByteBuf, View> CODEC = StreamCodec.of((buf, view) -> {
            buf.writeVarInt(view.menuId);
            buf.writeVarInt(view.revision);
            buf.writeEnum(view.status);
            buf.writeVarInt(view.links);
            buf.writeVarLong(view.peak);
            buf.writeBoolean(view.full);
            ROWS.encode(buf, view.rows);
            WIRES.encode(buf, view.wires);
            POSITIONS.encode(buf, view.removed);
            buf.writeBoolean(view.rates!=null);
            if (view.rates!=null) {
                buf.writeVarInt(view.rates.size());
                view.rates.forEach((key,value)-> { buf.writeVarInt(key); buf.writeVarLong(value); });
            }
        }, buf -> new View(buf.readVarInt(), buf.readVarInt(), buf.readEnum(Status.class), buf.readVarInt(),
                buf.readVarLong(), buf.readBoolean(), ROWS.decode(buf), WIRES.decode(buf), POSITIONS.decode(buf),readRates(buf)));

        private static java.util.Map<Integer,Long> readRates(RegistryFriendlyByteBuf buf) {
            if (!buf.readBoolean()) return null;
            int count=buf.readVarInt();
            if (count<0 || count>GooWire.LIMIT+32) throw new IllegalArgumentException("Invalid rate count");
            var result=new java.util.HashMap<Integer,Long>();
            for (int i=0;i<count;i++) result.put(buf.readVarInt(),buf.readVarLong());
            return java.util.Map.copyOf(result);
        }

        @Override public Type<View> type() { return TYPE; }

        public static void handle(View view, IPayloadContext context) {
            context.enqueueWork(() -> {
                if (context.player().containerMenu instanceof GooControllerContainer menu && menu.containerId == view.menuId) {
                    menu.receive(view);
                }
            });
        }
    }

    public record Channel(int menuId, int revision, List<BlockPos> selection, GooRoute.Medium medium,
                          int outputs, int number) implements CustomPacketPayload {
        public static final Type<Channel> TYPE = new Type<>(JDTE.id("goo_channel"));
        public static final StreamCodec<RegistryFriendlyByteBuf, Channel> CODEC = StreamCodec.of((buf, p) -> {
            buf.writeVarInt(p.menuId);
            buf.writeVarInt(p.revision);
            POSITIONS.encode(buf, p.selection);
            buf.writeEnum(p.medium);
            buf.writeVarInt(p.outputs);
            buf.writeByte(p.number);
        }, buf -> new Channel(buf.readVarInt(), buf.readVarInt(), POSITIONS.decode(buf),
                buf.readEnum(GooRoute.Medium.class), buf.readVarInt(), buf.readUnsignedByte()));

        @Override public Type<Channel> type() { return TYPE; }

        public static void handle(Channel change, IPayloadContext context) {
            context.enqueueWork(() -> {
                if (context.player() instanceof ServerPlayer player && player.containerMenu instanceof GooControllerContainer menu
                        && menu.containerId == change.menuId && menu.stillValid(player)) menu.channel(player, change);
            });
        }
    }

    public record Apply(int menuId, int revision, List<BlockPos> selection, GooRoute route, boolean inherit,
                        String alias, int color) implements CustomPacketPayload {
        public Apply(int menuId, int revision, List<BlockPos> selection, GooRoute route, boolean inherit) {
            this(menuId, revision, selection, route, inherit, null, 0);
        }

        public static final Type<Apply> TYPE = new Type<>(JDTE.id("goo_apply"));
        public static final StreamCodec<RegistryFriendlyByteBuf, Apply> CODEC = StreamCodec.of((buf, apply) -> {
            buf.writeVarInt(apply.menuId);
            buf.writeVarInt(apply.revision);
            POSITIONS.encode(buf, apply.selection);
            buf.writeBoolean(apply.route != null);
            if (apply.route != null) {
                apply.route.write(buf);
                buf.writeBoolean(apply.inherit);
            } else {
                buf.writeNullable(apply.alias, (b, s) -> b.writeUtf(s, GooControllerBE.NAME_LENGTH));
                buf.writeByte(apply.color);
            }
        }, buf -> {
            int menu = buf.readVarInt();
            int revision = buf.readVarInt();
            var selection = POSITIONS.decode(buf);
            if (buf.readBoolean()) return new Apply(menu, revision, selection, GooRoute.read(buf), buf.readBoolean());
            return new Apply(menu, revision, selection, null, false,
                    buf.readNullable(b -> b.readUtf(GooControllerBE.NAME_LENGTH)), buf.readUnsignedByte());
        });

        @Override public Type<Apply> type() { return TYPE; }

        public static void handle(Apply apply, IPayloadContext context) {
            context.enqueueWork(() -> {
                if (context.player() instanceof ServerPlayer player && player.containerMenu instanceof GooControllerContainer menu
                        && menu.containerId == apply.menuId && menu.stillValid(player)) menu.apply(player, apply);
            });
        }
    }
}
