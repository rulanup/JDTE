package com.jdte.client.jei.gelcatalysis;

import com.jdte.JDTE;
import com.jdte.setup.JDTEItems;
import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import mezz.jei.api.gui.drawable.IDrawable;
import mezz.jei.api.gui.ingredient.IRecipeSlotsView;
import mezz.jei.api.helpers.IGuiHelper;
import mezz.jei.api.recipe.IFocusGroup;
import mezz.jei.api.recipe.RecipeIngredientRole;
import mezz.jei.api.recipe.RecipeType;
import mezz.jei.api.recipe.category.IRecipeCategory;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;

import java.util.Locale;

public final class GelCatalysisRecipeCategory implements IRecipeCategory<GelCatalysisJeiRecipe> {
    public static final RecipeType<GelCatalysisJeiRecipe> TYPE =
            new RecipeType<>(JDTE.id("gel_catalysis"), GelCatalysisJeiRecipe.class);
    private final IDrawable icon;
    private final IDrawable arrow;

    public GelCatalysisRecipeCategory(IGuiHelper helper) {
        icon = helper.createDrawableItemLike(JDTEItems.ROCKMARROW_GOO.get());
        arrow = helper.getRecipeArrow();
    }

    @Override
    public RecipeType<GelCatalysisJeiRecipe> getRecipeType() {
        return TYPE;
    }

    @Override
    public Component getTitle() {
        return Component.translatable("jei.jdte.gel_catalysis");
    }

    @Override
    public IDrawable getIcon() {
        return icon;
    }

    @Override
    public int getWidth() {
        return 150;
    }

    @Override
    public int getHeight() {
        return 56;
    }

    @Override
    public void setRecipe(IRecipeLayoutBuilder builder, GelCatalysisJeiRecipe view, IFocusGroup focuses) {
        builder.addSlot(RecipeIngredientRole.CATALYST, 10, 8).setStandardSlotBackground().addItemStacks(view.goos());
        builder.addSlot(RecipeIngredientRole.INPUT, 38, 8).setStandardSlotBackground()
                .addItemLike(view.recipe().input());
        builder.addSlot(RecipeIngredientRole.OUTPUT, 93, 8).setStandardSlotBackground()
                .addItemStack(view.output());
    }

    @Override
    public ResourceLocation getRegistryName(GelCatalysisJeiRecipe view) {
        var id = view.id();
        return JDTE.id("jei/gel_catalysis/" + id.getNamespace() + "/" + id.getPath());
    }

    @Override
    public void draw(GelCatalysisJeiRecipe view, IRecipeSlotsView slots, GuiGraphics graphics, double mouseX, double mouseY) {
        arrow.draw(graphics, 62, 8);
        var font = Minecraft.getInstance().font;
        String catalysis = String.format(Locale.ROOT, "%.1f", view.recipe().ticks() / 20.0);
        graphics.drawString(font, Component.translatable("jei.jdte.gel_catalysis.time", catalysis), 8, 32, 0x404040, false);
        if (view.makesMotherRock()) {
            String growth = String.format(Locale.ROOT, "%.1f", view.recipe().growthTicks() / 20.0);
            graphics.drawString(font, Component.translatable("jei.jdte.gel_catalysis.growth", growth), 8, 44, 0x404040, false);
        }
    }
}
