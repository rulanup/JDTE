package com.jdte.client.screens;

import com.jdte.client.GooTopology;
import com.jdte.common.blockentities.GooControllerBE.Row;
import com.jdte.common.blockentities.GooRoute.Medium;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashSet;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import net.minecraft.world.level.block.Block;

/** Group ports by channel instead of building a quadratic graph for shared buses. */
final class GooProductionLines {
    record Fault(Row row, Medium medium, String key, com.jdte.common.blockentities.GooWire wire) {
        Fault(Row row,Medium medium,String key) { this(row,medium,key,null); }
    }
    final List<Fault> faults = new ArrayList<>();
    final List<Line> lines = new ArrayList<>();

    static final class Group {
        final List<Row> members = new ArrayList<>();
        final HashSet<Block> types = new HashSet<>();
        String codes = "";

        void add(Row row) {
            if (members.size() < 5) codes += (members.isEmpty() ? "" : " ") + row.label().code();
            else if (members.size() == 5) codes += " …";
            members.add(row);
            types.add(row.block());
        }
    }

    static final class Line {
        final Medium medium;
        final int channel;
        final Group senders = new Group();
        final Group receivers = new Group();
        boolean active;
        long rate;
        com.jdte.common.blockentities.GooWire wire;

        Line(Medium medium, int channel) {
            this.medium = medium;
            this.channel = channel;
        }
    }

    void measure(com.jdte.common.containers.GooControllerContainer menu) {
        for (var line:lines) {
            line.rate=menu.rate(com.jdte.common.blockentities.GooTraffic.channel(line.medium,line.channel));
            line.active=line.rate>0;
        }
        for (int i=0;i<menu.wires().size();i++) {
            var wire=menu.wires().get(i);
            var from=menu.row(wire.from());
            var to=menu.row(wire.to());
            var medium=wire.medium();
            if (from==null || to==null) {
                if (from!=null || to!=null) faults.add(new Fault(from!=null?from:to,medium,"lost_node"));
                continue;
            }
            var line=new Line(medium,0);
            line.wire=wire;
            line.senders.add(from);
            line.receivers.add(to);
            line.rate=menu.rate(com.jdte.common.blockentities.GooTraffic.direct(i));
            line.active=line.rate>0;
            lines.add(line);
            if (from.lacksEnergy()) faults.add(new Fault(from,Medium.ENERGY,"no_power"));
            if (to.lacksEnergy()) faults.add(new Fault(to,Medium.ENERGY,"no_power"));
            if (!supports(from,medium,true,wire.exit())) faults.add(new Fault(from,medium,"bad_output"));
            else if (!supports(to,medium,false,wire.entry())) faults.add(new Fault(to,medium,"bad_input"));
            else if (line.rate<0) faults.add(new Fault(to,medium,"blocked",wire));
            else if (line.rate==0 && !wire.filter().empty() && from.waiting(medium)
                    && from.profile().samples().stream().anyMatch(s->s.medium()==medium)
                    && from.profile().samples().stream().noneMatch(s->s.medium()==medium && (medium==Medium.ITEM
                    ? wire.filter().accepts(net.minecraft.core.registries.BuiltInRegistries.ITEM.get(s.id()))
                    : s.id().equals(wire.filter().icon())))) faults.add(new Fault(from,medium,"filter_miss",wire));
        }
        var seen=new HashSet<Fault>();
        faults.removeIf(f->!seen.add(f));
    }

    private static boolean supports(Row row,Medium medium,boolean out,net.minecraft.core.Direction side) {
        int allowed=row.profile().allowed(medium,row.faces(),out);
        return side==null?allowed!=0:(allowed & 1<<side.ordinal())!=0;
    }

    GooProductionLines(Collection<Row> rows) {
        for (var type : Medium.values()) {
            var topology = new GooTopology(rows, type);
            var channels = new LinkedHashMap<Integer, Line>();
            for (var row : rows) {
                var route = row.route();
                if (!route.logistics()) continue;
                var in = route.input(type);
                var out = route.output(type);
                if (in.channel() > 0) {
                    var line = channels.computeIfAbsent(in.channel(), id -> new Line(type, id));
                    line.receivers.add(row);
                    if (!in.supported(type.faces(row.faces()))) faults.add(new Fault(row, type, "bad_side"));
                    else if (topology.missingSource(row)) faults.add(new Fault(row, type, "no_source"));
                    else if (type == Medium.ENERGY && row.lacksEnergy()) faults.add(new Fault(row, type, "no_power"));
                }
                if (out.channel() > 0) {
                    var line = channels.computeIfAbsent(out.channel(), id -> new Line(type, id));
                    line.senders.add(row);
                    line.active |= row.sent(type);
                    if (!out.supported(type.faces(row.faces()))) faults.add(new Fault(row, type, "bad_side"));
                    else if (topology.missingTarget(row)) faults.add(new Fault(row, type, "no_target"));
                    else if (row.waiting(type)) faults.add(new Fault(row, type, "waiting"));
                }
            }
            // Follow each source through machines that forward to a second channel. Cycles visit each line once.
            var pending = new ArrayList<Integer>();
            for (var row : rows) {
                if (row.route().logistics() && row.route().input(type).channel() == 0) pending.add(row.route().output(type).channel());
            }
            while (!channels.isEmpty()) {
                if (pending.isEmpty()) pending.add(channels.firstEntry().getKey());
                var line = channels.remove(pending.removeLast());
                if (line == null) continue;
                lines.add(line);
                for (var row : line.receivers.members) {
                    int next = row.route().output(type).channel();
                    if (channels.containsKey(next)) pending.add(next);
                }
            }
        }
        faults.sort(Comparator.comparingInt(fault -> fault.row.label().number()));
    }
}
