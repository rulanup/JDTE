package com.jdte.common.player;

import net.minecraft.util.Mth;

public final class PlayerCloneRecording {
    public static final int CLIPS = 4;
    public static final int MAX_TICKS = 6000;
    public static final int FORWARD = 1;
    public static final int BACK = 1 << 1;
    public static final int LEFT = 1 << 2;
    public static final int RIGHT = 1 << 3;
    public static final int SNEAK = 1 << 4;
    public static final int SPRINT = 1 << 5;
    public static final int JUMP = 1 << 6;
    public static final int ATTACK = 1 << 7;
    public static final int USE = 1 << 8;
    public static final int DROP = 1 << 9;
    public static final int DROP_STACK = 1 << 10;
    public static final int SWAP = 1 << 11;
    public static final int ATTACK_ONCE = 1 << 12;
    public static final int USE_ONCE = 1 << 13;
    public static final int INPUT_MASK = (1 << 14) - 1;

    private PlayerCloneRecording() {}

    public record Frame(int flags, float yaw, float pitch, int slot) {
        public long pack() {
            return (flags & INPUT_MASK) | ((long) Mth.clamp(slot, 0, 8) << 16)
                    | (angle(yaw) << 20) | (angle(Mth.clamp(pitch, -90, 90)) << 36);
        }

        public static Frame unpack(long packed) {
            return new Frame((int) packed & INPUT_MASK, degrees(packed >> 20),
                    Mth.clamp(degrees(packed >> 36), -90, 90), Math.min((int) (packed >> 16) & 15, 8));
        }

        private static long angle(float degrees) {
            return Math.round(Mth.wrapDegrees(degrees) * (65536F / 360F)) & 65535L;
        }

        private static float degrees(long bits) {
            return (short) bits * (360F / 65536F);
        }
    }
}
