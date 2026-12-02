package com.jdte.common.utils;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.items.IItemHandler;

/** Oversized-stack-safe helper to pull all extractable machine output slots into a player's inventory. */
public final class MachineOutputCollectHelper {
    private MachineOutputCollectHelper() {
    }

    public static boolean collectToPlayer(IItemHandler handler, int outputStart, int activeOutputSlots,
                                          ServerPlayer player) {
        if (handler == null || player == null || activeOutputSlots <= 0) return false;
        int end = Math.min(handler.getSlots(), outputStart + activeOutputSlots);
        boolean movedAny = false;
        for (int slotIndex = outputStart; slotIndex < end; slotIndex++) {
            ItemStack current = handler.getStackInSlot(slotIndex);
            if (current.isEmpty()) continue;
            int maxStack = Math.max(1, current.getMaxStackSize());
            while (true) {
                ItemStack sim = handler.extractItem(slotIndex, maxStack, true);
                if (sim.isEmpty()) break;
                ItemStack probe = sim.copy();
                player.getInventory().add(probe);
                int accepted = sim.getCount() - probe.getCount();
                if (accepted <= 0) break;
                handler.extractItem(slotIndex, accepted, false);
                movedAny = true;
            }
        }
        return movedAny;
    }
}
