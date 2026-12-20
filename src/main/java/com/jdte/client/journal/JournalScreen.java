package com.jdte.client.journal;

import com.jdte.JDTE;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import org.lwjgl.glfw.GLFW;

public final class JournalScreen extends Screen {
    private static final int INK = 0xff203f55, RED = 0xffa34932, FADED = 0xff62716c;
    private static final int[] COLORS = {0xff93cacc, 0xffa1c58c, 0xffd5b7d6, 0xffedab88, 0xffebc65b,
            0xff9ec2dc, 0xff92c4b1, 0xffe4b896, 0xffc1b695};
    private static final int PAGE = 238, HEIGHT = 262;
    private record Hit(int x, int y, int w, int h, Runnable click) {
        boolean contains(int mx, int my) { return mx >= x && my >= y && mx < x+w && my < y+h; }
    }
    private final List<Hit> hits = new ArrayList<>();
    private int left, top, bookWidth, mouseX, mouseY;
    private float scale;
    private boolean single;
    private int chapter = -1;
    private int contentsPage;
    private static final int ROWS = 9;
    private JournalLibrary library;
    private JournalLibrary.Article article;
    private JournalLayout layout;
    private int page;
    private JournalScene scene;
    private List<com.jdte.common.journal.MachineCourse> machines = List.of();
    private boolean rotating;
    private final java.util.Map<net.minecraft.world.item.Item, net.minecraft.world.item.crafting.CraftingRecipe> recipes = new java.util.HashMap<>();
    private boolean indexed;
    private JournalLayout.Row itemRecipe;
    private net.minecraft.world.item.ItemStack hovered;
    private long turn;
    private int direction;
    private JournalData data;
    private enum Panel { READ, SEARCH, BOOKMARKS, HISTORY, NOTES, EDIT }
    private Panel panel = Panel.READ;
    private net.minecraft.client.gui.components.EditBox search;
    private net.minecraft.client.gui.components.MultiLineEditBox editor;
    private List<String> results = List.of();
    private int offset;
    private String editing;
    private boolean saveFailed;
    private JournalLayout.Row copied;
    private long copyUntil;

    public static void lookup(String item) {
        var mc = Minecraft.getInstance();
        var page = JournalLibrary.get().byItem.get(item);
        var screen = new JournalScreen();
        // Only setScreen releases the in-world mouse grab and held movement keys.
        if (mc.screen == null) mc.setScreen(screen);
        else mc.pushGuiLayer(screen); // Preserve the container underneath a tooltip lookup.
        if (mc.screen == screen && page != null) screen.read(page, 0);
    }

    private String key(int n) { return JournalData.key(article.id(), n); }

    private void save() {
        saveFailed = !data.save();
    }

    @Override public void removed() {
        if (data != null) {
            if (panel == Panel.EDIT && editor != null) data.note(editing, editor.getValue());
            save();
        }
        super.removed();
    }

    @Override public void onClose() {
        if (panel != Panel.READ) { show(Panel.READ); return; }
        minecraft.popGuiLayer();
    }

    private void show(Panel target) {
        if (panel == Panel.EDIT && editor != null) {
            data.note(editing, editor.getValue());
            save();
        }
        clearWidgets();
        setFocused(null);
        panel = target;
        hits.clear();
        offset = 0;
        int x = left + Math.round((single ? 22 : PAGE+24) * scale);
        int y = top + Math.round(38 * scale);
        int w = Math.round(190 * scale);
        switch (target) {
            case EDIT -> {
                editor = addWidget(new net.minecraft.client.gui.components.MultiLineEditBox(font, x, y, w,
                        Math.round(153 * scale), Component.literal(tr("write")), Component.literal(tr("notes"))) {
                    @Override protected void renderBackground(GuiGraphics g) {
                        int l = getX(), t = getY();
                        g.fill(l, t, l + getWidth(), t + getHeight(), 0xff234653);
                        for (int row = t + 13; row < t + getHeight(); row += 9)
                            g.fill(l + 3, row, l + getWidth() - 3, row + 1, 0x227db4be);
                    }
                });
                editor.setCharacterLimit(2048);
                editor.setValue(data.notes.getOrDefault(editing, ""));
                setFocused(editor);
            }
            case SEARCH -> {
                search = addWidget(new net.minecraft.client.gui.components.EditBox(font, x, y, w, 17, Component.literal(tr("search"))));
                search.setBordered(false);
                search.setY(y+4);
                search.setTextColor(INK);
                search.setMaxLength(100);
                search.setHint(Component.literal(tr("hint")));
                search.setResponder(this::filter);
                setFocused(search);
                filter("");
            }
            case BOOKMARKS -> list(data.bookmarks);
            case HISTORY -> list(data.history);
            case NOTES -> list(data.notes.keySet());
            default -> {}
        }
    }

