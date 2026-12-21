package com.jdte.common.containers;

import com.direwolf20.justdirethings.common.containers.basecontainers.BaseMachineContainer;
import com.jdte.common.blockentities.MineralExtractorBE;
import com.jdte.common.upgrades.UpgradeHelper;
import com.jdte.common.utils.ContainerDataEncoding;
import com.jdte.mixin.AbstractContainerMenuInvoker;
import com.jdte.setup.JDTEBlocks;
import com.jdte.setup.JDTEItems;
import com.jdte.setup.JDTEMenus;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.items.IItemHandlerModifiable;
import net.neoforged.neoforge.items.SlotItemHandler;
import org.anti_ad.mc.ipn.api.IPNSlotsIgnoreForInventoryTypes;

@IPNSlotsIgnoreForInventoryTypes("com.jdte.common.containers.DynamicFilterSlot")
public class MineralExtractorContainer extends BaseMachineContainer implements FilterPageHolder {
    public static final int SURVEY_X = 7;
    public static final int SURVEY_START_Y = -80;
    public static final int SURVEY_SPACING = 18;
    public static final int OUTPUT_START_X = -55;
    public static final int OUTPUT_START_Y = -3;
    public static final int OUTPUT_COLUMNS = 16;
    public static final int OUTPUT_ROWS = 4;

    private int filterPage;

    public MineralExtractorContainer(int id, Inventory inventory, FriendlyByteBuf data) {
        this(id, inventory, data.readBlockPos());
    }

    public MineralExtractorContainer(int id, Inventory inventory, BlockPos pos) {
        this(JDTEMenus.MINERAL_EXTRACTOR.get(), id, inventory, pos);
    }

    protected MineralExtractorContainer(net.minecraft.world.inventory.MenuType<?> menuType,
                                        int id, Inventory inventory, BlockPos pos) {
        super(menuType, id, inventory, pos);
        if (baseMachineBE instanceof MineralExtractorBE extractor) addDataSlots(extractor.getMachineData());
        addPlayerSlots(inventory);
    }

    @Override
    public void addMachineSlots() {
        machineHandler = baseMachineBE.getMachineHandler();
        int surveySlots = getSurveySlotCount();
        for (int slot = 0; slot < surveySlots; slot++) {
            addSlot(new SurveySlot(machineHandler, slot,
                    SURVEY_X, SURVEY_START_Y + slot * SURVEY_SPACING));
        }
        for (int out = 0; out < MineralExtractorBE.OUTPUT_SLOTS; out++) {
            addSlot(new FixedOutputSlot(machineHandler, out,
                    OUTPUT_START_X + (out % OUTPUT_COLUMNS) * 18,
                    OUTPUT_START_Y + (out / OUTPUT_COLUMNS) * 18, this));
        }
    }

    public int getProgress() { return data(0, 0); }
    public int getProgressMax() { return data(1, 20); }
    public int getActiveOutputSlots() { return data(2, MineralExtractorBE.BASE_OUTPUT_SLOTS); }
    public int getExperienceFluid() { return ContainerDataEncoding.combine16(data(3, 0), data(12, 0)); }
    public int getTimeFluid() { return ContainerDataEncoding.combine16(data(4, 0), data(13, 0)); }
    public int getFluidCapacity() { return ContainerDataEncoding.combine16(data(5, 1), data(14, 0)); }
    public Fluid getExperienceFluidType() { return decodeFluidType(data(15, 0)); }
    public Fluid getTimeFluidType() { return decodeFluidType(data(16, 0)); }
    public int getMultiplier() { return data(6, 1); }
    public int getMaxMultiplier() { return data(7, 32); }
    public int getStateId() { return data(8, 0); }
    public int getFortunePercent() { return data(9, 0); }
    public boolean usesSurvey() { return data(10, 0) != 0; }
    public int getMineralCount() { return data(11, 0); }

    /** Retained as a no-op for legacy packet compatibility; all 64 output slots are shown at once. */
    public void setOutputPage(int page) {
    }

    @Override public int jdte$getFilterPage() { return filterPage; }

    @Override
    public void jdte$setFilterPage(int page) {
        int next = Math.clamp(page, 0, jdte$getLastFilterPage());
        if (next != filterPage) {
            filterPage = next;
            broadcastChanges();
        }
    }

    public boolean isOutputSlot(Slot slot) {
        int idx = slots.indexOf(slot);
        int start = getSurveySlotCount();
        return idx >= start && idx < start + MineralExtractorBE.OUTPUT_SLOTS;
    }

    public int countOccupiedOutputSlots() {
        int active = Math.min(getActiveOutputSlots(), MineralExtractorBE.OUTPUT_SLOTS);
        int start = getSurveySlotCount();
        int used = 0;
        for (int i = 0; i < active; i++) {
            if (start + i < slots.size() && slots.get(start + i).hasItem()) used++;
        }
        return used;
    }

