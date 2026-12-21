package com.jdte.client.journal;

import com.jdte.JDTE;
import com.jdte.client.journal.JournalLesson.Action;
import java.util.List;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.network.chat.Component;

import static com.jdte.client.journal.JournalLesson.Action.*;
import static com.jdte.client.journal.JournalScreen.tr;

/** Only deliberate input advances the current task. Rebuilding an earlier scene never grants progress. */
final class LessonPracticeScreen extends JournalStageScreen {
    private final JournalLesson lesson;
    private final JournalData data;
    private final String id;
    private int index;
    private boolean fullRun, stamped;
    private String message = "";

    LessonPracticeScreen(String title, JournalLesson lesson, String id, JournalData data, int start) {
        super(title);
        this.id = id;
        this.lesson = lesson;
        this.data = data;
        index = start;
        fullRun = start == 0;
    }

    private boolean finished() { return index == lesson.steps().size(); }
    private Action expected() { return lesson.steps().get(index).action(); }

    @Override protected void init() {
        resetStage();
        for (int i = 0; i < index; i++) {
            var step = lesson.steps().get(i);
            prepare(step.action(), step.yaw());
            if (!perform(step.action())) {
                message = tr("mismatch");
                index = 0;
                resetStage();
                break;
            }
        }
        time = 52;
        task();
    }

    private void button(int x, int y, int w, String name, Runnable action) {
        addRenderableWidget(Button.builder(Component.literal(name), b -> action.run()).bounds(x,y,w,19).build());
    }

    private void task() {
        clearWidgets();
        setFocused(null);
        button(5,5,66,tr("retry"),() -> {
            index = 0;
            fullRun = true;
            stamped = false;
            message = "";
            init();
        });
        button(width-54,5,48,tr("return_book"),this::onClose);
        if (finished()) return;
        var step = lesson.steps().get(index);
        prepare(step.action(), step.yaw());
        var choices = switch (step.action()) {
            case WALL, BRUSH, PAINT -> List.of(WALL, BRUSH, PAINT);
            case CELL, LOAD, OPEN -> List.of(CELL, LOAD, OPEN);
            case GOO, FEED, ORE -> List.of(GOO, FEED, ORE);
            case ROCK, GROW, HARVEST -> List.of(ROCK, GROW, HARVEST);
            case CLOSE -> List.of(CLOSE);
            default -> List.<Action>of();
        };
        int w = Math.min(99,(width-16)/3);
        int x = (width - w*choices.size())/2;
        for (var action : choices) {
            button(x+1,height-26,w-2,tr("action."+action.id()),() -> attempt(action));
            x += w;
        }
    }

    private void attempt(Action action) {
        if (finished()) return;
        if (action != expected()) {
            message = tr("wrong", tr("action."+expected().id()));
            return;
        }
        if (!perform(action)) {
            message = tr("mismatch");
            init();
            return;
        }
        index++;
        time = 20;
        message = "";
        if (finished() && fullRun) {
            stamped = data.stamp(id,lesson);
            if (!stamped) message = tr("failed");
        }
        task();
    }

    @Override public void tick() { if (time < 52) time++; }

    @Override public boolean mouseClicked(double x, double y, int button) {
        if (!finished() && panel != null && button == 0) {
            var action = clicked(x,y);
            if (action != null) { attempt(action); return true; }
        }
        return super.mouseClicked(x,y,button);
    }

    @Override public void renderBackground(GuiGraphics g, int mx, int my, float partial) {
        super.renderBackground(g, mx, my, partial);
        int count = lesson.steps().size();
        g.drawCenteredString(font,tr("practice")+"   "+Math.min(index+1,count)+" / "+count,width/2,10,0xffffeaae);
        int left = width/2 - 140;
        for (int i=0; i<count; i++) {
            int color = i < index ? 0xff87deb4 : i == index ? 0xffffce76 : 0xff58777c;
            g.fill(left+i*280/count,height-34,left+(i+1)*280/count-1,height-31,color);
        }
        if (finished()) {
            if (stamped) {
                com.mojang.blaze3d.systems.RenderSystem.enableBlend();
                g.blit(JDTE.id("textures/gui/journal/completed.png"),width-61,height-99,54,54,0,0,128,128,128,128);
            }
            g.drawCenteredString(font,stamped ? tr("earned") : fullRun ? message : tr("partial"),width/2,height-22,0xffffe191);
            return;
        }
        String prompt = lesson.steps().get(index).caption();
        var lines = font.split(Component.literal(prompt),width-16);
        for (int i=0; i<lines.size();i++) g.drawCenteredString(font,lines.get(i),width/2,
                height-37-(lines.size()-i)*11,0xfff8f6dd);
        if (cursor != null) g.drawCenteredString(font,tr("prompt"),width/2,height-20,0xffffdf9e);
        if (!message.isEmpty()) {
            int half = font.width(message)/2+7;
            g.fill(width/2-half,25,width/2+half,41,0xff773e37);
            g.drawCenteredString(font,message,width/2,29,0xffffe4a1);
        }
    }
}
