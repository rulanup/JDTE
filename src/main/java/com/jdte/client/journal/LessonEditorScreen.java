package com.jdte.client.journal;

import com.jdte.client.journal.JournalLesson.Step;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.ConfirmScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

import static com.jdte.client.journal.JournalScreen.tr;

final class LessonEditorScreen extends Screen {
    private final JournalLibrary.Article article;
    private final JournalData data;
    private final List<Step> original;
    private final List<Step> steps = new ArrayList<>();
    private List<Step> saved;
    private int selected, first, left, top, span, rows;
    private String status = "";

    LessonEditorScreen(JournalLibrary.Article article, JournalLesson source, JournalData data) {
        super(Component.literal(article.title()));
        this.article = article;
        this.data = data;
        original = source == null ? List.of() : source.steps();
        steps.addAll(original);
        var draft = data.drafts.get(article.id());
        if (draft != null) {
            try {
                var lesson = JournalLesson.read(draft, chinese());
                steps.clear();
                steps.addAll(lesson.steps());
            } catch (RuntimeException ex) { status = tr("bad_json"); }
        }
        saved = List.copyOf(steps);
    }

    private boolean chinese() {
        return net.minecraft.client.Minecraft.getInstance().options.languageCode.startsWith("zh");
    }

    private void button(String label, int x, int y, int w, Runnable action) {
        addRenderableWidget(Button.builder(Component.literal(label), b -> action.run()).bounds(x,y,w,18).build());
    }

    private void edit(String value, int x, int y, int w, int field) {
        var box = addRenderableWidget(new EditBox(font, x, y, w, 17, Component.literal(value)));
        box.setMaxLength(field < 2 ? 120 : 3);
        if (field >= 2) box.setFilter(s -> s.matches("[0-9]{0,3}"));
        box.setValue(value);
        box.moveCursorToStart(false);
        int pos = selected;
        box.setResponder(v -> {
            var old = steps.get(pos);
            int number = field < 2 || v.isEmpty() ? -1 : Integer.parseInt(v);
            steps.set(pos, new Step(old.action(), field == 0 ? v : old.zh(), field == 1 ? v : old.en(),
                    field == 2 ? number : old.ticks(), field == 3 ? number : old.yaw(), chinese()));
            status = "";
        });
    }

    private void select(int next) {
        selected = Math.clamp(next, 0, Math.max(0, steps.size()-1));
        first = Math.clamp(first, Math.max(0, selected-rows+1), selected);
        clearWidgets();
        setFocused(null);
        init();
    }

    @Override protected void init() {
        span = Math.min(484, width-16);
        rows = Math.clamp((height-88)/21, 6, 10);
        left = (width-span)/2;
        top = height/2 - rows*21/2;
        first = Math.clamp(first, Math.max(0,selected-rows+1), Math.min(selected, Math.max(0,steps.size()-rows)));
        int w = span/3;
        for (int i = 0; i < rows && i+first < steps.size(); i++) {
            int n = first+i;
            String label = (n+1)+"  "+tr("action."+steps.get(n).action().id());
            button(font.plainSubstrByWidth(label,w-10), left,top+i*21,w-3, () -> select(n));
        }
        int x = left+w+7, right = left+span-6, size = right-x;
        if (!steps.isEmpty()) {
            var step = steps.get(selected);
            edit(step.zh(), x,top+16,size,0);
            edit(step.en(), x,top+49,size,1);
            edit(""+step.ticks(), x,top+82,size/2-3,2);
            edit(""+step.yaw(), x+size/2+3,top+82,size/2-3,3);
            button("↑",x,top+105,23,() -> move(-1));
            button("↓",x+25,top+105,23,() -> move(1));
            int half = (size-52)/2;
            button(tr("duplicate"),x+51,top+105,half,() -> {
                if (steps.size() < JournalLesson.LIMIT) { steps.add(selected, steps.get(selected)); select(selected+1); }
            });
            button(tr("remove"),x+53+half,top+105,half,() -> { steps.remove(selected); select(selected); });
        }
        int stride = span/6, y = top+rows*21+14;
        button(tr("record"),left,y,stride-2,() -> minecraft.pushGuiLayer(new LessonRecorderScreen(article.title(), this::replace)));
        button(tr("restore"),left+stride,y,stride-2,() -> replace(original));
        button(tr("paste"),left+2*stride,y,stride-2,this::paste);
        button(tr("export"),left+3*stride,y,stride-2,() -> {
            if (!valid()) return;
            minecraft.keyboardHandler.setClipboard(JournalLesson.export(steps).toString());
            status = tr("copied");
        });
        button(tr("test"),left+4*stride,y,stride-2,() -> {
            if (valid()) minecraft.pushGuiLayer(new JournalLessonScreen(article.title(),new JournalLesson(List.copyOf(steps))));
        });
        button(tr("save_draft"),left+5*stride,y,stride-2,() -> {
            if (!valid()) return;
            if (data.draft(article.id(), new JournalLesson(List.copyOf(steps)))) {
                saved = List.copyOf(steps);
                status = tr("saved");
            } else status = tr("failed");
        });
        button("×",left+span-21,top-27,21,this::onClose);
    }