    private void list(java.util.Collection<String> keys) {
        results = keys.stream().filter(k -> k != null && k.matches("[a-z0-9_-]+/[0-9]{1,6}")
                && library.articles.containsKey(k.substring(0, k.lastIndexOf('/')))).toList();
    }

    private void filter(String query) {
        offset = 0;
        results = library.search(query).stream().map(a -> JournalData.key(a.id(), 0)).toList();
    }

    private void jump(String key) {
        int slash = key.lastIndexOf('/');
        show(Panel.READ);
        read(key.substring(0, slash), Integer.parseInt(key.substring(slash+1)));
    }

    private void note(String key) {
        editing = key;
        show(Panel.EDIT);
    }

    private void drawPanel(GuiGraphics g) {
        int x = single ? 22 : PAGE + 24;
        if (!single) {
            if (article != null) leaf(g, 21, page);
            else cover(g);
        }
        String name = panel == Panel.EDIT ? "notes" : panel.name().toLowerCase(java.util.Locale.ROOT);
        String heading = tr(name);
        if (panel == Panel.EDIT) heading += "  ·  " + library.articles.get(editing.split("/")[0]).title();
        label(g, fit(heading, 189), x, 20, RED);
        if (panel == Panel.EDIT) {
            boolean over = hit(x, 210, 190, 21, () -> show(Panel.READ));
            g.fill(x, 210, x + 190, 231, over ? 0xffecd080 : 0xfff3dfa8);
            centered(g, tr("save"), x+95, 216, INK);
            return;
        }
        if (panel == Panel.SEARCH) {
            g.fill(x-2, 36, x + 191, 59, 0x4beac982);
            g.fill(x-2, 58, x + 191, 59, 0xffb49b71);
        }
        if (results.isEmpty()) label(g, tr("empty"), x, 82, FADED);
        for (int i = 0; i < 8 && offset + i < results.size(); i++) {
            var value = results.get(offset + i);
            int slash = value.lastIndexOf('/');
            var entry = library.articles.get(value.substring(0, slash));
            int n = Integer.parseInt(value.substring(slash + 1));
            int y = 67 + i * 20;
            if (hit(x, y, 190, 19, () -> {
                boolean edit = panel == Panel.NOTES;
                jump(value);
                if (edit) note(value);
            }))
                g.fill(x, y, x+190, y+18, 0x60e3c17c);
            g.renderItem(JournalLayout.item(entry.icon()), x+1, y+1);
            String suffix = panel == Panel.SEARCH ? "" : "  · " + (n+1);
            label(g, fit(entry.title() + suffix, 162), x+22, y+5, INK);
        }
        if (!results.isEmpty()) centered(g, (offset+1) + "–" + Math.min(results.size(), offset+8)
                + " / " + results.size(), x+95, 235, FADED);
    }

    public static void invalidate() { JournalLibrary.invalidate(); }

    public static void open() { Minecraft.getInstance().setScreen(new JournalScreen()); }

    private JournalScreen() { super(Component.translatable("item.jdte.engineering_journal")); }

    static String tr(String key, Object... args) {
        return Component.translatable("jdte.journal." + key, args).getString();
    }

    private boolean chinese() { return minecraft.options.languageCode.startsWith("zh"); }

    @Override protected void init() {
        if (data == null) data = JournalData.load(minecraft.gameDirectory.toPath().resolve("jdte/journal")
                .resolve(minecraft.player.getUUID() + ".json"));
        var previous = panel;
        if (previous != Panel.READ) show(Panel.READ);
        library = JournalLibrary.get();
        single = width < 390 || width < height * 1.37;
        if (article != null) read(article.id(), page);
        bookWidth = single ? PAGE : PAGE * 2;
        scale = Math.min(1.8f, Math.min((width - 12f) / (bookWidth + 30), (height - 8f) / (HEIGHT + 46)));
        left = Math.round((width - (bookWidth + 14) * scale) / 2);
        top = Math.round((height - HEIGHT * scale) / 2);
        if (previous != Panel.READ) show(previous);
        hits.clear();
    }

    private int localX(double x) { return (int) Math.floor((x - left) / scale); }
    private int localY(double y) { return (int) Math.floor((y - top) / scale); }

