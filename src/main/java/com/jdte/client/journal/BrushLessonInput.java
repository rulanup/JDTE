package com.jdte.client.journal;

import com.jdte.mixin.PlaybackKeyAccessor;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

/** Own only the synthetic portion of one tick. Never change the user's key bindings. */
final class BrushLessonInput {
    private KeyMapping held;
    private KeyMapping tap;
    private BlockPos lastTarget;
    private float fromYaw, fromPitch;

    void click(KeyMapping key) {
        var mapping = (PlaybackKeyAccessor) key;
        if (mapping.jdte$clicks() == 0) {
            tap = key;
            mapping.jdte$setClicks(1);
        }
    }

    void hold(KeyMapping key) {
        var mapping = (PlaybackKeyAccessor) key;
        if (!mapping.jdte$isHeld()) {
            held = key;
            mapping.jdte$setHeld(true);
        }
    }

    void release() {
        if (held != null) ((PlaybackKeyAccessor) held).jdte$setHeld(false);
        if (tap != null && ((PlaybackKeyAccessor) tap).jdte$clicks() == 1) {
            ((PlaybackKeyAccessor) tap).jdte$setClicks(0);
        }
        held = tap = null;
    }

    static float ease(float t) {
        float u = Math.clamp(t,0,1);
        return u*u*(3-2*u);
    }

    void look(LocalPlayer player, BlockPos target, int tick, int duration) {
        if (tick == 1 || !target.equals(lastTarget)) {
            lastTarget = target;
            fromYaw = player.getYRot();
            fromPitch = player.getXRot();
        }
        Vec3 delta = target.getCenter().add(0,target.getY() < player.getY() ? .5 : 0,
                target.getY() < player.getY() ? 0 : -.5).subtract(player.getEyePosition());
        float yaw = (float) Math.toDegrees(Math.atan2(-delta.x,delta.z));
        float pitch = (float) -Math.toDegrees(Math.atan2(delta.y,delta.horizontalDistance()));
        float u = ease((float) tick/duration);
        player.setYRot(fromYaw + u * Mth.wrapDegrees(yaw - fromYaw));
        player.setXRot(Mth.lerp(u,fromPitch,pitch));
    }
}
