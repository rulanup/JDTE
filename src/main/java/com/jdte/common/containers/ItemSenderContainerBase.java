package com.jdte.common.containers;

import com.jdte.common.utils.GuiUpgradeLayoutConfig;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.level.block.Block;

public abstract class ItemSenderContainerBase extends PagedMachineContainer {
    private final Block machineBlock;

    protected ItemSenderContainerBase(MenuType<?> menuType, int windowId, Inventory playerInventory,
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
        int startX = basic ? config.getBasicItemSenderSlotStartX() : config.getItemSenderSlotStartX();
        int startY = basic ? config.getBasicItemSenderSlotStartY() : config.getItemSenderSlotStartY();
        int spacing = basic ? config.getBasicItemSenderSlotSpacing() : config.getItemSenderSlotSpacing();
        int count = basic ? config.getBasicItemSenderSlotCount() : config.getItemSenderSlotCount();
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
