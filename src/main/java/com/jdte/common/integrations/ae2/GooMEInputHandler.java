package com.jdte.common.integrations.ae2;

import appeng.api.AECapabilities;
import appeng.api.config.Actionable;
import appeng.api.networking.security.IActionSource;
import appeng.api.stacks.AEItemKey;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.items.IItemHandler;

/** Input only. Resolve the public interface inventory again when it switches between local and network mode. */
public record GooMEInputHandler(ServerLevel level, BlockPos pos, Direction face) implements IItemHandler {
    @Override public int getSlots() { return 1; }
    @Override public int getSlotLimit(int slot) { return Integer.MAX_VALUE; }
    @Override public ItemStack getStackInSlot(int slot) { return ItemStack.EMPTY; }
    @Override public ItemStack extractItem(int slot, int amount, boolean simulate) { return ItemStack.EMPTY; }
    @Override public boolean isItemValid(int slot, ItemStack stack) { return slot == 0; }

    @Override public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
        var storage = level.getCapability(AECapabilities.ME_STORAGE, pos, face);
        var key = AEItemKey.of(stack);
        if (storage == null || key == null) return stack;
        long accepted = storage.insert(key, stack.getCount(), simulate ? Actionable.SIMULATE : Actionable.MODULATE,
                IActionSource.empty());
        return stack.copyWithCount(stack.getCount() - Math.clamp(accepted, 0, stack.getCount()));
    }
}
