package com.jdte.common.items;

import com.jdte.common.blockentities.ExtendedGeneratorBE;
import com.jdte.common.blockentities.ExtendedFluidGeneratorBE;
import com.jdte.setup.JDTEConfig;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.neoforge.fluids.FluidStack;
import com.jdte.common.upgrades.UpgradeHelper;
import com.jdte.setup.JDTEBlocks;
import com.jdte.setup.JDTEItems;
import net.minecraft.core.BlockPos;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.RecipeType;
import net.neoforged.neoforge.items.ItemStackHandler;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.furnace.FurnaceFuelBurnTimeEvent;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class GeneratorUpgradeRuntimeTest {
    @Test
    void installedUpgradeExecutesTheTransformedGeneratorBurnPath() {
        ExtendedGeneratorBE generator = new ConfigIndependentGenerator();
        UpgradeHelper.getUpgradeHandler(generator).setStackInSlot(
                0, new ItemStack(JDTEItems.GENERATOR_UPGRADE.get()));
        // The unit harness has no furnace fuel data map; supply that external
        // value through the public event while retaining the real burn path.
        java.util.function.Consumer<FurnaceFuelBurnTimeEvent> fuelValues = event -> {
            if (event.getItemStack().is(Items.COAL)) event.setBurnTime(1600);
        };
        NeoForge.EVENT_BUS.addListener(FurnaceFuelBurnTimeEvent.class, fuelValues);
        try {
            generator.getMachineHandler().setStackInSlot(0, new ItemStack(Items.COAL, 2));
            assertDoesNotThrow(generator::doBurn);
            assertTrue(generator.getMachineHandler().getStackInSlot(0).isEmpty(),
                    "The generator upgrade must consume two ordinary fuel items");
            assertEquals(72_000, generator.feRemaining);
            assertTrue(generator.maxBurn > 0);
            assertTrue(generator.burnRemaining > 0);
        } finally {
            NeoForge.EVENT_BUS.unregister(fuelValues);
        }
    }

    @Test
    void helperConsumesTwoOrdinaryFuelItemsFromTheRealHandler() {
        ItemStackHandler handler = new ItemStackHandler(1);
        handler.setStackInSlot(0, new ItemStack(Items.COAL, 3));

        GeneratorUpgradeHelper.consumeFuel(handler, handler.getStackInSlot(0));

        assertEquals(1, handler.getStackInSlot(0).getCount());
        assertEquals(Items.COAL, handler.getStackInSlot(0).getItem());
    }

    @Test
    void fluidGeneratorCommitsOnlyAFullConfiguredCharge() {
        var generator = new ExtendedFluidGeneratorBE(BlockPos.ZERO, JDTEBlocks.EXTENDED_FLUID_GENERATOR.get().defaultBlockState()) {
            @Override public int getMaxEnergy() { return 10_000; }
            @Override public int getFePerFuelTick() { return 10; }
            @Override public boolean isActiveRedstone() { return true; }
        };
        var cost = JDTEConfig.COMMON.generatorUpgradeFluidCost;
        var output = JDTEConfig.COMMON.generatorUpgradeEnergyMultiplier;
        int oldCost = cost.get();
        int oldOutput = output.get();
        try {
            cost.set(4);
            output.set(5);
            UpgradeHelper.getUpgradeHandler(generator).setStackInSlot(0, new ItemStack(JDTEItems.GENERATOR_UPGRADE.get()));
            generator.getFluidTank().setFluid(new FluidStack(Fluids.WATER, 3));
            generator.doGenerate();
            assertEquals(3, generator.getFluidTank().getFluidAmount());
            assertEquals(0, generator.getEnergyStored());
            generator.getFluidTank().setFluid(new FluidStack(Fluids.WATER, 4));
            generator.doGenerate();
            assertEquals(0, generator.getFluidTank().getFluidAmount());
            assertEquals(50, generator.getEnergyStored());
        } finally {
            cost.set(oldCost);
            output.set(oldOutput);
        }
    }

    private static final class ConfigIndependentGenerator extends ExtendedGeneratorBE {
        private ConfigIndependentGenerator() {
            super(BlockPos.ZERO, JDTEBlocks.EXTENDED_GENERATOR.get().defaultBlockState());
        }

        @Override
        public int getMaxEnergy() {
            return 1_000_000;
        }

        @Override
        public int getFEPerTick() {
            return 1_000;
        }

        @Override
        public int getFePerFuelTick() {
            return 15;
        }

        @Override
        public int getBurnSpeedMultiplier() {
            return 4;
        }
    }
}
