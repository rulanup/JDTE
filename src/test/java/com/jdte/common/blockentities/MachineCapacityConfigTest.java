package com.jdte.common.blockentities;

import com.jdte.setup.JDTEBlocks;
import com.jdte.setup.JDTEConfig;
import net.minecraft.core.BlockPos;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class MachineCapacityConfigTest {
    @Test
    void runningMachinesReadConfiguredBaseValues() {
        var sender = new AdvancedItemSenderBE(BlockPos.ZERO, JDTEBlocks.ADVANCED_ITEM_SENDER.get().defaultBlockState());
        var gel = new AdvancedGelGeneratorBE(BlockPos.ZERO, JDTEBlocks.ADVANCED_GEL_GENERATOR.get().defaultBlockState());
        var senderCapacity = JDTEConfig.COMMON.advancedItemSenderEnergyCapacity;
        var gelCapacity = JDTEConfig.COMMON.gelGeneratorEnergyCapacity;
        int oldSender = senderCapacity.get();
        int oldGel = gelCapacity.get();
        try {
            senderCapacity.set(123_456);
            gelCapacity.set(345_678);
            assertEquals(123_456, sender.getMaxEnergy());
            assertEquals(345_678, gel.getMaxEnergy());
        } finally {
            senderCapacity.set(oldSender);
            gelCapacity.set(oldGel);
        }
    }
}
