package com.jdte.client.journal;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.network.chat.Component;
import org.lwjgl.glfw.GLFW;

import static com.jdte.client.journal.JournalScreen.tr;

final class JournalLessonScreen extends JournalStageScreen {
    private final JournalLesson lesson;
    private final String id;
    private final JournalData data;
    private Button play, rate;
    private int index;
    private boolean initialized;
    private int speed = 1;
    private boolean paused;

    JournalLessonScreen(String title, JournalLesson lesson) {
        this(title, lesson, null, null);
    }

    JournalLessonScreen(String title, JournalLesson lesson, String id, JournalData data) {
        super(title);
        this.id = id;
        this.data = data;
        this.lesson = lesson;
    }

    @Override protected void init() {
        int x = width/2 - 146;
        control(x, tr("previous_step"), () -> seek(index-1));
        play = control(x+59, "", this::toggle);
        control(x+118, tr("next_step"), () -> seek(index+1));
        rate = control(x+177, speed+"×", () -> {
            speed = speed == 4 ? 1 : speed*2;
            rate.setMessage(Component.literal(speed+"×"));
        });
        control(x+236, tr("replay"), this::restart);
        addRenderableWidget(Button.builder(Component.literal("×"), b -> onClose()).bounds(width-25, 4, 20, 20).build());
        if (data != null) addRenderableWidget(Button.builder(Component.literal(tr("takeover")), b -> {
            pause(true);
            minecraft.pushGuiLayer(new LessonPracticeScreen(title.getString(),lesson,id,data,index));
        }).bounds(5,4,65,20).build());
        if (!initialized) {
            initialized = true;
            restart();
        } else {
            boolean stopped = paused;
            seek(index);
            pause(stopped);
        }
    }

    private Button control(int x, String text, Runnable action) {
        return addRenderableWidget(Button.builder(Component.literal(text), b -> action.run())
                .bounds(x, height-26, 56, 20).build());
    }

    private void pause(boolean value) {
        play.active = true;
        paused = value;
        play.setMessage(Component.literal(tr(value ? "resume" : "pause")));
    }

    private void toggle() {
        if (time == length() && index+1 == lesson.steps().size()) restart();
        else pause(!paused);
    }

    private void restart() {
        resetStage();
        index = time = 0;
        pause(false);
        begin();
    }

    private void seek(int target) {
        restart();
        int last = Math.clamp(target, 0, lesson.steps().size()-1);
        while (true) {
            apply();
            if (index == last) break;
            index++;
            begin();
        }
        time = Math.min(34, length()-1);
        pause(true);
    }

    @Override public void tick() {
        if (paused) return;
        for (int i = 0; i < speed; i++) {
            if (++time == 20) apply();
            if (time == length()) {
                if (index+1 == lesson.steps().size()) {
                    pause(true);
                    play.active = false;
                    break;
                }
                index++;
                time = 0;
                begin();
            }
        }
    }

    private int length() { return lesson.steps().get(index).ticks(); }

    private void begin() {
        var step = lesson.steps().get(index);
        prepare(step.action(), step.yaw());
    }

    private void apply() {
        if (!perform(lesson.steps().get(index).action())) {
            pause(true);
            play.active = false;
            play.setMessage(Component.literal(tr("mismatch")));
        }
    }

    @Override public boolean keyPressed(int key, int scan, int mods) {
        switch (key) {
            case GLFW.GLFW_KEY_SPACE -> toggle();
            case GLFW.GLFW_KEY_RIGHT -> seek(index+1);
            case GLFW.GLFW_KEY_LEFT -> seek(index-1);
            default -> { return super.keyPressed(key, scan, mods); }
        }
        return true;
    }

    @Override public void renderBackground(GuiGraphics g, int mx, int my, float partial) {
        super.renderBackground(g, mx, my, partial);
        g.drawCenteredString(font, tr(time == length() ? "complete" : "demo") + "   /   " + title.getString(), width/2, 10, 0xffffeabf);
        int left = width/2 - 145;
        int count = lesson.steps().size();
        g.fill(left, height-35, left+290, height-33, 0xff52787b);
        g.fill(left, height-35, left+290*(index*length()+time)/(count*length()), height-33, 0xffedc474);
        var caption = (index+1) + "/" + count + "   " + lesson.steps().get(index).caption();
        var lines = font.split(Component.literal(caption), width-20);
        for (int i=0;i<lines.size();i++) g.drawCenteredString(font, lines.get(i), width/2,
                height-38-(lines.size()-i)*11, 0xfff8f6dd);
    }
}
