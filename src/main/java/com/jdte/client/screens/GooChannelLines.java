package com.jdte.client.screens;

import com.jdte.common.blockentities.GooControllerBE.Row;
import com.jdte.common.blockentities.GooRoute.Medium;
import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;

/** Group ports by channel instead of building a quadratic graph for shared buses. */
final class GooChannelLines {
    final List<Line> lines = new ArrayList<>();

    static final class Line {
        final Medium medium;
        final int channel;
        final List<Row> senders = new ArrayList<>();
        final List<Row> receivers = new ArrayList<>();

        Line(Medium medium, int channel) {
            this.medium = medium;
            this.channel = channel;
        }
    }

    GooChannelLines(Collection<Row> rows) {
        for (var type : Medium.values()) {
            var channels = new LinkedHashMap<Integer, Line>();
            for (var row : rows) {
                var route = row.route();
                if (!route.logistics()) continue;
                int in = route.input(type).channel();
                int out = route.output(type).channel();
                if (in > 0) channels.computeIfAbsent(in, id -> new Line(type, id)).receivers.add(row);
                if (out > 0) channels.computeIfAbsent(out, id -> new Line(type, id)).senders.add(row);
            }
            lines.addAll(channels.values());
        }
    }
}
