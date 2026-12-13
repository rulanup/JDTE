package com.jdte.mixin;

import com.jdte.common.blocks.TideGateBlock;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.client.renderer.block.LiquidBlockRenderer;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockAndTintGetter;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(LiquidBlockRenderer.class)
public abstract class TideGateSurfaceMixin {
    // Corner heights and face culling also sample diagonal and vertical neighbors.
    @WrapOperation(method = {"tesselate", "getHeight"}, at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/level/BlockAndTintGetter;getBlockState(Lnet/minecraft/core/BlockPos;)Lnet/minecraft/world/level/block/state/BlockState;"))
    private BlockState jdte$surface(BlockAndTintGetter view, BlockPos pos, Operation<BlockState> original) {
        var state = original.call(view, pos);
        if (!(state.getBlock() instanceof TideGateBlock)) return state;
        var fluid = view.getFluidState(pos);
        return fluid.isEmpty() ? state : fluid.createLegacyBlock();
    }
}
