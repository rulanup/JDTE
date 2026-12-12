package com.jdte.common.containers;

import com.direwolf20.justdirethings.common.containers.basecontainers.BaseMachineContainer;
import com.direwolf20.justdirethings.common.containers.slots.FilterBasicSlot;
import com.jdte.common.upgrades.FilterSlotLayout;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.items.IItemHandlerModifiable;
import org.jetbrains.annotations.NotNull;

public class DynamicFilterSlot extends FilterBasicSlot {
    private final BaseMachineContainer container;
    private final int col;

    public DynamicFilterSlot(IItemHandler itemHandler, int col, int xPosition, int yPosition, BaseMachineContainer container) {
        super(itemHandler, col, xPosition, yPosition);
        this.container = container;
        this.col = col;
    }

    private int jdte$getPage() {
        if (container instanceof FilterPageHolder holder) {
            return holder.jdte$getFilterPage();
        }
        return 0;
    }

    private int jdte$getHandlerIndex() {
        return jdte$getPage() * FilterSlotLayout.PAGE_SIZE + col;
    }

    @Override
    public int getSlotIndex() {
        return jdte$getHandlerIndex();
    }

    @Override
    public boolean isActive() {
        return container instanceof FilterPageHolder holder && jdte$getHandlerIndex() < holder.jdte$getActiveFilterSlots();
    }

    // SlotItemHandler uses its own `index` field instead of calling getSlotIndex(),
    // so we must override all methods that access the handler by index.

    @Override
    public @NotNull ItemStack getItem() {
        return getSlotIndex() < getItemHandler().getSlots() ? getItemHandler().getStackInSlot(getSlotIndex()) : ItemStack.EMPTY;
    }

    @Override
    public void set(@NotNull ItemStack stack) {
        if (getSlotIndex() < getItemHandler().getSlots() && (isActive() || stack.isEmpty())) {
            ((IItemHandlerModifiable) getItemHandler()).setStackInSlot(getSlotIndex(), stack);
            setChanged();
        }
    }

    @Override
    public void initialize(@NotNull ItemStack stack) {
        if (getSlotIndex() >= getItemHandler().getSlots() || !(getItemHandler() instanceof IItemHandlerModifiable modifiable)) return;
        modifiable.setStackInSlot(getSlotIndex(), stack);
        setChanged();
    }

    @Override
    public int getMaxStackSize() {
        return getItemHandler().getSlotLimit(getSlotIndex());
    }

    @Override
    public int getMaxStackSize(ItemStack stack) {
        return Math.min(stack.getMaxStackSize(), getItemHandler().getSlotLimit(getSlotIndex()));
    }

    @Override
    public @NotNull ItemStack remove(int amount) {
        return isActive() ? getItemHandler().extractItem(getSlotIndex(), amount, false) : ItemStack.EMPTY;
    }

    @Override
    public boolean mayPlace(@NotNull ItemStack stack) {
        if (stack.isEmpty() || !isActive()) return false;
        return getItemHandler().isItemValid(getSlotIndex(), stack);
    }

    @Override
    public boolean mayPickup(Player player) {
        return false;
    }
}
