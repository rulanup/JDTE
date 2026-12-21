package com.jdte.mixin;

import com.jdte.common.manager.WarmLightIndex;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.lighting.LightEngine;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(LightEngine.class)
abstract class WarmLightMixin implements WarmLightIndex.Access {
    @Unique private volatile WarmLightIndex jdte$light;

    @Override
    public WarmLightIndex jdte$warmLight() {
        if (jdte$light == null) jdte$light = new WarmLightIndex();
        return jdte$light;
    }

    @ModifyReturnValue(method = "getLightValue", at = @At("RETURN"))
    private int jdte$applyWarmLight(int light, BlockPos pos) {
        var index = jdte$light;
        return light == 15 || index == null ? light : index.lightAt(pos, light);
    }
}
