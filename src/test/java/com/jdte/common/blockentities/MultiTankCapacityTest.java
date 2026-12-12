package com.jdte.common.blockentities;

import com.direwolf20.justdirethings.common.blockentities.basebe.BaseMachineBE;
import com.jdte.common.upgrades.UpgradeHelper;
import com.jdte.common.utils.MachineGuiTanks;
import com.jdte.setup.JDTEBlocks;
import com.jdte.setup.JDTEItems;
import net.minecraft.core.BlockPos;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.templates.FluidTank;
import org.junit.jupiter.api.Test;

import java.util.List;

import static net.neoforged.neoforge.fluids.capability.IFluidHandler.FluidAction.*;
import static org.junit.jupiter.api.Assertions.*;

class MultiTankCapacityTest {
    private static final BlockPos POS = BlockPos.ZERO;

    private ExtendedFluidMixerBE mixer() {
        return new ExtendedFluidMixerBE(POS, JDTEBlocks.EXTENDED_FLUID_MIXER.get().defaultBlockState());
    }

    @Test
    void extendedMixerUsesTheInstalledCapacityInEveryTankAndAfterReload() {
        var machine = mixer();
        var slots = UpgradeHelper.getUpgradeHandler(machine);
        var cards = List.of(JDTEItems.ULTIMATE_CAPACITY_UPGRADE, JDTEItems.ULTIMATE_OVERCLOCK_UPGRADE,
                JDTEItems.ULTIMATE_MIXING_PARALLEL_UPGRADE, JDTEItems.CAPACITY_UPGRADE, JDTEItems.CAPACITY_UPGRADE,
                JDTEItems.CAPACITY_UPGRADE, JDTEItems.FLUID_UPGRADE, JDTEItems.FLUID_UPGRADE);
        for (int i = 0; i < cards.size(); i++) {
            assertTrue(slots.insertItem(i, new ItemStack(cards.get(i).get()), false).isEmpty());
        }
        int capacity = 12_800_000;
        var pipes = machine.getCombinedFluidHandler();
        for (int i = 0; i < pipes.getTanks(); i++) assertEquals(capacity, pipes.getTankCapacity(i), "pipe tank " + i);
        assertEquals(capacity, pipes.fill(new FluidStack(Fluids.WATER, capacity), EXECUTE));
        assertEquals(capacity, pipes.fill(new FluidStack(Fluids.LAVA, capacity), SIMULATE));
        assertEquals(capacity, pipes.fill(new FluidStack(Fluids.LAVA, capacity), EXECUTE));
        assertFalse(pipes.isFluidValid(2, new FluidStack(Fluids.WATER, 1)));
        assertEquals(capacity, machine.outputTank.fill(new FluidStack(Fluids.WATER, capacity), EXECUTE));
        assertEquals(capacity, pipes.drain(capacity, SIMULATE).getAmount());

        var registries = RegistryAccess.fromRegistryOfRegistries(BuiltInRegistries.REGISTRY);
        CompoundTag saved = machine.saveWithoutMetadata(registries);
        var restored = mixer();
        restored.loadWithComponents(saved, registries);
        for (FluidTank tank : MachineGuiTanks.tanks(restored)) {
            assertEquals(capacity, tank.getCapacity());
            assertEquals(capacity, tank.getFluidAmount());
        }
        UpgradeHelper.getUpgradeHandler(restored).extractItem(0, 1, false);
        for (FluidTank tank : MachineGuiTanks.tanks(restored)) {
            assertEquals(256_000, tank.getCapacity());
            assertEquals(0, tank.fill(tank.getFluid().copyWithAmount(1), SIMULATE));
            assertEquals(0, tank.fill(tank.getFluid().copyWithAmount(1), EXECUTE));
            assertEquals(capacity, tank.drain(capacity, EXECUTE).getAmount());
        }
    }

    @Test
    void allProductionTanksTrackCardChangesWithoutWaitingForWork() {
        var brewer = new AdvancedPotionBrewerBE(POS, JDTEBlocks.ADVANCED_POTION_BREWER.get().defaultBlockState());
        check(brewer, List.of(brewer.getWaterFluidTank(), brewer.getTimeFluidTank()));
        for (var machine : List.<BaseMachineBE>of(
                new AdvancedFluidMixerBE(POS, JDTEBlocks.ADVANCED_FLUID_MIXER.get().defaultBlockState()),
                new AdvancedGelGeneratorBE(POS, JDTEBlocks.ADVANCED_GEL_GENERATOR.get().defaultBlockState()),
                new ExtendedGelGeneratorBE(POS, JDTEBlocks.EXTENDED_GEL_GENERATOR.get().defaultBlockState()),
                new BioFactoryBE(POS, JDTEBlocks.BIO_FACTORY.get().defaultBlockState()),
                new LifeSynthesisVatBE(POS, JDTEBlocks.LIFE_SYNTHESIS_VAT.get().defaultBlockState()),
                new LootFabricatorBE(POS, JDTEBlocks.LOOT_FABRICATOR.get().defaultBlockState()),
                new MineralExtractorBE(POS, JDTEBlocks.MINERAL_EXTRACTOR.get().defaultBlockState()),
                new LargeMineralExtractorBE(POS, JDTEBlocks.LARGE_MINERAL_EXTRACTOR.get().defaultBlockState()))) {
            check(machine, MachineGuiTanks.tanks(machine));
        }
    }

    private void check(BaseMachineBE machine, List<? extends FluidTank> tanks) {
        assertTrue(tanks.size() > 1);
        var slots = UpgradeHelper.getUpgradeHandler(machine);
        int base = tanks.getFirst().getCapacity();
        assertTrue(slots.insertItem(0, new ItemStack(JDTEItems.FLUID_UPGRADE.get()), false).isEmpty());
        for (var tank : tanks) assertEquals(base * 2, tank.getCapacity(), machine.getClass().getSimpleName());
        slots.extractItem(0, 1, false);
        for (var tank : tanks) assertEquals(base, tank.getCapacity());
    }
}
