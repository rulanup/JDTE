package com.jdte.gametest;

import com.jdte.common.containers.AdvancedItemSenderContainer;
import com.jdte.common.containers.PagedMachineContainer;
import com.jdte.setup.JDTEBlocks;
import com.jdte.setup.JDTEConfig;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

@GameTestHolder("jdte")
@PrefixGameTestTemplate(false)
public final class MachineInventoryGameTests {
    @GameTest(template = "solar_empty")
    public static void largeSenderPagesAddressTheRealSlots(GameTestHelper helper) {
        var config = JDTEConfig.COMMON.senderStorageSlots;
        int previous = config.get();
        try {
            config.set(12);
            var pos = new BlockPos(1, 1, 1);
            helper.setBlock(pos, JDTEBlocks.ADVANCED_ITEM_SENDER.get());
            var player = helper.makeMockPlayer(GameType.SURVIVAL);
            var absolute = helper.absolutePos(pos);
            player.setPos(absolute.getCenter());
            var menu = new AdvancedItemSenderContainer(1, player.getInventory(), absolute);
            helper.assertTrue(menu.pageCount() == 2 && menu.MACHINE_SLOTS == 12, "twelve storage slots on two pages");
            helper.assertTrue(menu.getSlot(0).isActive() && !menu.getSlot(9).isActive(), "initial page");
            helper.assertTrue(menu.clickMenuButton(player, PagedMachineContainer.NEXT_PAGE), "page switch");
            helper.assertTrue(!menu.getSlot(0).isActive() && menu.getSlot(11).isActive(), "last page");
            menu.getSlot(11).set(new ItemStack(Items.APPLE));
            helper.assertTrue(menu.machineHandler.getStackInSlot(11).is(Items.APPLE), "slot mapped to storage index");
        } finally {
            config.set(previous);
        }
        helper.succeed();
    }
}
