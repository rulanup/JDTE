package com.jdte.client.jei;

import com.jdte.client.MineralSurveyClientCache;
import com.jdte.client.jei.mineralextractor.MineralExtractorJeiRecipe;
import com.jdte.common.minerals.MineralEntry;
import com.jdte.common.minerals.MineralSurveyData;
import mezz.jei.api.recipe.IRecipeManager;
import mezz.jei.api.runtime.IJeiRuntime;
import mezz.jei.api.runtime.IIngredientManager;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.ItemStack;
import mezz.jei.api.constants.VanillaTypes;
import net.minecraft.world.item.Items;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Proxy;
import java.util.ArrayList;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class MineralExtractorJeiReloadTest {
    private final JDTEJeiPlugin plugin = new JDTEJeiPlugin();

    @AfterEach
    void detachRuntime() {
        plugin.onRuntimeUnavailable();
        MineralSurveyClientCache.set(List.of());
    }

    @Test
    void changingSurveysReplacesVisibleRecipesAndEmptySnapshotsRemoveThem() {
        Set<MineralExtractorJeiRecipe> visible = Collections.newSetFromMap(new IdentityHashMap<>());
        IRecipeManager manager = (IRecipeManager) Proxy.newProxyInstance(getClass().getClassLoader(),
                new Class<?>[]{IRecipeManager.class}, (proxy, method, args) -> {
                    if (method.getName().equals("addRecipes")) ((List<?>) args[1]).forEach(entry -> visible.add(MineralExtractorJeiRecipe.class.cast(entry)));
                    else if (method.getName().equals("hideRecipes")) visible.removeAll((List<?>) args[1]);
                    else throw new AssertionError("Unexpected JEI operation: " + method);
                    return null;
                });
        IIngredientManager ingredients = (IIngredientManager) Proxy.newProxyInstance(getClass().getClassLoader(),
                new Class<?>[]{IIngredientManager.class}, (proxy, method, args) -> {
                    if (!method.getName().equals("removeIngredientsAtRuntime")) {
                        throw new AssertionError("Unexpected ingredient operation: " + method);
                    }
                    assertSame(VanillaTypes.ITEM_STACK, args[0]);
                    List<?> hidden = (List<?>) args[1];
                    assertEquals(Set.of(ResourceLocation.parse("jdte:xingye_fumo"),
                                    ResourceLocation.parse("jdte:cainiaoyo_fumo"),
                                    ResourceLocation.parse("jdte:maiqilin_fumo")),
                            hidden.stream().map(ItemStack.class::cast).map(stack -> BuiltInRegistries.ITEM.getKey(stack.getItem()))
                                    .collect(java.util.stream.Collectors.toSet()),
                            "Only the three dolls are hidden by default");
                    return null;
                });
        IJeiRuntime runtime = (IJeiRuntime) Proxy.newProxyInstance(getClass().getClassLoader(),
                new Class<?>[]{IJeiRuntime.class}, (proxy, method, args) -> {
                    if (method.getName().equals("getRecipeManager")) return manager;
                    if (method.getName().equals("getIngredientManager")) return ingredients;
                    throw new AssertionError("Unexpected runtime operation: " + method);
                });

        MineralSurveyClientCache.set(List.of(survey("minecraft:plains", List.of(entry("minecraft:iron_ore", 10L)))));
        plugin.onRuntimeAvailable(runtime);
        assertEquals(1, visible.size());
        MineralExtractorJeiRecipe original = visible.iterator().next();
        assertEquals(ResourceLocation.parse("minecraft:plains"), original.biomeId());
        assertEquals(1, original.minerals().size());
        assertTrue(original.minerals().getFirst().stack().is(Items.IRON_ORE));

        MineralSurveyClientCache.set(List.of(survey("minecraft:plains", List.of(entry("minecraft:diamond_ore", 20L)))));
        assertEquals(1, visible.size());
        assertFalse(visible.contains(original));
        MineralExtractorJeiRecipe edited = visible.iterator().next();
        assertEquals(original.id(), edited.id(), "Biome recipes retain stable id");
        assertTrue(edited.minerals().getFirst().stack().is(Items.DIAMOND_ORE));

        // More minerals than one screen of slots stay on a single recipe; the page scrolls its output grid
        List<MineralEntry> eighteenEntries = new ArrayList<>();
        for (int i = 0; i < 18; i++) {
            eighteenEntries.add(entry("minecraft:iron_ore", 10L));
        }
        MineralSurveyClientCache.set(List.of(survey("minecraft:plains", eighteenEntries)));
        assertEquals(1, visible.size(), "18 minerals stay on one scrollable recipe page");
        assertEquals(18, visible.iterator().next().minerals().size());

        // Clear cache
        MineralSurveyClientCache.set(List.of());
        assertTrue(visible.isEmpty());
    }

    private static MineralSurveyData survey(String biome, List<MineralEntry> entries) {
        return MineralSurveyData.create(
                1L,
                ResourceLocation.parse(biome),
                ResourceLocation.parse("minecraft:overworld"),
                entries);
    }

    private static MineralEntry entry(String ore, long weight) {
        return new MineralEntry(
                ResourceLocation.parse(ore),
                weight,
                -64,
                320,
                8,
                MineralEntry.Confidence.EXACT);
    }
}
