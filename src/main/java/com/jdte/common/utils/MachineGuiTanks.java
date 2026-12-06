package com.jdte.common.utils;

import com.direwolf20.justdirethings.common.blockentities.basebe.BaseMachineBE;
import com.direwolf20.justdirethings.common.blockentities.basebe.FluidMachineBE;
import com.jdte.common.blockentities.BioFactoryBE;
import com.jdte.common.blockentities.FluidMixerBE;
import com.jdte.common.blockentities.GelGeneratorBE;
import com.jdte.common.blockentities.LifeSynthesisVatBE;
import com.jdte.common.blockentities.LootFabricatorBE;
import com.jdte.common.blockentities.MineralExtractorBE;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.fluids.FluidActionResult;
import net.neoforged.neoforge.fluids.FluidUtil;
import net.neoforged.neoforge.fluids.capability.templates.FluidTank;
import net.neoforged.neoforge.items.wrapper.PlayerMainInvWrapper;

import java.util.List;

/**
 * The fluid tanks a machine shows in its GUI, in the order the screen lays them out, plus the
 * "click a tank with a bucket or fluid container" transfer. Indices are shared by client and server.
 */
public final class MachineGuiTanks {
    private MachineGuiTanks() {
    }

    public static List<? extends FluidTank> tanks(BaseMachineBE machine) {
        if (machine instanceof MineralExtractorBE extractor) {
            return List.of(extractor.getExperienceFluidTank(), extractor.getTimeFluidTank());
        }
        if (machine instanceof BioFactoryBE factory) {
            return List.of(factory.getLifeFluidTank(), factory.getTimeFluidTank(),
                    factory.getProcessFluidTank(), factory.getProductFluidTank());
        }
        if (machine instanceof LootFabricatorBE fabricator) {
            return List.of(fabricator.getLifeFluidTank(), fabricator.getTimeFluidTank());
        }
        if (machine instanceof LifeSynthesisVatBE vat) {
            return List.of(vat.getNutrientTank(), vat.getTimeFluidTank(), vat.getLifeFluidTank());
        }
        if (machine instanceof FluidMixerBE mixer) {
            return List.of(mixer.inputTankA, mixer.inputTankB, mixer.outputTank);
        }
        if (machine instanceof GelGeneratorBE generator) {
            return List.of(generator.getFluidTank(), generator.getOutputFluidTank());
        }
        if (machine instanceof FluidMachineBE fluidMachine && fluidMachine.getFluidTank() != null) {
            return List.of(fluidMachine.getFluidTank());
        }
        return List.of();
    }

    /**
     * Moves fluid between the carried container and one GUI tank: a container holding fluid is emptied into
     * the tank first; otherwise, or if the tank refuses it, the container is filled from the tank.
     */
    public static boolean transferWithCarried(ServerPlayer player, BaseMachineBE machine, int tankIndex) {
        List<? extends FluidTank> tanks = tanks(machine);
        if (tankIndex < 0 || tankIndex >= tanks.size()) return false;
        ItemStack carried = player.containerMenu.getCarried();
        if (carried.isEmpty()) return false;
        FluidTank tank = tanks.get(tankIndex);
        PlayerMainInvWrapper inventory = new PlayerMainInvWrapper(player.getInventory());

        FluidActionResult result = FluidActionResult.FAILURE;
        if (FluidUtil.getFluidContained(carried).isPresent()) {
            result = FluidUtil.tryEmptyContainerAndStow(carried, tank, inventory, Integer.MAX_VALUE, player, true);
        }
        if (!result.isSuccess()) {
            result = FluidUtil.tryFillContainerAndStow(carried, tank, inventory, Integer.MAX_VALUE, player, true);
        }
        if (!result.isSuccess()) return false;

        player.containerMenu.setCarried(result.getResult());
        machine.setChanged();
        machine.markDirtyClient();
        player.containerMenu.broadcastChanges();
        return true;
    }
}
