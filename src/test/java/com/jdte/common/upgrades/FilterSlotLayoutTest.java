package com.jdte.common.upgrades;

import com.direwolf20.justdirethings.common.containers.handlers.FilterBasicHandler;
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
}
