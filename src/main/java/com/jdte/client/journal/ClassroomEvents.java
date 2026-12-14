package com.jdte.client.journal;

import com.jdte.JDTE;
import com.jdte.common.network.data.WorkshopPayload;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.ConfirmScreen;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.network.chat.Component;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.InputEvent;
import net.neoforged.neoforge.client.event.ScreenEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import org.lwjgl.glfw.GLFW;

/** Only a locally requested visit on this connection may drive the real player's input. */
public final class ClassroomEvents {
    private static ClientPacketListener connection;
    private static int visit;
    private static int wait;
    private static boolean ready;
    private static BrushLesson lesson;
    private static String course;
    private static int mode;
    private static boolean recording;

    public static void frame(net.neoforged.neoforge.client.event.RenderFrameEvent.Post event) {
        if (lesson != null) lesson.capture();
    }

    private ClassroomEvents() {}

    public static void key(InputEvent.Key e) {
        if (lesson != null) lesson.controlKey(e.getKey(), e.getAction());
    }

    public static void mouse(InputEvent.MouseButton.Pre e) {
        if (lesson != null) lesson.mouseControl(e.getAction());
    }

    public static void screen(ScreenEvent.Render.Pre e) {
        if (lesson != null) LessonPointer.render(e);
    }

    public static void beforeTick(ClientTickEvent.Pre event) {
        if (lesson != null) lesson.tick();
    }

    static BrushLesson current() { return lesson; }

    static void confirm(String id,int start) { confirm(id,start,false); }

    static void confirm(String id, int start, boolean record) {
        var mc = Minecraft.getInstance();
        var original = mc.level;
        if (original == null || connection != null) return;
        mc.pushGuiLayer(new ConfirmScreen(yes -> {
            mc.popGuiLayer();
            if (!yes || mc.level != original || mc.player == null) return;
            mc.setScreen(null);
            course = id;
            mode = start;
            recording = record;
            start(mc);
        }, Component.translatable("jdte.journal.live.title"), Component.translatable(record ? "jdte.journal.live.record.confirm" : "jdte.journal.live.confirm")));
    }

    static void start(Minecraft mc) {
        if (connection != null || mc.getConnection() == null) return;
        connection = mc.getConnection();
        wait = 0;
        ready = false;
        PacketDistributor.sendToServer(new WorkshopPayload(++visit, WorkshopPayload.ENTER, course, mode));
    }

    public static void receive(WorkshopPayload packet) {
        var mc = Minecraft.getInstance();
        if (connection == null || mc.getConnection() != connection || packet.visit() != visit) return;
        switch (packet.action()) {
            case WorkshopPayload.READY -> ready = true;
            case WorkshopPayload.VERIFIED -> {
                if (lesson != null) lesson.verified();
                if (lesson != null && mode == WorkshopPayload.PRACTICE && lesson.manual()) completeLiveLesson(mc);
            }
            case WorkshopPayload.CLOSED, WorkshopPayload.FAILED -> {
                if (packet.action() == WorkshopPayload.FAILED && mc.player != null)
                    mc.player.displayClientMessage(Component.translatable("jdte.journal.live.error"), false);
                clear();
            }
        }
    }

    private static void completeLiveLesson(Minecraft mc) {
        if (mc.player == null) return;
        var path = mc.gameDirectory.toPath().resolve("jdte/journal").resolve(mc.player.getUUID() + ".json");
        var data = JournalData.load(path);
        data.completeLive(course, JournalData.liveVersion(course));
        mc.player.displayClientMessage(Component.translatable(data.save() ? "jdte.journal.earned" : "jdte.journal.live.unsaved"), false);
    }

    private static void clear() {
        if (lesson != null) {
            lesson.stop();
            lesson.endTick();
            lesson = null;
        }
        ready = false;
        connection = null;
    }

    public static void tick(ClientTickEvent.Post event) {
        if (connection == null) return;
        var mc = Minecraft.getInstance();
        if (mc.getConnection() != connection || mc.level == null || mc.player == null) {
            clear();
            return;
        }
        if (lesson != null ? lesson.endTick() : ++wait > 600) {
            clear();
            PacketDistributor.sendToServer(new WorkshopPayload(visit, WorkshopPayload.LEAVE));
            return;
        }
        if (lesson != null || !ready || mc.screen != null || mc.getOverlay() != null) return;
        var key = mc.level.dimension().location();
        if (key.getNamespace().equals(JDTE.MODID) && key.getPath().startsWith("workshop/brush_"))
            lesson = new BrushLesson(mc, mode, course, recording);
    }
}
