package com.jdte.common.machines;

import net.neoforged.neoforge.items.ItemStackHandler;

/** Keep occupied overflow slots accessible when a saved inventory is loaded under a smaller configuration. */
public final class MachineInventoryLayout {
    private MachineInventoryLayout() {}

    public static int retainedSlots(ItemStackHandler saved, int start, int length, int configured) {
        for (int i = length - 1; i >= configured; i--) {
            if (!saved.getStackInSlot(start + i).isEmpty()) return i + 1;
        }
        return configured;
    }
}
