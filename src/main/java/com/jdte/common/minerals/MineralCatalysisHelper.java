package com.jdte.common.minerals;

import com.jdte.JDTE;
import com.jdte.common.recipes.GelCatalysisRecipe;
import com.jdte.setup.JDTEBlocks;
import com.jdte.setup.JDTERecipes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.common.Tags;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.HashSet;
import java.util.Optional;
import java.util.stream.Collectors;

public final class MineralCatalysisHelper {
    public static final int UNIVERSAL_TIER = 4;
    private static final int UNIVERSAL_CATALYSIS_TICKS = 720;
    private static final int UNIVERSAL_GROWTH_TICKS = 600;
    private static final TagKey<Block> EXCLUDED = TagKey.create(Registries.BLOCK, JDTE.id("excluded_mineral_samples"));

    private MineralCatalysisHelper() {
    }

    @Nullable
    public static RecipeHolder<GelCatalysisRecipe> find(ServerLevel level,
                                                        List<RecipeHolder<GelCatalysisRecipe>> recipes,
                                                        BlockState input, int tier) {
        if (input.hasBlockEntity() || input.isAir()) {
            return null;
        }
        boolean declared = false;
        for (var holder : recipes) {
            var recipe = holder.value();
            if (input.is(recipe.input())) {
                declared = true;
                if (recipe.acceptsTier(tier) && !input.is(recipe.output())) {
                    return holder;
                }
            }
        }
        return !declared && tier == UNIVERSAL_TIER && isDetectedOre(level, input)
                ? universalRecipe(input.getBlock())
                : null;
    }

    @Nullable
    public static GelCatalysisRecipe growthRule(ServerLevel level, Block source) {
        var recipes = level.getRecipeManager().getAllRecipesFor(JDTERecipes.GEL_CATALYSIS.get());
        var holder = find(level, recipes, source.defaultBlockState(), UNIVERSAL_TIER);
        return holder != null && holder.value().output() == JDTEBlocks.MINERAL_MOTHER_ROCK.get()
                ? holder.value()
                : null;
    }

    public static RecipeHolder<GelCatalysisRecipe> universalRecipe(Block source) {
        ResourceLocation id = BuiltInRegistries.BLOCK.getKey(source);
        return new RecipeHolder<>(JDTE.id("gel_catalysis/auto/" + id.getNamespace() + "/" + id.getPath()),
                new GelCatalysisRecipe(source, JDTEBlocks.MINERAL_MOTHER_ROCK.get(), UNIVERSAL_CATALYSIS_TICKS,
                        UNIVERSAL_TIER, UNIVERSAL_GROWTH_TICKS, Optional.empty()));
    }

    public static List<ResourceLocation> universalSamples(ServerLevel level) {
        var declared = level.getRecipeManager().getAllRecipesFor(JDTERecipes.GEL_CATALYSIS.get()).stream()
                .map(holder -> holder.value().input()).collect(Collectors.toUnmodifiableSet());
        var candidates = new HashSet<>(MineralSurveyIndex.detectedOres(level.getServer()));
        BuiltInRegistries.BLOCK.getTag(Tags.Blocks.ORES).ifPresent(tag -> tag.forEach(holder ->
                candidates.add(BuiltInRegistries.BLOCK.getKey(holder.value()))));
        return candidates.stream().filter(id -> BuiltInRegistries.BLOCK.getOptional(id)
                        .filter(block -> !declared.contains(block) && !block.defaultBlockState().hasBlockEntity()
                                && isDetectedOre(level, block.defaultBlockState())).isPresent())
                .sorted().toList();
    }

    private static boolean isDetectedOre(ServerLevel level, BlockState input) {
        Block source = input.getBlock();
        if (source.asItem() == Items.AIR || input.is(EXCLUDED)) {
            return false;
        }
        ResourceLocation id = BuiltInRegistries.BLOCK.getKey(source);
        // Vanilla also uses ore features to place dirt, gravel and decorative stone.
        return input.is(Tags.Blocks.ORES) || !id.getNamespace().equals("minecraft")
                && !input.is(Tags.Blocks.STONES) && MineralSurveyIndex.detectedOres(level.getServer()).contains(id);
    }
}
