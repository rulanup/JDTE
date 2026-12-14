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
            int linesNeeded = font.split(net.minecraft.network.chat.Component.literal(s), 182).size();
            if (linesNeeded <= 8 && y + linesNeeded * 13 > 229) next();
            wrap(kind, s, "");
            for (var link : links) wrap(Kind.LINK, "→ " + link[0], link[1]);
        }
    }

    private void next() { pages.add(new ArrayList<>()); y = 40; }

    private static List<String> tableCells(String line) {
        String value = line.substring(1, line.endsWith("|") ? line.length() - 1 : line.length());
        return Arrays.stream(value.split("\\|", -1)).map(String::strip).toList();
    }

    private void addTable(List<List<String>> rows) {
        if (rows.isEmpty()) return;
        int columns = rows.stream().mapToInt(List::size).max().orElse(0);
        if (columns == 0) return;
        int[] widths = new int[columns];
        for (List<String> row : rows) {
            for (int col = 0; col < columns; col++) {
                String value = col < row.size() ? row.get(col) : "";
                widths[col] = Math.max(widths[col], Math.min(94, font.width(value) + 8));
            }
        }
        int total = Arrays.stream(widths).sum();
        while (total > 190) {
            int widest = 0;
            for (int col = 1; col < columns; col++) if (widths[col] > widths[widest]) widest = col;
            if (widths[widest] <= 30) break;
            widths[widest]--;
            total--;
        }
        String columnWidths = Arrays.toString(widths);
        for (int rowIndex = 0; rowIndex < rows.size(); rowIndex++) {
            if (y + 19 > 229) next();
            List<String> cells = rows.get(rowIndex);
            String packed = String.join("\u001f", java.util.stream.IntStream.range(0, columns)
                    .mapToObj(col -> col < cells.size() ? cells.get(col) : "").toList());
            add(Kind.TABLE, packed, (rowIndex == 0 ? "H" : "R") + columnWidths, ItemStack.EMPTY, 19);
        }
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
