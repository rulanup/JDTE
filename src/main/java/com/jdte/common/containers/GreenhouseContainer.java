package com.jdte.common.containers;

import com.direwolf20.justdirethings.common.containers.basecontainers.BaseMachineContainer;
import com.jdte.common.blockentities.GreenhouseBE;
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

public class GreenhouseContainer extends BaseMachineContainer implements GreenhouseMenu {
    public GreenhouseContainer(int id, Inventory inventory, FriendlyByteBuf data) {
        this(id, inventory, data.readBlockPos());
    }

    public GreenhouseContainer(int id, Inventory inventory, BlockPos pos) {
        super(JDTEMenus.GREENHOUSE.get(), id, inventory, pos);
        if (baseMachineBE instanceof GreenhouseBE greenhouse) addDataSlots(greenhouse.getGreenhouseData());
        addPlayerSlots(player.getInventory());
    }

    @Override
    public void addMachineSlots() {
        machineHandler = baseMachineBE.getMachineHandler();
        var layout = GuiUpgradeLayoutConfig.getInstance();
        int deckX = layout.getGreenhouseV3DeckStartX();
        int stride = layout.getGreenhouseV3NormalWindowStride();
        int winW = layout.getGreenhouseV3NormalWindowWidth();
        int seedY = layout.getGreenhouseV3SeedSlotY();
        for (int i = 0; i < GreenhouseBE.INPUT_SLOTS; i++) {
            int winX = deckX + i * stride;
            int sx = winX + (winW - 18) / 2 + 1;
            addSlot(new SeedSlot(machineHandler, i, sx, seedY));
        }
        int outX = layout.getGreenhouseV3OutputStartX();
        int outY = layout.getGreenhouseV3OutputStartY();
        int spacing = layout.getGreenhouseV3OutputSpacing();
        int cols = layout.getGreenhouseV3OutputColumns();
        for (int i = 0; i < GreenhouseBE.OUTPUT_SLOTS; i++) {
            addSlot(new OutputSlot(machineHandler, i,
                    outX + (i % cols) * spacing,
                    outY + (i / cols) * spacing, this));
        }
    }

    @Override public int getProgress() { return getMachineData(0, 0); }
    @Override public int getProgressMax() { return getMachineData(1, 1); }
    @Override public int getActiveOutputSlots() { return getMachineData(2, GreenhouseBE.BASE_OUTPUT_SLOTS); }
    @Override public int getFluidAmount() { return ContainerDataEncoding.combine16(getMachineData(3, 0), getMachineData(4, 0)); }
    public int getFluidCapacity() { return ContainerDataEncoding.combine16(getMachineData(5, 1), getMachineData(6, 0)); }
    @Override public int getMultiplier() { return getMachineData(7, 1); }
    @Override public int getMaxMultiplier() { return getMachineData(8, 32); }
    @Override public int getInputSlotCount() { return GreenhouseBE.INPUT_SLOTS; }
    @Override public int getSlotStatus(int slot) {
        return slot >= 0 && slot < GreenhouseBE.INPUT_SLOTS
                ? getMachineData(GreenhouseBE.SLOT_STATUS_DATA_START + slot, 0) : 0;
    }
    @Override public ResourceLocation getDisplayBlockId(int slot) { return getGreenhouse().getDisplayBlockId(slot); }
    @Override public int getMaxEnergy() { return getGreenhouse().getMaxEnergy(); }
    @Override public boolean isLargeGreenhouse() { return false; }
    public GreenhouseBE getGreenhouse() { return (GreenhouseBE) baseMachineBE; }

    private int getMachineData(int index, int fallback) {
        return baseMachineBE instanceof GreenhouseBE greenhouse ? greenhouse.getGreenhouseData().get(index) : fallback;
    }

    @Override
    public boolean isPlantTemplateSlot(Slot slot) {
        int menuIndex = slots.indexOf(slot);
        return menuIndex >= 0 && menuIndex < GreenhouseBE.INPUT_SLOTS;
    }

    @Override
    public boolean isOutputSlot(Slot slot) {
        int menuIndex = slots.indexOf(slot);
        return menuIndex >= GreenhouseBE.INPUT_SLOTS
                && menuIndex < GreenhouseBE.INPUT_SLOTS + GreenhouseBE.OUTPUT_SLOTS;
    }

    @Override
    public boolean isOutputSlotActive(int outputIndex) {
        return outputIndex >= 0 && outputIndex < getActiveOutputSlots();
    }

    @Override
    public int countOccupiedOutputSlots() {
        int active = Math.min(getActiveOutputSlots(), GreenhouseBE.OUTPUT_SLOTS);
        int used = 0;
        for (int i = 0; i < active; i++) {
            int menuIndex = GreenhouseBE.INPUT_SLOTS + i;
            if (menuIndex < slots.size() && slots.get(menuIndex).hasItem()) used++;
        }
        return used;
    }

    @Override
    public boolean stillValid(Player player) {
        return stillValid(ContainerLevelAccess.create(player.level(), pos), player, JDTEBlocks.GREENHOUSE.get());
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        if (index < 0 || index >= slots.size()) return ItemStack.EMPTY;
        Slot slot = slots.get(index);
        if (!slot.isActive() || !slot.hasItem()) return ItemStack.EMPTY;
        ItemStack stack = slot.getItem();
        ItemStack original = stack.copy();
        int machineSlotCount = GreenhouseBE.INPUT_SLOTS + GreenhouseBE.OUTPUT_SLOTS;
        int playerStart = machineSlotCount + GreenhouseBE.UPGRADE_SLOTS;
        if (index < playerStart) {
            if (!moveStackTo(stack, playerStart, slots.size(), true)) return ItemStack.EMPTY;
        } else if (GreenhouseCropResolver.find(player.level(), stack) != null) {
            if (!moveStackTo(stack, 0, GreenhouseBE.INPUT_SLOTS, false)) return ItemStack.EMPTY;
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
    }

    private static final class OutputSlot extends SlotItemHandler {
        private final GreenhouseContainer container;
        private final int outputIndex;

        private OutputSlot(IItemHandler handler, int outputIndex, int x, int y, GreenhouseContainer container) {
            super(handler, GreenhouseBE.OUTPUT_START_SLOT + outputIndex, x, y);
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
