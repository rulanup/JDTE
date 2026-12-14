package com.jdte.client.journal;

import com.google.gson.Gson;
import com.mojang.blaze3d.pipeline.TextureTarget;
import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.logging.LogUtils;
import java.awt.image.BufferedImage;
import java.io.*;
import java.nio.file.*;
import java.util.ArrayList;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.zip.*;
import javax.imageio.ImageIO;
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
    private final ArrayList<byte[]> images = new ArrayList<>();
    private final AtomicInteger pending = new AtomicInteger();
    private CompletableFuture<Void> tail = CompletableFuture.completedFuture(null);
    private TextureTarget target;
    private int last = -2, image = -1, bytes;
    private volatile boolean failed;
    private final Path path;

    static Path path(String course) {
        var mc = Minecraft.getInstance();
        return mc.gameDirectory.toPath().resolve("jdte/journal/recordings").resolve(mc.player.getUUID().toString())
                .resolve(course + "-v2.zip");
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
        if (frames.size()-last < 2 && frame.input.isEmpty()) return;
        last = frames.size();
        var source = mc.getMainRenderTarget();
        int read = GL30.glGetInteger(GL30.GL_READ_FRAMEBUFFER_BINDING);
        int draw = GL30.glGetInteger(GL30.GL_DRAW_FRAMEBUFFER_BINDING);
        try {
            if (target == null) {
                double scale = Math.min(1,Math.min(848d/source.width,480d/source.height));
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
            var rgb = new BufferedImage(w,h,BufferedImage.TYPE_INT_RGB);
            int[] data = ((java.awt.image.DataBufferInt)rgb.getRaster().getDataBuffer()).getData();
            for (int y=0,i=0;y<h;y++) for (int x=0;x<w;x++) {
                int abgr = pixels.getPixelRGBA(x,y);
                data[i++] = ((abgr & 255)<<16) | (abgr & 0xff00) | ((abgr>>16)&255);
            }
            var output = new ByteArrayOutputStream();
            if (!ImageIO.write(rgb,"jpeg",output)) throw new IOException("No JPEG encoder");
            bytes += output.size();
            if (bytes > 32*1024*1024) failed = true;
            else images.add(output.toByteArray());
        } catch (IOException | RuntimeException ex) {
            failed = true;
            LogUtils.getLogger().warn("Cannot encode workshop",ex);
        } finally { pending.decrementAndGet(); }
    }

    void finish(boolean complete) {
        if (target != null) target.destroyBuffers();
        if (!complete) { failed = true; return; }
        tail.thenRunAsync(() -> {
            Path tmp = null;
            try {
                if (failed || images.isEmpty()) throw new IOException("Incomplete or oversized recording");
                Files.createDirectories(path.getParent());
                tmp = Files.createTempFile(path.getParent(),"lesson-",".part");
                try (var zip = new ZipOutputStream(new BufferedOutputStream(Files.newOutputStream(tmp)))) {
                    zip.putNextEntry(new ZipEntry("trace.json"));
                    zip.write(JSON.toJson(frames).getBytes(java.nio.charset.StandardCharsets.UTF_8));
                    zip.closeEntry();
                    zip.setLevel(0);
                    for (int i=0;i<images.size();i++) {
                        zip.putNextEntry(new ZipEntry(i+".jpg"));
                        zip.write(images.get(i));
                        zip.closeEntry();
                    }
                }
                try { Files.move(tmp,path,StandardCopyOption.REPLACE_EXISTING,StandardCopyOption.ATOMIC_MOVE); }
                catch (AtomicMoveNotSupportedException unsupported) { Files.move(tmp,path,StandardCopyOption.REPLACE_EXISTING); }
                notifyPlayer("saved");
            } catch (IOException | RuntimeException ex) {
                LogUtils.getLogger().warn("Cannot save workshop replay",ex);
                notifyPlayer("failed");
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
