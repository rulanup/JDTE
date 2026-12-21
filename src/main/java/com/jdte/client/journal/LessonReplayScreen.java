package com.jdte.client.journal;

import com.google.gson.Gson;
import com.mojang.logging.LogUtils;
import java.io.*;
import java.nio.file.Path;
import java.util.concurrent.CompletableFuture;
import java.util.zip.ZipFile;
import javax.imageio.ImageIO;
import net.minecraft.Util;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import org.lwjgl.glfw.GLFW;
import static com.jdte.client.journal.JournalScreen.tr;

/** The player and current world are never used as playback targets. Only Practice opens a visit confirmation. */
final class LessonReplayScreen extends Screen {
    private record Picture(int id, int w, int h, int[] pixels) {}
    private final LessonFrames decoder = new LessonFrames();
    private boolean rgb;
    private final String course;
    private final Path path;
    private final net.minecraft.client.multiplayer.ClientLevel original;
    private BrushLessonTrace.Frame[] frames;
    private CompletableFuture<Picture> decode;
    private int shown = -1, frame;
    private int rate = 2, half;
    private boolean paused, failed, closed;
    private DynamicTexture texture;
    private ResourceLocation location;
    private Button practice, play, speed;

    LessonReplayScreen(String course) {
        super(Component.literal(tr("live.replay")));
        this.course = course;
        path = BrushLessonTrace.path(course);
        original = net.minecraft.client.Minecraft.getInstance().level;
    }

    private static byte[] read(Path path,String entry,int limit) throws IOException {
        try (var zip = new ZipFile(path.toFile())) {
            var item = zip.getEntry(entry);
            if (item == null || item.getSize() <= 0 || item.getSize() > limit) throw new IOException("Bad replay entry");
            try (var stream = zip.getInputStream(item)) { return stream.readNBytes(limit); }
        }
    }

    private BrushLessonTrace.Frame[] load() {
        try {
            try (var zip = new ZipFile(path.toFile())) { rgb = zip.getEntry("0.rgb") != null; }
            var json = new String(read(path,"trace.json",1024*1024),java.nio.charset.StandardCharsets.UTF_8);
            var track = new Gson().fromJson(json,BrushLessonTrace.Frame[].class);
            if (track == null || track.length == 0 || track.length > BrushLessonTrace.LIMIT) throw new IOException();
            for (var f : track) if (f == null || f.stage() == null || f.input() == null || f.image() < -1
                    || f.image() >= track.length) throw new IOException();
            return track;
        } catch (IOException | RuntimeException e) {
            LogUtils.getLogger().warn("Unreadable workshop recording",e);
            return null;
        }
    }

    private Picture picture(int id) {
        if (rgb) {
            try (var zip = new ZipFile(path.toFile())) {
                var img = decoder.read(zip,id);
                return new Picture(id,img.width(),img.height(),img.argb());
            } catch (IOException | RuntimeException e) { return null; }
        }
        // Legacy local JPEG archives.
        try (var stream = new javax.imageio.stream.MemoryCacheImageInputStream(
                new ByteArrayInputStream(read(path,id+".jpg",1024*1024)))) {
            var reader = ImageIO.getImageReadersByFormatName("jpeg").next();
            try {
                reader.setInput(stream);
                int w = reader.getWidth(0), h = reader.getHeight(0);
                if (w < 1 || h < 1 || w > 848 || h > 480) throw new IOException();
                return new Picture(id,w,h,reader.read(0).getRGB(0,0,w,h,null,0,w));
            } finally { reader.dispose(); }
        } catch (IOException | RuntimeException e) { return null; }
    }

    private Button button(String text,int x,int w,Runnable action) {
        return addRenderableWidget(Button.builder(Component.literal(text),b -> action.run())
                .bounds(x,height-24,w,19).build());
    }

    @Override protected void init() {
        int x = width/2-145;
        button(" |‹ ",x,30,() -> chapter(-1));
        play = button("",x+32,54,this::toggle);
        button(" ›| ",x+88,30,() -> chapter(1));
        speed = button(rate*.5+"×",x+120,42,() -> {
            rate = rate == 4 ? 1 : rate*2;
            speed.setMessage(Component.literal(rate*.5+"×"));
        });
        practice = button("",x+164,100,() -> {
            pause(true);
            ClassroomEvents.confirm(course,checkpoint());
        });
        button("×",x+266,24,this::onClose);
        pause(paused);
        if (frames == null && !failed) {
            practice.active = false;
            CompletableFuture.supplyAsync(this::load,Util.ioPool()).thenAcceptAsync(track -> {
                if (closed) return;
                frames = track;
                failed = track == null;
                if (!failed) seek(0);
            },minecraft);
        } else if (!failed) seek(frame);
        else practice.active = false;
    }

