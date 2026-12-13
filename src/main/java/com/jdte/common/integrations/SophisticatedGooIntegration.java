package com.jdte.common.integrations;

import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.items.IItemHandler;

/** Keep the sided handler, filters, partition checks and upgrade callbacks in the extraction path. */
public final class SophisticatedGooIntegration {
    private static final ThreadLocal<ItemStack> BULK_STACK = new ThreadLocal<>();

    private SophisticatedGooIntegration() {}

    public static ItemStack extract(IItemHandler source, int slot, int amount, boolean simulate) {
        var stack = source.getStackInSlot(slot);
        if (stack.isEmpty() || Math.min(amount, stack.getCount()) <= stack.getMaxStackSize()) {
            return source.extractItem(slot, amount, simulate);
        }
        var previous = BULK_STACK.get();
        BULK_STACK.set(stack);
        try {
            return source.extractItem(slot, amount, simulate);
        } finally {
            if (previous == null) BULK_STACK.remove();
            else BULK_STACK.set(previous);
        }
    }

    // Consume the allowance once, before Sophisticated Core fires any after-extract callbacks.
    public static int extractionLimit(ItemStack stack, int normalLimit) {
        if (BULK_STACK.get() != stack) return normalLimit;
        BULK_STACK.remove();
        return stack.getCount();
    }
}
