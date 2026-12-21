package com.jdte.common.upgrades;

import com.direwolf20.justdirethings.common.blockentities.basebe.BaseMachineBE;
import com.jdte.common.blockentities.MineralExtractorBE;
import com.jdte.common.blockentities.FluidMixerBE;
import com.jdte.common.manager.AEOutputManager;
import com.jdte.common.items.UpgradeCardItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.neoforged.neoforge.items.ItemStackHandler;
import org.jetbrains.annotations.NotNull;

public class UpgradeItemStackHandler extends ItemStackHandler {
    public static final int SLOT_COUNT = 4;
    public static final int BASE_CLICKER_FLUID_CAPACITY = 8000;
    private final BaseMachineBE machine;
    private int contentVersion;
    private int countedVersion = -1;
    private final int[] typeCounts = new int[UpgradeType.values().length];

    public UpgradeItemStackHandler(BaseMachineBE machine) {
        this(machine, SLOT_COUNT);
    }

    protected UpgradeItemStackHandler(BaseMachineBE machine, int slotCount) {
        super(slotCount);
        this.machine = machine;
    }

    /**
     * Monotonic counter bumped whenever slot contents may have changed; lets callers
     * memoize derived values (counts, capacities, costs) without re-scanning slots.
     */
    public int getContentVersion() {
        return contentVersion;
    }

    /**
     * Raw per-type upgrade card count, cached until the next content change.
     * Matches {@link UpgradeHelper#isUpgrade(ItemStack, UpgradeType)} semantics.
     */
    public int getCachedUpgradeCount(UpgradeType type) {
        if (countedVersion != contentVersion) {
            java.util.Arrays.fill(typeCounts, 0);
            for (int slot = 0; slot < getSlots(); slot++) {
                ItemStack stack = getStackInSlot(slot);
                if (stack.getItem() instanceof UpgradeCardItem upgradeCard) {
                    typeCounts[upgradeCard.getType().ordinal()]++;
                }
            }
            countedVersion = contentVersion;
        }
        return typeCounts[type.ordinal()];
    }

    @Override
    public int getSlotLimit(int slot) {
        return 1;
    }

    @Override
    public boolean isItemValid(int slot, @NotNull ItemStack stack) {
        if (machine instanceof MineralExtractorBE && UpgradeHelper.isSmelterUpgrade(stack)) {
            return countSmelter(slot) == 0;
        }
        if (UpgradeHelper.isEnergyOverloadUpgrade(stack)) {
            return UpgradeHelper.isEnergyTransmitter(machine) && countEnergyOverload(slot) == 0;
        }
        if (UpgradeHelper.isMixingUpgrade(stack) || UpgradeHelper.isUltimateMixingParallelUpgrade(stack)) {
            return machine instanceof FluidMixerBE && countMixingParallelUpgrade(slot) == 0;
        }
        if (!(stack.getItem() instanceof UpgradeCardItem upgradeCard)) {
            return false;
        }

        UpgradeType type = upgradeCard.getType();
        // Detached attachment handlers only enforce counts and conflicts.
        return (machine == null || UpgradeHelper.isUpgradeCompatible(machine, type)) && hasRoomFor(type, slot);
    }

    /** Shared by insertion and the empty-slot preview after machine compatibility is checked. */
    public boolean hasRoomFor(UpgradeType type, int slot) {
        return !hasConflict(type, slot) && count(type, slot) < UpgradeHelper.getMaxUpgrades(machine, type);
    }

    public boolean hasConflict(UpgradeType type, int slot) {
        return type.isSpeedUpgrade() && hasOppositeSpeedUpgrade(type, slot)
                || hasConflictingHarvestUpgrade(type, slot)
                || type.isAeOutputUpgrade() && hasConflictingAeOutputUpgrade(type, slot);
    }

    @Override
    public void setStackInSlot(int slot, @NotNull ItemStack stack) {
        if (!stack.isEmpty()) {
            if (!isItemValid(slot, stack)) {
                return;
            }
            stack = stack.copyWithCount(1);
        }
        super.setStackInSlot(slot, stack);
    }

