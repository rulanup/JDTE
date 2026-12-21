package com.jdte.mixin;

import com.jdte.common.blocks.GlowCoating;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.chunk.LightChunkGetter;
import net.minecraft.world.level.lighting.BlockLightEngine;
import net.minecraft.world.level.lighting.DataLayerStorageMap;
import net.minecraft.world.level.lighting.LayerLightSectionStorage;
import net.minecraft.world.level.lighting.LightEngine;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(BlockLightEngine.class)
abstract class GlowEmissionMixin<M extends DataLayerStorageMap<M>, S extends LayerLightSectionStorage<M>>
        extends LightEngine<M, S> {
    protected GlowEmissionMixin(LightChunkGetter chunks, S storage) {
        super(chunks, storage);
    }

    @ModifyExpressionValue(method = "getEmission", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/level/block/state/BlockState;getLightEmission(Lnet/minecraft/world/level/BlockGetter;Lnet/minecraft/core/BlockPos;)I"))
    private int jdte$coatedEmission(int base, long pos) {
        if (base == 15) return base;
        var chunk = getChunk(BlockPos.getX(pos) >> 4, BlockPos.getZ(pos) >> 4);
        if (chunk instanceof net.minecraft.world.level.chunk.ImposterProtoChunk proxy) chunk = proxy.getWrapped();
        return chunk instanceof GlowCoating.Access access ? Math.max(base, access.jdte$emission(pos)) : base;
    }
}
