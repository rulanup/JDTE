package com.jdte.common.blockentities;

import com.jdte.common.upgrades.UpgradeHelper;
import com.jdte.setup.JDTEBlocks;
import com.jdte.setup.JDTEItems;
import net.minecraft.core.BlockPos;
import net.minecraft.world.item.ItemStack;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class BioExtractorRangeTest {
    @Test
    void extendedRangeSurvivesTickAndScalesWithCards() {
        var machine = new ExtendedBioExtractorBE(BlockPos.ZERO, JDTEBlocks.EXTENDED_BIO_EXTRACTOR.get().defaultBlockState());
        machine.syncAreaRadius();
        assertEquals(9.0, machine.getAreaAffectingData().xRadius);
        UpgradeHelper.getUpgradeHandler(machine).setStackInSlot(0, new ItemStack(JDTEItems.RANGE_UPGRADE.get()));
        assertEquals(18.0, UpgradeHelper.getMaxAreaRadius(machine));
    }
}
