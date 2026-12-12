package com.jdte.gametest;

import com.jdte.common.blockentities.AdvancedBioExtractorBE;
import com.jdte.common.blockentities.UltimateTimeWandTargetRuntime;
import com.jdte.common.upgrades.UpgradeHelper;
import com.jdte.setup.JDTEBlocks;
import com.jdte.setup.JDTEItems;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.animal.Sheep;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

@GameTestHolder("jdte")
@PrefixGameTestTemplate(false)
public final class BioExtractorGameTests {
    private static final BlockPos MACHINE = new BlockPos(1, 1, 1);

    private static AdvancedBioExtractorBE place(GameTestHelper helper) {
        helper.setBlock(MACHINE, JDTEBlocks.ADVANCED_BIO_EXTRACTOR.get());
        var machine = (AdvancedBioExtractorBE) helper.getBlockEntity(MACHINE);
        machine.getEnergyStorage().setEnergy(10_000);
        return machine;
    }

    private static Sheep spawnSheep(GameTestHelper helper, AdvancedBioExtractorBE machine) {
        var center = machine.getAABB(machine.getBlockPos()).getCenter();
        Sheep sheep = EntityType.SHEEP.create(helper.getLevel());
        sheep.setPos(center.x, center.y, center.z);
        sheep.setNoAi(true);
        sheep.setNoGravity(true);
        sheep.setColor(DyeColor.BLUE);
        helper.getLevel().addFreshEntity(sheep);
        return sheep;
    }

    @GameTest(template = "solar_empty", timeoutTicks = 100)
    public static void commitsWoolBeforeCharging(GameTestHelper helper) {
        var machine = place(helper);
        Sheep sheep = spawnSheep(helper, machine);
        var outputs = machine.getMachineHandler();
        for (int i = 0; i < outputs.getSlots(); i++) {
            outputs.setStackInSlot(i, new ItemStack(Items.COBBLESTONE, 64));
        }
        helper.runAfterDelay(25, () -> {
            helper.assertTrue(!sheep.isSheared() && machine.getEnergyStored() == 10_000, "full output must stall");
            outputs.setStackInSlot(0, ItemStack.EMPTY);
            helper.succeedWhen(() -> {
                helper.assertTrue(sheep.isSheared(), "waiting for shearing");
                ItemStack wool = outputs.getStackInSlot(0);
                helper.assertTrue(wool.is(Items.BLUE_WOOL) && wool.getCount() == 2, "expected two blue wool");
                helper.assertTrue(machine.getEnergyStored() == 7_000, "expected one extraction charge");
            });
        });
    }

    @GameTest(template = "solar_empty")
    public static void idleCraftingReadBlocksVirtualWork(GameTestHelper helper) {
        var machine = place(helper);
        Sheep sheep = spawnSheep(helper, machine);
        var upgrades = UpgradeHelper.getUpgradeHandler(machine);
        upgrades.setStackInSlot(0, new ItemStack(JDTEItems.AE_CRAFTING_READ_UPGRADE.get()));
        var idle = UltimateTimeWandTargetRuntime.executeOrdinary(helper.getLevel(), machine.getBlockPos(), 20, 20);
        helper.assertTrue(idle.idle() && idle.coalescedTarget() == null, "unbound card must stall virtual work");
        machine.flushAcceleratedTicks();
        helper.assertTrue(!sheep.isSheared() && machine.getEnergyStored() == 10_000, "no deferred work or cost");

        upgrades.setStackInSlot(0, ItemStack.EMPTY);
        var active = UltimateTimeWandTargetRuntime.executeOrdinary(helper.getLevel(), machine.getBlockPos(), 20, 20);
        helper.assertTrue(active.coalescedTarget() == machine, "machine must resume after card removal");
        machine.flushAcceleratedTicks();
        helper.assertTrue(sheep.isSheared() && machine.getEnergyStored() == 7_000, "one extraction after resuming");
        helper.succeed();
    }
}