    @Override
    public @NotNull ItemStack insertItem(int slot, @NotNull ItemStack stack, boolean simulate) {
        if (stack.isEmpty()) {
            return ItemStack.EMPTY;
        }
        if (!isItemValid(slot, stack)) {
            return stack;
        }
        return super.insertItem(slot, stack, simulate);
    }

    @Override
    protected void onContentsChanged(int slot) {
        contentVersion++;
        if (machine != null) {
            UpgradeHelper.syncCapacities(machine);
            UpgradeHelper.trimInactiveFilterSlots(machine);
            if (machine.getLevel() != null) {
                machine.getLevel().invalidateCapabilities(machine.getBlockPos());
            }
            machine.markDirtyClient();
            AEOutputManager.refresh(machine);
        }
    }

    @Override
    protected void onLoad() {
        contentVersion++;
        if (machine != null) AEOutputManager.refresh(machine);
    }

    @Override
    public void deserializeNBT(HolderLookup.@NotNull Provider provider, @NotNull CompoundTag tag) {
        super.deserializeNBT(provider, tag);
        contentVersion++;
    }

    private int countSmelter(int ignoredSlot) {
        int count = 0;
        for (int slot = 0; slot < getSlots(); slot++) {
            if (slot != ignoredSlot && UpgradeHelper.isSmelterUpgrade(getStackInSlot(slot))) count++;
        }
        return count;
    }

    private int countEnergyOverload(int ignoredSlot) {
        int count = 0;
        for (int slot = 0; slot < getSlots(); slot++) {
            if (slot != ignoredSlot && UpgradeHelper.isEnergyOverloadUpgrade(getStackInSlot(slot))) {
                count++;
            }
        }
        return count;
    }

    private int countMixingParallelUpgrade(int ignoredSlot) {
        int count = 0;
        for (int slot = 0; slot < getSlots(); slot++) {
            ItemStack stack = getStackInSlot(slot);
            if (slot != ignoredSlot && (UpgradeHelper.isMixingUpgrade(stack)
                    || UpgradeHelper.isUltimateMixingParallelUpgrade(stack))) {
                count++;
            }
        }
        return count;
    }

    private int count(UpgradeType type, int ignoredSlot) {
        int count = 0;
        for (int i = 0; i < getSlots(); i++) {
            if (i == ignoredSlot) {
                continue;
            }
            if (UpgradeHelper.isUpgrade(getStackInSlot(i), type)) {
                count++;
            }
        }
        return count;
    }

    private boolean hasOppositeSpeedUpgrade(UpgradeType type, int slot) {
        if (type == UpgradeType.UNDERCLOCK) {
            return count(UpgradeType.OVERCLOCK, slot) > 0 || count(UpgradeType.ULTIMATE_OVERCLOCK, slot) > 0;
        }
        if (type == UpgradeType.OVERCLOCK) {
            return count(UpgradeType.UNDERCLOCK, slot) > 0 || count(UpgradeType.ULTIMATE_OVERCLOCK, slot) > 0;
        }
        if (type == UpgradeType.ULTIMATE_OVERCLOCK) {
            return count(UpgradeType.UNDERCLOCK, slot) > 0 || count(UpgradeType.OVERCLOCK, slot) > 0;
        }
        return false;
    }

    private boolean hasConflictingHarvestUpgrade(UpgradeType type, int slot) {
        if (type == UpgradeType.FORTUNE) {
            return count(UpgradeType.PRECISION, slot) > 0;
        }
        if (type == UpgradeType.PRECISION) {
            return count(UpgradeType.FORTUNE, slot) > 0;
        }
        return false;
    }

    private boolean hasConflictingAeOutputUpgrade(UpgradeType type, int slot) {
        if (type == UpgradeType.AE_OUTPUT) {
            return count(UpgradeType.ADVANCED_AE_OUTPUT, slot) > 0;
        }
        if (type == UpgradeType.ADVANCED_AE_OUTPUT) {
            return count(UpgradeType.AE_OUTPUT, slot) > 0;
        }
        return false;
    }
}
