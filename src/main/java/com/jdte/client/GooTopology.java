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
            var rules = port.rules();
            if (rules.empty() || !rules.exactOnly()) count(port.channel(), null);
            else for (var rule : rules.rules()) count(port.channel(), rule.sample());
        }

        void count(int channel, ResourceLocation id) { counts.merge(new Key(channel, id), 1, Integer::sum); }

        boolean missing(GooRoute.Port port, int self) {
            if (port.rules().empty() || !port.rules().exactOnly()) return total[port.channel()] <= self;
            for (var rule : port.rules().rules()) if (matches(port.channel(), rule.sample()) > self) return false;
            return true;
        }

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
        var recipe = target.route().stock().ingredients();
        if (type == Medium.ITEM && !recipe.isEmpty()) {
            return recipe.keySet().stream().anyMatch(id -> out.rules().accepts(net.minecraft.core.registries.BuiltInRegistries.ITEM.get(id)));
        }
        if (!out.rules().empty() && out.rules().exactOnly()) {
            return out.rules().rules().stream().anyMatch(r -> in.rules().accepts(net.minecraft.core.registries.BuiltInRegistries.ITEM.get(r.sample())));
        }
        if (!in.rules().empty() && in.rules().exactOnly()) {
            return in.rules().rules().stream().anyMatch(r -> out.rules().accepts(net.minecraft.core.registries.BuiltInRegistries.ITEM.get(r.sample())));
        }
        return true;
    }

    public boolean missingSource(Row row) {
        var in = row.route().input(medium);
        if (in.channel() == 0) return false;
        var recipe = row.route().stock().ingredients();
        int self = connects(row, row, medium) ? 1 : 0;
        if (medium != Medium.ITEM || recipe.isEmpty()) return outputs.missing(in, self);
        var filter = row.route().output().rules();
        for (var id : recipe.keySet()) {
            if (outputs.matches(in.channel(), id) <= (filter.accepts(net.minecraft.core.registries.BuiltInRegistries.ITEM.get(id)) ? self : 0)) return true;
        }
        return false;
    }

    public boolean missingTarget(Row row) {
        var out = row.route().output(medium);
        return out.channel() > 0 && inputs.missing(out, connects(row, row, medium) ? 1 : 0);
    }
}
