package com.jdte.client.screens;

import com.jdte.client.GooTopology;
import com.jdte.common.blockentities.GooControllerBE.Row;
import com.jdte.common.blockentities.GooRoute.Medium;
import com.jdte.common.blockentities.GooTraffic;
import com.jdte.common.blockentities.GooWire;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.function.IntToLongFunction;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;

/** Explains why a configured route moves nothing. An idle machine alone is never a fault. */
final class GooFaults {
    /** {@code wire} is set for a direct link, {@code channel} for a hub connection. */
    record Fault(Row row, Medium medium, String key, GooWire wire, int channel) {}

    final List<Fault> list;
    private final Map<BlockPos, List<Fault>> byNode = new HashMap<>();
    private final Map<GooWire, Fault> byWire = new HashMap<>();

    GooFaults(Collection<Row> rows, List<GooWire> wires, IntToLongFunction rate) {
        var found = new LinkedHashSet<Fault>();
        var lookup = new HashMap<BlockPos, Row>();
        for (var row : rows) lookup.put(row.pos(), row);
        for (var type : Medium.values()) {
            var topology = new GooTopology(rows, type);
            for (var row : rows) {
                var route = row.route();
                if (!route.logistics()) continue;
                var in = route.input(type);
                var out = route.output(type);
                int faces = type.faces(row.faces());
                if (in.channel() > 0) {
                    if (!in.supported(faces)) found.add(new Fault(row, type, "bad_side", null, in.channel()));
                    else if (topology.missingSource(row)) found.add(new Fault(row, type, "no_source", null, in.channel()));
                    else if (type == Medium.ENERGY && row.lacksEnergy()) found.add(new Fault(row, type, "no_power", null, in.channel()));
                }
                if (out.channel() > 0) {
                    if (!out.supported(faces)) found.add(new Fault(row, type, "bad_side", null, out.channel()));
                    else if (topology.missingTarget(row)) found.add(new Fault(row, type, "no_target", null, out.channel()));
                    else if (row.waiting(type)) found.add(new Fault(row, type, "waiting", null, out.channel()));
                }
            }
        }
        for (int i = 0; i < wires.size(); i++) {
            var wire = wires.get(i);
            var from = lookup.get(wire.from());
            var to = lookup.get(wire.to());
            var medium = wire.medium();
            if (from == null || to == null) {
                if (from != null || to != null) found.add(new Fault(from != null ? from : to, medium, "lost_node", wire, 0));
                continue;
            }
            long moved = rate.applyAsLong(GooTraffic.direct(i));
            if (medium == Medium.ENERGY && to.lacksEnergy() && moved <= 0) found.add(new Fault(to, medium, "no_power", wire, 0));
            if (!supports(from, medium, true, wire.exit())) found.add(new Fault(from, medium, "bad_output", wire, 0));
            else if (!supports(to, medium, false, wire.entry())) found.add(new Fault(to, medium, "bad_input", wire, 0));
            else if (moved < 0) found.add(new Fault(to, medium, "blocked", wire, 0));
            else if (moved == 0 && !wire.filter().empty() && from.waiting(medium)
                    && from.profile().samples().stream().anyMatch(s -> s.medium() == medium)
                    && from.profile().samples().stream().noneMatch(s -> s.medium() == medium && (medium == Medium.ITEM
                    ? wire.filter().accepts(BuiltInRegistries.ITEM.get(s.id())) : s.id().equals(wire.filter().icon()))))
                found.add(new Fault(from, medium, "filter_miss", wire, 0));
        }
        var sorted = new ArrayList<>(found);
        sorted.sort(Comparator.comparingInt(fault -> fault.row.label().number()));
        list = List.copyOf(sorted);
        for (var fault : list) {
            byNode.computeIfAbsent(fault.row.pos(), key -> new ArrayList<>()).add(fault);
            if (fault.wire != null) byWire.putIfAbsent(fault.wire, fault);
        }
    }

    List<Fault> at(BlockPos pos) { return byNode.getOrDefault(pos, List.of()); }
    Fault on(GooWire wire) { return byWire.get(wire); }

    /** The fault of one hub connection, or null. */
    Fault on(BlockPos pos, Medium medium, int channel) {
        for (var fault : at(pos)) if (fault.wire == null && fault.medium == medium && fault.channel == channel) return fault;
        return null;
    }

    private static boolean supports(Row row, Medium medium, boolean out, Direction side) {
        int allowed = row.profile().allowed(medium, row.faces(), out);
        return side == null ? allowed != 0 : (allowed & 1 << side.ordinal()) != 0;
    }
}
