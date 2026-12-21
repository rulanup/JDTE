package com.jdte.common.manager;

import com.direwolf20.justdirethings.setup.Registration;
import com.jdte.common.blockentities.CatalysisGooBE;
import com.jdte.common.fluid.GooFluid;
import com.jdte.common.fluid.GooLiquidBlock;
import com.jdte.common.minerals.MineralCatalysisHelper;
import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.crafting.RecipeManager;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

final class GooContactHandler {
    private Object generation;
    private final Map<GooFluid, Map<BlockState, BlockState>> conversions = new HashMap<>();

    void apply(ServerLevel level, BlockPos target, Direction face, GooFluid kind) {
        var state = level.getBlockState(target);
        if (state.isAir() || state.getBlock() instanceof GooLiquidBlock) return;
        if (!kind.jdt) {
            var recipe = MineralCatalysisHelper.find(level, state, kind.tier);
            if (recipe != null) {
                CatalysisGooBE.applyCatalysis(level, target, face, recipe.value(),
                        BuiltInRegistries.BLOCK.getKey(state.getBlock()), level.random);
            }
            return;
        }
        var recipes = level.getRecipeManager();
        if (generation != recipes.getRecipes()) {
            conversions.clear();
            generation = recipes.getRecipes();
        }
        var output = conversions.computeIfAbsent(kind, ignored -> new IdentityHashMap<>())
                .computeIfAbsent(state, input -> lookup(recipes, kind.tier, input));
        if (output == state) return;
        if (output.hasProperty(BlockStateProperties.FACING)) output = output.setValue(BlockStateProperties.FACING, face);
        level.setBlockAndUpdate(target, output);
    }

    private static BlockState lookup(RecipeManager recipes, int tier, BlockState state) {
        for (var holder : recipes.getAllRecipesFor(Registration.GOO_SPREAD_RECIPE_TYPE.get())) {
            var recipe = holder.value();
            if (tier >= recipe.getTierRequirement() && state == recipe.getInput()) return recipe.getOutput();
        }
        for (var holder : recipes.getAllRecipesFor(Registration.GOO_SPREAD_RECIPE_TYPE_TAG.get())) {
            var recipe = holder.value();
            if (tier >= recipe.getTierRequirement() && state.is(recipe.getInput().getTag())) return recipe.getOutput();
        }
        return state;
    }
}
