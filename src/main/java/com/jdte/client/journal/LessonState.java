package com.jdte.client.journal;

import java.util.EnumSet;
import static com.jdte.client.journal.JournalLesson.Action;
import static com.jdte.client.journal.JournalLesson.Action.*;

/** Deterministic state of one isolated demonstration. No client or level required for replay tests. */
final class LessonState {
    private final EnumSet<Action> seen = EnumSet.noneOf(Action.class);
    Action panel;
    int light = 15;
    boolean instant, uncapped, cluster;

    boolean allows(Action action) {
        if (panel == BRUSH) return action == SAVE || action == DIM && light > 0 || action == BRIGHTEN && light < 15;
        if (panel == OPEN) return action == CLOSE || action == INSTANT || action == LIMIT;
        return switch (action) {
            case WALL -> !seen.contains(WALL) && !seen.contains(CELL) && !seen.contains(GOO);
            case BRUSH -> true;
            case PAINT -> seen.contains(WALL) && seen.contains(SAVE);
            case CELL, GOO -> !seen.contains(CELL) && !seen.contains(GOO) && !seen.contains(WALL);
            case LOAD -> seen.contains(CELL) && !seen.contains(LOAD);
            case OPEN -> seen.contains(CELL);
            case FEED -> seen.contains(GOO) && !seen.contains(FEED);
            case ORE -> seen.contains(GOO) && !seen.contains(ORE);
            case ROCK -> seen.contains(ORE) && seen.contains(FEED) && !seen.contains(ROCK);
            case GROW -> seen.contains(ROCK) && !cluster;
            case HARVEST -> cluster;
            default -> false;
        };
    }

    boolean accept(Action action) {
        if (!allows(action)) return false;
        seen.add(action);
        switch (action) {
            case BRUSH, OPEN -> panel = action;
            case CLOSE, SAVE -> panel = null;
            case INSTANT -> instant = !instant;
            case LIMIT -> uncapped = !uncapped;
            case DIM -> light--;
            case BRIGHTEN -> light++;
            case GROW -> cluster = true;
            case HARVEST -> cluster = false;
            default -> {}
        }
        return true;
    }
}
