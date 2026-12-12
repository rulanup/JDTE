package com.jdte.common.upgrades;

import net.neoforged.neoforge.fluids.FluidStack;

import java.util.function.IntSupplier;
import java.util.function.Predicate;

/** Uses the owning machine's current upgrade settings, including before the first tick after load. */
public class UpgradeableFluidTank extends JDTEFluidTank {
    private final IntSupplier capacitySupplier;

    public UpgradeableFluidTank(IntSupplier capacitySupplier) {
        this(capacitySupplier, fluid -> true);
    }

    public UpgradeableFluidTank(IntSupplier capacitySupplier, Predicate<FluidStack> validator) {
        super(0, validator);
        this.capacitySupplier = capacitySupplier;
    }

    @Override
    public int getCapacity() {
        return capacitySupplier.getAsInt();
    }

    @Override
    public int getSpace() {
        return Math.max(0, getCapacity() - getFluidAmount());
    }

    @Override
    public int fill(FluidStack resource, FluidAction action) {
        // NeoForge FluidTank.fill uses the backing field for both simulation and execution.
        capacity = getCapacity();
        return super.fill(resource, action);
    }
}
