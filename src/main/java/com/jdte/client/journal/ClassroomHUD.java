package com.jdte.client.journal;

import com.jdte.common.journal.BrushClassroom;

import com.mojang.blaze3d.vertex.PoseStack;
import java.util.Locale;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.client.event.RenderGuiEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import net.neoforged.neoforge.client.event.ScreenEvent;
import static com.jdte.client.journal.BrushLesson.Step;

public final class ClassroomHUD {
    private static final int PAPER = 0xffffefd4, GOLD = 0xffffce70, TEAL = 0xffa5e5d3, INK = 0xf0163040;
    private ClassroomHUD() {}

    public static void world(RenderLevelStageEvent e) {
        var lesson = ClassroomEvents.current();
        if (lesson == null || e.getStage() != RenderLevelStageEvent.Stage.AFTER_BLOCK_ENTITIES) return;
        BlockPos where = lesson.machine != null ? lesson.machine.target() : lesson.manual() ? null : switch (lesson.step) {
            case FIRST -> BrushClassroom.FIRST;
            case DIAGONAL -> BrushClassroom.LAST;
            default -> null;
        };
        if (where == null) return;
        PoseStack pose = e.getPoseStack();
        pose.pushPose();
        var camera = e.getCamera().getPosition();
        pose.translate(-camera.x,-camera.y,-camera.z);
        var source = Minecraft.getInstance().renderBuffers().bufferSource();
        var type = net.minecraft.client.renderer.RenderType.lines();
        LevelRenderer.renderLineBox(pose,source.getBuffer(type),new AABB(where).inflate(.008),.25f,1f,.88f,1f);
        source.endBatch(type);
        pose.popPose();
    }

    public static void hud(RenderGuiEvent.Post event) {
        var lesson = ClassroomEvents.current();
        if (lesson != null && Minecraft.getInstance().screen == null) draw(event.getGuiGraphics(),lesson,false);
    }

    public static void menu(ScreenEvent.Render.Post event) {
        var lesson = ClassroomEvents.current();
        if (lesson == null) return;
        var g = event.getGuiGraphics();
        if (lesson.manual() && lesson.machine != null) { lesson.machine.draw(g); return; }
        if (lesson.manual()) {
            g.fill(8, 8, Math.min(g.guiWidth()-8, 290), 27, INK);
            g.drawString(Minecraft.getInstance().font,label("takeover.hud"),14,14,PAPER,false);
            return;
        }
        if (event.getScreen() != lesson.pointer.screen) return;
        g.pose().pushPose();
        g.pose().translate(0,0,600);
        draw(g,lesson,true);
        var p = lesson.pointer;
        if (p.width > 0 && p.height > 0) {
            g.renderOutline(p.left-2,p.top-2,p.width+4,p.height+4,GOLD);
            if (p.clickAge < 9) {
                int radius = p.clickAge + 3;
                g.renderOutline(p.x-radius,p.y-radius,2*radius,2*radius,GOLD);
            }
        }
        // Pixel pointer with a dark keyline, independent of desktop cursor position.
        for (int i=0; i<10; i++) {
            int w = i<7 ? i+1 : 10-i;
            g.fill(p.x-1,p.y+i-1,p.x+w+1,p.y+i+2,0xff102633);
        }
        for (int i=0; i<10; i++) {
            int w = i<7 ? i+1 : 10-i;
            g.fill(p.x,p.y+i,p.x+w,p.y+i+1,p.clickAge<5 ? GOLD : PAPER);
        }
        g.pose().popPose();
    }
    private static String label(String key, Object... args) {
        return Component.translatable("jdte.journal.live."+key, args).getString();
    }

    private static int chapter(Step step) {
        return switch (step) {
            case READY, SELECT -> 1;
            case AIM_AIR, OPEN -> 2;
            case ADJUST, SYNC -> 3;
            case FIRST -> 4;
            case DIAGONAL -> 5;
            case CHECK, BACK, FINISH -> 6;
            default -> 7;
        };
    }

