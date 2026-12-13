package com.jdte.client;

import com.jdte.common.blockentities.GooControllerBE.Row;
import com.jdte.common.blockentities.GooRoute;
import com.jdte.common.blockentities.GooRoute.Medium;
import java.util.Collection;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.resources.ResourceLocation;

/** Index wildcard ports and ingredient filters once per menu snapshot. */
public final class GooTopology {
    private final Medium medium;
    private final Ports inputs = new Ports();
    private final Ports outputs = new Ports();

    public GooTopology(Collection<Row> rows, Medium medium) {
        this.medium = medium;
        for (var row : rows) {
            var route = row.route();
            if (!route.logistics()) continue;
            var in = route.input(medium);
            var out = route.output(medium);
            if (in.channel() > 0 && in.supported(medium.faces(row.faces()))) {
                if (medium == Medium.ITEM && !route.stock().ingredients().isEmpty()) {
                    inputs.total[in.channel()]++;
                    for (var id : route.stock().ingredients().keySet()) inputs.count(in.channel(), id);
                } else inputs.add(in);
            }
            if (out.channel() > 0 && out.supported(medium.faces(row.faces()))) outputs.add(out);
        }
    }

    private record Key(int channel, ResourceLocation filter) {}
    private static final class Ports {
        final int[] total = new int[GooRoute.CHANNELS + 1];
        final Map<Key, Integer> counts = new HashMap<>();

        void add(GooRoute.Port port) {
            total[port.channel()]++;
            count(port.channel(), port.filter());
        }

        void count(int channel, ResourceLocation id) { counts.merge(new Key(channel, id), 1, Integer::sum); }

        int matches(int channel, ResourceLocation id) {
            if (id == null) return total[channel];
            return counts.getOrDefault(new Key(channel, null), 0) + counts.getOrDefault(new Key(channel, id), 0);
        }
    }

    public static boolean connects(Row source, Row target, Medium type) {
        var out = source.route().output(type);
        var in = target.route().input(type);
        if (!source.route().logistics() || !target.route().logistics() || out.channel() == 0 || out.channel() != in.channel()
                || !out.supported(type.faces(source.faces())) || !in.supported(type.faces(target.faces()))) return false;
        if (out.filter() == null) return true;
        var recipe = target.route().stock().ingredients();
        if (!recipe.isEmpty()) return recipe.containsKey(out.filter());
        return in.filter() == null || out.filter().equals(in.filter());
    }

    public boolean missingSource(Row row) {
        var in = row.route().input(medium);
        if (in.channel() == 0) return false;
        var recipe = row.route().stock().ingredients();
        int self = connects(row, row, medium) ? 1 : 0;
        if (medium != Medium.ITEM || recipe.isEmpty()) return outputs.matches(in.channel(), in.filter()) <= self;
        var filter = row.route().output().filter();
        for (var id : recipe.keySet()) {
            if (outputs.matches(in.channel(), id) <= (filter == null || filter.equals(id) ? self : 0)) return true;
        }
        return false;
    }

    public boolean missingTarget(Row row) {
        var out = row.route().output(medium);
        return out.channel() > 0 && inputs.matches(out.channel(), out.filter()) <= (connects(row, row, medium) ? 1 : 0);
    }
}
