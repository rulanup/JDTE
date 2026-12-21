package com.jdte.client.journal;

import java.util.*;
import java.util.regex.Pattern;
import net.minecraft.client.gui.Font;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;

final class JournalLayout {
    enum Kind { TEXT, HEADING, FIGURE, RECIPE, LINK, TABLE, NOTE, WARNING, STEP, CODE, FORMULA }
    record Row(Kind kind, int y, String text, String target, ItemStack stack) {}
    final Map<Row, JournalFormula.Box> formulas = new IdentityHashMap<>();
    final List<List<Row>> pages = new ArrayList<>();
    private final Font font;
    boolean illustrated;
    final Map<Kind, Integer> locations = new EnumMap<>(Kind.class);
    private int y;
    private static final Pattern MEDIA = Pattern.compile("<(ItemImage|BlockImage|ItemIcon|RecipeFor)\\s+[^>]*?id=\"([^\"]+)\"[^>]*>");
    private static final Pattern LINK = Pattern.compile("\\[([^]]+)]\\(([^)#]+)\\.md(?:#[^)]*)?\\)");
    private static final Pattern STRIP = Pattern.compile("\\*\\*|\u0060|__");

    static ItemStack item(String id) {
        var key = ResourceLocation.tryParse(id);
        return key == null ? ItemStack.EMPTY : BuiltInRegistries.ITEM.getOptional(key)
                .map(i -> i.getDefaultInstance()).orElse(ItemStack.EMPTY);
    }

    JournalLayout(Font font, JournalLibrary.Article article) {
        this.font = font;
        next();
        if (JournalLibrary.get().topics.containsKey(article.id())) {
            illustrated = true;
            add(Kind.FIGURE,article.title(),article.icon(),item(article.icon()),29);
            wrap(Kind.TEXT,article.body(),"");
            next();
            return;
        }
        var steps = JournalLibrary.get().steps.get(article.id());
        if (steps != null) {
            illustrated = true;
            for (var step : steps) add(Kind.STEP, step.text(), step.icon(), item(step.icon()), 58);
            next();
            next();
        }
        Kind mode = Kind.TEXT;
        var lines = article.body().lines().toList();
        for (int i = 0; i < lines.size(); i++) {
            String s = lines.get(i).strip();
            if (s.startsWith("~~~") || s.startsWith("```") || s.startsWith("$$")) {
                boolean dollars = s.startsWith("$$");
                String fence = s.substring(0, dollars ? 2 : 3);
                String language = dollars ? "latex" : s.substring(3).strip();
                String source;
                if (dollars && s.length() >= 4 && s.endsWith("$$")) source = s.substring(2, s.length()-2).strip();
                else {
                    int start = ++i;
                    while (i < lines.size() && !lines.get(i).strip().equals(fence)) i++;
                    source = String.join("\n", lines.subList(start, i));
                }
                boolean math = language.matches("(?i)math|tex|latex");
                add(math ? Kind.FORMULA : Kind.CODE, source, language, ItemStack.EMPTY, math ? 61 : 84);
                if (math) formulas.put(pages.getLast().getLast(), JournalFormula.layout(source, font::width));
                continue;
            }
            if (s.isBlank()) { y += 4; continue; }
            if (s.startsWith("# ") || s.equals("<ItemGrid>") || s.equals("</ItemGrid>")) continue;
            if (s.equals("<Tip>")) { mode = Kind.NOTE; continue; }
            if (s.equals("<Warning>")) { mode = Kind.WARNING; continue; }
            if (s.equals("</Tip>") || s.equals("</Warning>")) { mode = Kind.TEXT; continue; }
            var media = MEDIA.matcher(s);
            if (media.matches()) {
                String id = media.group(2);
                var stack = item(id);
                boolean recipe = media.group(1).equals("RecipeFor");
                add(recipe ? Kind.RECIPE : Kind.FIGURE, stack.isEmpty() ? id : stack.getHoverName().getString(),
                        id, stack, recipe ? 61 : 26);
                continue;
            }
            s = media.replaceAll(m -> java.util.regex.Matcher.quoteReplacement(item(m.group(2)).getHoverName().getString()));
            Kind kind = mode;
            if (s.startsWith("##")) { kind = Kind.HEADING; s = s.replaceFirst("^#+\\s*", ""); }
            if (s.startsWith("|")) {
                var table = new ArrayList<List<String>>();
                while (i < lines.size()) {
                    String tableLine = lines.get(i).strip();
                    if (!tableLine.startsWith("|")) break;
                    List<String> cells = tableCells(tableLine);
                    if (!cells.isEmpty() && !cells.stream().allMatch(cell -> cell.matches(":?-{3,}:?"))) table.add(cells);
                    i++;
                }
                i--;
                addTable(table);
                continue;
            }
            if (s.startsWith("> ")) { s = s.substring(2); kind = Kind.NOTE; }
            if (s.startsWith("- ")) s = "• " + s.substring(2);
            var matcher = LINK.matcher(s);
            List<String[]> links = new ArrayList<>();
            while (matcher.find()) links.add(new String[]{matcher.group(1), matcher.group(2)});
            s = STRIP.matcher(matcher.replaceAll("$1")).replaceAll("");
            if (kind == Kind.HEADING && y > 160) next();
            int linesNeeded = font.split(net.minecraft.network.chat.Component.literal(s), 182).size();
            if (linesNeeded <= 8 && y + linesNeeded * 13 > 229) next();
            wrap(kind, s, "");
            for (var link : links) wrap(Kind.LINK, "→ " + link[0], link[1]);
        }
    }

