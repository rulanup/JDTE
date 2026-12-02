package com.jdte.common.containers;

import com.direwolf20.justdirethings.common.containers.basecontainers.BaseMachineContainer;
import com.jdte.common.blockentities.LootFabricatorBE;
import com.jdte.common.items.LootingUpgradeItem;
import com.jdte.common.items.UpgradeCardItem;
import com.jdte.common.upgrades.UpgradeType;
import com.jdte.common.utils.ContainerDataEncoding;
import com.jdte.setup.JDTEBlocks;
import com.jdte.setup.JDTEMenus;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.SpawnEggItem;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.items.IItemHandlerModifiable;
import net.neoforged.neoforge.items.SlotItemHandler;

public class LootFabricatorContainer extends BaseMachineContainer {
    public static final int DECK_START_X = 6;
    public static final int WINDOW_WIDTH = 48;
    public static final int WINDOW_STRIDE = 52;
    public static final int EGG_SLOT_Y = -35;
    public static final int OUTPUT_START_X = -55;
    public static final int OUTPUT_START_Y = -4;
    public static final int OUTPUT_COLUMNS = 16;
    public static final int OUTPUT_ROWS = 4;

    public LootFabricatorContainer(int id, Inventory inventory, FriendlyByteBuf data) {
        this(id, inventory, data.readBlockPos());
    }

    public LootFabricatorContainer(int id, Inventory inventory, BlockPos pos) {
        super(JDTEMenus.LOOT_FABRICATOR.get(), id, inventory, pos);
        if (baseMachineBE instanceof LootFabricatorBE machine) addDataSlots(machine.getMachineData());
        addPlayerSlots(player.getInventory());
    }

    @Override
    public void addMachineSlots() {
        machineHandler = baseMachineBE.getMachineHandler();
        for (int i = 0; i < LootFabricatorBE.INPUT_SLOTS; i++) {
            int winX = DECK_START_X + i * WINDOW_STRIDE;
            int sx = winX + (WINDOW_WIDTH - 18) / 2 + 1;
            addSlot(new SingleSlot(machineHandler, i, sx, EGG_SLOT_Y));
        }
        for (int i = 0; i < LootFabricatorBE.OUTPUT_SLOTS; i++) {
            addSlot(new OutputSlot(machineHandler, i,
                    OUTPUT_START_X + (i % OUTPUT_COLUMNS) * 18,
                    OUTPUT_START_Y + (i / OUTPUT_COLUMNS) * 18, this));
        }
    }

    public int getProgress() { return getData(0, 0); }
    public int getProgressMax() { return getData(1, LootFabricatorBE.PROCESS_TIME); }
    public int getActiveOutputSlots() { return getData(2, LootFabricatorBE.BASE_OUTPUT_SLOTS); }
    public int getLifeFluidAmount() { return ContainerDataEncoding.combine16(getData(3, 0), getData(6, 0)); }
    public int getTimeFluidAmount() { return ContainerDataEncoding.combine16(getData(4, 0), getData(7, 0)); }
    public int getFluidCapacity() { return ContainerDataEncoding.combine16(getData(5, LootFabricatorBE.BASE_FLUID_CAPACITY), getData(8, 0)); }

    private int getData(int index, int fallback) {
        return baseMachineBE instanceof LootFabricatorBE machine ? machine.getMachineData().get(index) : fallback;
    }

    public boolean isTemplateSlot(Slot slot) {
        int idx = slots.indexOf(slot);
        return idx >= 0 && idx < LootFabricatorBE.INPUT_SLOTS;
    }

    public boolean isOutputSlot(Slot slot) {
        int idx = slots.indexOf(slot);
        return idx >= LootFabricatorBE.INPUT_SLOTS
                && idx < LootFabricatorBE.INPUT_SLOTS + LootFabricatorBE.OUTPUT_SLOTS;
    }

    public int countOccupiedOutputSlots() {
        int active = Math.min(getActiveOutputSlots(), LootFabricatorBE.OUTPUT_SLOTS);
        int used = 0;
        for (int i = 0; i < active; i++) {
            int idx = LootFabricatorBE.INPUT_SLOTS + i;
            if (idx < slots.size() && slots.get(idx).hasItem()) used++;
        }
        return used;
    }

