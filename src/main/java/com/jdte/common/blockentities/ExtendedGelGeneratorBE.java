package com.jdte.common.blockentities;

import com.jdte.common.blocks.CatalysisGooBlock;
import com.jdte.common.minerals.MineralCatalysisHelper;
import com.jdte.common.recipes.GelCatalysisRecipe;
import com.jdte.setup.JDTEBlockEntities;
import com.jdte.setup.JDTEBlocks;
import com.jdte.setup.JDTEConfig;
import com.jdte.setup.JDTEDataComponents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.fluids.FluidStack;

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
    protected FluidStack findFluidConversionResult(int tier) {
        var gel = itemHandler.getStackInSlot(GEL_SLOT);
        if (!(gel.getItem() instanceof BlockItem item && item.getBlock() instanceof CatalysisGooBlock)) {
            return super.findFluidConversionResult(tier);
        }
        if (!(level instanceof ServerLevel server) || gel.is(JDTEBlocks.MORPH_GOO.get().asItem())
                || fluidTank.getFluidAmount() < JDTEConfig.COMMON.gelGeneratorFluidConversionAmount.get()) {
            return FluidStack.EMPTY;
        }
        var source = fluidTank.getFluid().getFluid().defaultFluidState().createLegacyBlock();
        var recipe = MineralCatalysisHelper.find(server, source, tier);
        return recipe == null || recipe.value().requiresWorld() ? FluidStack.EMPTY : getOutputFluid(recipe.value().output().defaultBlockState());
    }

    @Override
    protected boolean isValidInputItem(ItemStack stack) {
        // The live mineral index exists only on the server. Allow client prediction for
        // sample blocks and let the server validate the tier, recipe and exclusions.
        if (level != null && level.isClientSide && stack.getItem() instanceof BlockItem block
                && itemHandler.getStackInSlot(GEL_SLOT).getItem() instanceof BlockItem gel
                && gel.getBlock().getClass() == CatalysisGooBlock.class) {
            var state = block.getBlock().defaultBlockState();
            return !state.hasBlockEntity() || block.getBlock().getClass() == CatalysisGooBlock.class;
        }
        return super.isValidInputItem(stack);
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
        if (match.value().requiresWorld()) return ItemConversion.EMPTY;
        var output = match.value().output();
        if (output == JDTEBlocks.MINERAL_MOTHER_ROCK.get()) {
            var stack = new ItemStack(output);
            stack.set(JDTEDataComponents.MINERAL_SOURCE.get(), BuiltInRegistries.BLOCK.getKey(block.getBlock()));
            return new ItemConversion(stack, false);
        }
        return new ItemConversion(getOutputItemForState(output.defaultBlockState()), output instanceof com.direwolf20.justdirethings.common.blocks.baseblocks.BaseRawOre);
    }
}
