package com.jdte.common.containers;

import com.jdte.common.blockentities.GelGeneratorBE;
import com.jdte.setup.JDTEConfig;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.items.SlotItemHandler;

import javax.annotation.Nullable;

public abstract class GelGeneratorContainer extends PagedMachineContainer {
    private final Block machineBlock;
    private ContainerData gelGeneratorData;
    private ContainerData outputFluidData;

    protected GelGeneratorContainer(@Nullable MenuType<?> menuType, int windowId, Inventory playerInventory, BlockPos blockPos, Block machineBlock) {
        super(menuType, windowId, playerInventory, blockPos);
        this.machineBlock = machineBlock;
        if (baseMachineBE instanceof GelGeneratorBE gelGenerator) {
            gelGeneratorData = gelGenerator.getGelGeneratorData();
            addDataSlots(gelGeneratorData);
            outputFluidData = gelGenerator.getOutputFluidContainerData();
            addDataSlots(outputFluidData);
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
        // 坐标对应 gui_layout.json 中的 gel_generator_slots 默认值
        addSlot(new SlotItemHandler(machineHandler, GelGeneratorBE.GEL_SLOT, 8, -12));
        addSlot(new SlotItemHandler(machineHandler, GelGeneratorBE.FOOD_SLOT, 8, 24));
        var gel = (GelGeneratorBE) baseMachineBE;
        for (int i = 0; i < Math.max(gel.inputSlots(), gel.outputSlots()); i++) {
            int y = -21 + (i % 4) * 18;
            if (i < gel.inputSlots()) addPagedSlot(GelGeneratorBE.INPUT_START_SLOT + i, 44, y, i / 4);
            if (i < gel.outputSlots()) addPagedSlot(gel.outputStart() + i, 116, y, i / 4);
        }
    }

    public int getGelProgress() {
        return gelGeneratorData == null ? 0 : gelGeneratorData.get(0);
    }

    public int getGelProgressMax() {
        return gelGeneratorData == null ? 1 : Math.max(1, gelGeneratorData.get(1));
    }

    public boolean isAutoBalanceInputs() {
        return gelGeneratorData != null && gelGeneratorData.get(2) != 0;
    }

    public int getOutputFluidAmount() {
        return outputFluidData == null ? 0 : ((outputFluidData.get(2) << 16) | outputFluidData.get(1));
    }

    public Fluid getOutputFluidType() {
        return outputFluidData == null ? Fluids.EMPTY : BuiltInRegistries.FLUID.byId(outputFluidData.get(0));
    }

    public FluidStack getOutputFluidStack() {
        return new FluidStack(getOutputFluidType(), getOutputFluidAmount());
    }

    public int getOutputFluidCapacity() {
        return baseMachineBE instanceof GelGeneratorBE gelGenerator ? gelGenerator.getMaxMB() : JDTEConfig.COMMON.gelGeneratorFluidCapacity.get();
    }
}
