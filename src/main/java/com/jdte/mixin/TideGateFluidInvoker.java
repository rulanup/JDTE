package com.jdte.mixin;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.material.FlowingFluid;
import net.minecraft.world.level.material.FluidState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin(FlowingFluid.class)
public interface TideGateFluidInvoker {
    @Invoker("getDropOff") int jdte$drop(LevelReader level);
    @Invoker("spread") void jdte$spread(Level level, BlockPos pos, FluidState fluid);
}
