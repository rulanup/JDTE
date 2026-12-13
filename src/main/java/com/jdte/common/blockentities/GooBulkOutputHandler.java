package com.jdte.common.blockentities;

import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.items.ItemStackHandler;

/** Private bulk path for JDTE's oversized outputs. Ordinary automation keeps its stack-sized contract. */
abstract class GooBulkOutputHandler implements IItemHandler {
    private final ItemStackHandler storage;
    private final int firstOutput;
    private final int offset;

    GooBulkOutputHandler(ItemStackHandler storage, int firstOutput, int storageStart) {
        this.storage = storage;
        this.firstOutput = firstOutput;
        this.offset = storageStart - firstOutput;
    }

    final ItemStack extractBatch(int slot, int amount, boolean simulate) {
        if (slot < firstOutput || amount <= 0) return ItemStack.EMPTY;
        // The normal sided view checks active slots and reserves ingredients for essence conversion.
        var allowed = extractItem(slot, 1, true);
        if (allowed.isEmpty()) return ItemStack.EMPTY;
        int index = slot + offset;
        var current = storage.getStackInSlot(index);
        if (!ItemStack.isSameItemSameComponents(allowed, current)) return ItemStack.EMPTY;
        int count = Math.min(amount, current.getCount());
        if (!simulate) storage.setStackInSlot(index, current.copyWithCount(current.getCount() - count));
        return current.copyWithCount(count);
    }

    final ItemStack restoreBatch(int slot, ItemStack stack) {
        int index = slot + offset;
        var current = storage.getStackInSlot(index);
        if (!current.isEmpty() && !ItemStack.isSameItemSameComponents(current, stack)) return stack;
        int restored = Math.min(Integer.MAX_VALUE - current.getCount(), stack.getCount());
        storage.setStackInSlot(index, stack.copyWithCount(current.getCount() + restored));
        return stack.copyWithCount(stack.getCount() - restored);
    }
}
