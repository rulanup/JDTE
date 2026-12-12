package com.jdte.common.upgrades;

import com.jdte.common.blockentities.AdvancedGelGeneratorBE;
import com.jdte.common.blockentities.AdvancedItemSenderBE;
import com.jdte.setup.JDTEBlocks;
import com.jdte.setup.JDTEItems;
import net.minecraft.core.BlockPos;
import net.minecraft.world.item.ItemStack;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class MachineUpgradeCostTest {
    @Test
    void gelGeneratorChargesUltimateRateAndSenderUsesUnderclockRate() {
        var gel = new AdvancedGelGeneratorBE(BlockPos.ZERO, JDTEBlocks.ADVANCED_GEL_GENERATOR.get().defaultBlockState());
        UpgradeHelper.getUpgradeHandler(gel).setStackInSlot(0, new ItemStack(JDTEItems.ULTIMATE_OVERCLOCK_UPGRADE.get()));
        assertEquals(50_000, gel.getStandardEnergyCost());

        var sender = new AdvancedItemSenderBE(BlockPos.ZERO, JDTEBlocks.ADVANCED_ITEM_SENDER.get().defaultBlockState());
        UpgradeHelper.getUpgradeHandler(sender).setStackInSlot(0, new ItemStack(JDTEItems.UNDERCLOCK_UPGRADE.get()));
        assertEquals(100, sender.getStandardEnergyCost());
    }
}
