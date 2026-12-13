package com.jdte.client.journal;

import com.jdte.client.journal.JournalLesson.Action;
import com.jdte.client.journal.JournalLesson.Step;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.function.Consumer;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.network.chat.Component;

import static com.jdte.client.journal.JournalScreen.tr;

final class LessonRecorderScreen extends JournalStageScreen {
    private final List<Step> take = new ArrayList<>();
    private final Consumer<List<Step>> finish;
    private boolean failed;
    private int elapsed;

    LessonRecorderScreen(String title, Consumer<List<Step>> finish) {
        super(title);
        this.finish = finish;
    }

    @Override protected void init() {
        resetStage();
        for (var step : take) {
            prepare(step.action(), step.yaw());
            if (!perform(step.action())) failed = true;
        }
        time = 52;
        buttons();
    }

    private void buttons() {
        clearWidgets();
        setFocused(null);
        addRenderableWidget(Button.builder(Component.literal(tr("undo")), b -> {
            take.removeLast();
            failed = false;
            init();
        }).bounds(6, 5, 48, 18).build()).active = !take.isEmpty();
        addRenderableWidget(Button.builder(Component.literal(tr("finish")), b -> {
            minecraft.popGuiLayer();
            finish.accept(List.copyOf(take));
        }).bounds(width-60, 5, 54, 18).build()).active = !failed && !take.isEmpty() && panel == null;
        var choices = Arrays.stream(Action.values()).filter(state::allows)
                .filter(a -> panel == null || a == Action.CLOSE).toList();
        int w = Math.min(96, (width-10) / Math.max(1, choices.size()));
        int x = (width-w*choices.size())/2;
        for (var a : choices) {
            addRenderableWidget(Button.builder(Component.literal(tr("action."+a.id())), b -> capture(a))
                    .bounds(x+1, height-28, w-2, 20).build());
            x += w;
        }
    }

    private void capture(Action action) {
        if (take.size() >= JournalLesson.LIMIT || !state.allows(action) || failed) return;
        if (take.size() == JournalLesson.LIMIT-1 && (action == Action.OPEN || action == Action.BRUSH)) return;
        if (panel != null && take.size() == JournalLesson.LIMIT-1 && action != Action.SAVE && action != Action.CLOSE) return;
        prepare(action, yaw);
        if (!perform(action)) { failed = true; buttons(); return; }
        if (!take.isEmpty()) {
            var prev = take.removeLast();
            take.add(new Step(prev.action(), prev.zh(), prev.en(), Math.clamp(elapsed, 30, 400), prev.yaw(), prev.chinese()));
        }
        var sample = JournalLibrary.get().samples.get(action);
        boolean chinese = minecraft.options.languageCode.startsWith("zh");
        String zh = sample == null ? action.id() : sample.zh();
        String en = sample == null ? action.id() : sample.en();
        if (action == Action.DIM || action == Action.BRIGHTEN) {
            zh = "将亮度调至 " + state.light + "。";
            en = "Set the light to " + state.light + ".";
        }
        take.add(new Step(action, zh, en, 52, yaw, chinese));
        time = 20;
        elapsed = 0;
        buttons();
    }

    @Override public void tick() {
        if (elapsed < 400) elapsed++;
        if (time < 52) time++;
    }

    @Override public boolean mouseClicked(double x, double y, int button) {
        if (panel != null && button == 0) {
            var action = clicked(x,y);
            if (action != null) { capture(action); return true; }
        }
        return super.mouseClicked(x,y,button);
    }

    @Override public boolean mouseDragged(double x, double y, int button, double dx, double dy) {
        if (panel == null && button == 0) {
            yaw = Math.floorMod(yaw + (int)Math.round(dx), 360);
            return true;
        }
        return super.mouseDragged(x,y,button,dx,dy);
    }

    @Override public void renderBackground(GuiGraphics g, int mx, int my, float partial) {
        super.renderBackground(g, mx, my, partial);
        g.drawCenteredString(font, "●  "+tr("recording")+"  "+take.size()+" / 64", width/2, 10, 0xffffb18b);
        String hint = tr(failed ? "mismatch" : take.size() == 64 ? "record_done" : "record_tip");
        g.drawCenteredString(font, hint, width/2, height-42, 0xffffdf9e);
    }
}
