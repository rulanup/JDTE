package com.jdte.common.blockentities;

import com.jdte.common.blocks.CatalysisGooBlock;
import com.jdte.common.minerals.MineralCatalysisHelper;
import com.jdte.common.recipes.GelCatalysisRecipe;
import com.jdte.setup.JDTEBlockEntities;
import com.jdte.setup.JDTEBlocks;
import com.jdte.setup.JDTEDataComponents;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;

public class ExtendedGelGeneratorBE extends GelGeneratorBE implements ExtendedUpgradeMachine {
    public ExtendedGelGeneratorBE(BlockPos pos, BlockState state) {
        super(JDTEBlockEntities.EXTENDED_GEL_GENERATOR.get(), pos, state);
    }

    @Override
    protected int machineGelTier(ItemStack stack) {
        return stack.getItem() instanceof BlockItem item && item.getBlock().getClass() == CatalysisGooBlock.class
                ? ((CatalysisGooBlock) item.getBlock()).tier() : super.machineGelTier(stack);
    }

    @Override
    protected net.neoforged.neoforge.fluids.FluidStack findFluidConversionResult(int tier) {
        var stack = itemHandler.getStackInSlot(GEL_SLOT);
        return stack.getItem() instanceof BlockItem item && item.getBlock() instanceof CatalysisGooBlock
                ? net.neoforged.neoforge.fluids.FluidStack.EMPTY : super.findFluidConversionResult(tier);
    }

    @Override
    protected ItemConversion findItemConversion(ItemStack input, int tier) {
        var gel = itemHandler.getStackInSlot(GEL_SLOT);
        boolean mineral = gel.getItem() instanceof BlockItem item && item.getBlock().getClass() == CatalysisGooBlock.class;
        if ((!mineral && !gel.isEmpty()) || !(input.getItem() instanceof BlockItem block) || !(level instanceof ServerLevel server)) {
            return super.findItemConversion(input, tier);
        }
        var state = block.getBlock().defaultBlockState();
        boolean morph = gel.is(JDTEBlocks.MORPH_GOO.get().asItem());
        var match = MineralCatalysisHelper.find(server, state, morph ? GelCatalysisRecipe.MORPH : tier);
        if (match == null && gel.isEmpty() && tier == 4) {
            match = MineralCatalysisHelper.find(server, state, GelCatalysisRecipe.MORPH);
        }
        if (match == null) return mineral ? ItemConversion.EMPTY : super.findItemConversion(input, tier);
        var output = match.value().output();
        if (output == JDTEBlocks.MINERAL_MOTHER_ROCK.get()) {
            var stack = new ItemStack(output);
            stack.set(JDTEDataComponents.MINERAL_SOURCE.get(), BuiltInRegistries.BLOCK.getKey(block.getBlock()));
            return new ItemConversion(stack, false);
        }
        return new ItemConversion(getOutputItemForState(output.defaultBlockState()), output instanceof com.direwolf20.justdirethings.common.blocks.baseblocks.BaseRawOre);
    }
}
