package com.jdte.client.emi;

import com.jdte.JDTE;
import com.jdte.common.fluid.GooFluid;
import com.jdte.common.recipes.FluidMixerRecipe;
import com.jdte.setup.JDTEBlocks;
import com.jdte.setup.JDTERecipes;
import dev.emi.emi.api.EmiRegistry;
import dev.emi.emi.api.recipe.BasicEmiRecipe;
import dev.emi.emi.api.recipe.EmiRecipeCategory;
import dev.emi.emi.api.stack.EmiIngredient;
import dev.emi.emi.api.stack.EmiStack;
import dev.emi.emi.api.widget.WidgetHolder;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;

final class GooMixingEmiRecipe extends BasicEmiRecipe {
    private final int duration;

    private GooMixingEmiRecipe(EmiRecipeCategory category, ResourceLocation id, FluidMixerRecipe recipe) {
        super(category, id, 106, 24);
        inputs.add(EmiStack.of(recipe.fluidInputA().getFluid(), recipe.fluidInputA().getAmount()));
        var item = recipe.itemInput().orElseThrow();
        inputs.add(EmiIngredient.of(item.ingredient(), item.count()));
        outputs.add(EmiStack.of(recipe.output().getFluid(), recipe.output().getAmount()));
        duration = recipe.processTicks() * 50;
    }

    public void addWidgets(WidgetHolder widgets) {
        widgets.addSlot(inputs.getFirst(), 0, 3);
        widgets.addSlot(inputs.get(1), 23, 3);
        widgets.addFillingArrow(47, 4, duration);
        widgets.addSlot(outputs.getFirst(), 86, 3).recipeContext(this);
    }

    static void register(EmiRegistry registry) {
        var icon = EmiStack.of(JDTEBlocks.ADVANCED_FLUID_MIXER.get());
        var category = new EmiRecipeCategory(JDTE.id("fluid_mixer"), icon) {
            @Override public Component getName() { return JDTEBlocks.ADVANCED_FLUID_MIXER.get().getName(); }
        };
        registry.addCategory(category);
        registry.addWorkstation(category, icon);
        registry.addWorkstation(category, EmiStack.of(JDTEBlocks.EXTENDED_FLUID_MIXER.get()));
        for (var holder : registry.getRecipeManager().getAllRecipesFor(JDTERecipes.FLUID_MIXER_RECIPE_TYPE.get())) {
            var recipe = holder.value();
            if (recipe.output().getFluidType() instanceof GooFluid.Type && recipe.fluidInputB().isEmpty() && recipe.itemInput().isPresent()) {
                registry.addRecipe(new GooMixingEmiRecipe(category, holder.id(), recipe));
            }
        }
    }
}
