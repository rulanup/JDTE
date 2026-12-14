package com.jdte.client.journal;

import com.google.gson.JsonParser;
import com.jdte.JDTE;
import com.mojang.logging.LogUtils;
import java.io.IOException;
import java.util.*;
import java.util.regex.Pattern;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;

final class JournalLibrary {
    record Article(String id, String title, String icon, int chapter, List<String> items, String body, String keywords) {}
    final Map<JournalLesson.Action, JournalLesson.Step> samples = new EnumMap<>(JournalLesson.Action.class);
    final Map<String, JournalLesson> lessons = new HashMap<>();

    record Step(String icon, String text) {}
    final Map<String, List<Step>> steps = new HashMap<>();
    final Map<String, Article> articles = new LinkedHashMap<>();
    private final Map<String, String> aliases = new HashMap<>();
    final Map<String, String> topics = new HashMap<>();
    final Map<String, String> byItem = new HashMap<>();
    final List<List<Article>> chapters = new ArrayList<>();
    private static JournalLibrary cached;
    private static String language;
    private static final Pattern ITEM = Pattern.compile("id=\"([a-z0-9_.:/-]+)\"");

    static void invalidate() { cached = null; }

    static JournalLibrary get() {
        var mc = Minecraft.getInstance();
        if (cached == null || !mc.options.languageCode.equals(language)) {
            language = mc.options.languageCode;
            cached = new JournalLibrary(mc.getResourceManager(), language.startsWith("zh"));
        }
        return cached;
    }

    private static String read(ResourceManager resources, ResourceLocation id) throws IOException {
        try (var reader = resources.openAsReader(id)) {
            return String.join("\n", reader.lines().toList());
        }
    }

    private JournalLibrary(ResourceManager resources, boolean chinese) {
        for (int i = 0; i < 9; i++) chapters.add(new ArrayList<>());
        try {
            try {
                var all = JsonParser.parseString(read(resources, JDTE.id("journal/steps.json"))).getAsJsonObject();
                for (var entry : all.entrySet()) {
                    var card = entry.getValue().getAsJsonObject();
                    var icons = card.getAsJsonArray("icons");
                    var labels = card.getAsJsonArray(chinese ? "zh" : "en");
                    var list = new ArrayList<Step>();
                    for (int i = 0; i < 3; i++) list.add(new Step(icons.get(i).getAsString(), labels.get(i).getAsString()));
                    steps.put(entry.getKey(), list);
                }
            } catch (IOException | RuntimeException ex) {
                LogUtils.getLogger().warn("Incomplete journal quick starts", ex);
            }
            try {
                var scripts = JsonParser.parseString(read(resources, JDTE.id("journal/lessons.json"))).getAsJsonObject();
                for (var script : scripts.entrySet()) {
                    try {
                        var lesson = JournalLesson.parse(script.getValue().getAsJsonArray(), chinese);
                        lessons.put(script.getKey(), lesson);
                        for (var step : lesson.steps()) samples.putIfAbsent(step.action(), step);
                    } catch (RuntimeException ex) {
                        LogUtils.getLogger().warn("Skipping lesson {}", script.getKey(), ex);
                    }
                }
            } catch (IOException | RuntimeException ex) {
                LogUtils.getLogger().warn("Cannot read journal lessons", ex);
            }
            var pinyin = JsonParser.parseString(read(resources, JDTE.id("journal/pinyin.json"))).getAsJsonObject();
            pinyin.entrySet().forEach(e -> aliases.put(e.getKey(), e.getValue().getAsString()));
            var sections = JsonParser.parseString(read(resources, JDTE.id("journal/chapters.json"))).getAsJsonArray();
            for (int i = 0; i < Math.min(9, sections.size()); i++) {
                for (var element : sections.get(i).getAsJsonArray()) {
                    String id = element.getAsString();
                    try {
                        String zh = read(resources, JDTE.id("journal/" + id + ".md"));
                        var english = JDTE.id("journal/_en_us/" + id + ".md");
                        String en = resources.getResource(english).isPresent() ? read(resources, english) : zh;
                        var article = parse(id, i, chinese ? zh : en, chinese ? en : zh);
                        articles.put(id, article);
                        chapters.get(i).add(article);
                        for (var item : article.items) byItem.put(item, id);
                        var matcher = ITEM.matcher(article.body);
                        while (matcher.find()) byItem.putIfAbsent(matcher.group(1), id);
                    } catch (IOException | RuntimeException ex) {
                        LogUtils.getLogger().warn("Skipping journal article {}", id, ex);
                    }
                }
            }
        } catch (IOException | RuntimeException ex) {
            LogUtils.getLogger().warn("Cannot load journal chapters", ex);
        }
        try {
            var entries = JsonParser.parseString(read(resources, JDTE.id("journal/items.json"))).getAsJsonObject();
            for (var row : entries.entrySet()) {
                try {
                    String name = row.getKey();
                    var data = row.getValue().getAsJsonObject();
                    var topic = Objects.requireNonNull(articles.get(data.get("topic").getAsString()));
                    String icon = JDTE.id(name).toString();
                    var stack = JournalLayout.item(icon);
                    if (stack.isEmpty()) continue;
                    String id = "item-" + name;
                    String title = stack.getHoverName().getString();
                    String zh = data.get("zh").getAsString(), en = data.get("en").getAsString();
                    var entry = new Article(id,title,icon,topic.chapter(),List.of(icon),chinese ? zh : en,
                            (name + " " + zh + " " + en).toLowerCase(Locale.ROOT));
                    articles.put(id,entry);
                    chapters.get(entry.chapter()).add(entry);
                    topics.put(id,topic.id());
                    byItem.put(icon,id);
                } catch (RuntimeException ex) {
                    LogUtils.getLogger().warn("Invalid journal entry {}",row.getKey(),ex);
                }
            }
        } catch (IOException | RuntimeException ex) {
            LogUtils.getLogger().warn("Cannot load item pages",ex);
        }
    }

