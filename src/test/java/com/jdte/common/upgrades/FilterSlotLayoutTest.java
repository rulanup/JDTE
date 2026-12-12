package com.jdte.common.upgrades;

import com.direwolf20.justdirethings.common.containers.handlers.FilterBasicHandler;
import com.jdte.common.blockentities.AdvancedBioExtractorBE;
import com.jdte.common.containers.FilterMenuData;
import com.jdte.setup.JDTEBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class FilterSlotLayoutTest {
    @Test
    void pageSizeAndUpgradeSizeNeverChangeNativeSlots() {
        for (int base : new int[]{1, 9, 12}) {
            var handler = new FilterBasicHandler(base);
            handler.setStackInSlot(base - 1, new ItemStack(Items.APPLE));
            for (int extra : new int[]{4, 27, 1}) {
                ((FilterSlotLayout) handler).jdte$resizeFilterSlots(base + 2 * extra);
                assertEquals(base, UpgradeHelper.getBaseFilterSlots(handler));
                assertTrue(handler.getStackInSlot(base - 1).is(Items.APPLE));
            }
        }
    }

    @Test
    void menuUsesTheServersActiveSlotCount() {
        var machine = new AdvancedBioExtractorBE(BlockPos.ZERO, JDTEBlocks.ADVANCED_BIO_EXTRACTOR.get().defaultBlockState());
        var handler = machine.getFilterHandler();
        var menu = new FilterMenuData(machine, handler);
        handler.setStackInSlot(8, new ItemStack(Items.APPLE));
        menu.set(0, 63);
        assertEquals(63, menu.get(0));
        assertTrue(handler.getSlots() >= 63);
        menu.set(0, 13);
        assertEquals(13, menu.get(0));
        assertTrue(handler.getStackInSlot(8).is(Items.APPLE));
    }
}
