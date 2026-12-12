package com.jdte.mixin;

import com.jdte.common.fluid.GooLiquidBlock;
import com.jdte.common.manager.GooFlowManager;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BucketPickup;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.fluids.capability.wrappers.BucketPickupHandlerWrapper;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value = BucketPickupHandlerWrapper.class, remap = false)
abstract class GooPickupMixin {
    @Shadow @Final protected Level world;
    @Shadow @Final protected BlockPos blockPos;
    @Shadow @Final protected BucketPickup bucketPickupHandler;

    @Inject(method = "drain(ILnet/neoforged/neoforge/fluids/capability/IFluidHandler$FluidAction;)Lnet/neoforged/neoforge/fluids/FluidStack;", at = @At("HEAD"), cancellable = true)
    private void jdte$drainAmount(int amount, IFluidHandler.FluidAction action, CallbackInfoReturnable<FluidStack> result) {
        jdte$collect(amount, null, action, result);
    }

    @Inject(method = "drain(Lnet/neoforged/neoforge/fluids/FluidStack;Lnet/neoforged/neoforge/fluids/capability/IFluidHandler$FluidAction;)Lnet/neoforged/neoforge/fluids/FluidStack;", at = @At("HEAD"), cancellable = true)
    private void jdte$drainStack(FluidStack stack, IFluidHandler.FluidAction action, CallbackInfoReturnable<FluidStack> result) {
        jdte$collect(stack.getAmount(), stack, action, result);
    }

    @Unique
    private void jdte$collect(int amount, FluidStack requested, IFluidHandler.FluidAction action, CallbackInfoReturnable<FluidStack> result) {
        if (!(bucketPickupHandler instanceof GooLiquidBlock block) || !(world instanceof ServerLevel server)) return;
        var stack = GooFlowManager.collect(server, blockPos, block.kind);
        if (amount < 1000 || stack.isEmpty() || requested != null && !FluidStack.isSameFluidSameComponents(requested, stack)
                || action.execute() && block.pickupBlock(null, server, blockPos, server.getBlockState(blockPos)).isEmpty()) {
            result.setReturnValue(FluidStack.EMPTY);
        } else {
            result.setReturnValue(stack);
        }
    }
}
