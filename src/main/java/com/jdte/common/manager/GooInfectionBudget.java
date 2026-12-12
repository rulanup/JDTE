package com.jdte.common.manager;

import java.util.WeakHashMap;
import net.minecraft.server.level.ServerLevel;

/** Server-thread budgets for scheduled infection pulses; idle worlds do no work. */
public enum GooInfectionBudget {
    TERRAIN(8), LIFE(16);

    private final int limit;
    private final WeakHashMap<ServerLevel, Counter> counters = new WeakHashMap<>();

    GooInfectionBudget(int limit) { this.limit = limit; }

    public boolean admit(ServerLevel level) {
        var counter = counters.computeIfAbsent(level, ignored -> new Counter());
        long time = level.getGameTime();
        if (time != counter.tick) {
            counter.tick = time;
            counter.used = 0;
        }
        if (counter.used >= limit) return false;
        counter.used++;
        return true;
    }

    private static final class Counter {
        long tick;
        int used;
    }
}