    private void turn(int sign) {
        direction = sign;
        turn = Util.getMillis();
        hits.clear();
        minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.BOOK_PAGE_TURN, 1.05f, .55f));
    }

    private void visit(int next) {
        if (next < -1 || next >= COLORS.length) return;
        show(Panel.READ);
        turn(Integer.compare(next, chapter));
        contentsPage = next == chapter && article != null ? Math.max(0,library.chapters.get(chapter).indexOf(article)/ROWS) : 0;
        chapter = next;
        article = null;
        page = 0;
    }

    private void read(String id, int number) {
        var next = library.articles.get(id);
        if (next == null) return;
        if (panel != Panel.READ) show(Panel.READ);
        article = next;
        String topic = library.topics.get(id);
        String item = next.icon().substring(next.icon().indexOf(':')+1);
        String preview = topic != null && (item.equals("large_mineral_extractor")
                || item.equals("large_greenhouse") || item.equals("life_synthesis_vat")) ? topic : id;
        scene = JournalScene.forPage(preview,next.icon());
        machines = com.jdte.common.journal.MachineCourse.all().stream()
                .filter(course -> (topic == null ? course.article().equals(id) : course.teaches(item))
                        && course.enabled()).toList();
        rotating = false;
        chapter = next.chapter();
        layout = new JournalLayout(font, next);
        itemRecipe = topic == null ? null : itemRecipe(next);
        page = Math.clamp(number, 0, layout.pages.size() - 1);
        if (!single) page -= page % 2;
        data.remember(key(page));
        turn(1);
    }

    private void step(int sign) {
        if (panel == Panel.EDIT) return;
        if (panel != Panel.READ) {
            offset = Math.clamp(offset + sign * 8, 0, Math.max(0, (results.size()-1)/8*8));
            return;
        }
        if (article == null) {
            if (chapter >= 0 && sign > 0 && !library.chapters.get(chapter).isEmpty()) {
                read(library.chapters.get(chapter).get(contentsPage*ROWS).id(), 0);
            } else visit(chapter + sign);
            return;
        }
        int next = page + sign * (single ? 1 : 2);
        if (layout.illustrated && page < 2 && next >= 2) next = layout.pages.size();
        if (next >= 0 && next < layout.pages.size()) {
            page = next;
            data.remember(key(page));
            turn(sign);
        } else {
            var list = library.chapters.get(chapter);
            int n = list.indexOf(article) + sign;
            if (n >= 0 && n < list.size()) read(list.get(n).id(), sign > 0 ? 0 : 1);
            else visit(sign < 0 ? chapter : chapter == 8 ? -1 : chapter + 1);
        }
    }

    private boolean hit(int x, int y, int w, int h, Runnable action) {
        var hit = new Hit(x, y, w, h, action);
        hits.add(hit);
        return hit.contains(mouseX, mouseY);
    }

    private void label(GuiGraphics g, String value, int x, int y, int color) {
        g.drawString(font, value, x, y, color, false);
    }

    private void centered(GuiGraphics g, String value, int x, int y, int color) {
        label(g, value, x - font.width(value) / 2, y, color);
    }

    private void button(GuiGraphics g, String value, int x, int y, Runnable action) {
        int half = font.width(value) / 2;
        boolean over = hit(x - half - 4, y - 4, half * 2 + 9, 17, action);
        if (over) g.fill(x - half, y + 10, x + half, y + 11, 0xffffce67);
        centered(g, value, x, y, over ? 0xffffdc84 : 0xfffff1ce);
    }

    private void image(GuiGraphics g, String file, int x, int y, int w, int h, int tw, int th) {
        g.blit(JDTE.id("textures/gui/journal/" + file + ".png"), x, y, w, h, 0, 0, tw, th, tw, th);
    }

    private void cover(GuiGraphics g) {
        image(g, chinese() ? "title" : "title_en", 21, 17, 186, 32, 620, 104);
        image(g, "print", 16, 54, 197, 111, 720, 400);
        image(g, "seal", 164, 131, 49, 49, 180, 180);
        label(g, tr("intro"), 22, 184, INK);
        label(g, tr("tip"), 22, 201, FADED);
        g.fill(22, 220, 201, 221, 0xffd8c9ac);
        label(g, "JDT EXTRAS   /   FIELD NOTES", 22, 228, RED);
    }

    private void index(GuiGraphics g, int x) {
        label(g, tr("chapters"), x, 22, RED);
        g.fill(x, 35, x + 194, 36, 0xffc5ae87);
        for (int i = 0; i < COLORS.length; i++) {
            int n = i, y = 44 + i * 22;
            if (hit(x, y - 3, 194, 20, () -> visit(n))) g.fill(x, y - 2, x + 194, y + 14, 0x50f8c962);
            g.fill(x, y - 2, x + 19, y + 12, COLORS[i]);
            centered(g, "0" + (i+1), x + 9, y + 1, INK);
            label(g, tr("chapter." + i), x + 28, y + 1, INK);
            label(g, ">", x + 182, y + 1, FADED);
        }
    }

    private String fit(String value, int w) {
        return font.width(value) <= w ? value : font.plainSubstrByWidth(value, w - 8) + "…";
    }

    private void contents(GuiGraphics g, int x) {
        label(g, "0" + (chapter + 1) + "   " + tr("chapter." + chapter), x, 21, RED);
        g.fill(x, 34, x + 191, 35, 0xffc5ae87);
        int y = 42;
        var entries = library.chapters.get(chapter);
        int last = Math.max(0, (entries.size()-1)/ROWS);
        contentsPage = Math.clamp(contentsPage,0,last);
        for (int i=contentsPage*ROWS; i<Math.min(entries.size(),(contentsPage+1)*ROWS);i++) {
            var entry = entries.get(i);
            boolean over = hit(x, y - 1, 192, 19, () -> read(entry.id(), 0));
            if (over) g.fill(x, y - 1, x + 192, y + 17, 0x60f3c459);
            g.renderItem(JournalLayout.item(entry.icon()), x, y);
            var lesson = library.lessons.get(entry.id());
            boolean done = data.liveStamped(entry.id()) || lesson != null && data.stamped(entry.id(), lesson);
            label(g, fit(entry.title(), done ? 143 : 163), x + 22, y + 4, over ? RED : INK);
            if (done) image(g, "completed", x+172, y-1, 18, 18, 128,128);
            y += 20;
        }
        if (last > 0) {
            centered(g,(contentsPage+1)+" / "+(last+1),x+95,227,FADED);
            if (contentsPage > 0 && hit(x,220,60,20,() -> contentsPage--)) g.fill(x,220,x+60,240,0x50f8c962);
            if (contentsPage < last && hit(x+130,220,60,20,() -> contentsPage++)) g.fill(x+130,220,x+190,240,0x50f8c962);
            if (contentsPage > 0) centered(g,"◀",x+28,227,INK);
            if (contentsPage < last) centered(g,"▶",x+160,227,INK);
        }
    }

    private void icon(GuiGraphics g, net.minecraft.world.item.ItemStack stack, int x, int y) {
        if (stack.isEmpty()) return;
        g.renderItem(stack, x, y);
        g.renderItemDecorations(font, stack, x, y);
        if (mouseX >= x && mouseX < x + 16 && mouseY >= y && mouseY < y + 16) hovered = stack;
    }

    // Look up the item's own recipe once on entry. Never scan a modpack's recipe list on hover.
    private JournalLayout.Row itemRecipe(JournalLibrary.Article entry) {
        if (minecraft.level == null || layout.pages.getFirst().getLast().y() > 145) return null;
        var id = net.minecraft.resources.ResourceLocation.parse(entry.icon());
        var holder = minecraft.level.getRecipeManager().byKey(id).orElse(null);
        if (holder == null || !(holder.value() instanceof net.minecraft.world.item.crafting.CraftingRecipe r)
                || r.isSpecial() || r.getIngredients().isEmpty() || r.getIngredients().size() > 9) return null;
        var stack = JournalLayout.item(entry.icon());
        if (!r.getResultItem(minecraft.level.registryAccess()).is(stack.getItem())) return null;
        recipes.put(stack.getItem(), r);
        return new JournalLayout.Row(JournalLayout.Kind.RECIPE, 166, entry.title(),entry.icon(),stack);
    }

    private void recipe(GuiGraphics g, JournalLayout.Row row, int x) {
        if (!indexed && row != itemRecipe) {
            indexed = true;
            for (var h : minecraft.level.getRecipeManager().getAllRecipesFor(net.minecraft.world.item.crafting.RecipeType.CRAFTING)) {
                var r = h.value();
                if (r.isSpecial() || r.getIngredients().isEmpty() || r.getIngredients().size() > 9) continue;
                var output = r.getResultItem(minecraft.level.registryAccess());
                if (!output.isEmpty()) recipes.putIfAbsent(output.getItem(), r);
            }
        }
        int y = row.y();
        g.fill(x, y, x + 190, y + 58, 0x48d8c599);
        var r = recipes.get(row.stack().getItem());
        if (r == null) {
            icon(g, row.stack(), x + 6, y + 20);
            label(g, fit(row.text(), 155), x + 28, y + 15, INK);
            label(g, tr("no_recipe"), x + 28, y + 31, RED);
            return;
        }
        int columns = r instanceof net.minecraft.world.item.crafting.ShapedRecipe shaped ? shaped.getWidth() : 3;
        for (int i = 0; i < 9; i++) {
            int sx = x + 5 + i % 3 * 18, sy = y + 3 + i / 3 * 18;
            g.fill(sx, sy, sx + 17, sy + 17, 0x24a98a52);
            int j = i / 3 * columns + i % 3;
            if (i % 3 >= columns || j >= r.getIngredients().size()) continue;
            var variants = r.getIngredients().get(j).getItems();
            if (variants.length > 0) icon(g, variants[(int) (Util.getMillis() / 1200 % variants.length)], sx, sy);
        }
        label(g, "→", x + 62, y + 24, RED);
        icon(g, r.getResultItem(minecraft.level.registryAccess()), x + 78, y + 20);
        var lines = font.split(Component.literal(row.text()), 85);
        int n = Math.min(lines.size(), 4);
        for (int i = 0; i < n; i++) g.drawString(font, lines.get(i), x + 99, y + 29 - n * 6 + i * 12, INK, false);
    }

    private void source(GuiGraphics g, JournalLayout.Row row, int x) {
        boolean math = row.kind() == JournalLayout.Kind.FORMULA;
        int y = row.y(), h = math ? 56 : 79;
        boolean copy = hit(x+141, y, 49, 18, () -> {
            minecraft.keyboardHandler.setClipboard(row.text());
            copied = row;
            copyUntil = Util.getMillis() + 1500;
        });
        boolean open = hit(x, y, 190, h, () -> minecraft.pushGuiLayer(new JournalSourceScreen(row))) && !copy;
        g.fill(x, y, x+190, y+h, math ? 0x4490cebc : 0xff203f50);
        g.fill(x, y, x+190, y+17, open ? 0xff337574 : 0xff295864);
        label(g, fit(row.target().isBlank() ? "Code" : row.target(), 70), x+6, y+5, 0xffffdc84);
        centered(g, tr("expand"), x+109, y+5, 0xffd2e9e3);
        centered(g, tr(copied == row && Util.getMillis() < copyUntil ? "copied" : "copy"),
                x+165, y+5, copy ? 0xffffdc84 : 0xffffffff);
        if (math) layout.formulas.get(row).draw(g, font, x+95, y+36);
        else {
            int n = 0;
            for (var line : row.text().lines().limit(6).toList()) {
                if (n == 5) { centered(g, "…", x+95, y+68, 0xffffdc84); break; }
                label(g, fit(line, 177), x+6, y+21+n*10, 0xffd8eee6);
                n++;
            }
        }
    }

    private void guideStep(GuiGraphics g, JournalLayout.Row row, int x) {
        int y = row.y(), number = (y-40)/58;
        int tint = COLORS[(chapter + number) % COLORS.length];
        g.fill(x+1, y+7, x+35, y+41, tint);
        g.fill(x+3, y+9, x+33, y+39, 0xfffaf5df);
        var pose = g.pose();
        pose.pushPose();
        pose.translate(x+6, y+12, 0);
        pose.scale(1.5f, 1.5f, 1);
        g.renderItem(row.stack(), 0, 0);
        pose.popPose();
        if (mouseX >= x && mouseX < x+36 && mouseY >= y && mouseY < y+44) hovered = row.stack();
        if (number < 2) centered(g, "↓", x+18, y+44, FADED);
        label(g, "0" + (number+1), x+44, y+4, RED);
        g.fill(x+61, y+8, x+189, y+9, 0x55988663);
        var text = font.split(Component.literal(row.text()), 145);
        for (int i = 0; i < Math.min(3, text.size()); i++)
            g.drawString(font, text.get(i), x+44, y+17+i*12, INK, false);
    }

    private void jumpButton(GuiGraphics g, String title, int x, int y, int w, int target) {
        boolean over = hit(x, y, w, 18, () -> read(article.id(), target));
        g.fill(x, y, x+w, y+17, over ? 0x99f2c461 : 0x469ac7bd);
        centered(g, fit(title, w-4), x+w/2, y+4, over ? RED : INK);
    }

    private void sceneButton(GuiGraphics g, int x, String title, Runnable action) {
        boolean over = hit(x, 132, 60, 20, action);
        centered(g, title, x+30, 137, over ? RED : INK);
    }

    @Override public boolean mouseDragged(double mx, double my, int button, double dx, double dy) {
        if (button == 0 && rotating && scene != null) {
            scene.rotate(dx / scale, dy / scale);
            return true;
        }
        return super.mouseDragged(mx, my, button, dx, dy);
    }

    @Override public boolean mouseReleased(double mx, double my, int button) {
        rotating = false;
        return super.mouseReleased(mx, my, button);
    }

    private void workshop(int mode) {
        if (machines.isEmpty() && mode == 1) ClassroomEvents.confirm("glow-goo", mode);
        else minecraft.pushGuiLayer(new MachineCourseScreen(machines,mode,data));
    }

    private void overview(GuiGraphics g, int x) {
        var first = layout.locations.get(JournalLayout.Kind.RECIPE);
        if (scene != null) {
            scene.draw(g, x, 37);
            hit(x, 37, 190, 94, () -> rotating = true);
            sceneButton(g, x, tr("drag"), scene::reset);
            if (!scene.singleMachine()) {
                sceneButton(g, x+66, tr(scene.paused() ? "resume" : "pause"), scene::toggle);
                sceneButton(g, x+127, tr(scene.cutaway() ? "all" : "base"), scene::layer);
            }
        } else if (first != null) {
            var row = layout.pages.get(first).stream().filter(t -> t.kind() == JournalLayout.Kind.RECIPE).findFirst().orElseThrow();
            recipe(g, new JournalLayout.Row(row.kind(), 55, row.text(), row.target(), row.stack()), x);
        } else {
            var pose = g.pose();
            pose.pushPose();
            pose.translate(x+63, 52, 0);
            pose.scale(4, 4, 1);
            g.renderItem(JournalLayout.item(article.icon()), 0, 0);
            pose.popPose();
        }
        var lesson = library.lessons.get(article.id());
        boolean edit = hit(x+144, 13, 46, 17,
                () -> minecraft.pushGuiLayer(new LessonEditorScreen(article, lesson, data)));
        centered(g, tr("studio"), x+167, 19, edit ? RED : FADED);
        if (!machines.isEmpty() || article.id().equals("glow-goo") || article.id().equals("item-glow_goo_brush")) {
            boolean live = hit(x, 201, 94, 21, () -> workshop(0));
            g.fill(x,201,x+94,222,live ? 0xff347d72 : 0xff295864);
            centered(g, tr("live.start"), x+47,207,0xffffe7a9);
            boolean practice = hit(x+97,201,93,21, () -> workshop(1));
            g.fill(x+97,201,x+190,222,practice ? 0xffedbd60 : 0xfff2d793);
            boolean done = data.liveStamped(article.id());
            centered(g, tr("practice"),x+(done ? 135 : 143),207,INK);
            if (done) image(g,"completed",x+168,200,23,23,128,128);
        } else if (lesson != null) {
            boolean done = data.liveStamped(article.id()) || data.stamped(article.id(), lesson);
            boolean over = hit(x, 201, 94, 21, () -> minecraft.pushGuiLayer(
                    new JournalLessonScreen(article.title(), lesson, article.id(), data)));
            g.fill(x, 201, x+94, 222, over ? 0xff347d72 : 0xff295864);
            centered(g, "▶ " + tr("watch"), x+47, 207, 0xffffe7a9);
            boolean practice = hit(x+97, 201, 93, 21, () -> minecraft.pushGuiLayer(
                    new LessonPracticeScreen(article.title(), lesson, article.id(), data, 0)));
            g.fill(x+97,201,x+190,222,practice ? 0xffedbd60 : 0xfff2d793);
            centered(g, tr("practice"), x+(done ? 135 : 143),207,INK);
            if (done) image(g,"completed",x+168,200,23,23,128,128);
        } else if (scene != null && scene.singleMachine() && library.articles.containsKey("upgrades")) {
            boolean over = hit(x,201,190,21,() -> read("upgrades",0));
            g.fill(x,201,x+190,222,over ? 0xff347d72 : 0xff295864);
            centered(g,tr("live.shared"),x+95,207,0xffffe7a9);
        }
        int y = 157;
        String topic = library.topics.get(article.id());
        if (topic != null) {
            var target = library.articles.get(topic);
            boolean hover = hit(x,y,190,19,() -> read(topic,0));
            g.fill(x,y,x+190,y+19,hover ? 0x66edbd60 : 0x307bb7bd);
            centered(g,fit(tr("topic",target.title()),184),x+95,y+6,INK);
            return;
        }
        jumpButton(g, tr("details") + "  →", x, y, 190, 2);

        int dx = 0;
        for (var kind : List.of(JournalLayout.Kind.RECIPE, JournalLayout.Kind.CODE, JournalLayout.Kind.FORMULA)) {
            Integer at = layout.locations.get(kind);
            if (at == null) continue;
            jumpButton(g, tr(kind.name().toLowerCase(java.util.Locale.ROOT)), x+dx, y+22, 61, at);
            dx += 64;
        }
    }

    private void leaf(GuiGraphics g, int x, int n) {
        if (n >= layout.pages.size()) { contents(g, x); return; }
        label(g, fit((layout.illustrated && n >= 2 ? "‹ " : "") + (layout.illustrated && n == 1 ? tr("reference") : article.title()), 187), x, 19, RED);
        g.fill(x, 32, x + 190, 33, 0xffc5ae87);
        if (layout.illustrated && n == 1) overview(g, x);
        if (layout.illustrated && n >= 2) {
            boolean over = hit(x, 14, 190, 18, () -> read(article.id(), 0));
            if (over) g.fill(x, 29, x+190, 31, 0x99f2c461);
        }
        if (n == 0 && itemRecipe != null) recipe(g, itemRecipe, x);
        for (var row : layout.pages.get(n)) {
            int y = row.y();
            switch (row.kind()) {
                case STEP -> guideStep(g, row, x);
                case CODE, FORMULA -> source(g, row, x);
                case RECIPE -> recipe(g, row, x);
                case FIGURE -> {
                    g.fill(x, y, x + 190, y + 22, 0x30b4c5af);
                    icon(g, row.stack(), x + 4, y + 3);
                    label(g, fit(row.text(), 161), x + 25, y + 7, INK);
                }
                case LINK -> {
                    boolean over = hit(x, y, 188, 12, () -> read(row.target(), 0));
                    label(g, row.text(), x, y, over ? RED : 0xff167478);
                }
                case TABLE -> tableRow(g, row, x);
                case HEADING -> {
                    g.fill(x, y + 7, x + font.width(row.text()) + 5, y + 12, 0x85f8c95f);
                    label(g, row.text(), x + 2, y + 2, INK);
                }
                case TEXT -> label(g, row.text(), x, y, INK);
                default -> {
                    g.fill(x, y - 2, x + 190, y + 11, switch (row.kind()) {
                        case TABLE -> 0x28a2bca9;
                        case WARNING -> 0x50ef8972;
                        default -> 0x50f3c459;
                    });
                    label(g, row.text(), x + 3, y, INK);
                }
            }
        }
        if (panel == Panel.READ) {
            String k = key(n);
            String mark = data.bookmarks.contains(k) ? tr("unmark") : tr("mark");
            boolean over = hit(x, 231, 65, 15, () -> { data.toggle(k); save(); });
            label(g, mark, x, 235, over || data.bookmarks.contains(k) ? RED : FADED);
            String title = data.notes.containsKey(k) ? tr("view_note") : tr("note");
            boolean edit = hit(x+124, 231, 66, 15, () -> note(k));
            label(g, title, x + 190 - font.width(title), 235, edit || data.notes.containsKey(k) ? RED : FADED);
        }
        centered(g, (n+1) + " / " + (layout.illustrated && n < 2 ? 2 : layout.pages.size()), x + 94, 235, FADED);
    }

    private void tableRow(GuiGraphics g, JournalLayout.Row row, int x) {
        var line = layout.tables.get(row);
        boolean heading = line.index() == 0;
        int y = row.y(), bottom = y + line.height();
        g.fill(x, y, x + 190, bottom, heading ? 0x8875a99d : (line.index() % 2 == 0 ? 0x38a2bca9 : 0x18ffffff));
        int cx = x;
        for (int i = 0; i < line.widths().length; i++) {
            int width = line.widths()[i];
            if (i > 0) g.fill(cx, y, cx + 1, bottom, 0x40806d56);
            var lines = line.cells().get(i);
            var pose = g.pose();
            pose.pushPose();
            pose.translate(cx, y + (line.height() - 11 * lines.size() * line.scale()) / 2f + 1, 0);
            pose.scale(line.scale(), line.scale(), 1);
            int cellWidth = (int)(width / line.scale());
            for (int l = 0; l < lines.size(); l++) {
                String text = lines.get(l);
                int left = heading || i > 0 && line.widths().length > 2 ? (cellWidth - font.width(text)) / 2 : 3;
                label(g, text, left, l * 11, heading ? 0xff183f3c : INK);
            }
            pose.popPose();
            cx += width;
        }
        g.fill(x, bottom - 1, x + 190, bottom, 0x30806d56);
    }

    private void content(GuiGraphics g) {
        hovered = null;
        if (panel != Panel.READ) { drawPanel(g); return; }
        if (article != null) {
            leaf(g, 21, page);
            if (!single) leaf(g, PAGE + 25, page + 1);
        } else {
            if (!single) cover(g);
            int x = single ? 22 : PAGE + 24;
            if (chapter < 0) index(g, x);
            else contents(g, x);
        }
    }

    @Override public void render(GuiGraphics g, int mx, int my, float partial) {
        super.renderBackground(g, mx, my, partial);
        g.fill(0, 0, width, height, 0x680e1d29);
        mouseX = localX(mx);
        mouseY = localY(my);
        hits.clear();
        var pose = g.pose();
        pose.pushPose();
        pose.translate(left, top, 0);
        pose.scale(scale, scale, 1);
        for (int i = 0; i < COLORS.length; i++) {
            int n = i, y = 19 + i * 25;
            boolean hover = hit(bookWidth - 1, y, 22, 23, () -> visit(n));
            int x = bookWidth + (hover || chapter == i ? 22 : 18);
            g.fill(bookWidth - 7, y + 2, x + 1, y + 24, 0x66332612);
            g.fill(bookWidth - 7, y, x, y + 22, chapter == i ? INK : COLORS[i]);
            centered(g, "0" + (i+1), x - 10, y + 7, chapter == i ? 0xffffffff : INK);
        }
        com.mojang.blaze3d.systems.RenderSystem.enableBlend();
        image(g, single ? "leaf" : "spread", 0, 0, bookWidth, HEIGHT, single ? 620 : 1240, 720);
        content(g);
        float remaining = 1f - (Util.getMillis() - turn) / 165f;
        if (remaining > 0) {
            int fold = (int) (remaining * PAGE * .89f);
            int x = direction > 0 ? bookWidth - 8 - fold : 8;
            g.fillGradient(x, 7, x + fold, HEIGHT - 12, 0x85fff8df, 0xc8eee1c3);
            int crease = direction > 0 ? x : x + fold;
            g.fill(crease, 8, crease + 1, HEIGHT - 12, 0x5095825d);
        }
        button(g, tr("home"), 16, -15, () -> visit(-1));
        if (article != null && !single) button(g, tr("chapter." + chapter), 94, -15, () -> visit(chapter));
        int stride = single ? 43 : 56;
        int start = bookWidth - (single ? 187 : 223);
        button(g, tr("search"), start, -15, () -> show(Panel.SEARCH));
        button(g, tr("bookmarks"), start+stride, -15, () -> show(Panel.BOOKMARKS));
        button(g, tr("notes"), start+stride*2, -15, () -> show(Panel.NOTES));
        button(g, tr("history"), start+stride*3, -15, () -> show(Panel.HISTORY));
        button(g, "×", bookWidth - 8, -15, this::onClose);
        button(g, "<  " + tr("prev"), bookWidth / 2 - 68, HEIGHT + 5, () -> step(-1));
        centered(g, chapter < 0 ? "JDTE" : "0" + (chapter+1) + " / 09", bookWidth / 2, HEIGHT + 5, 0xffffdc84);
        button(g, tr("next") + "  >", bookWidth / 2 + 68, HEIGHT + 5, () -> step(1));
        if (saveFailed) centered(g, tr("failed"), bookWidth/2, 247, RED);
        pose.popPose();
        if (panel == Panel.SEARCH) search.render(g, mx, my, partial);
        if (panel == Panel.EDIT) editor.render(g, mx, my, partial);
        if (hovered != null) g.renderTooltip(font, hovered, mx, my);
    }

    @Override public boolean mouseClicked(double x, double y, int button) {
        if (button == 0) for (var h : hits) {
            if (h.contains(localX(x), localY(y))) { h.click.run(); return true; }
        }
        return super.mouseClicked(x, y, button);
    }

    @Override public boolean mouseScrolled(double x, double y, double dx, double dy) {
        if (panel == Panel.EDIT) return editor.mouseScrolled(x, y, dx, dy);
        if (dy != 0 && panel == Panel.READ && article == null && chapter >= 0 && library.chapters.get(chapter).size() > ROWS)
            contentsPage = Math.clamp(contentsPage+(dy < 0 ? 1 : -1),0,(library.chapters.get(chapter).size()-1)/ROWS);
        else if (dy != 0) step(dy < 0 ? 1 : -1);
        return true;
    }

    @Override public boolean keyPressed(int key, int scan, int mods) {
        if (key == GLFW.GLFW_KEY_ESCAPE) { onClose(); return true; }
        if (panel == Panel.EDIT) {
            if (hasControlDown() && key == GLFW.GLFW_KEY_ENTER) { show(Panel.READ); return true; }
            return super.keyPressed(key, scan, mods);
        }
        if (key == GLFW.GLFW_KEY_F && hasControlDown()) { show(Panel.SEARCH); return true; }
        if (panel == Panel.SEARCH) {
            if (key == GLFW.GLFW_KEY_ENTER && !results.isEmpty()) { jump(results.get(offset)); return true; }
            if (key != GLFW.GLFW_KEY_PAGE_DOWN && key != GLFW.GLFW_KEY_PAGE_UP) return super.keyPressed(key, scan, mods);
        }
        switch (key) {
            case GLFW.GLFW_KEY_HOME -> visit(-1);
            case GLFW.GLFW_KEY_LEFT, GLFW.GLFW_KEY_PAGE_UP -> step(-1);
            case GLFW.GLFW_KEY_RIGHT, GLFW.GLFW_KEY_PAGE_DOWN -> step(1);
            default -> { return super.keyPressed(key, scan, mods); }
        }
        return true;
    }
}
