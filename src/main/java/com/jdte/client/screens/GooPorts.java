package com.jdte.client.screens;

import com.jdte.common.blockentities.GooControllerBE.Row;
import com.jdte.common.blockentities.GooFilter;
import com.jdte.common.blockentities.GooProfile.Material;
import com.jdte.common.blockentities.GooRoute.Medium;
import com.jdte.common.blockentities.GooWire;
import java.util.ArrayList;
import java.util.List;

/**
 * The connectors of one node. Every medium the block exposes has a general port, every material it can
 * yield or is sent has a port of its own. Ports come from capabilities, samples and link filters only,
 * so no mod-specific slot knowledge is needed.
 */
final class GooPorts {
    static final int TOP = 2, PITCH = 14, MATERIALS = 6;
    enum Kind { MEDIUM, INPUT, OUTPUT }
    /** {@code in} and {@code out} say which sides of the row carry a connector. */
    record Port(Kind kind, Medium medium, Material material, boolean in, boolean out) {}
    static final GooPorts EMPTY = new GooPorts();
    final List<Port> rows;

    private GooPorts() { rows = List.of(); }

    GooPorts(Row row, List<GooWire> outgoing, List<GooWire> incoming) {
        var list = new ArrayList<Port>();
        for (var medium : Medium.values()) {
            if (medium.faces(row.faces()) == 0) continue;
            list.add(new Port(Kind.MEDIUM, medium, null, row.profile().allowed(medium, row.faces(), false) != 0,
                    row.profile().allowed(medium, row.faces(), true) != 0));
        }
        var in = new ArrayList<Material>();
        for (var wire : incoming) add(in, material(wire));
        var out = new ArrayList<Material>();
        for (var sample : row.profile().samples()) add(out, new Material(sample.medium(), sample.id(), sample.sides()));
        // Keep a port for every filtered link, so a wire stays attached while the machine is empty.
        for (var wire : outgoing) add(out, material(wire));
        for (var material : in) list.add(new Port(Kind.INPUT, material.medium(), material, true, false));
        for (var material : out) list.add(new Port(Kind.OUTPUT, material.medium(), material, false, true));
        rows = List.copyOf(list);
    }

    /** The single material a link carries, or null when it is unfiltered, compound or plain energy. */
    static Material material(GooWire wire) {
        var filter = wire.filter();
        if (wire.medium() == Medium.ENERGY || filter.deny() || filter.rules().size() != 1) return null;
        var rule = filter.rules().getFirst();
        return rule.kind() == GooFilter.Kind.ITEM || rule.kind() == GooFilter.Kind.RESOURCE
                ? new Material(wire.medium(), rule.sample(), 0) : null;
    }

    private static void add(List<Material> list, Material material) {
        if (material == null || list.size() >= MATERIALS) return;
        for (var other : list) if (other.medium() == material.medium() && other.id().equals(material.id())) return;
        list.add(material);
    }

    private int find(Kind kind, Medium medium, Material material) {
        for (int i = 0; i < rows.size(); i++) {
            var port = rows.get(i);
            if (port.kind == kind && port.medium == medium
                    && (material == null || port.material.id().equals(material.id()))) return i;
        }
        return -1;
    }

    /** Row of the general port of a medium, or -1 when the block does not expose it. */
    int medium(Medium medium) { return find(Kind.MEDIUM, medium, null); }

    /** Where a link leaves this node: the port of its material, else the general port of its medium. */
    int exit(GooWire wire) {
        var material = material(wire);
        int row = material == null ? -1 : find(Kind.OUTPUT, wire.medium(), material);
        return row < 0 ? medium(wire.medium()) : row;
    }

    int entry(GooWire wire) {
        var material = material(wire);
        int row = material == null ? -1 : find(Kind.INPUT, wire.medium(), material);
        return row < 0 ? medium(wire.medium()) : row;
    }

    /** Distance from the node origin to its lower edge. */
    int low() { return TOP + rows.size() * PITCH + 2; }
    /** A link without a port meets the node at its title. */
    static int dy(int row) { return row < 0 ? -11 : TOP + PITCH / 2 + row * PITCH; }
    static int row(int dy) { return dy < TOP ? -1 : (dy - TOP) / PITCH; }

    /** Saturation-weighted mean of a texture, so a coloured ore speck outweighs the grey stone around it. */
    static int average(int width, int height, java.util.function.IntBinaryOperator abgr) {
        long reds = 0, greens = 0, blues = 0, total = 0;
        for (int y = 0; y < height; y += Math.max(1, height / 16)) for (int x = 0; x < width; x += Math.max(1, width / 16)) {
            int pixel = abgr.applyAsInt(x, y);
            if (pixel >>> 24 < 128) continue;
            int red = pixel & 255, green = pixel >>> 8 & 255, blue = pixel >>> 16 & 255;
            int bright = Math.max(red, Math.max(green, blue));
            int weight = Math.max(1, bright - Math.min(red, Math.min(green, blue)) - 18) * Math.max(1, bright);
            reds += (long) red * weight;
            greens += (long) green * weight;
            blues += (long) blue * weight;
            total += weight;
        }
        return total == 0 ? 0xffffff : (int) (reds / total) << 16 | (int) (greens / total) << 8 | (int) (blues / total);
    }

    /** Opaque and bright enough to read as a thin line on the dark canvas, keeping the hue. */
    static int legible(int rgb) {
        int red = rgb >> 16 & 255, green = rgb >> 8 & 255, blue = rgb & 255;
        int bright = Math.max(red, Math.max(green, blue));
        if (bright < 48) return 0xffa9b2b4;
        if (bright < 190) {
            red = red * 190 / bright;
            green = green * 190 / bright;
            blue = blue * 190 / bright;
        }
        return 0xff000000 | red << 16 | green << 8 | blue;
    }
}
