package com.jdte.common.worldgen;

import java.util.List;

/** Stable, order-independent selections keep neighbouring pieces identical across generation and reload. */
public final class GelRuinsSelections {
    public record Sample(String id, int weight, int form) {}
    public static final List<Sample> MINERALS = List.of(
            new Sample("coal_ore", 200, 0), new Sample("copper_ore", 180, 0), new Sample("iron_ore", 250, 0),
            new Sample("gold_ore", 120, 0), new Sample("redstone_ore", 100, 0), new Sample("lapis_ore", 60, 0),
            new Sample("nether_quartz_ore", 50, 0), new Sample("diamond_ore", 20, 0),
            new Sample("emerald_ore", 15, 0), new Sample("ancient_debris", 5, 0));
    public static final List<Sample> BIOLOGICAL = List.of(
            new Sample("chicken", 250, 1), new Sample("cow", 250, 5), new Sample("pig", 200, 5),
            new Sample("sheep", 150, 5), new Sample("squid", 100, 2), new Sample("enderman", 30, 4),
            new Sample("blaze", 15, 4), new Sample("wither_skeleton", 5, 4));

    private GelRuinsSelections() {}

    public static long mix(long value) {
        value = (value ^ value >>> 30) * 0xbf58476d1ce4e5b9L;
        value = (value ^ value >>> 27) * 0x94d049bb133111ebL;
        return value ^ value >>> 31;
    }

    public static int roll(long seed, int salt, int bound) {
        return (int) Long.remainderUnsigned(mix(seed + salt * 0x9e3779b97f4a7c15L), bound);
    }

    public static Sample sample(List<Sample> samples, int roll) {
        for (var sample : samples) {
            if (roll < sample.weight()) return sample;
            roll -= sample.weight();
        }
        throw new IllegalArgumentException("Sample roll outside weight total");
    }

    public static String soil(int roll, int jdtTierRoll) {
        if (roll < 40) return "justdirethings:goosoil_tier" + (1 + jdtTierRoll % 2);
        if (roll < 70) return "jdte:rockmarrow_soil";
        if (roll < 88) return "jdte:embercalyx_soil";
        if (roll < 95) return "justdirethings:goosoil_tier" + (3 + jdtTierRoll % 2);
        return roll < 99 ? "jdte:starpendant_soil" : "jdte:dusktide_soil";
    }

    public static boolean hidden(long seed, int index) {
        int count = 3 + roll(seed, 50, 3);
        int[] candidates = {0, 1, 2, 3, 4};
        for (int i = 4; i > 0; i--) {
            int swap = roll(seed, 51 + i, i + 1);
            int previous = candidates[i];
            candidates[i] = candidates[swap];
            candidates[swap] = previous;
        }
        for (int i = 0; i < count; i++) if (candidates[i] == index) return true;
        return false;
    }
}
