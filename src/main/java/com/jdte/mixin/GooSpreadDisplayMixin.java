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
            var input = display.view.recipe().input();
            var slot = builder.addSlot(RecipeIngredientRole.INPUT, 9, 12);
            if (input instanceof net.minecraft.world.level.block.LiquidBlock) {
                slot.addFluidStack(input.defaultBlockState().getFluidState().getType(), 1000);
            } else {
                slot.addItemLike(input);
            }
            var catalyst = builder.addSlot(RecipeIngredientRole.CATALYST, 29, 12);
            catalyst.addItemStacks(display.view.goos());
            if (display.view.supportsMorphFluid()) {
                catalyst.addFluidStack(com.jdte.common.fluid.GooFluid.MORPH.source.get(), 1000);
            }
            var result = builder.addSlot(RecipeIngredientRole.OUTPUT, 88, 12);
            var output = display.view.recipe().output();
            if (output instanceof net.minecraft.world.level.block.LiquidBlock) {
                result.addFluidStack(output.defaultBlockState().getFluidState().getType(), 1000);
            } else {
                result.addItemStack(display.view.output());
            }
            int oneIn = display.view.recipe().outcome().oneIn();
            if (oneIn > 1) {
                String chance = new java.text.DecimalFormat("0.########%").format(1.0 / oneIn);
                result.addRichTooltipCallback((view, tooltip) -> tooltip.add(net.minecraft.network.chat.Component
                        .translatable("jdte.jei.gel_catalysis.chance", chance).withStyle(net.minecraft.ChatFormatting.GOLD)));
            }
            ci.cancel();
        }
    }
}
