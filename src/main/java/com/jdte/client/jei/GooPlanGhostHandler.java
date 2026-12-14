package com.jdte.client.jei;

import com.jdte.client.screens.GooPlanScreen;
import com.jdte.common.blockentities.GooFilter;
import java.util.ArrayList;
import java.util.List;
import mezz.jei.api.gui.handlers.IGhostIngredientHandler;
import mezz.jei.api.ingredients.ITypedIngredient;
import net.minecraft.client.renderer.Rect2i;

final class GooPlanGhostHandler implements IGhostIngredientHandler<GooPlanScreen> {
    @Override public <I> List<Target<I>> getTargetsTyped(GooPlanScreen screen, ITypedIngredient<I> ingredient, boolean start) {
        var item = ingredient.getItemStack();
        if (item.isEmpty()) return List.of();
        return List.of(new Target<I>() {
            public Rect2i getArea() { return screen.dropArea(); }
            public void accept(I ignored) { screen.drop(item.get()); }
        });
    }
    @Override public void onComplete() {}
}
