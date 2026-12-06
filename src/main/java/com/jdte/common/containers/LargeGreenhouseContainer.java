package com.jdte.common.containers;

import com.direwolf20.justdirethings.common.containers.basecontainers.BaseMachineContainer;
import com.jdte.common.blockentities.LargeGreenhouseBE;
import com.jdte.common.items.UpgradeCardItem;
import com.jdte.common.recipes.GreenhouseCropResolver;
import com.jdte.common.utils.ContainerDataEncoding;
import com.jdte.common.utils.GuiUpgradeLayoutConfig;
import com.jdte.setup.JDTEBlocks;
import com.jdte.setup.JDTEMenus;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.items.IItemHandlerModifiable;
import net.neoforged.neoforge.items.SlotItemHandler;

public class LargeGreenhouseContainer extends BaseMachineContainer implements GreenhouseMenu {
    public LargeGreenhouseContainer(int id, Inventory inventory, FriendlyByteBuf data) {
        this(id, inventory, data.readBlockPos());
    }

    public LargeGreenhouseContainer(int id, Inventory inventory, BlockPos pos) {
        super(JDTEMenus.LARGE_GREENHOUSE.get(), id, inventory, pos);
        if (baseMachineBE instanceof LargeGreenhouseBE greenhouse) addDataSlots(greenhouse.getLargeGreenhouseData());
        addPlayerSlots(player.getInventory());
    }

    @Override
    public void addMachineSlots() {
        LargeGreenhouseBE greenhouse = (LargeGreenhouseBE) baseMachineBE;
        IItemHandler menuHandler = greenhouse.getMenuItemHandler();
        var layout = GuiUpgradeLayoutConfig.getInstance();
        int deckX = layout.getGreenhouseV3DeckStartX();
        int winW = layout.getGreenhouseV3LargeWindowWidth();
        int groupGap = layout.getGreenhouseV3LargeGroupGap();
        int seedY = layout.getGreenhouseV3SeedSlotY();
        for (int i = 0; i < LargeGreenhouseBE.INPUT_SLOTS; i++) {
            int winX = deckX + i * winW + (i / 4) * groupGap;
            addSlot(new SeedSlot(menuHandler, i, winX + 1, seedY));
        }
        int outX = layout.getGreenhouseV3OutputStartX();
        int outY = layout.getGreenhouseV3OutputStartY();
        int spacing = layout.getGreenhouseV3OutputSpacing();
        int cols = layout.getGreenhouseV3OutputColumns();
        for (int i = 0; i < LargeGreenhouseBE.OUTPUT_SLOTS; i++) {
            addSlot(new OutputSlot(menuHandler, i,
                    outX + (i % cols) * spacing,
                    outY + (i / cols) * spacing, this));
        }
    }

    @Override public int getProgress() { return getMachineData(0, 0); }
    @Override public int getProgressMax() { return getMachineData(1, 1); }
    @Override public int getActiveOutputSlots() { return getMachineData(2, LargeGreenhouseBE.BASE_OUTPUT_SLOTS); }
    @Override public int getFluidAmount() { return ContainerDataEncoding.combine16(getMachineData(3, 0), getMachineData(4, 0)); }
    public int getFluidCapacity() { return ContainerDataEncoding.combine16(getMachineData(5, 1), getMachineData(6, 0)); }
    @Override public int getMultiplier() { return getMachineData(7, 1); }
    @Override public int getMaxMultiplier() { return getMachineData(8, 32); }
    @Override public int getInputSlotCount() { return LargeGreenhouseBE.INPUT_SLOTS; }
    @Override public int getSlotStatus(int slot) {
        return slot >= 0 && slot < LargeGreenhouseBE.INPUT_SLOTS
                ? getMachineData(LargeGreenhouseBE.SLOT_STATUS_DATA_START + slot, 0) : 0;
    }
    @Override public ResourceLocation getDisplayBlockId(int slot) { return getLargeGreenhouse().getDisplayBlockId(slot); }
    @Override public int getMaxEnergy() { return getLargeGreenhouse().getMaxEnergy(); }
    @Override public boolean isLargeGreenhouse() { return true; }
    public LargeGreenhouseBE getLargeGreenhouse() { return (LargeGreenhouseBE) baseMachineBE; }

