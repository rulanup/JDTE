package com.jdte.common.containers;

import com.direwolf20.justdirethings.common.containers.basecontainers.BaseMachineContainer;
import com.jdte.common.blockentities.InfusionMachineBE;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.level.block.Block;
import net.neoforged.neoforge.items.SlotItemHandler;

import javax.annotation.Nullable;

public abstract class InfusionMachineContainer extends BaseMachineContainer {
    public static final int INPUT_SLOT_X = 66;
    public static final int INPUT_SLOT_Y = 25;
    public static final int OUTPUT_SLOT_X = 123;
    public static final int OUTPUT_SLOT_Y = 25;

    private final Block machineBlock;
    protected ContainerData infusionData;

    protected InfusionMachineContainer(@Nullable MenuType<?> menuType, int windowId, Inventory playerInventory, BlockPos blockPos, Block machineBlock) {
        super(menuType, windowId, playerInventory, blockPos);
        this.machineBlock = machineBlock;
        if (baseMachineBE instanceof InfusionMachineBE infusion) {
            infusionData = infusion.getInfusionData();
            addDataSlots(infusionData);
        }
        addPlayerSlots(player.getInventory());
    }

    @Override
    public boolean stillValid(Player player) {
        return stillValid(ContainerLevelAccess.create(player.level(), pos), player, machineBlock);
    }

    @Override
    public void addMachineSlots() {
        machineHandler = baseMachineBE.getMachineHandler();
        addSlot(new SlotItemHandler(machineHandler, InfusionMachineBE.INPUT_SLOT, INPUT_SLOT_X, INPUT_SLOT_Y));
        addSlot(new SlotItemHandler(machineHandler, InfusionMachineBE.OUTPUT_SLOT, OUTPUT_SLOT_X, OUTPUT_SLOT_Y) {
            @Override
            public boolean mayPickup(Player player) {
                return true;
            }
        });
    }

    public int getProgress() {
        return infusionData == null ? 0 : infusionData.get(0);
    }

    public int getProgressMax() {
        return infusionData == null ? 1 : Math.max(1, infusionData.get(1));
    }
}
