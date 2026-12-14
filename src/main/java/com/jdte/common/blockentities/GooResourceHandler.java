package com.jdte.common.blockentities;

import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.Tag;
import net.neoforged.neoforge.capabilities.BlockCapability;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.energy.IEnergyStorage;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.fluids.capability.IFluidHandler.FluidAction;

/** A resource sample keeps the components used for both simulation and extraction. */
public interface GooResourceHandler<H, S> {
    BlockCapability<H, Direction> capability();
    int tanks(H handler);
    S sample(H handler, int tank);
    long amount(S stack);
    boolean same(S first, S second);
    default net.minecraft.resources.ResourceLocation id(S sample) { return null; }
    S extract(H source, S sample, long amount, boolean simulate);
    long insert(H target, S sample, long amount, boolean simulate);
    Tag save(S sample, long amount, HolderLookup.Provider registries);
    S read(Tag tag, HolderLookup.Provider registries);

    GooResourceHandler<IEnergyStorage, Integer> ENERGY = new GooResourceHandler<>() {
        public BlockCapability<IEnergyStorage, Direction> capability() { return Capabilities.EnergyStorage.BLOCK; }
        public int tanks(IEnergyStorage handler) { return 1; }
        public Integer sample(IEnergyStorage handler, int tank) { return handler.getEnergyStored(); }
        public long amount(Integer stack) { return stack; }
        public boolean same(Integer first, Integer second) { return true; }
        public Integer extract(IEnergyStorage source, Integer sample, long amount, boolean simulate) {
            return source.canExtract() ? source.extractEnergy((int) amount, simulate) : 0;
        }
        public long insert(IEnergyStorage target, Integer sample, long amount, boolean simulate) {
            return target.canReceive() ? target.receiveEnergy((int) amount, simulate) : 0;
        }
        public Tag save(Integer sample, long amount, HolderLookup.Provider registries) {
            return net.minecraft.nbt.IntTag.valueOf((int) amount);
        }
        public Integer read(Tag tag, HolderLookup.Provider registries) { return tag instanceof net.minecraft.nbt.IntTag n ? n.getAsInt() : 0; }
    };

    GooResourceHandler<IFluidHandler, FluidStack> FLUID = new GooResourceHandler<>() {
        public BlockCapability<IFluidHandler, Direction> capability() { return Capabilities.FluidHandler.BLOCK; }
        public int tanks(IFluidHandler handler) { return handler.getTanks(); }
        public FluidStack sample(IFluidHandler handler, int tank) { return handler.getFluidInTank(tank); }
        public net.minecraft.resources.ResourceLocation id(FluidStack stack) {
            return net.minecraft.core.registries.BuiltInRegistries.FLUID.getKey(stack.getFluid());
        }
        public long amount(FluidStack stack) { return stack.getAmount(); }
        public boolean same(FluidStack first, FluidStack second) { return FluidStack.isSameFluidSameComponents(first, second); }
        public FluidStack extract(IFluidHandler source, FluidStack sample, long amount, boolean simulate) {
            return source.drain(sample.copyWithAmount((int) amount), simulate ? FluidAction.SIMULATE : FluidAction.EXECUTE);
        }
        public long insert(IFluidHandler target, FluidStack sample, long amount, boolean simulate) {
            return target.fill(sample.copyWithAmount((int) amount), simulate ? FluidAction.SIMULATE : FluidAction.EXECUTE);
        }
        public Tag save(FluidStack sample, long amount, HolderLookup.Provider registries) {
            return sample.copyWithAmount((int) amount).save(registries);
        }
        public FluidStack read(Tag tag, HolderLookup.Provider registries) {
            return FluidStack.parse(registries, tag).orElse(FluidStack.EMPTY);
        }
    };
}
