package com.jdte.client.jei;

import com.jdte.client.screens.GooFilterScreen;
import com.jdte.common.blockentities.GooFilter;
import java.util.ArrayList;
import java.util.List;
import mezz.jei.api.gui.handlers.IGhostIngredientHandler;
import mezz.jei.api.ingredients.ITypedIngredient;
import net.minecraft.client.renderer.Rect2i;

final class GooGhostHandler implements IGhostIngredientHandler<GooFilterScreen> {
    @Override public <I> List<Target<I>> getTargetsTyped(GooFilterScreen screen, ITypedIngredient<I> ingredient, boolean start) {
        var item = ingredient.getItemStack();
        if (item.isEmpty() || !screen.canDrop()) return List.of();
        var targets = new ArrayList<Target<I>>(GooFilter.SIZE);
        for (int i = 0; i < GooFilter.SIZE; i++) {
            int index = i;
            targets.add(new Target<>() {
                public Rect2i getArea() { return screen.area(index); }
                public void accept(I ignored) { screen.drop(index, item.get()); }
            });
        }
        return targets;
    }

    @Override public void onComplete() {}
}
