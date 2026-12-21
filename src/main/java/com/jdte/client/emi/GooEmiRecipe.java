package com.jdte.client.emi;

import com.direwolf20.justdirethings.setup.Registration;
import com.jdte.JDTE;
import com.jdte.client.jei.gelcatalysis.GelCatalysisJeiRecipe;
import com.jdte.common.blockentities.GelGeneratorBE;
import com.jdte.setup.JDTEBlocks;
import dev.emi.emi.api.EmiRegistry;
import dev.emi.emi.api.recipe.BasicEmiRecipe;
import dev.emi.emi.api.recipe.EmiRecipeCategory;
import dev.emi.emi.api.stack.EmiIngredient;
import dev.emi.emi.api.stack.EmiStack;
import dev.emi.emi.api.widget.WidgetHolder;
import java.util.List;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.state.BlockState;

final class GooEmiRecipe extends BasicEmiRecipe {
    private GooEmiRecipe(EmiRecipeCategory category, ResourceLocation id, EmiIngredient input, EmiIngredient tool, EmiStack output) {
        super(category, id, 106, 24);
        inputs.add(input);
        catalysts.add(tool);
        outputs.add(output);
    }

    public void addWidgets(WidgetHolder widgets) {
        widgets.addSlot(inputs.getFirst(), 0, 3);
        widgets.addSlot(catalysts.getFirst(), 23, 3);
        widgets.addFillingArrow(47, 4, 1000);
        widgets.addSlot(outputs.getFirst(), 86, 3).recipeContext(this);
    }

    private static EmiRecipeCategory category(String path, String title, EmiStack icon) {
        return new EmiRecipeCategory(ResourceLocation.fromNamespaceAndPath("justdirethings", path), icon) {
            @Override public Component getName() { return Component.translatable(title); }
        };
    }

    private static EmiStack stack(BlockState state) {
        return state.getBlock() instanceof LiquidBlock && !state.getFluidState().isEmpty()
                ? EmiStack.of(state.getFluidState().getType(), 1000) : EmiStack.of(state.getBlock());
    }

    static void register(EmiRegistry registry) {
        var base = List.of(Registration.GooBlock_Tier1_ITEM.get(), Registration.GooBlock_Tier2_ITEM.get(),
                Registration.GooBlock_Tier3_ITEM.get(), Registration.GooBlock_Tier4_ITEM.get()).stream().map(EmiStack::of).toList();
        var spread = category("goo_spread_recipe", "justdirethings.goospreadrecipe.title", base.getFirst());
        var tags = category("goo_spread_recipe_tag", "justdirethings.goospreadrecipetag.title", base.getFirst());
        var ore = category("ore_to_resource", "justdirethings.oretoresource.title", EmiStack.of(JDTEBlocks.RAW_ROCKVEIN_IRON_CLUSTER.get()));
        for (var c : List.of(spread, tags, ore)) registry.addCategory(c);
        for (var c : List.of(spread, tags)) {
            base.forEach(s -> registry.addWorkstation(c, s));
            GelCatalysisJeiRecipe.allGoos().forEach(s -> registry.addWorkstation(c, EmiStack.of(s)));
        }
        registry.getRecipeManager().getAllRecipesFor(Registration.GOO_SPREAD_RECIPE_TYPE.get()).forEach(holder -> {
            var r = holder.value();
            registry.addRecipe(new GooEmiRecipe(spread, holder.id(), stack(r.getInput()), tools(base, r.getTierRequirement()), stack(r.getOutput())));
        });
        registry.getRecipeManager().getAllRecipesFor(Registration.GOO_SPREAD_RECIPE_TYPE_TAG.get()).forEach(holder -> {
            var r = holder.value();
            var input = EmiIngredient.of(r.getInput().getItems().map(EmiStack::of).toList());
            registry.addRecipe(new GooEmiRecipe(tags, holder.id(), input, tools(base, r.getTierRequirement()), stack(r.getOutput())));
        });
        for (var view : GelCatalysisJeiRecipe.getRecipes()) {
            var id = view.id();
            if (id.getPath().startsWith("gel_catalysis/auto/")) id = id.withPrefix("/");
            var output = view.recipe().output() instanceof LiquidBlock
                    ? stack(view.recipe().output().defaultBlockState()) : EmiStack.of(view.output());
            if (view.recipe().outcome().oneIn() > 1) {
                output.setChance(1.0F / view.recipe().outcome().oneIn());
            }
            var catalysts = new java.util.ArrayList<EmiStack>();
            for (var goo : view.goos()) catalysts.add(EmiStack.of(goo));
            if (view.supportsMorphFluid()) catalysts.add(EmiStack.of(com.jdte.common.fluid.GooFluid.MORPH.source.get(), 1000));
            registry.addRecipe(new GooEmiRecipe(view.tagged() ? tags : spread, id, stack(view.recipe().input().defaultBlockState()),
                    EmiIngredient.of(catalysts), output));
        }
        var clusters = new java.util.ArrayList<>(GelCatalysisJeiRecipe.resourceClusters());
        clusters.addAll(List.of(Registration.RawFerricoreOre.get(), Registration.RawBlazegoldOre.get(),
                Registration.RawCelestigemOre.get(), Registration.RawEclipseAlloyOre.get(),
                Registration.RawCoal_T1.get(), Registration.RawCoal_T2.get(), Registration.RawCoal_T3.get(), Registration.RawCoal_T4.get()));
        for (var block : clusters) {
            var id = BuiltInRegistries.BLOCK.getKey(block);
            ItemStack result = GelGeneratorBE.getOutputItemForState(block.defaultBlockState());
            registry.addRecipe(new GooEmiRecipe(ore, JDTE.id("/emi/ore_to_resource/" + id.getNamespace() + "/" + id.getPath()),
                    EmiStack.of(block), EmiStack.of(Items.IRON_PICKAXE), EmiStack.of(result)));
        }
    }

    private static EmiIngredient tools(List<EmiStack> goos, int tier) {
        return EmiIngredient.of(goos.subList(Math.clamp(tier - 1, 0, 3), 4));
    }
}
