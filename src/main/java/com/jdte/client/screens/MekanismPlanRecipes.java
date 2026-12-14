package com.jdte.client.screens;

import com.jdte.common.blockentities.GooRoute.Medium;
import java.util.ArrayList;
import java.util.List;
import mekanism.api.MekanismAPI;
import mekanism.api.chemical.ChemicalStack;
import mekanism.api.recipes.*;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.neoforged.neoforge.fluids.FluidStack;
import static com.jdte.client.screens.GooPlanner.*;

/** Kept outside the always-loaded planner so a pack without Mekanism works. */
final class MekanismPlanRecipes {
    private static Key chemical(ChemicalStack stack) {
        return new Key(Medium.CHEMICAL,MekanismAPI.CHEMICAL_REGISTRY.getKey(stack.getChemical()));
    }
    private static Input chemicals(List<ChemicalStack> stacks) {
        return new Input(stacks.stream().map(MekanismPlanRecipes::chemical).distinct().toList());
    }
    private static Input fluids(List<FluidStack> stacks) {
        return new Input(stacks.stream().map(Key::fluid).distinct().toList());
    }
    private static Input items(List<ItemStack> stacks) {
        return new Input(stacks.stream().map(Key::item).distinct().toList());
    }
    static void collect(RecipeHolder<?> holder,Index index) {
        var id=holder.id();
        var recipe=holder.value();
        if (recipe instanceof PressurizedReactionRecipe r) {
            for (var output:r.getOutputDefinition()) {
                var products=new ArrayList<Key>();
                if (!output.item().isEmpty()) products.add(Key.item(output.item()));
                if (!output.chemical().isEmpty()) products.add(chemical(output.chemical()));
                index.add(new Step(id,"mekanism:pressurized_reaction_chamber",
                        List.of(items(r.getInputSolid().getRepresentations()), fluids(r.getInputFluid().getRepresentations()),
                                chemicals(r.getInputChemical().getRepresentations())),products));
            }
        } else if (recipe instanceof ElectrolysisRecipe r) {
            for (var out:r.getOutputDefinition()) index.add(new Step(id,"mekanism:electrolytic_separator",
                    List.of(fluids(r.getInput().getRepresentations())),List.of(chemical(out.left()),chemical(out.right()))));
        } else if (recipe instanceof RotaryRecipe r) {
            if (r.hasChemicalToFluid()) for (var out:r.getFluidOutputDefinition())
                index.add(new Step(id,"mekanism:rotary_condensentrator",List.of(chemicals(r.getChemicalInput().getRepresentations())),List.of(Key.fluid(out))));
            if (r.hasFluidToChemical()) for (var out:r.getChemicalOutputDefinition())
                index.add(new Step(id,"mekanism:rotary_condensentrator",List.of(fluids(r.getFluidInput().getRepresentations())),List.of(chemical(out))));
        } else if (recipe instanceof ItemStackToItemStackRecipe r) {
            var type=BuiltInRegistries.RECIPE_TYPE.getKey(r.getType());
            if (type==null || !type.getNamespace().equals("mekanism")) return;
            String machines=switch(type.getPath()) {
                case "enriching" -> "mekanism:enrichment_chamber *_enriching_factory";
                case "crushing" -> "mekanism:crusher *_crushing_factory";
                case "smelting" -> "mekanism:energized_smelter *_smelting_factory";
                default -> null;
            };
            if (machines!=null) for (var out:r.getOutputDefinition())
                index.add(new Step(id,machines,List.of(items(r.getInput().getRepresentations())),List.of(Key.item(out))));
        }
    }
}
