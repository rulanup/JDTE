package com.jdte.common.capabilities;

import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;

/** Drain-only capability view of a machine's internal production tank. */
public record OutputFluidHandler(IFluidHandler tank) implements IFluidHandler {
    @Override public int getTanks() { return tank.getTanks(); }
    @Override public FluidStack getFluidInTank(int index) { return tank.getFluidInTank(index); }
    @Override public int getTankCapacity(int index) { return tank.getTankCapacity(index); }
    @Override public boolean isFluidValid(int index, FluidStack fluid) { return false; }
    @Override public int fill(FluidStack fluid, FluidAction action) { return 0; }
    @Override public FluidStack drain(FluidStack fluid, FluidAction action) { return tank.drain(fluid, action); }
    @Override public FluidStack drain(int amount, FluidAction action) { return tank.drain(amount, action); }
}