    private int checkpoint() {
        int checkpoint = frames[frame].checkpoint();
        var machine = com.jdte.common.journal.MachineCourse.find(course);
        if (machine != null && machine.task() != com.jdte.common.journal.MachineCourse.Task.SOLAR
                && checkpoint == com.jdte.common.network.data.WorkshopPayload.PLACED) return checkpoint;
        return course.equals("glow-goo") && (checkpoint == 2 || checkpoint == 3) ? checkpoint : 1;
    }

    private void seek(int value) {
        if (frames == null || failed) return;
        frame = Math.clamp(value,0,frames.length-1);
        practice.active = true;
        practice.setMessage(Component.literal(tr("live.from."+checkpoint())));
    }

    private void chapter(int dir) {
        if (frames == null) return;
        pause(true);
        int i = frame;
        while (i+dir >= 0 && i+dir < frames.length && frames[i+dir].stage().equals(frames[frame].stage())) i += dir;
        i = Math.clamp(i+dir,0,frames.length-1);
        if (dir < 0) while (i > 0 && frames[i-1].stage().equals(frames[i].stage())) i--;
        seek(i);
    }

    private void pause(boolean value) {
        paused = value;
        play.setMessage(Component.literal(tr(value ? "resume" : "pause")));
    }

    private void toggle() {
        if (frames != null && frame == frames.length-1) seek(0);
        pause(!paused);
    }

    @Override public void tick() {
        if (minecraft.level != original || minecraft.player == null || !minecraft.player.isAlive()) { onClose(); return; }
        if (frames == null || failed || paused || shown < 0 || !minecraft.isWindowActive()) return;
        half += rate;
        seek(frame + half/2);
        half %= 2;
        if (frame == frames.length-1) pause(true);
    }

    @Override public boolean keyPressed(int key,int scan,int mods) {
        switch (key) {
            case GLFW.GLFW_KEY_SPACE -> toggle();
            case GLFW.GLFW_KEY_LEFT, GLFW.GLFW_KEY_RIGHT -> {
                pause(true);
                seek(frame+(key == GLFW.GLFW_KEY_LEFT ? -1 : 1));
            }
            default -> { return super.keyPressed(key,scan,mods); }
        }
        return true;
    }

    @Override public boolean mouseClicked(double x,double y,int button) {
        if (frames != null && button == 0 && y >= height-37 && y < height-25) {
            pause(true);
            seek((int)((x-8)*frames.length/(width-16)));
            return true;
        }
        return super.mouseClicked(x,y,button);
    }

    private void upload(Picture p) {
        if (texture == null) {
            texture = new DynamicTexture(p.w,p.h,false);
            location = minecraft.getTextureManager().register("jdte_lesson",texture);
        }
        var pixels = texture.getPixels();
        if (pixels == null || pixels.getWidth()!=p.w || pixels.getHeight()!=p.h) { failed = true; return; }
        for (int y=0,i=0;y<p.h;y++) for (int x=0;x<p.w;x++) {
            int rgb = p.pixels[i++];
            pixels.setPixelRGBA(x,y,(rgb & 0xff00ff00) | ((rgb & 255)<<16) | ((rgb>>16)&255));
        }
        texture.upload();
        shown = p.id;
    }

    @Override public void renderBackground(GuiGraphics g,int mx,int my,float partial) {}

    @Override public void render(GuiGraphics g,int mx,int my,float partial) {
        g.fill(0,0,width,height,0xff0e1d26);
        if (frames != null && !failed) {
            int want = Math.max(0,frames[frame].image());
            if (decode != null && decode.isDone()) {
                var picture = decode.getNow(null);
                if (picture == null) { failed = true; practice.active = false; }
                else if (!paused || picture.id == want) upload(picture);
                decode = null;
            }
            if (!failed && shown != want && decode == null)
                decode = CompletableFuture.supplyAsync(() -> picture(want),Util.ioPool());
            if (texture != null && !failed) {
                var pixels = texture.getPixels();
                float scale = Math.min((float)width/pixels.getWidth(),(height-54f)/pixels.getHeight());
                int w = Math.round(pixels.getWidth()*scale), h = Math.round(pixels.getHeight()*scale);
                g.blit(location,(width-w)/2,15+(height-54-h)/2,w,h,0,0,pixels.getWidth(),pixels.getHeight(),
                        pixels.getWidth(),pixels.getHeight());
            }
            g.fill(8,height-33,width-8,height-30,0xff43626e);
            g.fill(8,height-33,8+(width-16)*(frame+1)/frames.length,height-30,0xffffc561);
            String status = tr("live.readonly")+"  "+(frame+1)+"/"+frames.length;
            g.drawString(font,font.plainSubstrByWidth(status,width-12),6,4,0xfff7edce,false);
        }
        if (failed || shown < 0) g.drawCenteredString(font,tr(failed ? "live.bad" : "live.loading"),width/2,height/2,0xffffce70);
        super.render(g,mx,my,partial);
    }

    @Override public void removed() {
        closed = true;
        if (location != null) minecraft.getTextureManager().release(location);
        frames = null;
        texture = null;
        location = null;
        super.removed();
    }
}
