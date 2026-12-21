package com.jdte.mixin;

import com.jdte.common.blocks.TideGateBlock;
import net.minecraft.client.renderer.chunk.RenderChunkRegion;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FluidState;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;

@Mixin(RenderChunkRegion.class)
public abstract class TideGateRegionMixin {
    @Shadow @Final protected Level level;

    @WrapOperation(method = "getFluidState", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/level/block/state/BlockState;getFluidState()Lnet/minecraft/world/level/material/FluidState;"))
    private FluidState jdte$stream(BlockState state, Operation<FluidState> original, @Local(argsOnly = true) BlockPos pos) {
        return state.getBlock() instanceof TideGateBlock
                ? TideGateBlock.stream(level, (RenderChunkRegion) (Object) this, pos, state)
                : original.call(state);
    }
}
