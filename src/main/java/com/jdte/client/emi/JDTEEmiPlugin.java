package com.jdte.client.emi;

import com.direwolf20.justdirethings.client.screens.basescreens.BaseMachineScreen;
import com.jdte.client.MachineScreenAreaProvider;
import dev.emi.emi.api.EmiEntrypoint;
import dev.emi.emi.api.EmiPlugin;
import dev.emi.emi.api.EmiRegistry;
import dev.emi.emi.api.widget.Bounds;
import net.neoforged.fml.ModList;

@EmiEntrypoint
public final class JDTEEmiPlugin implements EmiPlugin {
    @Override
    public void register(EmiRegistry registry) {
        registry.addDragDropHandler(com.jdte.client.screens.GooPlanScreen.class, (screen, ingredient, x, y) -> {
            if (ingredient.getEmiStacks().size()!=1 || !screen.dropArea().contains(x,y)) return false;
            var item=ingredient.getEmiStacks().getFirst().getItemStack();
            if (item.isEmpty()) return false;
            screen.drop(item);
            return true;
        });
        registry.addDragDropHandler(com.jdte.client.screens.GooFilterScreen.class, (screen, ingredient, x, y) -> {
            if (!screen.canDrop() || ingredient.getEmiStacks().size() != 1) return false;
            var stack = ingredient.getEmiStacks().getFirst().getItemStack();
            if (stack.isEmpty()) return false;
            for (int i = 0; i < com.jdte.common.blockentities.GooFilter.SIZE; i++) {
                if (screen.area(i).contains(x, y)) {
                    screen.drop(i, stack);
                    return true;
                }
            }
            return false;
        });
        if (!ModList.get().isLoaded("jei")) {
            BioExtractorEmiRecipe.register(registry);
            GooEmiRecipe.register(registry);
            GooMixingEmiRecipe.register(registry);
        }
        registry.addExclusionArea(BaseMachineScreen.class, (screen, consumer) -> {
            if (!(screen instanceof MachineScreenAreaProvider provider)) {
                return;
            }
            provider.jdte$getMachineScreenAreas().forEach(area -> consumer.accept(new Bounds(
                    area.getX(), area.getY(), area.getWidth(), area.getHeight())));
        });
    }
}
