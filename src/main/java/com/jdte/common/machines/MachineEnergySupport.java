package com.jdte.common.machines;

import com.direwolf20.justdirethings.common.blockentities.basebe.BaseMachineBE;
import com.direwolf20.justdirethings.common.blockentities.basebe.PoweredMachineBE;
import com.direwolf20.justdirethings.common.blockentities.basebe.PoweredMachineContainerData;
import com.direwolf20.justdirethings.common.capabilities.MachineEnergyStorage;
import com.jdte.common.upgrades.UpgradeHelper;
import net.minecraft.nbt.CompoundTag;

import java.util.function.IntSupplier;

public class MachineEnergySupport {
    private final BaseMachineBE machine;
    private final IntSupplier baseCapacity;
    private final IntSupplier baseCost;
    public final MachineEnergyStorage energyStorage;
    public final PoweredMachineContainerData poweredMachineData;

    public MachineEnergySupport(BaseMachineBE machine, int baseCapacity, int baseCost) {
        this(machine, () -> baseCapacity, () -> baseCost);
    }

    public MachineEnergySupport(BaseMachineBE machine, IntSupplier baseCapacity, IntSupplier baseCost) {
        this.machine = machine;
        this.baseCapacity = baseCapacity;
        this.baseCost = baseCost;
        this.energyStorage = new MachineEnergyStorage(maxEnergy());
        this.poweredMachineData = new PoweredMachineContainerData((PoweredMachineBE) machine);
    }

    public int maxEnergy() {
        return UpgradeHelper.adjustEnergyCapacity(machine, baseCapacity.getAsInt());
    }

    public int standardCost() {
        return UpgradeHelper.adjustEnergyCost(machine, baseCost.getAsInt());
    }

    public void save(CompoundTag tag) {
        tag.putInt("energy", energyStorage.getEnergyStored());
    }

    public void load(CompoundTag tag) {
        if (tag.contains("energy")) {
            energyStorage.setEnergy(tag.getInt("energy"));
        }
    }
}
