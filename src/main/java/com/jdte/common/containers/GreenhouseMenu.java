package com.jdte.common.containers;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.inventory.Slot;

/** Common read-only view implemented by both Greenhouse and Large Greenhouse menus for the shared v3 screen. */
public interface GreenhouseMenu {
    int getProgress();
    int getProgressMax();
    int getActiveOutputSlots();
    int getMultiplier();
    int getMaxMultiplier();
    int getInputSlotCount();
    int getSlotStatus(int slot);
    ResourceLocation getDisplayBlockId(int slot);
    int getMaxEnergy();
    boolean isLargeGreenhouse();
    boolean isPlantTemplateSlot(Slot slot);
    boolean isOutputSlot(Slot slot);
    boolean isOutputSlotActive(int outputIndex);
    int countOccupiedOutputSlots();
}
