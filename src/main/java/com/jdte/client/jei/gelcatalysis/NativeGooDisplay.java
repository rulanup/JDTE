package com.jdte.client.jei.gelcatalysis;

import com.direwolf20.justdirethings.client.jei.OreToResourceRecipe;
import com.direwolf20.justdirethings.datagen.recipes.GooSpreadRecipe;
import com.direwolf20.justdirethings.datagen.recipes.GooSpreadRecipeTag;
import com.jdte.common.blockentities.GelGeneratorBE;
import com.jdte.setup.JDTEBlocks;
import java.util.List;
import net.minecraft.world.level.block.Block;
import net.neoforged.neoforge.common.Tags;
import net.neoforged.neoforge.common.crafting.BlockTagIngredient;

public final class NativeGooDisplay extends GooSpreadRecipe {
    public final GelCatalysisJeiRecipe view;

    public NativeGooDisplay(GelCatalysisJeiRecipe view) {
        super(view.id(), view.recipe().input().defaultBlockState(), view.recipe().output().defaultBlockState(),
                view.recipe().tier(), view.recipe().ticks());
        this.view = view;
    }

    public static final class Tagged extends GooSpreadRecipeTag {
        public final GelCatalysisJeiRecipe view;
        public Tagged(GelCatalysisJeiRecipe view) {
            super(view.id(), new BlockTagIngredient(Tags.Blocks.ORES),
                    view.recipe().output().defaultBlockState(), view.recipe().tier(), view.recipe().ticks());
            this.view = view;
        }
    }

    public static List<OreToResourceRecipe> oreResources() {
        List<Block> clusters = List.of(JDTEBlocks.RAW_ROCKVEIN_IRON_CLUSTER.get(), JDTEBlocks.RAW_ASHBLOOM_GOLD_CLUSTER.get(),
                JDTEBlocks.RAW_STARPRISM_CLUSTER.get(), JDTEBlocks.RAW_TIDE_ETCHED_ALLOY_CLUSTER.get());
        return clusters.stream().map(b -> new OreToResourceRecipe(b, GelGeneratorBE.getOutputItemForState(b.defaultBlockState()))).toList();
    }
}
