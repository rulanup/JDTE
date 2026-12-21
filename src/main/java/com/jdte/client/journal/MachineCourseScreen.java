package com.jdte.client.journal;

import com.jdte.common.journal.MachineCourse;
import java.util.List;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import static com.jdte.client.journal.JournalScreen.tr;

final class MachineCourseScreen extends Screen {
    private final List<MachineCourse> choices;
    private final int mode;
    private final JournalData data;
    private int index;
    private Button replay;

    private void refreshReplay() {
        if (replay != null) {
            replay.active = java.nio.file.Files.isRegularFile(BrushLessonTrace.path(id()));
            replay.setMessage(Component.literal(tr(replay.active ? "live.replay" : "live.missing")));
        }
    }

    private String id() { return choices.isEmpty() ? "glow-goo" : choices.get(index).id(); }

    MachineCourseScreen(List<MachineCourse> choices, int mode, JournalData data) {
        super(Component.literal(tr(mode == 0 ? "live.start" : "practice")));
        this.choices = choices;
        this.mode = mode;
        this.data = data;
    }

    @Override protected void init() {
        int x = width/2, y = height/2;
        if (choices.size() > 1) {
            addRenderableWidget(Button.builder(Component.literal("‹"), b -> cycle(-1)).bounds(x-126,y-47,20,20).build());
            addRenderableWidget(Button.builder(Component.literal("›"), b -> cycle(1)).bounds(x+106,y-47,20,20).build());
        }
        if (mode == 0) {
            replay = addRenderableWidget(Button.builder(Component.empty(), b -> minecraft.pushGuiLayer(new LessonReplayScreen(id())))
                    .bounds(x+4,y+68,102,20).build());
            refreshReplay();
            addRenderableWidget(Button.builder(Component.literal(tr("live.record")), b -> ClassroomEvents.confirm(id(),0,true))
                    .bounds(x-106,y+68,102,20).build());
        }
        addRenderableWidget(Button.builder(title, b -> ClassroomEvents.confirm(id(),mode))
                .bounds(x-106,y+44,102,20).build());
        addRenderableWidget(Button.builder(Component.literal(tr("return_book")), b -> onClose())
                .bounds(x+4,y+44,102,20).build());
    }

    private void cycle(int delta) { index = Math.floorMod(index+delta,choices.size()); refreshReplay(); }

    @Override public void onClose() { minecraft.popGuiLayer(); }

    @Override public void render(GuiGraphics g, int mx, int my, float partial) {
        int x = width/2, y = height/2;
        var course = choices.isEmpty() ? null : choices.get(index);
        g.fill(x-136,y-78,x+136,y+94,0xfff7edce);
        g.fill(x-136,y-78,x+136,y-56,0xff295864);
        g.drawCenteredString(font,title.getString()+"   "+(index+1)+" / "+Math.max(1,choices.size())
                +(data.liveStamped(id()) ? "  ✓" : ""),x,y-71,0xffffe7a9);
        if (course == null) {
            var brush = com.jdte.setup.JDTEItems.GLOW_GOO_BRUSH.get();
            g.renderItem(brush.getDefaultInstance(),x-8,y-25);
            g.drawWordWrap(font,Component.literal(tr("live.task")),x-112,y+4,224,0xff295864);
            super.render(g,mx,my,partial);
            return;
        }
        String name = font.plainSubstrByWidth(course.block().getName().getString(),202);
        g.drawString(font,name,x-font.width(name)/2,y-41,0xff203f55,false);
        int start = x - 8 - course.inputs()*12;
        g.renderItem(course.block().asItem().getDefaultInstance(),start,y-21);
        for (int i=0;i<course.inputs();i++) g.renderItem(course.material(i).getDefaultInstance(),start+24*(i+1),y-21);
        g.drawWordWrap(font,MachineLesson.goal(course),x-112,y+4,224,0xff295864);
        super.render(g,mx,my,partial);
    }

    @Override public void renderBackground(GuiGraphics g,int mx,int my,float partial) {}
}
