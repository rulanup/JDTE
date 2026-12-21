package com.jdte.common.manager;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;

public record WarmLightSettings(int range, int brightness, boolean falloff) {
    public static final WarmLightSettings OFF = new WarmLightSettings(1, 0, false);
    public static final StreamCodec<FriendlyByteBuf, WarmLightSettings> CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, WarmLightSettings::range, ByteBufCodecs.VAR_INT, WarmLightSettings::brightness,
            ByteBufCodecs.BOOL, WarmLightSettings::falloff, WarmLightSettings::new);

    public boolean valid() {
        return range >= 1 && range <= 4 && brightness >= 0 && brightness <= 15;
    }

    public int radius() {
        return brightness == 0 ? 0 : 16 << range;
    }
}
