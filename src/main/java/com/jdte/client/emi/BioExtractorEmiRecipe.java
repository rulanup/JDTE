package com.jdte.client.emi;

import com.jdte.client.jei.JeiIdHelper;
import com.jdte.client.jei.bioextractor.BioExtractorJeiRecipe;
import dev.emi.emi.api.EmiRegistry;
import dev.emi.emi.api.recipe.BasicEmiRecipe;
import dev.emi.emi.api.recipe.EmiRecipeCategory;
import dev.emi.emi.api.stack.EmiStack;
import dev.emi.emi.api.widget.WidgetHolder;
import net.minecraft.network.chat.Component;

final class BioExtractorEmiRecipe extends BasicEmiRecipe {
    private BioExtractorEmiRecipe(EmiRecipeCategory category, BioExtractorJeiRecipe recipe) {
        super(category, recipe.id(), 150, 18 * Math.max(1, (recipe.outputItems().size() + (recipe.outputFluid().isPresent() ? 1 : 0) + 4) / 5));
        inputs.add(EmiStack.of(recipe.entityIcon()));
        recipe.outputFluid().ifPresent(f -> outputs.add(EmiStack.of(f.getFluid(), f.getComponentsPatch(), f.getAmount())));
        for (var output : recipe.outputItems()) outputs.add(EmiStack.of(output.stack()).setChance(output.chance()));
    }

    @Override public void addWidgets(WidgetHolder widgets) {
        widgets.addSlot(inputs.getFirst(), 0, 0);
        widgets.addTexture(dev.emi.emi.api.render.EmiTexture.EMPTY_ARROW, 24, 0);
        for (int i = 0; i < outputs.size(); i++)
            widgets.addSlot(outputs.get(i), 56 + i % 5 * 18, i / 5 * 18).recipeContext(this);
    }

    static void register(EmiRegistry registry) {
        var machines = BioExtractorJeiRecipe.getMachines();
        var category = new EmiRecipeCategory(JeiIdHelper.displayId("bio_extractor"), EmiStack.of(machines.getFirst())) {
            @Override public Component getName() { return machines.getFirst().getHoverName(); }
        };
        registry.addCategory(category);
        machines.forEach(stack -> registry.addWorkstation(category, EmiStack.of(stack)));
        for (var recipe : BioExtractorJeiRecipe.getRecipes()) registry.addRecipe(new BioExtractorEmiRecipe(category, recipe));
    }
}
