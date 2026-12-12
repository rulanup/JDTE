package com.jdte.common.containers;

import com.jdte.common.utils.GuiUpgradeLayoutConfig;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.level.block.Block;

public abstract class ItemReceiverContainerBase extends PagedMachineContainer {
    private final Block machineBlock;

    protected ItemReceiverContainerBase(MenuType<?> menuType, int windowId, Inventory playerInventory,
                                        BlockPos blockPos, Block machineBlock) {
        super(menuType, windowId, playerInventory, blockPos);
        this.machineBlock = machineBlock;
        addPlayerSlots(player.getInventory());
    }

    protected abstract boolean useBasicLayout();

    @Override
    public void addMachineSlots() {
        machineHandler = baseMachineBE.getMachineHandler();
        var config = GuiUpgradeLayoutConfig.getInstance();
        boolean basic = useBasicLayout();
        int startX = basic ? config.getBasicItemReceiverSlotStartX() : config.getItemReceiverSlotStartX();
        int startY = basic ? config.getBasicItemReceiverSlotStartY() : config.getItemReceiverSlotStartY();
        int spacing = basic ? config.getBasicItemReceiverSlotSpacing() : config.getItemReceiverSlotSpacing();
        int count = basic ? config.getBasicItemReceiverSlotCount() : config.getItemReceiverSlotCount();
        int columns = Math.max(1, count);
        for (int i = 0; i < machineHandler.getSlots(); i++) {
            addPagedSlot(i, startX + (i % columns) * spacing, startY, i / columns);
        }
    }

    @Override
    public boolean stillValid(Player player) {
        return stillValid(ContainerLevelAccess.create(player.level(), pos), player, machineBlock);
    }
}
