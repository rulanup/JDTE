package com.jdte.mixin;

import net.minecraft.client.KeyMapping;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(KeyMapping.class)
public interface PlaybackKeyAccessor {
    @Accessor("isDown") boolean jdte$isHeld();
    @Accessor("isDown") void jdte$setHeld(boolean down);
    @Accessor("clickCount") int jdte$clicks();
    @Accessor("clickCount") void jdte$setClicks(int clicks);
}
