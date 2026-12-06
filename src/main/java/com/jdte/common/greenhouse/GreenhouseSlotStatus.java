package com.jdte.common.greenhouse;

/**
 * Per-planting-slot status shown by the greenhouse screens. One container data value per slot packs the
 * state and the growth progress (0..1000), which fits the 16 bit container data channel.
 */
public final class GreenhouseSlotStatus {
    public static final int EMPTY = 0;
    public static final int GROWING = 1;
    public static final int NO_FLUID = 2;
    public static final int OUTPUT_FULL = 3;
    public static final int IDLE = 4;
    public static final int NO_ENERGY = 5;

    public static final int MAX_PROGRESS = 1000;
    private static final int STATE_SHIFT = 12;
    private static final int PROGRESS_MASK = (1 << STATE_SHIFT) - 1;

    private GreenhouseSlotStatus() {
    }

    public static int encode(int state, long work, long workPerHarvest) {
        int progress = (int) Math.clamp(work * MAX_PROGRESS / Math.max(1L, workPerHarvest), 0, MAX_PROGRESS);
        return state << STATE_SHIFT | progress;
    }

    public static int state(int encoded) {
        return encoded >> STATE_SHIFT & 0x7;
    }

    public static int progress(int encoded) {
        return Math.min(MAX_PROGRESS, encoded & PROGRESS_MASK);
    }

    public static boolean isRipe(int encoded) {
        return state(encoded) == GROWING && progress(encoded) >= MAX_PROGRESS;
    }
}
