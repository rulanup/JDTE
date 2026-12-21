package com.jdte.common.integrations;

import com.jdte.common.blockentities.GooResourceHandler;
import mekanism.api.Action;
import mekanism.api.chemical.ChemicalStack;
import mekanism.api.chemical.IChemicalHandler;
import mekanism.common.capabilities.Capabilities;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.Tag;
import net.neoforged.neoforge.capabilities.BlockCapability;

public final class MekanismChemicalHandler implements GooResourceHandler<IChemicalHandler, ChemicalStack> {
    public BlockCapability<IChemicalHandler, Direction> capability() { return Capabilities.CHEMICAL.block(); }
    public int tanks(IChemicalHandler handler) { return handler.getChemicalTanks(); }
    public ChemicalStack sample(IChemicalHandler handler, int tank) { return handler.getChemicalInTank(tank); }
    public net.minecraft.resources.ResourceLocation id(ChemicalStack stack) {
        return mekanism.api.MekanismAPI.CHEMICAL_REGISTRY.getKey(stack.getChemical());
    }
    public long amount(ChemicalStack stack) { return stack.getAmount(); }
    public boolean same(ChemicalStack first, ChemicalStack second) { return ChemicalStack.isSameChemical(first, second); }
    public ChemicalStack extract(IChemicalHandler source, ChemicalStack sample, long amount, boolean simulate) {
        return source.extractChemical(sample.copyWithAmount(amount), simulate ? Action.SIMULATE : Action.EXECUTE);
    }
    public long insert(IChemicalHandler target, ChemicalStack sample, long amount, boolean simulate) {
        var rest = target.insertChemical(sample.copyWithAmount(amount), simulate ? Action.SIMULATE : Action.EXECUTE);
        return amount - rest.getAmount();
    }
    public Tag save(ChemicalStack sample, long amount, HolderLookup.Provider registries) {
        return sample.copyWithAmount(amount).save(registries);
    }
    public ChemicalStack read(Tag tag, HolderLookup.Provider registries) {
        return ChemicalStack.parse(registries, tag).orElse(ChemicalStack.EMPTY);
    }
}