    private void move(int by) {
        int next = Math.clamp(selected+by, 0, steps.size()-1);
        Collections.swap(steps, selected, next);
        select(next);
    }

    private void replace(List<Step> value) {
        steps.clear();
        steps.addAll(value);
        status = "";
        select(0);
    }

    private void paste() {
        try {
            replace(JournalLesson.read(minecraft.keyboardHandler.getClipboard(), chinese()).steps());
        } catch (RuntimeException ex) { status = tr("bad_json"); }
    }

    private boolean valid() {
        int invalid = JournalLesson.invalidStep(steps);
        if (invalid < 0) return true;
        status = tr("invalid", invalid+1);
        select(invalid);
        return false;
    }

    @Override public boolean mouseScrolled(double x, double y, double dx, double dy) {
        if (dy != 0) select(selected-(int)Math.signum(dy));
        return true;
    }

    @Override public void onClose() {
        if (steps.equals(saved)) minecraft.popGuiLayer();
        else minecraft.pushGuiLayer(new ConfirmScreen(discard -> {
            minecraft.popGuiLayer();
            if (discard) minecraft.popGuiLayer();
        }, Component.literal(tr("unsaved")), title));
    }

    @Override public void renderBackground(GuiGraphics g, int mx, int my, float partial) {
        g.fillGradient(0,0,width,height,0xff132c40,0xff204a51);
        int x = left+span/3+7;
        g.fill(x-5,top-3,left+span,top+rows*21-2,0xfff7efd8);
        g.drawString(font, title.getString()+(steps.equals(saved) ? "" : "  *"), left, top-21,0xffffdf9e,false);
        if (steps.isEmpty()) g.drawWordWrap(font,Component.literal(tr("empty_script")),x,top+11,span/2,0xff204552);
        else {
            g.renderOutline(left-2,top+(selected-first)*21-2,span/3+1,22,0xffffcf69);
            g.drawString(font,"中文",x,top+3,0xff204552,false);
            g.drawString(font,"English",x,top+36,0xff204552,false);
            g.drawString(font,tr("duration"),x,top+69,0xff204552,false);
            g.drawString(font,tr("yaw"),x+(left+span-6-x)/2+3,top+69,0xff204552,false);
            if (rows >= 8) {
                var caption = steps.get(selected).caption();
                var lines = font.split(Component.literal(caption),left+span-8-x);
                for (int i=0; i<Math.min(lines.size(),(rows*21-137)/11); i++)
                    g.drawString(font,lines.get(i),x,top+132+i*11,0xff206c67,false);
            }
        }
        g.drawCenteredString(font,status,width/2,top+rows*21+1,0xffffdc87);
    }
}
