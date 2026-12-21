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

    private static java.util.Collection<?> generation;
    private static java.util.Map<Block, List<RecipeHolder<GelCatalysisRecipe>>> byInput = java.util.Map.of();
    private static List<ResourceLocation> samples;

    // RecipeManager replaces its immutable by-name map on reload. Build only on first use.
    private static void prepare(ServerLevel level) {
        var manager = level.getRecipeManager();
        var current = manager.getRecipes();
        if (generation == current) return;
        byInput = manager.getAllRecipesFor(JDTERecipes.GEL_CATALYSIS.get()).stream()
                .collect(Collectors.groupingBy(r -> r.value().input()));
        generation = current;
        samples = null;
    }

    public static void invalidate() {
        generation = null;
        byInput = java.util.Map.of();
        samples = null;
    }

    @Nullable
    public static RecipeHolder<GelCatalysisRecipe> find(ServerLevel level, BlockState input, int tier) {
        if (input.getBlock() instanceof net.minecraft.world.level.block.LiquidBlock && !input.getFluidState().isSource()) {
            return null;
        }
        boolean machine = input.hasBlockEntity() && input.getBlock().getClass() != com.jdte.common.blocks.CatalysisGooBlock.class;
        if (input.isAir() || machine && (tier != UNIVERSAL_TIER || !(input.is(JDTEBlocks.EXTENDED_TIME_ACCELERATOR.get())
                || input.is(JDTEBlocks.ADVANCED_ENERGY_TRANSMITTER.get())))) {
            return null;
        }
        prepare(level);
        var recipes = byInput.getOrDefault(input.getBlock(), List.of());
        boolean declared = false;
        for (var holder : recipes) {
            var recipe = holder.value();
            if (input.is(recipe.input())) {
                declared = true;
                if ((!machine || recipe.requiresWorld()) && recipe.acceptsTier(tier) && !input.is(recipe.output())) {
                    return holder;
                }
            }
        }
        return !input.hasBlockEntity() && !declared && tier == UNIVERSAL_TIER && isDetectedOre(level, input)
                ? universalRecipe(input.getBlock())
                : null;
    }

    @Nullable
    public static GelCatalysisRecipe growthRule(ServerLevel level, Block source) {
        var holder = find(level, source.defaultBlockState(), UNIVERSAL_TIER);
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
        prepare(level);
        if (samples != null) return samples;
        var declared = byInput.keySet();
        var candidates = new HashSet<>(MineralSurveyIndex.detectedOres(level.getServer()));
        BuiltInRegistries.BLOCK.getTag(Tags.Blocks.ORES).ifPresent(tag -> tag.forEach(holder ->
                candidates.add(BuiltInRegistries.BLOCK.getKey(holder.value()))));
        samples = candidates.stream().filter(id -> BuiltInRegistries.BLOCK.getOptional(id)
                        .filter(block -> !declared.contains(block) && !block.defaultBlockState().hasBlockEntity()
                                && isDetectedOre(level, block.defaultBlockState())).isPresent())
                .sorted().toList();
        return samples;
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