    List<Article> search(String query) {
        String q = query.strip().toLowerCase(Locale.ROOT);
        var result = new ArrayList<Article>();
        var exact = new ArrayList<Article>();
        var others = new ArrayList<Article>();
        for (var entry : articles.values()) {
            if (topics.containsKey(entry.id()) && (entry.title().equalsIgnoreCase(q)
                    || entry.icon().equals(q) || entry.icon().equals("jdte:"+q))) exact.add(entry);
            else if (q.isEmpty() || entry.title().toLowerCase(Locale.ROOT).contains(q)
                    || aliases.getOrDefault(entry.id(), "").contains(q) || entry.items().contains(q)) result.add(entry);
            else if (entry.keywords().contains(q) || steps.getOrDefault(entry.id(), List.of()).stream()
                    .anyMatch(s -> s.text().toLowerCase(Locale.ROOT).contains(q))) others.add(entry);
        }
        result.addAll(0,exact);
        result.addAll(others);
        return result;
    }

    static Article parse(String id, int chapter, String input, String alternate) {
        String title = id, icon = "minecraft:book";
        List<String> items = new ArrayList<>();
        var parts = input.replace("\r", "").split("(?m)^---[ \\t]*\\n", 3);
        if (parts.length == 3) {
            for (String line : parts[1].lines().toList()) {
                String s = line.strip().replace("\"", "");
                if (s.startsWith("title:")) title = s.substring(6).strip();
                else if (s.startsWith("icon:")) icon = s.substring(5).strip();
                else if (s.startsWith("- ")) items.add(s.substring(2).strip());
            }
        }
        return new Article(id, title, icon, chapter, List.copyOf(items), parts[parts.length - 1],
                (id + "\n" + input + "\n" + alternate).toLowerCase(Locale.ROOT));
    }
}