    @Override
    public boolean stillValid(Player player) {
        return stillValid(ContainerLevelAccess.create(player.level(), pos), player, JDTEBlocks.LOOT_FABRICATOR.get());
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        if (index < 0 || index >= slots.size()) return ItemStack.EMPTY;
        Slot slot = slots.get(index);
        if (!slot.isActive() || !slot.hasItem()) return ItemStack.EMPTY;
        ItemStack stack = slot.getItem();
        ItemStack original = stack.copy();
        int machineSlotCount = LootFabricatorBE.INPUT_SLOTS + LootFabricatorBE.OUTPUT_SLOTS;
        int playerStart = machineSlotCount + LootFabricatorBE.UPGRADE_SLOTS;
        if (index < playerStart) {
            if (!moveStackTo(stack, playerStart, slots.size(), true)) return ItemStack.EMPTY;
        } else if (stack.getItem() instanceof SpawnEggItem) {
            if (!moveStackTo(stack, 0, LootFabricatorBE.INPUT_SLOTS, false)) return ItemStack.EMPTY;
        } else if (stack.getItem() instanceof LootingUpgradeItem
                || stack.getItem() instanceof UpgradeCardItem card && card.getType() == UpgradeType.CAPACITY) {
            if (!moveStackTo(stack, machineSlotCount, playerStart, false)) return ItemStack.EMPTY;
        } else {
            return ItemStack.EMPTY;
        }
        if (stack.isEmpty()) slot.set(ItemStack.EMPTY); else slot.setChanged();
        slot.onTake(player, stack);
        return original;
    }

    private boolean moveStackTo(ItemStack stack, int start, int end, boolean reverse) {
        boolean moved = false;
        int index = reverse ? end - 1 : start;
        while (!stack.isEmpty() && (reverse ? index >= start : index < end)) {
            Slot target = slots.get(index);
            if (target.isActive() && target.mayPlace(stack) && target.hasItem()) {
                ItemStack existing = target.getItem();
                if (ItemStack.isSameItemSameComponents(stack, existing)) {
                    int max = Math.min(target.getMaxStackSize(stack), stack.getMaxStackSize());
                    int transferable = Math.min(stack.getCount(), max - existing.getCount());
                    if (transferable > 0) {
                        existing.grow(transferable);
                        stack.shrink(transferable);
                        target.setChanged();
                        moved = true;
                    }
                }
            }
            index += reverse ? -1 : 1;
        }
        index = reverse ? end - 1 : start;
        while (!stack.isEmpty() && (reverse ? index >= start : index < end)) {
            Slot target = slots.get(index);
            if (target.isActive() && !target.hasItem() && target.mayPlace(stack)) {
                int count = Math.min(stack.getCount(), target.getMaxStackSize(stack));
                target.set(stack.copyWithCount(count));
                stack.shrink(count);
                target.setChanged();
                moved = true;
            }
            index += reverse ? -1 : 1;
        }
        return moved;
    }

    private static class SingleSlot extends SlotItemHandler {
        SingleSlot(IItemHandler handler, int index, int x, int y) { super(handler, index, x, y); }
        @Override public int getMaxStackSize() { return 1; }
    }

    private static class OutputSlot extends SlotItemHandler {
        private final LootFabricatorContainer container;
        private final int outputIndex;

        OutputSlot(IItemHandler handler, int outputIndex, int x, int y, LootFabricatorContainer container) {
            super(handler, LootFabricatorBE.INPUT_SLOTS + outputIndex, x, y);
            this.container = container;
            this.outputIndex = outputIndex;
        }

        @Override public boolean isActive() {
            return outputIndex < container.getActiveOutputSlots()
                    && getSlotIndex() < getItemHandler().getSlots();
        }
        @Override public ItemStack getItem() { return isActive() ? getItemHandler().getStackInSlot(getSlotIndex()) : ItemStack.EMPTY; }
        @Override public boolean hasItem() { return !getItem().isEmpty(); }
        @Override public void set(ItemStack stack) {
            if (!isActive()) return;
            ((IItemHandlerModifiable) getItemHandler()).setStackInSlot(getSlotIndex(), stack);
            setChanged();
        }
        @Override public void initialize(ItemStack stack) { set(stack); }
        @Override public ItemStack remove(int amount) { return isActive() ? getItemHandler().extractItem(getSlotIndex(), amount, false) : ItemStack.EMPTY; }
        @Override public int getMaxStackSize() { return isActive() ? getItemHandler().getSlotLimit(getSlotIndex()) : 0; }
        @Override public int getMaxStackSize(ItemStack stack) { return isActive() ? Math.min(stack.getMaxStackSize(), getItemHandler().getSlotLimit(getSlotIndex())) : 0; }
        @Override public boolean mayPickup(Player player) { return isActive() && !getItemHandler().extractItem(getSlotIndex(), 1, true).isEmpty(); }
        @Override public boolean mayPlace(ItemStack stack) { return false; }
    }
}