    private int getMachineData(int index, int fallback) {
        return baseMachineBE instanceof LargeGreenhouseBE greenhouse ? greenhouse.getLargeGreenhouseData().get(index) : fallback;
    }

    @Override
    public boolean isPlantTemplateSlot(Slot slot) {
        int menuIndex = slots.indexOf(slot);
        return menuIndex >= 0 && menuIndex < LargeGreenhouseBE.INPUT_SLOTS;
    }

    @Override
    public boolean isOutputSlot(Slot slot) {
        int menuIndex = slots.indexOf(slot);
        return menuIndex >= LargeGreenhouseBE.INPUT_SLOTS
                && menuIndex < LargeGreenhouseBE.INPUT_SLOTS + LargeGreenhouseBE.OUTPUT_SLOTS;
    }

    @Override
    public boolean isOutputSlotActive(int outputIndex) {
        return outputIndex >= 0 && outputIndex < getActiveOutputSlots();
    }

    @Override
    public int countOccupiedOutputSlots() {
        int active = Math.min(getActiveOutputSlots(), LargeGreenhouseBE.OUTPUT_SLOTS);
        int used = 0;
        for (int i = 0; i < active; i++) {
            int menuIndex = LargeGreenhouseBE.INPUT_SLOTS + i;
            if (menuIndex < slots.size() && slots.get(menuIndex).hasItem()) used++;
        }
        return used;
    }

    @Override
    public boolean stillValid(Player player) {
        return stillValid(ContainerLevelAccess.create(player.level(), pos), player, JDTEBlocks.LARGE_GREENHOUSE.get());
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        if (index < 0 || index >= slots.size()) return ItemStack.EMPTY;
        Slot slot = slots.get(index);
        if (!slot.isActive() || !slot.hasItem()) return ItemStack.EMPTY;
        ItemStack stack = slot.getItem();
        ItemStack original = stack.copy();
        int machineSlotCount = LargeGreenhouseBE.INPUT_SLOTS + LargeGreenhouseBE.OUTPUT_SLOTS;
        int playerStart = machineSlotCount + LargeGreenhouseBE.UPGRADE_SLOTS;
        if (index < playerStart) {
            if (!moveStackTo(stack, playerStart, slots.size(), true)) return ItemStack.EMPTY;
        } else if (GreenhouseCropResolver.find(player.level(), stack) != null) {
            if (!moveStackTo(stack, 0, LargeGreenhouseBE.INPUT_SLOTS, false)) return ItemStack.EMPTY;
        } else if (stack.getItem() instanceof UpgradeCardItem) {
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

    private static final class SeedSlot extends SlotItemHandler {
        private SeedSlot(IItemHandler handler, int slot, int x, int y) { super(handler, slot, x, y); }

        @Override public int getMaxStackSize(ItemStack stack) {
            return Math.min(stack.getMaxStackSize(), getItemHandler().getSlotLimit(getSlotIndex()));
        }
    }

    private static final class OutputSlot extends SlotItemHandler {
        private final LargeGreenhouseContainer container;
        private final int outputIndex;

        private OutputSlot(IItemHandler handler, int outputIndex, int x, int y, LargeGreenhouseContainer container) {
            super(handler, LargeGreenhouseBE.OUTPUT_START_SLOT + outputIndex, x, y);
            this.container = container;
            this.outputIndex = outputIndex;
        }

        @Override public boolean isActive() {
            return container.isOutputSlotActive(outputIndex)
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
        @Override public ItemStack remove(int amount) {
            return isActive() ? getItemHandler().extractItem(getSlotIndex(), amount, false) : ItemStack.EMPTY;
        }
        @Override public int getMaxStackSize() { return isActive() ? getItemHandler().getSlotLimit(getSlotIndex()) : 0; }
        @Override public int getMaxStackSize(ItemStack stack) {
            return isActive() ? getItemHandler().getSlotLimit(getSlotIndex()) : 0;
        }
        @Override public boolean mayPickup(Player player) {
            return isActive() && !getItemHandler().extractItem(getSlotIndex(), 1, true).isEmpty();
        }
        @Override public boolean mayPlace(ItemStack stack) { return false; }
    }
}
