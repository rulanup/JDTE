package com.jdte.common.integrations;

import com.jdte.common.blockentities.GooProfile;
import com.jdte.common.blockentities.GooRoute.Medium;
import mekanism.common.lib.transmitter.TransmissionType;
import mekanism.common.tile.interfaces.ISideConfiguration;
import mekanism.api.Action;
import mekanism.api.inventory.IMekanismInventory;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.items.IItemHandler;

/** Called only when Mekanism is installed. */
public final class MekanismGooIntegration {
    private MekanismGooIntegration() {}

    public static int role(net.minecraft.world.level.block.entity.BlockEntity be, Medium medium, Direction side) {
        if (!(be instanceof ISideConfiguration machine) || machine.getConfig() == null) return -1;
        var type = switch (medium) {
            case ITEM -> TransmissionType.ITEM;
            case ENERGY -> TransmissionType.ENERGY;
            case FLUID -> TransmissionType.FLUID;
            case CHEMICAL -> TransmissionType.CHEMICAL;
        };
        if (machine.getConfig().getConfig(type) == null) return -1;
        var info = machine.getConfig().getSlotInfo(type,side);
        return info == null ? 0 : (info.canInput()?1:0) | (info.canOutput()?2:0);
    }

    public static void sample(ServerLevel level, BlockPos pos, Direction side, java.util.List<GooProfile.Material> list) {
        var handler = level.getCapability(mekanism.common.capabilities.Capabilities.CHEMICAL.block(),pos,side);
        if (handler == null) return;
        for (int i=0;i<Math.min(4,handler.getChemicalTanks());i++) {
            var stack = handler.getChemicalInTank(i);
            if (!stack.isEmpty() && !handler.extractChemical(stack.copyWithAmount(1),Action.SIMULATE).isEmpty())
                GooProfile.add(list, Medium.CHEMICAL, stack.getTypeRegistryName(),1 << side.ordinal());
        }
    }

    public static ItemStack extract(ServerLevel level, BlockPos pos, Direction face, IItemHandler handler,
                                    int amount, boolean simulate) {
        var allowed = handler.extractItem(0, amount, true);
        if (allowed.isEmpty()) return ItemStack.EMPTY;
        if (level.getBlockEntity(pos) instanceof IMekanismInventory inventory) {
            var bin = inventory.getInventorySlot(0, face);
            if (bin != null && ItemStack.isSameItemSameComponents(allowed, bin.getStack())
                    && bin.getCount() <= bin.getLimit(bin.getStack()) && bin.getCount() > allowed.getCount()) {
                int count = Math.min(amount, bin.getCount());
                int removed = bin.shrinkStack(count, simulate ? Action.SIMULATE : Action.EXECUTE);
                return allowed.copyWithCount(removed);
            }
        }
        return simulate ? allowed : handler.extractItem(0, amount, false);
    }
}
