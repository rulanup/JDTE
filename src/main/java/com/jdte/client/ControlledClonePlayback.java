package com.jdte.client;

import com.jdte.common.manager.PlayerCloneAutomationManager.ActionSchedule;
import com.jdte.common.network.data.PlayerCloneRecordingPayload.Playback;
import com.jdte.mixin.PlaybackKeyAccessor;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;

import static com.jdte.common.manager.PlayerCloneAutomationManager.*;
import static com.jdte.common.player.PlayerCloneRecording.*;

/** While possessed, the player is the clone. Replay through vanilla input for this body only. */
public final class ControlledClonePlayback {
    private static ControlledClonePlayback active;
    private final LocalPlayer player;
    private final ClientLevel level;
    private final float initialYaw;
    private final Playback recording;
    private final ActionSchedule actions = new ActionSchedule();
    private int cursor;
    private int delay;
    private boolean waitForIdleTick = true;
    private boolean finished;
    private int previous;

    private ControlledClonePlayback(Playback recording) {
        var mc = Minecraft.getInstance();
        this.player = mc.player;
        this.level = mc.level;
        this.initialYaw = player.getYRot();
        this.recording = recording;
    }

    public static void stop() {
        active = null;
    }

    public static void start(Playback playback) {
        active = new ControlledClonePlayback(playback);
    }

    public static void toggle(int button) {
        if (active == null || active.recording != null) active = new ControlledClonePlayback(null);
        active.actions.toggle(button, active.cursor);
    }

    public static int held() {
        return active == null ? 0 : active.actions.held();
    }

    public static int status() {
        if (active == null) return 0;
        if (active.recording == null) return MANUAL_STATUS;
        return active.recording.button() >= LOOP ? LOOPING_STATUS : PLAYING_STATUS;
    }

    public static int progress() {
        return active == null ? 0 : active.cursor;
    }

    public static int total() {
        return active == null || active.recording == null ? 0 : active.recording.frames().length;
    }

    // Scope synthetic key presses to one vanilla tick. Do not toggle the user's sneak/sprint settings.
    private static final PlaybackKeyAccessor[] heldKeys = new PlaybackKeyAccessor[9];
    private static final PlaybackKeyAccessor[] clicks = new PlaybackKeyAccessor[3];
    private static int heldCount;
    private static int clickCount;

    private static void hold(KeyMapping mapping, boolean down) {
        if (!down) return;
        var key = (PlaybackKeyAccessor) mapping;
        if (!key.jdte$isHeld()) {
            key.jdte$setHeld(true);
            heldKeys[heldCount++] = key;
        }
    }

    private static void click(KeyMapping mapping) {
        var key = (PlaybackKeyAccessor) mapping;
        if (key.jdte$clicks() == 0) {
            key.jdte$setClicks(1);
            clicks[clickCount++] = key;
        }
    }

    static void afterTick() {
        while (heldCount > 0) heldKeys[--heldCount].jdte$setHeld(false);
        while (clickCount > 0) clicks[--clickCount].jdte$setClicks(0);
        if (active != null && active.finished) stop();
    }

    static void beforeTick(Minecraft mc) {
        if (active == null) return;
        if (mc.player != active.player || mc.level != active.level || !mc.player.isAlive() || mc.player.isSpectator()
                || mc.player.isSleeping() || mc.getConnection() == null) {
            stop();
        } else if (mc.screen != null || mc.getOverlay() != null || mc.isPaused()) {
            active.waitForIdleTick = true;
        } else if (active.waitForIdleTick) {
            // Vanilla clears its menu attack cooldown on the first idle tick after closing a screen.
            active.waitForIdleTick = false;
        } else {
            active.tick(mc);
        }
    }

    private void tick(Minecraft mc) {
        if (delay > 0) {
            delay--;
            previous = 0;
            return;
        }
        int flags;
        if (recording == null) {
            flags = actions.next(cursor++);
            finished = actions.held() == 0;
        } else {
            var frame = Frame.unpack(recording.frames()[cursor++]);
            player.setYRot(player.getYRot() + Mth.wrapDegrees(initialYaw + frame.yaw() - player.getYRot()));
            player.setXRot(frame.pitch());
            flags = frame.flags();
            if (player.getInventory().selected != frame.slot()) {
                player.getInventory().selected = frame.slot();
                if ((flags & (DROP | DROP_STACK | SWAP)) != 0) {
                    player.connection.send(new net.minecraft.network.protocol.game.ServerboundSetCarriedItemPacket(frame.slot()));
                }
            }
            if (cursor == recording.frames().length) {
                if (recording.button() < LOOP) finished = true;
                else {
                    cursor = 0;
                    delay = recording.delay();
                }
            }
        }
        var keys = mc.options;
        hold(keys.keyUp, (flags & FORWARD) != 0);
        hold(keys.keyDown, (flags & BACK) != 0);
        hold(keys.keyLeft, (flags & LEFT) != 0);
        hold(keys.keyRight, (flags & RIGHT) != 0);
        hold(keys.keyShift, (flags & SNEAK) != 0);
        hold(keys.keySprint, (flags & SPRINT) != 0);
        hold(keys.keyJump, (flags & JUMP) != 0);
        hold(keys.keyAttack, (flags & ATTACK) != 0);
        hold(keys.keyUse, (flags & USE) != 0);
        boolean repeatAttack = (flags & ATTACK) != 0 && mc.crosshairPickEntity != null
                && player.getAttackStrengthScale(0.5F) >= 1.0F;
        if ((flags & ATTACK_ONCE) != 0 || (flags & ~previous & ATTACK) != 0 || repeatAttack) click(keys.keyAttack);
        if ((flags & USE_ONCE) != 0 || (flags & ~previous & USE) != 0) click(keys.keyUse);
        if ((flags & SWAP) != 0) click(keys.keySwapOffhand);
        if ((flags & (DROP | DROP_STACK)) != 0 && player.drop((flags & DROP_STACK) != 0)) {
            player.swing(InteractionHand.MAIN_HAND);
        }
        previous = flags;
    }
}
