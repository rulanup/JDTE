package com.jdte.common.blockentities;

import com.jdte.common.upgrades.UpgradeHelper;
import com.jdte.setup.JDTEBlocks;
import com.jdte.setup.JDTEItems;
import net.minecraft.core.BlockPos;
import net.minecraft.world.item.ItemStack;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class MachineWorkIntervalTest {
    @Test
    void ultimateOverclockLocksMachineWorkIntervals() {
        var bio = new AdvancedBioExtractorBE(BlockPos.ZERO, JDTEBlocks.ADVANCED_BIO_EXTRACTOR.get().defaultBlockState());
        var gel = new AdvancedGelGeneratorBE(BlockPos.ZERO, JDTEBlocks.ADVANCED_GEL_GENERATOR.get().defaultBlockState());
        assertEquals(20, bio.getExtractInterval());
        for (var machine : java.util.List.of(bio, gel)) {
            UpgradeHelper.getUpgradeHandler(machine).setStackInSlot(0, new ItemStack(JDTEItems.ULTIMATE_OVERCLOCK_UPGRADE.get()));
        }
        assertEquals(1, bio.getExtractInterval());
        assertEquals(1, gel.getEffectiveTickSpeed(20));
    }
}
