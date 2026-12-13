package com.jdte.client.emi;

import dev.emi.emi.api.EmiApi;
import dev.emi.emi.api.stack.EmiStack;
import net.minecraft.world.item.ItemStack;

/** EMI lookups for self-drawn recipe page elements. Only touch this class when EMI is installed. */
public final class EmiViewer {
    private EmiViewer() {
    }

    public static boolean showExtractor() {
        var id = com.jdte.client.jei.JeiIdHelper.displayId("bio_extractor");
        for (var category : EmiApi.getRecipeManager().getCategories()) {
            if (id.equals(category.getId())) {
                EmiApi.displayRecipeCategory(category);
                return true;
            }
        }
        return false;
    }

    public static void show(ItemStack stack, boolean uses) {
        EmiStack emiStack = EmiStack.of(stack);
        if (uses) {
            EmiApi.displayUses(emiStack);
        } else {
            EmiApi.displayRecipes(emiStack);
        }
    }
}
