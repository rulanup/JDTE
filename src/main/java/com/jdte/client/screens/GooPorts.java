package com.jdte.client.screens;

import com.jdte.common.blockentities.GooControllerBE.Row;
import com.jdte.common.blockentities.GooFilter;
import com.jdte.common.blockentities.GooProfile.Material;
import com.jdte.common.blockentities.GooRoute.Medium;
import com.jdte.common.blockentities.GooWire;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.resources.ResourceLocation;

/**
 * One port per material instead of one per machine. Outputs come from what the machine can currently
 * yield, inputs from the filters of incoming links, so no mod-specific slot knowledge is needed.
 */
final class GooPorts {
    static final int TOP = 22, PITCH = 16, LIMIT = 7;
    static final ResourceLocation ENERGY = ResourceLocation.fromNamespaceAndPath("jdte", "energy");
    static final GooPorts EMPTY = new GooPorts(List.of(), List.of());
    final List<Material> inputs, outputs;

    private GooPorts(List<Material> inputs, List<Material> outputs) {
        this.inputs = inputs;
        this.outputs = outputs;
    }

    GooPorts(Row row, List<GooWire> outgoing, List<GooWire> incoming) {
        var out = new ArrayList<Material>();
        for (var sample : row.profile().samples()) add(out, sample);
        if (row.profile().allowed(Medium.ENERGY, row.faces(), true) != 0) add(out, new Material(Medium.ENERGY, ENERGY, 63));
        // Keep a port for every filtered link, so a wire stays attached while the machine is empty.
        for (var wire : outgoing) add(out, material(wire));
        var in = new ArrayList<Material>();
        for (var wire : incoming) add(in, material(wire));
        inputs = List.copyOf(in);
        outputs = List.copyOf(out);
    }

    /** The single material a link carries, or null when it is unfiltered or uses a compound filter. */
    static Material material(GooWire wire) {
        if (wire.medium() == Medium.ENERGY) return new Material(Medium.ENERGY, ENERGY, 0);
        var filter = wire.filter();
        if (filter.deny() || filter.rules().size() != 1) return null;
        var rule = filter.rules().getFirst();
        return rule.kind() == GooFilter.Kind.ITEM || rule.kind() == GooFilter.Kind.RESOURCE
                ? new Material(wire.medium(), rule.sample(), 0) : null;
    }

    private static void add(List<Material> list, Material material) {
        if (material != null && list.size() < LIMIT && index(list, material) < 0) list.add(material);
    }

    private static int index(List<Material> list, Material material) {
        if (material != null) for (int i = 0; i < list.size(); i++) {
            var other = list.get(i);
            if (other.medium() == material.medium() && other.id().equals(material.id())) return i;
        }
        return -1;
    }

    /** Row of the matching port, or -1 for the shared port in the node body. Inputs are listed above outputs. */
    int input(Material material) { return index(inputs, material); }
    int output(Material material) {
        int i = index(outputs, material);
        return i < 0 ? -1 : inputs.size() + i;
    }
    int rows() { return inputs.size() + outputs.size(); }
    Material at(int row) { return row < inputs.size() ? inputs.get(row) : outputs.get(row - inputs.size()); }
    /** Distance from the node origin to its lower edge. */
    int low() { return rows() == 0 ? 23 : TOP + rows() * PITCH + 2; }
    static int dy(int row) { return row < 0 ? 10 : TOP + 7 + row * PITCH; }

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
