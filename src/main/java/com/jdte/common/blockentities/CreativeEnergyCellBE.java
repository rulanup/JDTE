package com.jdte.common.blockentities;

import com.direwolf20.justdirethings.common.blockentities.basebe.BaseMachineBE;
import com.jdte.setup.JDTEBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.energy.IEnergyStorage;

/**
 * Creative Energy Cell: a creative-only, inexhaustible FE source. Every operation it pushes energy into every
 * adjacent energy handler. Its two options mirror the Advanced Energy Transmitter's overload behaviour:
 * "per-second transfer" pushes once a second in one full top-up instead of once a tick, and
 * "ignore transfer limit" lifts the per-tick budget so each neighbour is filled as far as it accepts.
 */
public class CreativeEnergyCellBE extends BaseMachineBE {
    /** Default per-tick budget per side when neither option is enabled. */
    public static final int DEFAULT_FE_PER_TICK = 64_000;

    private final IEnergyStorage infiniteEnergy = new IEnergyStorage() {
        @Override
        public int receiveEnergy(int toReceive, boolean simulate) {
            return Math.max(0, toReceive);
        }

        @Override
        public int extractEnergy(int toExtract, boolean simulate) {
            return Math.max(0, toExtract);
        }

        @Override
        public int getEnergyStored() {
            return Integer.MAX_VALUE;
        }

        @Override
        public int getMaxEnergyStored() {
            return Integer.MAX_VALUE;
        }

        @Override
        public boolean canExtract() {
            return true;
        }

        @Override
        public boolean canReceive() {
            return true;
        }
    };

    private final ContainerData data = new ContainerData() {
        @Override
        public int get(int index) {
            return switch (index) {
                case 0 -> instantTransfer ? 1 : 0;
                case 1 -> ignoreTransferLimit ? 1 : 0;
                default -> lastTransferred;
            };
        }

        @Override
        public void set(int index, int value) {
            switch (index) {
                case 0 -> instantTransfer = value != 0;
                case 1 -> ignoreTransferLimit = value != 0;
                case 2 -> lastTransferred = value;
                default -> { }
            }
        }

        @Override
        public int getCount() {
            return 3;
        }
    };

    private boolean instantTransfer;
    private boolean ignoreTransferLimit;
    private int lastTransferred;

    public CreativeEnergyCellBE(BlockPos pos, BlockState state) {
        super(JDTEBlockEntities.CREATIVE_ENERGY_CELL.get(), pos, state);
    }

    public IEnergyStorage getEnergyStorage() {
        return infiniteEnergy;
    }

    public ContainerData getCellData() {
        return data;
    }

    public boolean isInstantTransfer() {
        return instantTransfer;
    }

    public boolean isIgnoreTransferLimit() {
        return ignoreTransferLimit;
    }

    public void setOptions(boolean instant, boolean ignoreLimit) {
        if (instantTransfer == instant && ignoreTransferLimit == ignoreLimit) return;
        instantTransfer = instant;
        ignoreTransferLimit = ignoreLimit;
        setChanged();
        if (level != null) markDirtyClient();
    }

    @Override
    public void tickServer() {
        super.tickServer();
        if (level == null) return;
        if (instantTransfer && level.getGameTime() % 20L != 0L) return;

        boolean unbounded = instantTransfer || ignoreTransferLimit;
        int budget = unbounded ? Integer.MAX_VALUE : DEFAULT_FE_PER_TICK;
        long pushed = 0L;
        for (Direction direction : Direction.values()) {
            IEnergyStorage target = level.getCapability(Capabilities.EnergyStorage.BLOCK,
                    worldPosition.relative(direction), direction.getOpposite());
            if (target == null || !target.canReceive()) continue;
            int accepted = target.receiveEnergy(budget, false);
            if (accepted > 0) pushed += accepted;
        }
        int shown = (int) Math.min(Integer.MAX_VALUE, pushed);
        if (shown != lastTransferred) {
            lastTransferred = shown;
            markDirtyClient();
        }
    }

    @Override
    public void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.putBoolean("instantTransfer", instantTransfer);
        tag.putBoolean("ignoreTransferLimit", ignoreTransferLimit);
    }

    @Override
    public void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        instantTransfer = tag.getBoolean("instantTransfer");
        ignoreTransferLimit = tag.getBoolean("ignoreTransferLimit");
    }
}
