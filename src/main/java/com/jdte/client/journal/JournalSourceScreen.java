package com.jdte.client.journal;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.Util;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import org.lwjgl.glfw.GLFW;

final class JournalSourceScreen extends Screen {
    private final String source;
    private final List<String> lines = new ArrayList<>();
    private int left, top, span, rows, first;
    private long copied;

    JournalSourceScreen(JournalLayout.Row row) {
        super(Component.literal(row.target().isEmpty() ? "Code" : row.target()));
        source = row.text();
    }

    @Override protected void init() {
        span = Math.min(width - 32, 490);
        left = (width - span) / 2;
        rows = Math.max(1, Math.min(32, (height - 90) / 12));
        top = height / 2 - rows * 6;
        lines.clear();
        for (String raw : source.split("\n", -1)) {
            String line = raw.replace("\t", "    ");
            do {
                var chunk = font.plainSubstrByWidth(line, span - 42);
                lines.add(chunk);
                if (chunk.isEmpty()) break;
                line = line.substring(chunk.length());
            } while (!line.isEmpty());
        }
        scroll(0);
        int y = top + rows * 12 + 6;
        addRenderableWidget(Button.builder(Component.translatable("jdte.journal.copy"), b -> copy())
                .bounds(left + span - 153, y, 78, 20).build());
        addRenderableWidget(Button.builder(Component.translatable("gui.back"), b -> onClose())
                .bounds(left + span - 70, y, 62, 20).build());
    }

    private void copy() {
        minecraft.keyboardHandler.setClipboard(source);
        copied = Util.getMillis() + 1500;
    }

    private void scroll(int amount) {
        first = Math.clamp(first + amount, 0, Math.max(0, lines.size() - rows));
    }

    @Override public void renderBackground(GuiGraphics g, int mx, int my, float partial) {
        g.fill(left, top - 26, left + span, top + rows * 12 + 32, 0xff173245);
        g.drawString(font, title, left + 12, top - 17, 0xffffd98b, false);
        for (int i = 0; i < rows && first + i < lines.size(); i++) {
            String line = lines.get(first+i);
            g.drawString(font, line, left + 14, top + 12*i, line.stripLeading().startsWith("//") ?
                    0xff95ceab : 0xffe1f4ff, false);
        }
        g.drawString(font, copied > Util.getMillis() ? JournalScreen.tr("copied") :
                (first+1) + "–" + Math.min(lines.size(), first+rows) + " / " + lines.size(),
                left + 12, top + rows * 12 + 12, 0xff9bd8c8, false);
    }

    @Override public void onClose() { minecraft.popGuiLayer(); }

    @Override public boolean mouseScrolled(double x, double y, double dx, double dy) {
        scroll((int) -Math.signum(dy) * 3);
        return true;
    }

    @Override public boolean keyPressed(int key, int scan, int mods) {
        if (isCopy(key)) copy();
        else if (key == GLFW.GLFW_KEY_PAGE_DOWN) scroll(rows);
        else if (key == GLFW.GLFW_KEY_PAGE_UP) scroll(-rows);
        else return super.keyPressed(key, scan, mods);
        return true;
    }
}
