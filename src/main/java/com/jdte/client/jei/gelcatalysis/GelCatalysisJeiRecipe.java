package com.jdte.client.jei.gelcatalysis;

import com.jdte.client.MineralSurveyClientCache;
import com.jdte.common.content.JDTEContentControl;
import com.jdte.common.fluid.GooFluid;
import com.jdte.common.minerals.MineralCatalysisHelper;
import com.jdte.common.recipes.GelCatalysisRecipe;
import com.jdte.setup.JDTEBlocks;
import com.jdte.setup.JDTEDataComponents;
import com.jdte.setup.JDTEItems;
import com.jdte.setup.JDTERecipes;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;
import net.minecraft.client.Minecraft;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.neoforged.neoforge.common.Tags;

public record GelCatalysisJeiRecipe(ResourceLocation id, GelCatalysisRecipe recipe) {
    public static List<GelCatalysisJeiRecipe> getRecipes() {
        var client = Minecraft.getInstance();
        if (client == null || client.level == null) {
            return List.of();
        }
        var recipes = new ArrayList<>(client.level.getRecipeManager().getAllRecipesFor(JDTERecipes.GEL_CATALYSIS.get()));
        var declared = recipes.stream().map(holder -> holder.value().input()).collect(Collectors.toUnmodifiableSet());
        for (var id : MineralSurveyClientCache.universalOres()) {
            BuiltInRegistries.BLOCK.getOptional(id).filter(block -> !declared.contains(block))
                    .ifPresent(block -> recipes.add(MineralCatalysisHelper.universalRecipe(block)));
        }
        var control = JDTEContentControl.current();
        return recipes.stream().filter(holder -> control.isRecipeEnabled(holder.id()))
                .map(holder -> new GelCatalysisJeiRecipe(holder.id(), holder.value()))
                .filter(recipe -> !recipe.goos().isEmpty()).toList();
    }

    public static List<Block> resourceClusters() {
        return List.of(
                JDTEBlocks.RAW_ROCKVEIN_IRON_CLUSTER.get(),
                JDTEBlocks.RAW_ASHBLOOM_GOLD_CLUSTER.get(),
                JDTEBlocks.RAW_STARPRISM_CLUSTER.get(),
                JDTEBlocks.RAW_TIDE_ETCHED_ALLOY_CLUSTER.get(),
                JDTEBlocks.RAW_FLINTVEIN_COAL_CLUSTER.get(),
                JDTEBlocks.RAW_SCARLET_EMBER_CLUSTER.get(),
                JDTEBlocks.RAW_STARCROWN_COAL_CLUSTER.get(),
                JDTEBlocks.RAW_DUSK_ECLIPSE_EMBER_CLUSTER.get());
    }

    public static List<ItemStack> allGoos() {
        return List.of(new ItemStack(JDTEItems.MORPH_GOO.get()), new ItemStack(JDTEItems.ROCKMARROW_GOO.get()), new ItemStack(JDTEItems.EMBERCALYX_GOO.get()),
                new ItemStack(JDTEItems.STARPENDANT_GOO.get()), new ItemStack(JDTEItems.DUSKTIDE_GOO.get()));
    }

    public List<ItemStack> goos() {
        List<ItemStack> goos = allGoos();
        List<ItemStack> eligible = new ArrayList<>();
        for (int tier = GelCatalysisRecipe.MORPH; tier < goos.size(); tier++) {
            ItemStack goo = goos.get(tier);
            if (recipe().acceptsTier(tier) && JDTEContentControl.current()
                    .isBlockEnabled(BuiltInRegistries.ITEM.getKey(goo.getItem()))) {
                eligible.add(goo);
            }
        }
        if (supportsMorphFluid()) eligible.add(GooFluid.MORPH.bucket.get().getDefaultInstance());
        return eligible;
    }

    public boolean supportsMorphFluid() {
        return recipe.tier() == GelCatalysisRecipe.MORPH
                && JDTEContentControl.current().isBlockEnabled(JDTEBlocks.MORPH_GOO.get())
                && JDTEContentControl.current().isItemEnabled(GooFluid.MORPH.bucket.get().getDefaultInstance());
    }

    public ItemStack output() {
        ItemStack result = new ItemStack(recipe().output());
        if (makesMotherRock()) {
            result.set(JDTEDataComponents.MINERAL_SOURCE.get(), BuiltInRegistries.BLOCK.getKey(recipe().input()));
        }
        return result;
    }

    public boolean tagged() {
        return id.getPath().startsWith("gel_catalysis/auto/") && recipe.input().defaultBlockState().is(Tags.Blocks.ORES);
    }

    public boolean makesMotherRock() {
        return recipe().output() == JDTEBlocks.MINERAL_MOTHER_ROCK.get();
    }
}
