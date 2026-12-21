package com.jdte.client.jei;

import com.mojang.blaze3d.platform.InputConstants;
import mezz.jei.api.gui.widgets.IRecipeExtrasBuilder;
import mezz.jei.api.recipe.IFocusGroup;
import mezz.jei.api.recipe.category.IRecipeCategory;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;

import java.util.List;

public abstract class OutputGridRecipeCategory<T> implements IRecipeCategory<T> {
    protected final OutputScrollGrid outputs;

    protected OutputGridRecipeCategory(int x, int y, int columns, int rows) {
        outputs = new OutputScrollGrid(x, y, columns, rows);
    }

    @Override
    public abstract ResourceLocation getRegistryName(T recipe);

    protected abstract List<ItemStack> outputStacks(T recipe);

    @Override
    public void createRecipeExtras(IRecipeExtrasBuilder builder, T recipe, IFocusGroup focuses) {
        outputs.addWidget(builder);
    }

    // EMI 1.1.24 forwards clicks to this legacy JEI entry point only. Native JEI owns its scroll widget.
    @Override
    @SuppressWarnings("removal")
    public boolean handleInput(T recipe, double mouseX, double mouseY, InputConstants.Key input) {
        if (OutputScrollGrid.SELF_DRAWN) {
            return outputs.handleInput(getRegistryName(recipe), outputStacks(recipe), mouseX, mouseY, input);
        }
        return IRecipeCategory.super.handleInput(recipe, mouseX, mouseY, input);
    }
}
