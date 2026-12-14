package com.jdte.client.screens;

import com.jdte.common.blockentities.*;
import com.jdte.common.blockentities.GooControllerBE.Row;
import com.jdte.common.network.data.GooNetworkPayload.Plan;
import java.io.IOException;
import java.nio.file.*;
import java.util.*;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.*;
import net.minecraft.resources.ResourceLocation;

/** Portable routing instructions only. No machine NBT, contents or world coordinates. */
record GooBlueprint(String name, List<Part> parts,List<GooWire> wires) {
    record Part(ResourceLocation block, GooRoute route) {}
    static final int MAX_PARTS=64;
    static final int MAX_BOOK=32;
    static GooBlueprint capture(String name, Collection<Row> rows, List<GooWire> wires,Set<BlockPos> selection) {
        var parts=new ArrayList<Part>();
        var ids=new HashMap<BlockPos,BlockPos>();
        for (var row:rows) if (selection.contains(row.pos())) {
            ids.put(row.pos(),BlockPos.ZERO.east(parts.size()));
            parts.add(new Part(BuiltInRegistries.BLOCK.getKey(row.block()),row.route()));
        }
        var links=new ArrayList<GooWire>();
        for (var w:wires) if (ids.containsKey(w.from()) && ids.containsKey(w.to()))
            links.add(new GooWire(ids.get(w.from()),ids.get(w.to()),w.medium(),w.exit(),w.entry(),w.filter(),w.group()));
        if (parts.isEmpty() || parts.size()>MAX_PARTS || links.size()>Plan.LIMIT) throw new IllegalArgumentException();
        return new GooBlueprint(name,List.copyOf(parts),List.copyOf(links));
    }

    record Mapping(List<GooWire> links,Map<BlockPos,GooRoute> routes,String issue) {}
    Mapping map(List<Row> chosen, Collection<Row> rows, List<GooWire> existing) {
        var destinations=new HashSet<BlockPos>();
        var routes=new LinkedHashMap<BlockPos,GooRoute>();
        var channels=new HashMap<Integer,Integer>();
        int[] used=new int[GooRoute.Medium.values().length];
        for (var row:rows) for (var medium:GooRoute.Medium.values())
            used[medium.ordinal()] |= 1<<row.route().input(medium).channel() | 1<<row.route().output(medium).channel();
        for (int i=0;i<parts.size();i++) {
            var row=chosen.get(i);
            if (row==null || !parts.get(i).block.equals(BuiltInRegistries.BLOCK.getKey(row.block())))
                return error("planner_missing");
            if (!destinations.add(row.pos())) return error("duplicate");
            if (!row.route().equals(GooRoute.DEFAULT)) return error("occupied");
            var original=parts.get(i).route;
            var route=original;
            for (var m:GooRoute.Medium.values()) for (int port=0;port<2;port++) {
                var side=port==1?original.output(m):original.input(m);
                if (side.channel()==0) continue;
                if (!side.supported(row.profile().allowed(m,row.faces(),port==1))) return error("bad_side");
                int id=m.ordinal()*16+side.channel();
                if (!channels.containsKey(id)) {
                    int free=Integer.numberOfTrailingZeros(~(used[m.ordinal()]|1));
                    if (free>GooRoute.CHANNELS) return error("no_channel");
                    channels.put(id,free);
                    used[m.ordinal()] |= 1<<free;
                }
                route=route.withChannel(m,port==1,channels.get(id));
            }
            if (route.accelerates() && !row.canAccelerate()) return error("bad_side");
            if (!route.equals(GooRoute.DEFAULT)) routes.put(row.pos(),route);
        }
        if (existing.stream().anyMatch(w->destinations.contains(w.from()) || destinations.contains(w.to()))) return error("occupied");
        var links=new ArrayList<GooWire>();
        for (var w:wires) {
            var from=chosen.get(w.from().getX());
            var to=chosen.get(w.to().getX());
            int out=from.profile().allowed(w.medium(),from.faces(),true), in=to.profile().allowed(w.medium(),to.faces(),false);
            if (out==0 || in==0) return error("bad_side");
            links.add(new GooWire(from.pos(),to.pos(),w.medium(),
                    w.exit()!=null && (out & 1<<w.exit().ordinal())==0?null:w.exit(),
                    w.entry()!=null && (in & 1<<w.entry().ordinal())==0?null:w.entry(),w.filter(),w.group()));
        }
        if (routes.isEmpty() && links.isEmpty()) return error("empty_blueprint");
        return new Mapping(links,routes,"");
    }
    private static Mapping error(String key) { return new Mapping(List.of(),Map.of(),key); }

    static void save(Path file,List<GooBlueprint> book) throws IOException {
        Files.createDirectories(file.getParent());
        var root=new CompoundTag();
        var entries=new ListTag();
        for (var bp:book) {
            var tag=new CompoundTag();
            tag.putString("name",bp.name);
            var parts=new ListTag();
            for (var part:bp.parts) {
                var node=part.route.save();
                node.putString("block",part.block.toString());
                parts.add(node);
            }
            tag.put("parts",parts);
            var links=new ListTag();
            for (var wire:bp.wires) links.add(wire.save(BlockPos.ZERO));
            tag.put("links",links);
            entries.add(tag);
        }
        root.put("blueprints",entries);
        Path temp=Files.createTempFile(file.getParent(),"goo-",".tmp");
        try {
            NbtIo.writeCompressed(root,temp);
            Files.move(temp,file,StandardCopyOption.REPLACE_EXISTING);
        } finally { Files.deleteIfExists(temp); }
    }

    static List<GooBlueprint> load(Path file) throws IOException {
        var book=new ArrayList<GooBlueprint>();
        if (!Files.isRegularFile(file)) return book;
        var root=NbtIo.readCompressed(file,NbtAccounter.create(16L<<20));
        for (var entry:root.getList("blueprints",Tag.TAG_COMPOUND)) {
            var tag=(CompoundTag)entry;
            var parts=new ArrayList<Part>();
            var links=new ArrayList<GooWire>();
            for (var elem:tag.getList("parts",Tag.TAG_COMPOUND)) {
                var node=(CompoundTag)elem;
                var route=GooRoute.load(node);
                if (!route.valid()) throw new IOException("Invalid route");
                parts.add(new Part(ResourceLocation.parse(node.getString("block")),route));
            }
            for (var elem:tag.getList("links",Tag.TAG_COMPOUND)) {
                var wire=GooWire.load((CompoundTag)elem,BlockPos.ZERO);
                if (wire==null || !wire.valid() || wire.from().getX()<0 || wire.to().getX()<0
                        || wire.from().getX()>=parts.size() || wire.to().getX()>=parts.size()) throw new IOException("Invalid link");
                links.add(wire);
            }
            if (parts.isEmpty() || parts.size()>MAX_PARTS || links.size()>Plan.LIMIT || book.size()>=MAX_BOOK)
                throw new IOException("Invalid blueprint size");
            book.add(new GooBlueprint(tag.getString("name"),parts,links));
        }
        return book;
    }
}