    private void next() { pages.add(new ArrayList<>()); y = 40; }

    record TableLine(int[] widths, List<List<String>> cells, float scale, int height, int index) {}
    final Map<Row, TableLine> tables = new IdentityHashMap<>();

    private static List<String> tableCells(String line) {
        String value = line.substring(1);
        if (value.endsWith("|")) value = value.substring(0, value.length() - 1);
        return Arrays.stream(value.split("\\|", -1)).map(String::strip)
                .map(cell -> STRIP.matcher(cell).replaceAll("")).toList();
    }

    private void addTable(List<List<String>> rows) {
        if (rows.isEmpty()) return;
        int columns = rows.stream().mapToInt(List::size).max().orElseThrow();
        // Keep the same column boundaries on continuation pages. Reserve enough room for numbers.
        float scale = columns <= 2 ? 1f : columns <= 4 ? .84f : .74f;
        int[] widths = new int[columns];
        int[] preferred = new int[columns];
        for (var row : rows) {
            for (int c = 0; c < row.size(); c++) {
                int width = (int) Math.ceil(font.width(row.get(c)) * scale) + 6;
                preferred[c] = Math.max(preferred[c], width);
            }
        }
        int remaining = 190;
        while (remaining > 0) {
            int before = remaining;
            for (int c = 0; c < columns && remaining > 0; c++) {
                if (widths[c] >= preferred[c]) continue;
                widths[c]++;
                remaining--;
            }
            if (before == remaining) break;
        }
        // Distribute spare space evenly on short numeric tables.
        for (int c = 0; c < columns; c++)
            widths[c] += remaining / columns + (c < remaining % columns ? 1 : 0);
        var lines = new ArrayList<TableLine>();
        int total = 0;
        for (var row : rows) {
            var cells = new ArrayList<List<String>>();
            int depth = 1;
            for (int c = 0; c < columns; c++) {
                var cell = new ArrayList<String>();
                String text = c < row.size() ? row.get(c) : "";
                int limit = Math.max(1, (int) ((widths[c] - 5) / scale));
                while (!text.isEmpty()) {
                    String part = font.plainSubstrByWidth(text, limit);
                    if (part.isEmpty()) part = text.substring(0, Character.charCount(text.codePointAt(0)));
                    if (part.length() < text.length()) {
                        int space = part.lastIndexOf(' ');
                        if (space > 0 && (space >= part.length()/2 || Character.isDigit(text.charAt(space + 1))))
                            part = part.substring(0, space);
                    }
                    cell.add(part);
                    text = text.substring(part.length()).stripLeading();
                }
                cells.add(cell);
                depth = Math.max(depth, cell.size());
            }
            int height = (int) Math.ceil(11 * depth * scale) + 5;
            lines.add(new TableLine(widths,cells,scale,height,lines.size()));
            total += height;
        }
        var header = lines.getFirst();
        int firstPair = header.height + (lines.size() > 1 ? lines.get(1).height : 0);
        if (y + (total <= 189 ? total : firstPair) > 229 && y > 40) next();
        for (var line : lines) {
            if (line.index > 0 && y + line.height > 229) {
                next();
                tableLine(header);
            }
            tableLine(line);
        }
    }

    private void tableLine(TableLine line) {
        add(Kind.TABLE, "", "", ItemStack.EMPTY, line.height);
        tables.put(pages.getLast().getLast(), line);
    }

    private void wrap(Kind kind, String s, String target) {
        int width = kind == Kind.TEXT ? 190 : 182;
        while (!s.isEmpty()) {
            String line = font.plainSubstrByWidth(s, width);
            if (line.isEmpty()) line = s.substring(0, Character.charCount(s.codePointAt(0)));
            if (line.length() < s.length() && line.lastIndexOf(' ') > line.length()/2
                    && Character.isLetter(s.charAt(line.length())) && s.charAt(line.length()) < 128)
                line = line.substring(0, line.lastIndexOf(' '));
            add(kind, line, target, ItemStack.EMPTY, kind == Kind.HEADING ? 17 : 13);
            s = s.substring(line.length()).stripLeading();
        }
    }

    private void add(Kind kind, String text, String target, ItemStack stack, int height) {
        if (y + height + (kind == Kind.HEADING ? 17 : 0) > 229) next();
        locations.putIfAbsent(kind, pages.size()-1);
        pages.getLast().add(new Row(kind, y, text, target, stack));
        y += height;
    }
}
