package com.jdte.client.journal;

import java.io.ByteArrayOutputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.List;
import java.util.zip.GZIPOutputStream;
import com.jdte.client.screens.GlowGooScreen;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;

/** Small local action trace. It stores camera and interaction state, never rendered frames. */
final class BrushLessonTrace {
    private static final int LIMIT = 2400;
    private record Frame(int x, int y, int z, short yaw, short pitch, byte step, byte slot,
                         byte screen, short cursorX, short cursorY, short key, byte keyAge) {}
    private final List<Frame> frames = new ArrayList<>(LIMIT);
    private boolean saved;

    void capture(LocalPlayer player, BrushLesson.Step step, Minecraft mc, KeyState keyState) {
        if (frames.size() >= LIMIT) return;
        var pointer = ClassroomEvents.current() == null ? null : ClassroomEvents.current().pointer;
        int cursorX = pointer == null ? -1 : Math.round(pointer.x);
        int cursorY = pointer == null ? -1 : Math.round(pointer.y);
        byte screen = (byte) (mc.screen instanceof GlowGooScreen ? 1 : mc.screen instanceof net.minecraft.client.gui.screens.inventory.InventoryScreen ? 2 : 0);
        frames.add(new Frame((int) Math.round(player.getX() * 1000), (int) Math.round(player.getY() * 1000),
                (int) Math.round(player.getZ() * 1000), (short) Math.round(player.getYRot() * 100),
                (short) Math.round(player.getXRot() * 100), (byte) step.ordinal(),
                (byte) player.getInventory().selected, screen, (short) cursorX, (short) cursorY,
                keyState.keyCode(), (byte) Math.min(127, keyState.age())));
    }

    void save(Minecraft mc) {
        if (saved || frames.isEmpty()) return;
        saved = true;
        try {
            var folder = mc.gameDirectory.toPath().resolve("jdte/journal/recordings");
            Files.createDirectories(folder);
            var target = folder.resolve("glow_brush-v1.trace.gz");
            var temporary = folder.resolve("glow_brush-v1.trace.gz.tmp");
            try (var bytes = new ByteArrayOutputStream(); var gzip = new GZIPOutputStream(bytes);
                 var out = new DataOutputStream(gzip)) {
                out.writeInt(1);
                out.writeShort(frames.size());
                for (var frame : frames) {
                    out.writeInt(frame.x()); out.writeInt(frame.y()); out.writeInt(frame.z());
                    out.writeShort(frame.yaw()); out.writeShort(frame.pitch());
                    out.writeByte(frame.step()); out.writeByte(frame.slot()); out.writeByte(frame.screen());
                    out.writeShort(frame.cursorX()); out.writeShort(frame.cursorY());
                    out.writeShort(frame.key()); out.writeByte(frame.keyAge());
                }
                out.flush();
                Files.write(temporary, bytes.toByteArray());
            }
            try {
                Files.move(temporary, target, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
            } catch (IOException unsupported) {
                Files.move(temporary, target, StandardCopyOption.REPLACE_EXISTING);
            }
        } catch (IOException ex) {
            com.mojang.logging.LogUtils.getLogger().warn("Cannot save live lesson trace", ex);
        }
    }

    record KeyState(short keyCode, int age) {
        static KeyState of(net.minecraft.client.KeyMapping key, int age) {
            return key == null ? new KeyState((short) -1, 0)
                    : new KeyState((short) key.getKey().getValue(), age);
        }
    }
}
