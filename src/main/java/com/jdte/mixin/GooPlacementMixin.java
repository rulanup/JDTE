package com.jdte.mixin;

import com.jdte.common.fluid.GooFluid;
import com.jdte.common.manager.GooFlowManager;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.fluids.capability.wrappers.BlockWrapper;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value = BlockWrapper.class, remap = false)
abstract class GooPlacementMixin {
    @Shadow @Final protected Level world;
    @Shadow @Final protected BlockPos blockPos;
    @Shadow @Final protected BlockState state;

    @Inject(method = "fill", at = @At("HEAD"), cancellable = true)
    private void jdte$place(FluidStack stack, IFluidHandler.FluidAction action, CallbackInfoReturnable<Integer> result) {
        if (!(stack.getFluidType() instanceof GooFluid.Type type) || !(world instanceof ServerLevel server)) return;
        if (stack.getAmount() < 1000 || !state.is(type.kind.block.get()) || server.getFluidState(blockPos).isSource()) {
            result.setReturnValue(0);
            return;
        }
        if (action.execute()) {
            net.neoforged.neoforge.fluids.FluidUtil.destroyBlockOnFluidPlacement(server, blockPos);
            if (!server.setBlock(blockPos, state, net.minecraft.world.level.block.Block.UPDATE_ALL_IMMEDIATE)) {
                result.setReturnValue(0);
                return;
            }
            GooFlowManager.initialize(server, blockPos, type.kind, stack);
        }
        result.setReturnValue(1000);
    }
}
