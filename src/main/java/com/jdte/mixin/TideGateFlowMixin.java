package com.jdte.mixin;

import com.jdte.common.blocks.TideGateBlock;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FlowingFluid;
import net.minecraft.world.level.material.Fluids;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

@Mixin(FlowingFluid.class)
public abstract class TideGateFlowMixin {
    // Supply a virtual flowing neighbor only to vanilla's flow calculation. The physical frame stays intact.
    @com.llamalad7.mixinextras.injector.ModifyExpressionValue(method = "getNewLiquid", require = 2, at = {
            @At(value = "INVOKE", ordinal = 0, target = "Lnet/minecraft/world/level/Level;getBlockState(Lnet/minecraft/core/BlockPos;)Lnet/minecraft/world/level/block/state/BlockState;"),
            @At(value = "INVOKE", ordinal = 2, target = "Lnet/minecraft/world/level/Level;getBlockState(Lnet/minecraft/core/BlockPos;)Lnet/minecraft/world/level/block/state/BlockState;")})
    private BlockState jdte$gateFlow(BlockState state, @Local(argsOnly = true) Level level, @Local(ordinal = 1) BlockPos pos) {
        if (!(state.getBlock() instanceof TideGateBlock) || !state.getValue(TideGateBlock.OPEN)) return state;
        var stream = TideGateBlock.stream(level, pos, state);
        return stream.isEmpty() ? state : stream.createLegacyBlock();
    }

    // LiquidBlockContainer handles incoming water only. Subsequent vanilla flow changes
    // write water or air directly, so retain the frame while updating its water level.
    @ModifyArg(method = "tick", index = 1, require = 2, at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/level/Level;setBlock(Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/block/state/BlockState;I)Z"))
    private BlockState jdte$keepGate(BlockState replacement, @Local(argsOnly = true) Level level,
                                     @Local(argsOnly = true) BlockPos pos) {
        if ((Object) this != Fluids.FLOWING_WATER) return replacement;
        var state = level.getBlockState(pos);
        return state.getBlock() instanceof TideGateBlock ? TideGateBlock.withFlow(state, replacement.getFluidState()) : replacement;
    }
}
