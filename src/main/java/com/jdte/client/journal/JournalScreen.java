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
    private JournalLibrary library;
    private JournalLibrary.Article article;
    private JournalLayout layout;
    private int page;
    private final java.util.Map<net.minecraft.world.item.Item, net.minecraft.world.item.crafting.CraftingRecipe> recipes = new java.util.HashMap<>();
    private boolean indexed;
    private net.minecraft.world.item.ItemStack hovered;
    private long turn;
    private int direction;

    public static void invalidate() { JournalLibrary.invalidate(); }

    public static void open() { Minecraft.getInstance().setScreen(new JournalScreen()); }

    private JournalScreen() { super(Component.translatable("item.jdte.engineering_journal")); }

    static String tr(String key, Object... args) {
        return Component.translatable("jdte.journal." + key, args).getString();
    }

    private boolean chinese() { return minecraft.options.languageCode.startsWith("zh"); }

    @Override protected void init() {
        library = JournalLibrary.get();
        single = width < 390 || width < height * 1.37;
        if (article != null) read(article.id(), page);
        bookWidth = single ? PAGE : PAGE * 2;
        scale = Math.min(1.8f, Math.min((width - 12f) / (bookWidth + 30), (height - 8f) / (HEIGHT + 46)));
        left = Math.round((width - (bookWidth + 14) * scale) / 2);
        top = Math.round((height - HEIGHT * scale) / 2);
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
        turn(Integer.compare(next, chapter));
        chapter = next;
        article = null;
        page = 0;
    }

    private void read(String id, int number) {
        var next = library.articles.get(id);
        if (next == null) return;
        article = next;
        chapter = next.chapter();
        layout = new JournalLayout(font, next);
        page = Math.clamp(number, 0, layout.pages.size() - 1);
        if (!single) page -= page % 2;
        turn(1);
    }

    private void step(int sign) {
        if (article == null) {
            if (chapter >= 0 && sign > 0 && !library.chapters.get(chapter).isEmpty()) {
                read(library.chapters.get(chapter).getFirst().id(), 0);
            } else visit(chapter + sign);
            return;
        }
        int next = page + sign * (single ? 1 : 2);
        if (next >= 0 && next < layout.pages.size()) {
            page = next;
            turn(sign);
        } else {
            var list = library.chapters.get(chapter);
            int n = list.indexOf(article) + sign;
            if (n >= 0 && n < list.size()) read(list.get(n).id(), sign > 0 ? 0 : Integer.MAX_VALUE);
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
        for (var entry : library.chapters.get(chapter)) {
            boolean over = hit(x, y - 1, 192, 19, () -> read(entry.id(), 0));
            if (over) g.fill(x, y - 1, x + 192, y + 17, 0x60f3c459);
            g.renderItem(JournalLayout.item(entry.icon()), x, y);
            label(g, fit(entry.title(), 163), x + 22, y + 4, over ? RED : INK);
            y += 20;
        }
    }

    private void icon(GuiGraphics g, net.minecraft.world.item.ItemStack stack, int x, int y) {
        if (stack.isEmpty()) return;
        g.renderItem(stack, x, y);
        g.renderItemDecorations(font, stack, x, y);
        if (mouseX >= x && mouseX < x + 16 && mouseY >= y && mouseY < y + 16) hovered = stack;
    }

    private void recipe(GuiGraphics g, JournalLayout.Row row, int x) {
        if (!indexed) {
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

    private void leaf(GuiGraphics g, int x, int n) {
        if (n >= layout.pages.size()) { contents(g, x); return; }
        label(g, fit(article.title(), 187), x, 19, RED);
        g.fill(x, 32, x + 190, 33, 0xffc5ae87);
        for (var row : layout.pages.get(n)) {
            int y = row.y();
            switch (row.kind()) {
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
        centered(g, (n+1) + " / " + layout.pages.size(), x + 94, 235, FADED);
    }

    private void content(GuiGraphics g) {
        hovered = null;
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
        button(g, tr("home"), 19, -15, () -> visit(-1));
        if (article != null) button(g, tr("chapter." + chapter), 94, -15, () -> visit(chapter));
        button(g, "×", bookWidth - 8, -15, this::onClose);
        button(g, "<  " + tr("prev"), bookWidth / 2 - 68, HEIGHT + 5, () -> step(-1));
        centered(g, chapter < 0 ? "JDTE" : "0" + (chapter+1) + " / 09", bookWidth / 2, HEIGHT + 5, 0xffffdc84);
        button(g, tr("next") + "  >", bookWidth / 2 + 68, HEIGHT + 5, () -> step(1));
        pose.popPose();
        if (hovered != null) g.renderTooltip(font, hovered, mx, my);
    }

    @Override public boolean mouseClicked(double x, double y, int button) {
        if (button == 0) for (var h : hits) {
            if (h.contains(localX(x), localY(y))) { h.click.run(); return true; }
        }
        return super.mouseClicked(x, y, button);
    }

    @Override public boolean mouseScrolled(double x, double y, double dx, double dy) {
        if (dy != 0) step(dy < 0 ? 1 : -1);
        return true;
    }

    @Override public boolean keyPressed(int key, int scan, int mods) {
        switch (key) {
            case GLFW.GLFW_KEY_HOME -> visit(-1);
            case GLFW.GLFW_KEY_LEFT, GLFW.GLFW_KEY_PAGE_UP -> step(-1);
            case GLFW.GLFW_KEY_RIGHT, GLFW.GLFW_KEY_PAGE_DOWN -> step(1);
            default -> { return super.keyPressed(key, scan, mods); }
        }
        return true;
    }
}
