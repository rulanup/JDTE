package com.jdte.client.emi;

import com.direwolf20.justdirethings.setup.Registration;
import com.jdte.JDTE;
import com.jdte.client.jei.gelgenerator.GelGeneratorJeiRecipe;
import com.jdte.common.fluid.FuelFluid;
import com.jdte.common.fluid.GooFluid;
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

    private GooMixingEmiRecipe(EmiRecipeCategory category, ResourceLocation id, EmiStack fluid, EmiIngredient item,
                               EmiStack output, int duration) {
        super(category, id, 106, 24);
        inputs.add(fluid);
        inputs.add(item);
        outputs.add(output);
        this.duration = duration;
    }

    private GooMixingEmiRecipe(EmiRecipeCategory category, GelGeneratorJeiRecipe recipe) {
        super(category, recipe.id().withPrefix("/"), 129, 24);
        inputs.add(recipe.hasFluidConversion() ? EmiStack.of(recipe.inputFluid(), recipe.fluidAmount()) : EmiStack.of(recipe.inputStack()));
        inputs.add(EmiIngredient.of(recipe.foodStacks().stream().map(EmiStack::of).toList()));
        catalysts.add(EmiStack.of(recipe.gelStack()));
        outputs.add(recipe.hasFluidConversion() ? EmiStack.of(recipe.outputFluid(), recipe.fluidAmount()) : EmiStack.of(recipe.outputStack()));
        duration = 1000;
    }

    public void addWidgets(WidgetHolder widgets) {
        widgets.addSlot(inputs.getFirst(), 0, 3);
        widgets.addSlot(inputs.get(1), 23, 3);
        int offset = catalysts.isEmpty() ? 0 : 23;
        if (!catalysts.isEmpty()) widgets.addSlot(catalysts.getFirst(), 46, 3);
        widgets.addFillingArrow(47 + offset, 4, duration);
        widgets.addSlot(outputs.getFirst(), 86 + offset, 3).recipeContext(this);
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
            var type = recipe.output().getFluidType();
            if ((type instanceof GooFluid.Type || type instanceof FuelFluid.Type)
                    && recipe.fluidInputB().isEmpty() && recipe.itemInput().isPresent()) {
                var item = recipe.itemInput().orElseThrow();
                registry.addRecipe(new GooMixingEmiRecipe(category, holder.id(),
                        EmiStack.of(recipe.fluidInputA().getFluid(), recipe.fluidInputA().getAmount()),
                        EmiIngredient.of(item.ingredient(), item.count()),
                        EmiStack.of(recipe.output().getFluid(), recipe.output().getAmount()), recipe.processTicks() * 50));
            }
        }
        registerFuelRecipes(registry);
    }

    private static void registerFuelRecipes(EmiRegistry registry) {
        var drop = new EmiRecipeCategory(ResourceLocation.fromNamespaceAndPath("justdirethings", "fluid_drop_recipe"),
                EmiStack.of(Registration.POLYMORPHIC_FLUID_BUCKET.get())) {
            @Override public Component getName() { return Component.translatable("justdirethings.fluiddroprecipe.title"); }
        };
        registry.addCategory(drop);
        for (var holder : registry.getRecipeManager().getAllRecipesFor(Registration.FLUID_DROP_RECIPE_TYPE.get())) {
            var recipe = holder.value();
            var result = recipe.getOutput().getFluidState();
            if (result.getType().getFluidType() instanceof FuelFluid.Type) {
                registry.addRecipe(new GooMixingEmiRecipe(drop, holder.id(), EmiStack.of(recipe.getInput().getFluidState().getType(), 1000),
                        EmiStack.of(recipe.getCatalyst()), EmiStack.of(result.getType(), 1000), 1000));
            }
        }
        var machine = EmiStack.of(JDTEBlocks.EXTENDED_GEL_GENERATOR.get());
        var generator = new EmiRecipeCategory(JDTE.id("extended_gel_generator"), machine) {
            @Override public Component getName() { return JDTEBlocks.EXTENDED_GEL_GENERATOR.get().getName(); }
        };
        registry.addCategory(generator);
        registry.addWorkstation(generator, machine);
        for (var recipe : GelGeneratorJeiRecipe.extendedRecipes(registry.getRecipeManager())) {
            registry.addRecipe(new GooMixingEmiRecipe(generator, recipe));
        }
    }
}