    private static void draw(GuiGraphics g, BrushLesson lesson, boolean menu) {
        if (lesson.machine != null) { lesson.machine.draw(g); return; }
        var mc = Minecraft.getInstance();
        var font = mc.font;
        if (lesson.manual()) {
            g.fill(5,5,Math.min(g.guiWidth()-4,325),35,INK);
            g.drawString(font,label("takeover.hud"),10,10,GOLD,false);
            g.drawString(font,label("task"),10,22,PAPER,false);
            return;
        }
        var step = lesson.step;
        int w = g.guiWidth(), h = g.guiHeight();
        int part = chapter(step);
        var p = lesson.pointer;
        String cue = step == Step.AIM_AIR && lesson.age >= 26 ? "open"
                : step == Step.FINISH && lesson.age >= 23 ? "intro_bag"
                : step == Step.ADJUST ? (lesson.age <= 63 ? "dim" : "save")
                : step.name().toLowerCase(Locale.ROOT);
        // On a short inventory screen the vanilla item tooltip can reach the bottom edge.
        boolean compact = menu && part == 7 && h < 345;
        var lines = font.split(Component.literal(label(cue)),compact ? 172 : Math.min(w-22,326));
        int top = compact ? 10 : menu ? h-13-lines.size()*11
                : h < 275 ? 64 : h-76-lines.size()*11;
        int half = lines.stream().mapToInt(font::width).max().orElse(0)/2+9;
        g.fill(w/2-half,top-5,w/2+half,top+lines.size()*11+2,INK);
        for (int i=0; i<lines.size();i++) g.drawCenteredString(font,lines.get(i),w/2,top+i*11,PAPER);
        int size = Math.min(162,w/2-8);
        int base = menu ? w/2-size/2 : 6;
        if (!compact) {
            g.fill(base,6,base+size,35,INK);
            g.drawString(font,"0"+part+" / 07",base+6,12,GOLD,false);
            g.drawString(font,font.plainSubstrByWidth(label("heading"),size-52),base+47,12,PAPER,false);
            int stride = (size-10)/7;
            for (int n=0;n<7;n++) {
                g.fill(base+6+n*stride,26,base+4+(n+1)*stride,29,n < part ? TEAL : 0xff476271);
            }
        }
        boolean tapped = lesson.key != null && lesson.keyAge <= 17;
        String binding = "";
        String verb = menu ? label("move") : label("aim");
        boolean upcoming = false;
        if (menu && p.clickAge < 14 || step == Step.SYNC && lesson.age < 14) {
            binding = label("gui");
            verb = label("tap");
        } else if (step == Step.FINISH && lesson.age < 22) {
            binding = label("wheel");
            verb = label(lesson.scroll > 0 ? "up" : "down");
        } else if (tapped) {
            binding = lesson.key.getTranslatedKeyMessage().getString();
            verb = label(lesson.held ? lesson.keyAge == 0 ? "hold" : "release" : "tap");
        } else if (step == Step.DONE && lesson.age < 17) {
            binding = "Esc";
            verb = label("tap");
        } else {
            // Show the next binding while the cursor settles, then light it up on the actual tick.
            var next = switch (step) {
                case READY -> mc.options.keyHotbarSlots[1];
                case AIM_AIR -> lesson.age >= 26 ? mc.options.keyAttack : null;
                case FIRST -> lesson.age >= 37 ? mc.options.keyUse : null;
                case DIAGONAL -> lesson.age >= 58 ? mc.options.keyUse : null;
                case FINISH -> mc.options.keyInventory;
                default -> null;
            };
            if (next != null) {
                binding = next.getTranslatedKeyMessage().getString();
                upcoming = true;
            } else if (menu && p.settled() && step != Step.EXIT) {
                binding = label("gui");
                upcoming = true;
            } else if (step == Step.SELECT || step == Step.CHECK || step == Step.SYNC
                    || step == Step.DONE || step == Step.EXIT || step == Step.BACK && lesson.age > 35) {
                verb = "";
            }
            if (upcoming) verb = label("next");
        }
        if (!menu) {
            String controls = lesson.manual() ? label("takeover.hud")
                    : label("controls", lesson.paused() ? label("paused") : String.format(Locale.ROOT, "%.1fx", lesson.playbackSpeed()));
            g.drawString(font,font.plainSubstrByWidth(controls,w-24),12,41,PAPER);
        }
        if (!verb.isEmpty()) {
            int y = menu ? 41 : w < 410 ? (h < 275 ? 90 : 55) : h-36;
            int len = font.width(verb)+12;
            int keyWidth = binding.isEmpty() ? 0 : font.width(binding)+12;
            g.fill(6,y,6+keyWidth+len,y+19,INK);
            if (keyWidth > 0) {
                g.fill(8,y+2,6+keyWidth,y+17,upcoming ? TEAL : GOLD);
                g.drawString(font,binding,13,y+5,0xff183042,false);
            }
            g.drawString(font,verb,12+keyWidth,y+5,PAPER,false);
        }
        if (tapped && !menu) {
            for (int i=0; i<2; i++) if (lesson.key == mc.options.keyHotbarSlots[i]) {
                g.renderOutline(w/2-91+20*i,h-22,22,22,GOLD);
            }
        }
    }
}
