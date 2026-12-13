package com.jdte.client.journal;

import com.google.gson.JsonArray;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** Closed instruction set. Resource packs cannot supply commands, packets or arbitrary GUI inputs. */
record JournalLesson(List<Step> steps) {
    enum Action { WALL, BRUSH, DIM, SAVE, PAINT, CELL, LOAD, OPEN, INSTANT, LIMIT, CLOSE,
        GOO, FEED, ORE, ROCK, GROW, HARVEST }
    record Step(Action action, String caption) {}

    static JournalLesson parse(JsonArray rows, boolean chinese) {
        if (rows.isEmpty() || rows.size() > 64) throw new IllegalArgumentException("Lesson length");
        var steps = new ArrayList<Step>();
        Action panel = null;
        for (var row : rows) {
            var args = row.getAsJsonArray();
            var action = Action.valueOf(args.get(0).getAsString().toUpperCase(Locale.ROOT));
            switch (action) {
                case OPEN, BRUSH -> {
                    if (panel != null) throw new IllegalArgumentException("Nested panel");
                    panel = action;
                }
                case DIM, SAVE -> {
                    if (panel != Action.BRUSH) throw new IllegalArgumentException("Brush panel required");
                    if (action == Action.SAVE) panel = null;
                }
                case INSTANT, LIMIT, CLOSE -> {
                    if (panel != Action.OPEN) throw new IllegalArgumentException("Cell panel required");
                    if (action == Action.CLOSE) panel = null;
                }
                default -> {
                    if (panel != null) throw new IllegalArgumentException("Close panel before placing blocks");
                }
            }
            var caption = args.get(chinese ? 1 : 2).getAsString();
            if (caption.isBlank() || caption.length() > 120) throw new IllegalArgumentException("Caption");
            steps.add(new Step(action, caption));
        }
        return new JournalLesson(List.copyOf(steps));
    }
}
