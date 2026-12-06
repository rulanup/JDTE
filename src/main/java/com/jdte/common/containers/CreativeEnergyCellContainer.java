package com.jdte.common.containers;

import com.direwolf20.justdirethings.common.containers.basecontainers.BaseMachineContainer;
import com.jdte.common.blockentities.CreativeEnergyCellBE;
import com.jdte.setup.JDTEBlocks;
import com.jdte.setup.JDTEMenus;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ContainerLevelAccess;

public class CreativeEnergyCellContainer extends BaseMachineContainer {
    public CreativeEnergyCellContainer(int id, Inventory inventory, FriendlyByteBuf data) {
        this(id, inventory, data.readBlockPos());
    }

    public CreativeEnergyCellContainer(int id, Inventory inventory, BlockPos pos) {
        super(JDTEMenus.CREATIVE_ENERGY_CELL.get(), id, inventory, pos);
        if (baseMachineBE instanceof CreativeEnergyCellBE cell) addDataSlots(cell.getCellData());
        addPlayerSlots(inventory);
    }

    public CreativeEnergyCellBE getCell() {
        return (CreativeEnergyCellBE) baseMachineBE;
    }

    public boolean isInstantTransfer() {
        return getCell().isInstantTransfer();
    }

    public boolean isIgnoreTransferLimit() {
        return getCell().isIgnoreTransferLimit();
    }

    public int getLastTransferred() {
        return getCell().getCellData().get(2);
    }

    @Override
    public boolean stillValid(Player player) {
        return stillValid(ContainerLevelAccess.create(player.level(), pos), player, JDTEBlocks.CREATIVE_ENERGY_CELL.get());
    }
}
