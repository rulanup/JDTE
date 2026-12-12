package com.jdte.common.blockentities;

import com.jdte.common.items.ConsciousnessCoreItem;
import com.jdte.common.player.PlayerCloneData;
import com.jdte.setup.JDTEAttachments;
import com.jdte.setup.JDTEBlockEntities;
import com.jdte.setup.JDTEBlocks;
import com.jdte.setup.JDTEConfig;
import com.jdte.setup.JDTEFluids;
import com.jdte.setup.JDTEItems;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.energy.EnergyStorage;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.FluidUtil;
import net.neoforged.neoforge.fluids.capability.IFluidHandler.FluidAction;
import net.neoforged.neoforge.fluids.capability.templates.FluidTank;

import java.util.UUID;

public final class CloneStationBE extends BlockEntity {
    private UUID owner;
    public final FluidTank tank = new FluidTank(16000, fluid -> fluid.is(JDTEFluids.LIFE_FLUID_SOURCE.get())) {
        @Override protected void onContentsChanged() { setChanged(); }
    };
    public final EnergyStorage energy = new EnergyStorage(500000) {
        @Override public int receiveEnergy(int amount, boolean simulate) {
            int received = super.receiveEnergy(amount, simulate);
            if (!simulate && received > 0) setChanged();
            return received;
        }
        @Override public int extractEnergy(int amount, boolean simulate) {
            int extracted = super.extractEnergy(amount, simulate);
            if (!simulate && extracted > 0) setChanged();
            return extracted;
        }
    };

    public CloneStationBE(BlockPos pos, BlockState state) {
        super(JDTEBlockEntities.CLONE_STATION.get(), pos, state);
    }

    public Component interact(ServerPlayer player, ItemStack stack) {
        var roster = player.getData(JDTEAttachments.PLAYER_CLONE);
        if (getBlockState().is(JDTEBlocks.CLONE_LIFE_SUPPORT.get())) {
            if (!stack.is(JDTEItems.PLAYER_CLONE_MODULE.get()) || owner != null && !owner.equals(player.getUUID())) {
                return Component.translatable("jdte.clone.link_failed");
            }
            owner = player.getUUID();
            setChanged();
            roster.selected().link(GlobalPos.of(level.dimension(), worldPosition));
            return Component.translatable("jdte.clone.linked", roster.index() + 1);
        }
        var sample = stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag();
        if (!(stack.getItem() instanceof ConsciousnessCoreItem core) || !sample.hasUUID("sample")
                || !sample.getUUID("sample").equals(player.getUUID()) || roster.selected().controllingClone()) {
            return Component.translatable("jdte.clone.bind");
        }
        if (roster.size() >= JDTEConfig.SERVER.maxClones.get()) return Component.translatable("jdte.clone.full");
        var ingot = core.tier == 1 ? JDTEItems.ASHBLOOM_GOLD_INGOT.get() : JDTEItems.TIDE_ETCHED_ALLOY_INGOT.get();
        int amount = 1000 * core.tier;
        if (tank.getFluidAmount() < amount || player.getInventory().countItem(ingot) < 4) {
            return Component.translatable("jdte.clone.need", amount, ingot.getDescription());
        }
        player.getInventory().clearOrCountMatchingItems(item -> item.is(ingot), 4, player.inventoryMenu.getCraftSlots());
        tank.drain(amount, FluidAction.EXECUTE);
        stack.shrink(1);
        roster.addClone().setCoreTier(core.tier);
        return Component.translatable("jdte.clone.created", roster.size());
    }

    public boolean linkedTo(UUID player) {
        return getBlockState().is(JDTEBlocks.CLONE_LIFE_SUPPORT.get()) && player.equals(owner);
    }

    public boolean supply(Inventory inventory) {
        int fe = JDTEConfig.SERVER.energyPerSecond.get();
        int fluid = JDTEConfig.SERVER.lifePerSecond.get();
        if (energy.getEnergyStored() < fe) return false;
        if (tank.getFluidAmount() < fluid) {
            for (int i = 0; i < inventory.getContainerSize(); i++) {
                var stack = inventory.getItem(i);
                if (stack.getCount() != 1) continue;
                var handler = FluidUtil.getFluidHandler(stack).orElse(null);
                if (handler == null) continue;
                var transferred = FluidUtil.tryFluidTransfer(tank, handler,
                        new FluidStack(JDTEFluids.LIFE_FLUID_SOURCE.get(), tank.getSpace()), true);
                if (!transferred.isEmpty()) {
                    inventory.setItem(i, handler.getContainer());
                    break;
                }
            }
        }
        if (tank.getFluidAmount() < fluid) return false;
        energy.extractEnergy(fe, false);
        tank.drain(fluid, FluidAction.EXECUTE);
        return true;
    }

    @Override protected void saveAdditional(CompoundTag tag, HolderLookup.Provider provider) {
        super.saveAdditional(tag, provider);
        tag.put("tank", tank.writeToNBT(provider, new CompoundTag()));
        tag.put("energy", energy.serializeNBT(provider));
        if (owner != null) tag.putUUID("owner", owner);
    }

    @Override protected void loadAdditional(CompoundTag tag, HolderLookup.Provider provider) {
        super.loadAdditional(tag, provider);
        tank.readFromNBT(provider, tag.getCompound("tank"));
        if (tag.contains("energy")) energy.deserializeNBT(provider, tag.get("energy"));
        owner = tag.hasUUID("owner") ? tag.getUUID("owner") : null;
    }
}