    private int data(int index, int fallback) {
        return baseMachineBE instanceof MineralExtractorBE extractor ? extractor.getMachineData().get(index) : fallback;
    }

    private static Fluid decodeFluidType(int encoded) {
        int registryId = encoded - 1;
        if (registryId < 0 || registryId >= BuiltInRegistries.FLUID.size()) return Fluids.EMPTY;
        Fluid fluid = BuiltInRegistries.FLUID.byId(registryId);
        return fluid == null ? Fluids.EMPTY : fluid;
    }

    @Override
    public boolean stillValid(Player player) {
        return stillValid(ContainerLevelAccess.create(player.level(), pos), player, JDTEBlocks.MINERAL_EXTRACTOR.get());
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        if (index < 0 || index >= slots.size()) return ItemStack.EMPTY;
        Slot slot = slots.get(index);
        if (!slot.isActive() || !slot.hasItem()) return ItemStack.EMPTY;
        ItemStack stack = slot.getItem();
        ItemStack original = stack.copy();
        int surveySlots = getSurveySlotCount();
        int machineEnd = surveySlots + MineralExtractorBE.OUTPUT_SLOTS;
        int filterEnd = machineEnd + FILTER_SLOTS;
        int upgradeEnd = filterEnd + MineralExtractorBE.UPGRADE_SLOTS;
        if (index < machineEnd) {
            if (!moveStack(stack, upgradeEnd, slots.size(), true)) return ItemStack.EMPTY;
        } else if (index < filterEnd) {
            return ItemStack.EMPTY;
        } else if (index < upgradeEnd) {
            if (!moveStack(stack, upgradeEnd, slots.size(), true)) return ItemStack.EMPTY;
        } else if (stack.is(JDTEItems.MINERAL_SURVEY.get())) {
            if (!moveStack(stack, 0, surveySlots, false)) return ItemStack.EMPTY;
        } else if (UpgradeHelper.isUpgrade(stack)) {
            if (!moveStack(stack, filterEnd, upgradeEnd, false)) return ItemStack.EMPTY;
        } else {
            return ItemStack.EMPTY;
        }
        if (stack.isEmpty()) slot.set(ItemStack.EMPTY); else slot.setChanged();
        slot.onTake(player, stack);
        return original;
    }

    public int getSurveySlotCount() {
        return baseMachineBE instanceof MineralExtractorBE extractor ? extractor.surveySlotCount() : 1;
    }

    public int getMachineSlotCount() {
        return getSurveySlotCount() + MineralExtractorBE.OUTPUT_SLOTS;
    }

    protected int outputStartSlot() {
        return getSurveySlotCount();
    }

    private boolean moveStack(ItemStack stack, int startIndex, int endIndex, boolean reverseDirection) {
        return ((AbstractContainerMenuInvoker) (Object) this)
                .jdte$invokeMoveItemStackTo(stack, startIndex, endIndex, reverseDirection);
    }

    private static final class SurveySlot extends SlotItemHandler {
        private SurveySlot(IItemHandler handler, int slot, int x, int y) { super(handler, slot, x, y); }
        @Override public int getMaxStackSize() { return 1; }
    }

    private static final class FixedOutputSlot extends SlotItemHandler {
        private final int outputIndex;
        private final MineralExtractorContainer container;

        private FixedOutputSlot(IItemHandler handler, int outputIndex, int x, int y,
                                MineralExtractorContainer container) {
            super(handler, container.outputStartSlot() + outputIndex, x, y);
            this.outputIndex = outputIndex;
            this.container = container;
        }

        @Override public boolean isActive() {
            return outputIndex < container.getActiveOutputSlots()
                    && getSlotIndex() < getItemHandler().getSlots();
        }
        @Override public ItemStack getItem() {
            return isActive() ? getItemHandler().getStackInSlot(getSlotIndex()) : ItemStack.EMPTY;
        }
        @Override public boolean hasItem() { return !getItem().isEmpty(); }
        @Override public void set(ItemStack stack) {
            if (isActive()) ((IItemHandlerModifiable) getItemHandler()).setStackInSlot(getSlotIndex(), stack);
        }
        @Override public void initialize(ItemStack stack) { set(stack); }
        @Override public ItemStack remove(int amount) {
            return isActive() ? getItemHandler().extractItem(getSlotIndex(), amount, false) : ItemStack.EMPTY;
        }
        @Override public int getMaxStackSize() {
            return isActive() ? getItemHandler().getSlotLimit(getSlotIndex()) : 0;
        }
        @Override public int getMaxStackSize(ItemStack stack) {
            return isActive() ? getItemHandler().getSlotLimit(getSlotIndex()) : 0;
        }
        @Override public boolean mayPlace(ItemStack stack) { return false; }
        @Override public boolean mayPickup(Player player) { return isActive() && !getItem().isEmpty(); }
    }
}
