package com.jdte.common.region;

import java.util.Comparator;
import java.util.stream.IntStream;

public final class TerrainInfectionHelper {
    private TerrainInfectionHelper() {}
    private static final int[] COLUMNS = IntStream.range(0, 256).boxed().sorted(
            Comparator.<Integer>comparingInt(i -> {
                int x = 2 * (i & 15) - 15, z = 2 * (i >> 4) - 15;
                return x*x + z*z;
            }).thenComparingDouble(i -> Math.atan2(2 * (i >> 4) - 15, 2 * (i & 15) - 15)))
            .mapToInt(Integer::intValue).toArray();

    public static int column(int index) { return COLUMNS[index]; }
}
