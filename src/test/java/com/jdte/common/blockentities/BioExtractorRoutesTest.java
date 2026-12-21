package com.jdte.common.blockentities;

import com.jdte.common.autoioconfig.AutoIoTransferHelper;
import com.jdte.setup.JDTEBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler.FluidAction;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class BioExtractorRoutesTest {
    @Test
    void bothTiersExposeTheirProductsToPipesAutoIoAndAe() {
        for (var machine : new BioExtractorBE[]{
                new AdvancedBioExtractorBE(BlockPos.ZERO, JDTEBlocks.ADVANCED_BIO_EXTRACTOR.get().defaultBlockState()),
                new ExtendedBioExtractorBE(BlockPos.ZERO, JDTEBlocks.EXTENDED_BIO_EXTRACTOR.get().defaultBlockState())}) {
            assertFalse(AutoIoTransferHelper.supportsInput(machine));
            assertTrue(AutoIoTransferHelper.supportsOutput(machine));
            var routes = AutoIoTransferHelper.getAEOutputRoutes(machine);
            assertEquals(machine.getOutputSlotCount(), routes.itemSlots().length);
            assertSame(machine.getFluidTank(), routes.fluidOutput());
            var water = new FluidStack(Fluids.WATER, 1000);
            assertEquals(0, machine.getAutomationFluidHandler().fill(water, FluidAction.EXECUTE));
            machine.getFluidTank().fill(water, FluidAction.EXECUTE);
            assertEquals(1000, machine.getAutomationFluidHandler().drain(1000, FluidAction.EXECUTE).getAmount());
        }
    }
}
