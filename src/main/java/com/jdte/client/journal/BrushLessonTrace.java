package com.jdte.client.journal;

import com.google.gson.Gson;
import com.mojang.blaze3d.pipeline.TextureTarget;
import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.logging.LogUtils;
import java.io.*;
import java.nio.file.*;
import java.util.ArrayList;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.zip.*;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import org.lwjgl.opengl.GL30;

/** Opt-in local recording. Only detached images and immutable samples cross the render thread boundary. */
final class BrushLessonTrace {
    record Frame(double x, double y, double z, float yaw, float pitch, int slot, long hit, String face,
                 String stage, String screen, int cursorX, int cursorY, String input, int checkpoint, int image) {}
    static final int LIMIT = 2400;
    private static final Gson JSON = new Gson();
    private final ArrayList<Frame> frames = new ArrayList<>();
    private final LessonFrames encoder = new LessonFrames();
    private Path tmp;
    private ZipOutputStream zip;
    private int written;
    private final AtomicInteger pending = new AtomicInteger();
    private CompletableFuture<Void> tail = CompletableFuture.completedFuture(null);
    private TextureTarget target;
    private int last = -2, image = -1;
    private volatile boolean failed;
    private final Path path;

    static Path path(String course) {
        var mc = Minecraft.getInstance();
        return mc.gameDirectory.toPath().resolve("jdte/journal/recordings").resolve(mc.player.getUUID().toString())
                .resolve(course + (JournalData.revisedLesson(course) ? "-v3.zip" : "-v2.zip"));
    }

    BrushLessonTrace(String course) { path = path(course); }

    void sample(BrushLesson host) {
        if (failed || frames.size() >= LIMIT) { failed = true; return; }
        var mc = host.mc;
        var player = mc.player;
        var hit = mc.hitResult instanceof BlockHitResult b && b.getType() == HitResult.Type.BLOCK ? b : null;
        var pointer = host.pointer;
        String stage = host.machine == null ? host.step.name() : host.machine.stage();
        int checkpoint = host.machine != null ? host.machine.checkpoint() : switch(host.step) {
            case READY, SELECT -> 0;
            case AIM_AIR, OPEN, ADJUST, SYNC -> 2;
            default -> 3;
        };
        frames.add(new Frame(player.getX(),player.getY(),player.getZ(),player.getYRot(),player.getXRot(),
                player.getInventory().selected,hit == null ? 0 : hit.getBlockPos().asLong(),
                hit == null ? "" : hit.getDirection().getName(),stage,
                mc.screen == null ? "" : mc.screen.getClass().getSimpleName(),
                pointer.screen == null ? -1 : pointer.x,pointer.screen == null ? -1 : pointer.y,
                host.action,checkpoint,image));
    }

    void capture(Minecraft mc) {
        if (failed || frames.isEmpty() || last == frames.size() || pending.get() >= 3) return;
        var frame = frames.getLast();
        int interval = target != null && target.width * target.height > 1280 * 720 ? 3 : 2;
        if (frames.size()-last < interval && frame.input.isEmpty()) return;
        last = frames.size();
        var source = mc.getMainRenderTarget();
        int read = GL30.glGetInteger(GL30.GL_READ_FRAMEBUFFER_BINDING);
        int draw = GL30.glGetInteger(GL30.GL_DRAW_FRAMEBUFFER_BINDING);
        try {
            if (target == null) {
                double scale = Math.min(1,Math.min((double)LessonFrames.WIDTH/source.width,(double)LessonFrames.HEIGHT/source.height));
                target = new TextureTarget(Math.max(1,(int)(source.width*scale)),Math.max(1,(int)(source.height*scale)),
                        false,Minecraft.ON_OSX);
            }
            GL30.glBindFramebuffer(GL30.GL_READ_FRAMEBUFFER,source.frameBufferId);
            GL30.glBindFramebuffer(GL30.GL_DRAW_FRAMEBUFFER,target.frameBufferId);
            GL30.glBlitFramebuffer(0,0,source.width,source.height,0,0,target.width,target.height,
                    GL30.GL_COLOR_BUFFER_BIT,GL30.GL_LINEAR);
            var pixels = Screenshot.takeScreenshot(target);
            pending.incrementAndGet();
            image++;
            frames.set(last-1,new Frame(frame.x,frame.y,frame.z,frame.yaw,frame.pitch,frame.slot,
                    frame.hit,frame.face,frame.stage,frame.screen,frame.cursorX,frame.cursorY,frame.input,frame.checkpoint,image));
            tail = tail.thenRunAsync(() -> encode(pixels),Util.ioPool());
        } catch (RuntimeException ex) {
            failed = true;
            LogUtils.getLogger().warn("Cannot capture workshop",ex);
        } finally {
            GL30.glBindFramebuffer(GL30.GL_READ_FRAMEBUFFER,read);
            GL30.glBindFramebuffer(GL30.GL_DRAW_FRAMEBUFFER,draw);
        }
    }

    private void encode(NativeImage pixels) {
        try (pixels) {
            if (failed) return;
            int w = pixels.getWidth(), h = pixels.getHeight();
            if (zip == null) {
                Files.createDirectories(path.getParent());
                tmp = Files.createTempFile(path.getParent(),"lesson-",".part");
                zip = new ZipOutputStream(new BufferedOutputStream(Files.newOutputStream(tmp)));
                zip.setLevel(2);
            }
            byte[] rgb = new byte[3*w*h];
            for (int y=0,i=0;y<h;y++) for (int x=0;x<w;x++) {
                int abgr = pixels.getPixelRGBA(x,y);
                rgb[i++] = (byte) abgr;
                rgb[i++] = (byte) (abgr >> 8);
                rgb[i++] = (byte) (abgr >> 16);
            }
            encoder.write(zip, written++, w, h, rgb);
        } catch (IOException | RuntimeException ex) {
            failed = true;
            LogUtils.getLogger().warn("Cannot encode workshop",ex);
        } finally { pending.decrementAndGet(); }
    }

    void finish(boolean complete) {
        if (target != null) target.destroyBuffers();
        if (!complete) failed = true;
        tail.thenRunAsync(() -> {
            try {
                try (var stream = zip) {
                    if (!complete) return;
                    if (failed || written == 0 || written != image+1) throw new IOException("Incomplete recording");
                    stream.putNextEntry(new ZipEntry("trace.json"));
                    stream.write(JSON.toJson(frames).getBytes(java.nio.charset.StandardCharsets.UTF_8));
                    stream.closeEntry();
                }
                try { Files.move(tmp,path,StandardCopyOption.REPLACE_EXISTING,StandardCopyOption.ATOMIC_MOVE); }
                catch (AtomicMoveNotSupportedException unsupported) { Files.move(tmp,path,StandardCopyOption.REPLACE_EXISTING); }
                tmp = null;
                notifyPlayer("saved");
            } catch (IOException | RuntimeException ex) {
                LogUtils.getLogger().warn("Cannot save workshop replay",ex);
                if (complete) notifyPlayer("failed");
            } finally {
                if (tmp != null) try { Files.deleteIfExists(tmp); } catch (IOException ignored) {}
            }
        },Util.ioPool());
    }

    private static void notifyPlayer(String status) {
        var mc = Minecraft.getInstance();
        mc.execute(() -> {
            if (mc.player != null) mc.player.displayClientMessage(net.minecraft.network.chat.Component.translatable(
                    "jdte.journal.live.record."+status),false);
        });
    }
}
