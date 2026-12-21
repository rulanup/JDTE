package com.jdte.client.journal;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.ToIntFunction;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;

/** Small, bounded TeX math subset. Unknown commands stay visible verbatim. */
final class JournalFormula {
    private static final Map<String, String> SYMBOLS = Map.ofEntries(
            Map.entry("times", "×"), Map.entry("div", "÷"), Map.entry("cdot", "·"),
            Map.entry("le", "≤"), Map.entry("ge", "≥"), Map.entry("leq", "≤"), Map.entry("geq", "≥"),
            Map.entry("neq", "≠"), Map.entry("approx", "≈"), Map.entry("pm", "±"),
            Map.entry("rightarrow", "→"), Map.entry("to", "→"), Map.entry("infty", "∞"),
            Map.entry("sum", "∑"), Map.entry("pi", "π"), Map.entry("alpha", "α"),
            Map.entry("beta", "β"), Map.entry("Delta", "Δ"), Map.entry("theta", "θ"));
    record Part(float x, float y, float scale, String text, float bar) {}
    record Box(float width, float top, float bottom, List<Part> parts) {
        void draw(GuiGraphics g, Font font, int cx, int cy) {
            float scale = Math.min(1.2f, Math.min(178f / Math.max(1, width), 34f / (bottom - top)));
            var pose = g.pose();
            pose.pushPose();
            pose.translate(cx - width * scale / 2, cy - (bottom + top) * scale / 2, 0);
            pose.scale(scale, scale, 1);
            for (var p : parts) {
                pose.pushPose();
                pose.translate(p.x, p.y, 0);
                pose.scale(p.scale, p.scale, 1);
                if (p.bar > 0) g.fill(0, 0, Math.round(p.bar), 1, 0xff21625c);
                else g.drawString(font, p.text, 0, 0, 0xff174451, false);
                pose.popPose();
            }
            pose.popPose();
        }
    }

    private final String source;
    private final ToIntFunction<String> measure;
    private int cursor;

    private JournalFormula(String source, ToIntFunction<String> measure) {
        this.source = source;
        this.measure = measure;
    }

    static Box layout(String source, ToIntFunction<String> measure) {
        var parser = new JournalFormula(source, measure);
        if (source.length() > 1024) return parser.literal(source);
        try {
            return parser.sequence(0);
        } catch (IllegalArgumentException malformed) {
            return parser.literal(source);
        }
    }

    private Box literal(String s) {
        return new Box(measure.applyAsInt(s), -4, 5, List.of(new Part(0, -4, 1, s, 0)));
    }

    private static void append(List<Part> parts, Box box, float x, float y, float scale) {
        for (var p : box.parts) parts.add(new Part(x + p.x * scale, y + p.y * scale, p.scale * scale, p.text, p.bar));
    }

    private Box sequence(int depth) {
        float w = 0, top = -4, bottom = 5;
        var parts = new ArrayList<Part>();
        while (cursor < source.length()) {
            char c = source.charAt(cursor);
            if (c == '}') {
                if (depth == 0) throw new IllegalArgumentException();
                cursor++;
                return new Box(w, top, bottom, parts);
            }
            boolean script = c == '^' || c == '_';
            if (script) cursor++;
            var box = atom(depth);
            float y = !script ? 0 : c == '^' ? -5 : 4;
            float scale = script ? .75f : 1;
            append(parts, box, w, y, scale);
            w += box.width * scale;
            top = Math.min(top, y + box.top * scale);
            bottom = Math.max(bottom, y + box.bottom * scale);
        }
        if (depth != 0) throw new IllegalArgumentException();
        return new Box(w, top, bottom, parts);
    }

    private Box atom(int depth) {
        if (cursor >= source.length() || depth > 12) throw new IllegalArgumentException();
        char c = source.charAt(cursor++);
        if (c == '{') return sequence(depth + 1);
        if (c != '\\') return literal(String.valueOf(c));
        int start = cursor;
        while (cursor < source.length() && Character.isLetter(source.charAt(cursor))) cursor++;
        String cmd = source.substring(start, cursor);
        if (cmd.equals("text") || cmd.equals("mathrm")) return atom(depth + 1);
        var parts = new ArrayList<Part>();
        if (cmd.equals("frac")) {
            Box a = atom(depth + 1), b = atom(depth + 1);
            float w = Math.max(a.width, b.width) + 4;
            append(parts, a, (w - a.width) / 2, -2 - a.bottom, 1);
            append(parts, b, (w - b.width) / 2, 2 - b.top, 1);
            parts.add(new Part(0, 0, 1, "", w));
            return new Box(w, a.top - a.bottom - 2, b.bottom - b.top + 2, parts);
        }
        if (cmd.equals("sqrt")) {
            var arg = atom(depth + 1);
            var root = literal("√");
            append(parts, root, 0, arg.bottom - 5, 1);
            append(parts, arg, root.width, 0, 1);
            parts.add(new Part(root.width, arg.top - 2, 1, "", arg.width));
            return new Box(root.width + arg.width, arg.top - 2, arg.bottom, parts);
        }
        return literal(SYMBOLS.getOrDefault(cmd, "\\" + cmd));
    }
}
