package com.jdte.client.journal;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonParser;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** Closed instruction set shared by the recorder, preview and interactive lessons. */
record JournalLesson(List<Step> steps, String signature) {
    JournalLesson(List<Step> steps) {
        this(List.copyOf(steps), steps.stream().map(step -> step.action.id())
                .collect(java.util.stream.Collectors.joining(",")));
    }

    static final int LIMIT = 64;
    enum Action {
        WALL, BRUSH, DIM, BRIGHTEN, SAVE, PAINT, CELL, LOAD, OPEN, INSTANT, LIMIT, CLOSE,
        GOO, FEED, ORE, ROCK, GROW, HARVEST;

        String id() { return name().toLowerCase(Locale.ROOT); }
    }

    record Step(Action action, String zh, String en, int ticks, int yaw, boolean chinese) {
        String caption() { return chinese ? zh : en; }
        JsonArray json() {
            var row = new JsonArray();
            row.add(action.id());
            row.add(zh);
            row.add(en);
            if (ticks != 52 || yaw != 150) row.add(ticks);
            if (yaw != 150) row.add(yaw);
            return row;
        }
    }

    static JsonArray export(List<Step> steps) {
        var rows = new JsonArray();
        steps.forEach(s -> rows.add(s.json()));
        return rows;
    }

    static JournalLesson read(String value, boolean chinese) {
        if (value.length() > 131072) throw new IllegalArgumentException("Size");
        return parse(JsonParser.parseString(value).getAsJsonArray(), chinese);
    }

    private static String string(JsonElement value) {
        if (!value.isJsonPrimitive() || !value.getAsJsonPrimitive().isString()) throw new IllegalArgumentException();
        return value.getAsString();
    }

    private static int number(JsonElement value) {
        if (!value.isJsonPrimitive() || !value.getAsJsonPrimitive().isNumber()) throw new IllegalArgumentException();
        try { return value.getAsBigDecimal().intValueExact(); }
        catch (ArithmeticException ex) { throw new IllegalArgumentException("Expected integer", ex); }
    }

    static JournalLesson parse(JsonArray rows, boolean chinese) {
        if (rows.isEmpty() || rows.size() > LIMIT) throw new IllegalArgumentException("Lesson length");
        var steps = new ArrayList<Step>();
        for (var row : rows) {
            var args = row.getAsJsonArray();
            if (args.size() < 3 || args.size() > 5) throw new IllegalArgumentException("Step fields");
            steps.add(new Step(Action.valueOf(string(args.get(0)).toUpperCase(Locale.ROOT)),
                    string(args.get(1)), string(args.get(2)), args.size() > 3 ? number(args.get(3)) : 52,
                    args.size() > 4 ? number(args.get(4)) : 150, chinese));
        }
        int invalid = invalidStep(steps);
        if (invalid >= 0) throw new IllegalArgumentException("Invalid step " + (invalid+1));
        return new JournalLesson(List.copyOf(steps));
    }

    static int invalidStep(List<Step> steps) {
        if (steps.isEmpty() || steps.size() > LIMIT) return 0;
        var state = new LessonState();
        for (int i = 0; i < steps.size(); i++) {
            var s = steps.get(i);
            if (s.zh.isBlank() || s.en.isBlank() || s.zh.length() > 120 || s.en.length() > 120
                    || s.ticks < 30 || s.ticks > 400 || s.yaw < 0 || s.yaw >= 360
                    || !state.accept(s.action)) return i;
        }
        return state.panel == null ? -1 : steps.size()-1;
    }
}
