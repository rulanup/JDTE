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
    private long turn;
    private int direction;

    public static void open() { Minecraft.getInstance().setScreen(new JournalScreen()); }

    private JournalScreen() { super(Component.translatable("item.jdte.engineering_journal")); }

    static String tr(String key, Object... args) {
        return Component.translatable("jdte.journal." + key, args).getString();
    }

    private boolean chinese() { return minecraft.options.languageCode.startsWith("zh"); }

    @Override protected void init() {
        single = width < 390 || width < height * 1.37;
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
    }

    private void step(int sign) { visit(chapter + sign); }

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

    private void content(GuiGraphics g) {
        if (!single) cover(g);
        index(g, single ? 22 : PAGE + 24);
        if (chapter >= 0 && !single) label(g, tr("chapter." + chapter), 144, 228, RED);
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
        button(g, "×", bookWidth - 8, -15, this::onClose);
        button(g, "<  " + tr("prev"), bookWidth / 2 - 68, HEIGHT + 5, () -> step(-1));
        centered(g, chapter < 0 ? "JDTE" : "0" + (chapter+1) + " / 09", bookWidth / 2, HEIGHT + 5, 0xffffdc84);
        button(g, tr("next") + "  >", bookWidth / 2 + 68, HEIGHT + 5, () -> step(1));
        pose.popPose();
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
