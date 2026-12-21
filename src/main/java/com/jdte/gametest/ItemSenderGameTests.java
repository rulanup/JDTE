package com.jdte.gametest;

import com.jdte.common.blockentities.AdvancedItemSenderBE;
import com.jdte.setup.JDTEBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BarrelBlockEntity;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

@GameTestHolder("jdte")
@PrefixGameTestTemplate(false)
public final class ItemSenderGameTests {
    @GameTest(template = "solar_empty")
    public static void ordinaryTransferDebitsOnce(GameTestHelper helper) {
        var pos = new BlockPos(1, 1, 1);
        helper.setBlock(pos, JDTEBlocks.ADVANCED_ITEM_SENDER.get());
        var sender = (AdvancedItemSenderBE) helper.getBlockEntity(pos);
        var area = sender.getAABB(sender.getBlockPos());
        var target = BlockPos.betweenClosedStream(area)
                .filter(p -> !p.equals(sender.getBlockPos()) && area.contains(p.getCenter()))
                .findFirst().orElseThrow().immutable();
        helper.getLevel().setBlockAndUpdate(target, Blocks.BARREL.defaultBlockState());
        var barrel = (BarrelBlockEntity) helper.getLevel().getBlockEntity(target);
        sender.getEnergyStorage().setEnergy(sender.getStandardEnergyCost());
        sender.getMachineHandler().setStackInSlot(0, new ItemStack(Items.IRON_INGOT));
        helper.succeedWhen(() -> {
            helper.assertTrue(barrel.getItem(0).is(Items.IRON_INGOT), "ingot delivered");
            helper.assertTrue(sender.getEnergyStored() == 0, "debited exactly one transfer charge");
        });
    }
}
