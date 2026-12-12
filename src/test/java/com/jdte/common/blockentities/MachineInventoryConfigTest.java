package com.jdte.common.blockentities;

import com.jdte.common.autoioconfig.AutoIoTransferHelper;
import com.jdte.setup.JDTEBlocks;
import com.jdte.setup.JDTEConfig;
import net.minecraft.core.BlockPos;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class MachineInventoryConfigTest {
    private static final RegistryAccess REGISTRIES = RegistryAccess.fromRegistryOfRegistries(BuiltInRegistries.REGISTRY);

    @Test
    void storageSlotsGrowAndKeepOccupiedOverflowOnShrink() {
        var setting = JDTEConfig.COMMON.senderStorageSlots;
        int previous = setting.get();
        try {
            setting.set(27);
            var sender = new AdvancedItemSenderBE(BlockPos.ZERO, JDTEBlocks.ADVANCED_ITEM_SENDER.get().defaultBlockState());
            assertEquals(27, sender.getMachineHandler().getSlots());
            sender.getMachineHandler().setStackInSlot(19, new ItemStack(Items.IRON_INGOT));
            var saved = new CompoundTag();
            sender.saveAdditional(saved, REGISTRIES);
            setting.set(5);
            sender.loadAdditional(saved, REGISTRIES);
            assertEquals(20, sender.MACHINE_SLOTS);
            assertTrue(sender.getMachineHandler().getStackInSlot(19).is(Items.IRON_INGOT));
            sender.getMachineHandler().extractItem(19, 1, false);
            sender.saveAdditional(saved, REGISTRIES);
            sender.loadAdditional(saved, REGISTRIES);
            assertEquals(5, sender.getMachineHandler().getSlots());
        } finally {
            setting.set(previous);
        }
    }

    @Test
    void gelGeneratorKeepsInputAndOutputRolesAcrossResizing() {
        var inputs = JDTEConfig.COMMON.gelGeneratorInputSlots;
        var outputs = JDTEConfig.COMMON.gelGeneratorOutputSlots;
        int previousInputs = inputs.get();
        int previousOutputs = outputs.get();
        try {
            inputs.set(3);
            outputs.set(1);
            var gel = new AdvancedGelGeneratorBE(BlockPos.ZERO, JDTEBlocks.ADVANCED_GEL_GENERATOR.get().defaultBlockState());
            assertEquals(6, gel.MACHINE_SLOTS);
            gel.getMachineHandler().setStackInSlot(4, new ItemStack(Items.STONE));
            gel.getMachineHandler().setStackInSlot(5, new ItemStack(Items.DIAMOND));
            var saved = new CompoundTag();
            gel.saveAdditional(saved, REGISTRIES);
            inputs.set(1);
            outputs.set(7);
            gel.loadAdditional(saved, REGISTRIES);
            assertEquals(3, gel.inputSlots());
            assertTrue(gel.getMachineHandler().getStackInSlot(4).is(Items.STONE));
            assertEquals(7, AutoIoTransferHelper.getAEOutputRoutes(gel).itemSlots().length);
            assertTrue(gel.getAutomationItemHandler().extractItem(gel.outputStart(), 1, true).is(Items.DIAMOND));
        } finally {
            inputs.set(previousInputs);
            outputs.set(previousOutputs);
        }
    }
}
