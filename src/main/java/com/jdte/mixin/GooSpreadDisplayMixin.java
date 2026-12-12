package com.jdte.mixin;

import com.direwolf20.justdirethings.datagen.recipes.GooSpreadRecipe;
import com.jdte.client.jei.gelcatalysis.NativeGooDisplay;
import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import mezz.jei.api.recipe.IFocusGroup;
import mezz.jei.api.recipe.RecipeIngredientRole;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Pseudo
@Mixin(targets = "com.direwolf20.justdirethings.client.jei.GooSpreadRecipeCategory", remap = false)
public abstract class GooSpreadDisplayMixin {
    @Inject(method = "setRecipe(Lmezz/jei/api/gui/builder/IRecipeLayoutBuilder;Lcom/direwolf20/justdirethings/datagen/recipes/GooSpreadRecipe;Lmezz/jei/api/recipe/IFocusGroup;)V",
            at = @At("HEAD"), cancellable = true)
    private void jdte$showMineralCatalysis(IRecipeLayoutBuilder builder, GooSpreadRecipe recipe, IFocusGroup focuses, CallbackInfo ci) {
        if (recipe instanceof NativeGooDisplay display) {
            builder.addSlot(RecipeIngredientRole.INPUT, 9, 12).addItemLike(display.view.recipe().input());
            builder.addSlot(RecipeIngredientRole.CATALYST, 29, 12).addItemStacks(display.view.goos());
            builder.addSlot(RecipeIngredientRole.OUTPUT, 88, 12).addItemStack(display.view.output());
            ci.cancel();
        }
    }
}
