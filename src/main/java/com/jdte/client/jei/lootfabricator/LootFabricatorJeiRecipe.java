package com.jdte.client.jei.lootfabricator;

import com.jdte.setup.JDTEBlocks;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import com.jdte.client.LootFabricatorLootClientCache;
import com.jdte.common.utils.LootDropInfo;
import com.jdte.common.content.JDTEContentControl;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

public record LootFabricatorJeiRecipe(ItemStack spawnEgg, List<DisplayDrop> possibleDrops, int outputPage) {
    /** Every drop of a mob goes on one page; the category scrolls its output grid. */
    private static final int PAGE_SIZE = 4096;

    public record DisplayDrop(ItemStack stack, int minCount, int maxCount, String chanceLabel) { }
    public ResourceLocation id() {
        ResourceLocation itemId = BuiltInRegistries.ITEM.getKey(spawnEgg.getItem());
        return ResourceLocation.fromNamespaceAndPath("jdte", "jei/loot_fabricator/" + itemId.getNamespace() + "/" + itemId.getPath() + "/" + outputPage);
    }

    public static List<LootFabricatorJeiRecipe> getRecipes() {
        JDTEContentControl control = JDTEContentControl.current();
        if (!control.isDynamicRecipeGenerationEnabled(JDTEContentControl.DynamicRecipeFamily.LOOT_FABRICATOR)
                || !control.isBlockEnabled(ResourceLocation.fromNamespaceAndPath("jdte", "loot_fabricator"))) {
            return List.of();
        }
        List<LootFabricatorJeiRecipe> list = new ArrayList<>();
        list.addAll(LootFabricatorLootClientCache.get().entrySet().stream()
                .map(entry -> {
                    ItemStack egg = BuiltInRegistries.ITEM.getOptional(entry.getKey()).map(ItemStack::new).orElse(ItemStack.EMPTY);
                    List<DisplayDrop> drops = entry.getValue().stream()
                            .map(drop -> toDisplayDrop(drop))
                            .flatMap(java.util.Optional::stream)
                            .toList();
                    return new LootFabricatorJeiRecipe(egg, drops, 0);
                })
                .filter(recipe -> !recipe.spawnEgg().isEmpty() && !recipe.possibleDrops().isEmpty())
                .flatMap(recipe -> java.util.stream.IntStream.range(0, (recipe.possibleDrops().size() + PAGE_SIZE - 1) / PAGE_SIZE)
                        .mapToObj(page -> new LootFabricatorJeiRecipe(recipe.spawnEgg(),
                                List.copyOf(recipe.possibleDrops().subList(page * PAGE_SIZE,
                                        Math.min(recipe.possibleDrops().size(), (page + 1) * PAGE_SIZE))), page)))
                .toList());

        net.minecraft.world.item.crafting.RecipeManager rm = getRecipeManager();
        if (rm != null) {
            for (net.minecraft.world.item.crafting.RecipeHolder<com.jdte.common.recipes.LootFabricatorRecipe> holder :
                    rm.getAllRecipesFor(com.jdte.setup.JDTERecipes.LOOT_FABRICATOR_RECIPE_TYPE.get())) {
                com.jdte.common.recipes.LootFabricatorRecipe customRecipe = holder.value();
                List<DisplayDrop> drops = customRecipe.outputs().stream()
                        .map(out -> new DisplayDrop(out.stack(), (int) (out.chance() >= 1.0F ? out.stack().getCount() : 0),
                                out.stack().getCount(),
                                out.chance() >= 1.0F ? "100%" : String.format("%.0f%%", out.chance() * 100.0F)))
                        .toList();
                for (ItemStack inputStack : customRecipe.input().getItems()) {
                    if (!inputStack.isEmpty() && !drops.isEmpty()) {
                        int pageCount = (drops.size() + PAGE_SIZE - 1) / PAGE_SIZE;
                        for (int page = 0; page < pageCount; page++) {
                            List<DisplayDrop> pageDrops = List.copyOf(drops.subList(page * PAGE_SIZE, Math.min(drops.size(), (page + 1) * PAGE_SIZE)));
                            list.add(new LootFabricatorJeiRecipe(inputStack, pageDrops, page));
                        }
                    }
                }
            }
        }

        return list.stream()
                .filter(recipe -> control.isRecipeEnabled(recipe.id()))
                .sorted(Comparator.comparing(recipe -> BuiltInRegistries.ITEM.getKey(recipe.spawnEgg().getItem()).toString()))
                .toList();
    }

    private static net.minecraft.world.item.crafting.RecipeManager getRecipeManager() {
        try {
            net.minecraft.client.Minecraft mc = net.minecraft.client.Minecraft.getInstance();
            if (mc == null) {
                return null;
            }
            if (mc.level != null) {
                return mc.level.getRecipeManager();
            }
            if (mc.hasSingleplayerServer() && mc.getSingleplayerServer() != null) {
                return mc.getSingleplayerServer().getRecipeManager();
            }
        } catch (Throwable ignored) {
        }
        return null;
    }

    private static java.util.Optional<DisplayDrop> toDisplayDrop(LootDropInfo drop) {
        return BuiltInRegistries.ITEM.getOptional(drop.itemId()).map(item -> {
            ItemStack stack = new ItemStack(item, Math.clamp(drop.maxCount(), 1, item.getDefaultMaxStackSize()));
            return new DisplayDrop(stack, drop.minCount(), drop.maxCount(), drop.chanceLabel());
        });
    }

    public static List<ItemStack> getMachines() {
        JDTEContentControl control = JDTEContentControl.current();
        if (!control.isDynamicRecipeGenerationEnabled(JDTEContentControl.DynamicRecipeFamily.LOOT_FABRICATOR)
                || !control.isBlockEnabled(ResourceLocation.fromNamespaceAndPath("jdte", "loot_fabricator"))) {
            return List.of();
        }
        return List.of(new ItemStack(JDTEBlocks.LOOT_FABRICATOR.get()));
    }
}
