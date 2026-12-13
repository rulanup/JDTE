package com.jdte.common.integrations;

import mekanism.api.Action;
import mekanism.api.inventory.IMekanismInventory;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.items.IItemHandler;

/** Only used for Mekanism bins, whose single slot exposes quantity operations in the public API. */
public final class MekanismGooIntegration {
    private MekanismGooIntegration() {}

    public static ItemStack extract(ServerLevel level, BlockPos pos, Direction face, IItemHandler handler,
                                    int amount, boolean simulate) {
        var allowed = handler.extractItem(0, amount, true);
        if (allowed.isEmpty()) return ItemStack.EMPTY;
        if (level.getBlockEntity(pos) instanceof IMekanismInventory inventory) {
            var bin = inventory.getInventorySlot(0, face);
            if (bin != null && ItemStack.isSameItemSameComponents(allowed, bin.getStack())
                    && bin.getCount() <= bin.getLimit(bin.getStack()) && bin.getCount() > allowed.getCount()) {
                int count = Math.min(amount, bin.getCount());
                int removed = bin.shrinkStack(count, simulate ? Action.SIMULATE : Action.EXECUTE);
                return allowed.copyWithCount(removed);
            }
        }
        return simulate ? allowed : handler.extractItem(0, amount, false);
    }
}
