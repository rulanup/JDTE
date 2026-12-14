package com.jdte.client.jei;

import com.jdte.JDTE;
import com.jdte.client.LootFabricatorLootClientCache;
import com.jdte.client.MineralSurveyClientCache;
import com.jdte.client.jei.MachineScreenJeiGuiHandler;
import com.jdte.client.jei.gelcatalysis.GelCatalysisJeiRecipe;
import com.jdte.client.jei.gelcatalysis.NativeGooDisplay;
import com.direwolf20.justdirethings.client.jei.GooSpreadRecipeTagCategory;
import com.direwolf20.justdirethings.client.jei.GooSpreadRecipeCategory;
import com.direwolf20.justdirethings.client.jei.OreToResourceCategory;
import com.direwolf20.justdirethings.client.jei.OreToResourceRecipe;
import mezz.jei.api.recipe.RecipeType;
import com.jdte.client.jei.gelgenerator.GelGeneratorJeiRecipe;
import com.jdte.client.jei.gelgenerator.GelGeneratorRecipeCategory;
import com.jdte.client.jei.infusion.InfusionJeiRecipe;
import com.jdte.client.jei.infusion.InfusionRecipeCategory;
import com.jdte.client.jei.potionbrewer.PotionBrewerJeiRecipe;
import com.jdte.client.jei.potionbrewer.PotionBrewerRecipeCategory;
import com.jdte.client.jei.lootfabricator.LootFabricatorJeiRecipe;
import com.jdte.client.jei.lootfabricator.LootFabricatorRecipeCategory;
import com.jdte.client.jei.greenhouse.GreenhouseJeiRecipe;
import com.jdte.client.jei.greenhouse.GreenhouseRecipeCategory;
import com.jdte.client.jei.biofactory.BioFactoryJeiRecipe;
import com.jdte.client.jei.biofactory.BioFactoryRecipeCategory;
import com.jdte.client.jei.lifesynthesis.LifeSynthesisJeiRecipe;
import com.jdte.client.jei.lifesynthesis.LifeSynthesisRecipeCategory;
import com.jdte.client.jei.bioextractor.BioExtractorJeiRecipe;
import com.jdte.client.jei.bioextractor.BioExtractorRecipeCategory;
import com.jdte.client.jei.fluidmixer.FluidMixerJeiRecipe;
import com.jdte.client.jei.fluidmixer.FluidMixerRecipeCategory;
import com.jdte.client.jei.mineralextractor.MineralExtractorJeiRecipe;
import com.jdte.client.jei.mineralextractor.MineralExtractorRecipeCategory;
import com.jdte.client.screens.AdvancedFluidMixerScreen;
import com.jdte.client.screens.ExtendedFluidMixerScreen;
import com.jdte.client.screens.BioFactoryScreen;
import com.jdte.client.screens.LifeSynthesisScreen;
import com.direwolf20.justdirethings.client.screens.basescreens.BaseMachineScreen;
import mezz.jei.api.IModPlugin;
import mezz.jei.api.constants.VanillaTypes;
import mezz.jei.api.JeiPlugin;
import mezz.jei.api.helpers.IGuiHelper;
import mezz.jei.api.registration.IRecipeCatalystRegistration;
import mezz.jei.api.registration.IRecipeCategoryRegistration;
import mezz.jei.api.registration.IGuiHandlerRegistration;
import mezz.jei.api.registration.IRecipeRegistration;
import mezz.jei.api.runtime.IJeiRuntime;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.network.chat.Component;
import com.jdte.setup.JDTEConfig;
import com.jdte.setup.JDTEItems;
import com.jdte.common.content.JDTEContentControl;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

@JeiPlugin
public class JDTEJeiPlugin implements IModPlugin {
    private static final ResourceLocation PLUGIN_ID = JeiIdHelper.displayId("jei_plugin");
    private static IJeiRuntime runtime;

    public static boolean showExtractor() {
        if (runtime == null) return false;
        runtime.getRecipesGui().showTypes(java.util.List.of(BioExtractorRecipeCategory.RECIPE_TYPE));
        return true;
    }
    private static java.util.List<InfusionJeiRecipe> visibleSpawnEggRecipes = java.util.List.of();
    private static boolean infusionRecipesRegistered;
    private static java.util.List<LootFabricatorJeiRecipe> visibleLootFabricatorRecipes = java.util.List.of();
    private static boolean lootFabricatorRecipesRegistered;
    private static java.util.List<MineralExtractorJeiRecipe> visibleMineralExtractorRecipes = java.util.List.of();
    private static boolean mineralExtractorRecipesRegistered;
    private java.util.Map<?, ?> initialLoot;
    private List<?> initialSurveys;
    private static List<GelCatalysisJeiRecipe> visibleGelCatalysisRecipes = List.of();
    private static final java.util.Map<GelCatalysisJeiRecipe, com.direwolf20.justdirethings.datagen.recipes.GooSpreadRecipe> GOO_DISPLAYS = new java.util.HashMap<>();
    private static final java.util.Map<GelCatalysisJeiRecipe, com.direwolf20.justdirethings.datagen.recipes.GooSpreadRecipeTag> TAG_DISPLAYS = new java.util.HashMap<>();
    private static final RecipeType<OreToResourceRecipe> ORE_RESOURCES = new RecipeType<>(OreToResourceCategory.UID, OreToResourceRecipe.class);

    @Override
    public ResourceLocation getPluginUid() {
        return PLUGIN_ID;
    }

    @Override
    public void registerCategories(IRecipeCategoryRegistration registration) {
        IGuiHelper guiHelper = registration.getJeiHelpers().getGuiHelper();
        JDTEContentControl control = JDTEContentControl.current();
        registration.addRecipeCategories(
                new GelGeneratorRecipeCategory(guiHelper),
                new InfusionRecipeCategory(guiHelper),
                new PotionBrewerRecipeCategory(guiHelper),
                new LifeSynthesisRecipeCategory(guiHelper),
                new FluidMixerRecipeCategory(guiHelper),
                new BioExtractorRecipeCategory(guiHelper)
        );
        if (dynamicEnabled(control, JDTEContentControl.DynamicRecipeFamily.LOOT_FABRICATOR)
                && control.isBlockEnabled(JDTE.id("loot_fabricator"))) {
            registration.addRecipeCategories(new LootFabricatorRecipeCategory(guiHelper));
        }
        if (greenhouseBlockEnabled(control)) {
            registration.addRecipeCategories(new GreenhouseRecipeCategory(guiHelper));
        }
        if (control.isBlockEnabled(JDTE.id("bio_factory"))) {
            registration.addRecipeCategories(new BioFactoryRecipeCategory(guiHelper));
        }
        if (mineralExtractorBlockEnabled(control)) {
            registration.addRecipeCategories(new MineralExtractorRecipeCategory(guiHelper));
        }
    }

    @Override
    public void registerRecipes(IRecipeRegistration registration) {
        JDTEContentControl control = JDTEContentControl.current();
        initialLoot = LootFabricatorLootClientCache.get();
        initialSurveys = MineralSurveyClientCache.get();
        registration.addRecipes(GelGeneratorRecipeCategory.RECIPE_TYPE, GelGeneratorJeiRecipe.getRecipes());
        visibleGelCatalysisRecipes = GelCatalysisJeiRecipe.getRecipes();
        registration.addRecipes(GooSpreadRecipeCategory.TYPE, visibleGelCatalysisRecipes.stream().filter(v -> !v.tagged())
                .map(view -> GOO_DISPLAYS.computeIfAbsent(view, NativeGooDisplay::new)).toList());
        registration.addRecipes(GooSpreadRecipeTagCategory.TYPE, visibleGelCatalysisRecipes.stream().filter(GelCatalysisJeiRecipe::tagged)
                .map(view -> TAG_DISPLAYS.computeIfAbsent(view, NativeGooDisplay.Tagged::new)).toList());
        registration.addRecipes(ORE_RESOURCES, NativeGooDisplay.oreResources());
        registration.addRecipes(PotionBrewerRecipeCategory.RECIPE_TYPE, PotionBrewerJeiRecipe.getRecipes());
        if (greenhouseBlockEnabled(control)) {
            registration.addRecipes(GreenhouseRecipeCategory.RECIPE_TYPE, GreenhouseJeiRecipe.getRecipes());
        }
        if (control.isBlockEnabled(JDTE.id("bio_factory"))) {
            registration.addRecipes(BioFactoryRecipeCategory.RECIPE_TYPE, BioFactoryJeiRecipe.getRecipes());
        }
        registration.addRecipes(LifeSynthesisRecipeCategory.RECIPE_TYPE, LifeSynthesisJeiRecipe.getRecipes());
        registration.addRecipes(FluidMixerRecipeCategory.RECIPE_TYPE, FluidMixerJeiRecipe.getRecipes());
        registration.addRecipes(BioExtractorRecipeCategory.RECIPE_TYPE, BioExtractorJeiRecipe.getRecipes());
        if (dynamicEnabled(control, JDTEContentControl.DynamicRecipeFamily.LOOT_FABRICATOR)
                && control.isBlockEnabled(JDTE.id("loot_fabricator"))) {
            java.util.List<LootFabricatorJeiRecipe> lootFabricatorRecipes = LootFabricatorJeiRecipe.getRecipes();
            registration.addRecipes(LootFabricatorRecipeCategory.RECIPE_TYPE, lootFabricatorRecipes);
            visibleLootFabricatorRecipes = lootFabricatorRecipes;
            lootFabricatorRecipesRegistered = !lootFabricatorRecipes.isEmpty();
        }
        if (mineralExtractorBlockEnabled(control)) {
            java.util.List<MineralExtractorJeiRecipe> mineralExtractorRecipes = MineralExtractorJeiRecipe.getRecipes();
            registration.addRecipes(MineralExtractorRecipeCategory.RECIPE_TYPE, mineralExtractorRecipes);
            visibleMineralExtractorRecipes = mineralExtractorRecipes;
            mineralExtractorRecipesRegistered = !mineralExtractorRecipes.isEmpty();
        }
        registration.addIngredientInfo(JDTEItems.LIFE_APPLE.get(),
                Component.translatable("jei.jdte.life_apple.info"));
        registration.addIngredientInfo(JDTEItems.WITHER_ESSENCE.get(),
                Component.translatable("jei.jdte.wither_essence.info"));
        registration.addIngredientInfo(JDTEItems.ENDER_DRAGON_ESSENCE.get(),
                Component.translatable("jei.jdte.ender_dragon_essence.info"));
        registration.addIngredientInfo(JDTEItems.ELDER_GUARDIAN_ESSENCE.get(),
                Component.translatable("jei.jdte.elder_guardian_essence.info"));
        registration.addIngredientInfo(JDTEItems.PATTERN_GOO.get(),
                Component.translatable("jei.jdte.pattern_goo.info"));
        registration.addIngredientInfo(JDTEItems.LIFE_GOO.get(), Component.translatable("jdte.info.life_goo"));
        registration.addIngredientInfo(JDTEItems.TERRAIN_GOO.get(), Component.translatable("jdte.terrain_goo.sample"));
    }

    @Override
    public void registerRecipeCatalysts(IRecipeCatalystRegistration registration) {
        JDTEContentControl control = JDTEContentControl.current();
        for (ItemStack machine : GelGeneratorJeiRecipe.getMachines()) {
            registration.addRecipeCatalyst(machine, GelGeneratorRecipeCategory.RECIPE_TYPE);
        }
        for (ItemStack goo : GelCatalysisJeiRecipe.allGoos()) {
            registration.addRecipeCatalyst(goo, GooSpreadRecipeCategory.TYPE);
            registration.addRecipeCatalyst(goo, GooSpreadRecipeTagCategory.TYPE);
        }
        for (ItemStack machine : InfusionJeiRecipe.getMachines()) {
            registration.addRecipeCatalyst(machine, InfusionRecipeCategory.RECIPE_TYPE);
        }
        for (ItemStack machine : PotionBrewerJeiRecipe.getMachines()) {
            registration.addRecipeCatalyst(machine, PotionBrewerRecipeCategory.RECIPE_TYPE);
        }
        if (dynamicEnabled(control, JDTEContentControl.DynamicRecipeFamily.LOOT_FABRICATOR)
                && control.isBlockEnabled(JDTE.id("loot_fabricator"))) {
            for (ItemStack machine : LootFabricatorJeiRecipe.getMachines()) {
                registration.addRecipeCatalyst(machine, LootFabricatorRecipeCategory.RECIPE_TYPE);
            }
        }
        if (control.isBlockEnabled(JDTE.id("greenhouse"))) {
            registration.addRecipeCatalyst(new ItemStack(JDTEItems.GREENHOUSE.get()), GreenhouseRecipeCategory.RECIPE_TYPE);
        }
        if (control.isBlockEnabled(JDTE.id("large_greenhouse"))) {
            registration.addRecipeCatalyst(new ItemStack(JDTEItems.LARGE_GREENHOUSE.get()), GreenhouseRecipeCategory.RECIPE_TYPE);
        }
        if (control.isBlockEnabled(JDTE.id("bio_factory"))) {
            registration.addRecipeCatalyst(new ItemStack(JDTEItems.BIO_FACTORY.get()), BioFactoryRecipeCategory.RECIPE_TYPE);
        }
        registration.addRecipeCatalyst(new ItemStack(JDTEItems.LIFE_SYNTHESIS_VAT.get()), LifeSynthesisRecipeCategory.RECIPE_TYPE);
        for (ItemStack machine : FluidMixerJeiRecipe.getMachines()) {
            registration.addRecipeCatalyst(machine, FluidMixerRecipeCategory.RECIPE_TYPE);
        }
        for (ItemStack machine : BioExtractorJeiRecipe.getMachines()) {
            registration.addRecipeCatalyst(machine, BioExtractorRecipeCategory.RECIPE_TYPE);
        }
        if (control.isBlockEnabled(JDTE.id("mineral_extractor"))) {
            registration.addRecipeCatalyst(new ItemStack(JDTEItems.MINERAL_EXTRACTOR.get()), MineralExtractorRecipeCategory.RECIPE_TYPE);
        }
        if (control.isBlockEnabled(JDTE.id("large_mineral_extractor"))) {
            registration.addRecipeCatalyst(new ItemStack(JDTEItems.LARGE_MINERAL_EXTRACTOR.get()), MineralExtractorRecipeCategory.RECIPE_TYPE);
        }
    }

    @Override
    public void registerGuiHandlers(IGuiHandlerRegistration registration) {
        registration.addGhostIngredientHandler(com.jdte.client.screens.GooPlanScreen.class,new GooPlanGhostHandler());
        registration.addGhostIngredientHandler(com.jdte.client.screens.GooFilterScreen.class, new GooGhostHandler());
        registration.addGenericGuiContainerHandler(BaseMachineScreen.class, new MachineScreenJeiGuiHandler());
        JDTEContentControl control = JDTEContentControl.current();
        if (control.isBlockEnabled(JDTE.id("bio_factory"))) {
            registration.addRecipeClickArea(BioFactoryScreen.class,
                    BioFactoryScreen.CHEVRON_X, BioFactoryScreen.CHEVRON_Y,
                    BioFactoryScreen.CHEVRON_W, 9, BioFactoryRecipeCategory.RECIPE_TYPE);
        }
        registration.addRecipeClickArea(LifeSynthesisScreen.class,
                LifeSynthesisScreen.TIER_X, LifeSynthesisScreen.TIER_Y,
                LifeSynthesisScreen.TIER_W, LifeSynthesisScreen.TIER_H, LifeSynthesisRecipeCategory.RECIPE_TYPE);
        registration.addRecipeClickArea(AdvancedFluidMixerScreen.class, com.jdte.client.screens.FluidMixerScreen.ARROW_X, com.jdte.client.screens.FluidMixerScreen.ARROW_Y, com.jdte.client.screens.FluidMixerScreen.ARROW_WIDTH, com.jdte.client.screens.FluidMixerScreen.ARROW_HEIGHT, FluidMixerRecipeCategory.RECIPE_TYPE);
        registration.addRecipeClickArea(ExtendedFluidMixerScreen.class, com.jdte.client.screens.FluidMixerScreen.ARROW_X, com.jdte.client.screens.FluidMixerScreen.ARROW_Y, com.jdte.client.screens.FluidMixerScreen.ARROW_WIDTH, com.jdte.client.screens.FluidMixerScreen.ARROW_HEIGHT, FluidMixerRecipeCategory.RECIPE_TYPE);
    }

    @Override
    public void onRuntimeAvailable(IJeiRuntime jeiRuntime) {
        runtime = jeiRuntime;
        if (!JDTEConfig.COMMON.content.showFumoDolls.get()) {
            jeiRuntime.getIngredientManager().removeIngredientsAtRuntime(VanillaTypes.ITEM_STACK,
                    java.util.List.of(
                            new ItemStack(JDTEItems.XINGYE_FUMO.get()),
                            new ItemStack(JDTEItems.CAINIAOYO_FUMO.get()),
                            new ItemStack(JDTEItems.MAIQILIN_FUMO.get())));
        }
        refreshSpawnEggRecipes();
        // Only replay syncs that arrived during registration. EMI imports hidden JEI rows too.
        if (initialLoot != LootFabricatorLootClientCache.get()) refreshLootFabricatorRecipes();
        if (initialSurveys != MineralSurveyClientCache.get()) refreshMineralExtractorRecipes();
        initialLoot = null;
        initialSurveys = null;
        refreshGelCatalysisRecipes();
    }

    @Override
    public void onRuntimeUnavailable() {
        runtime = null;
        initialLoot = null;
        initialSurveys = null;
        visibleSpawnEggRecipes = java.util.List.of();
        infusionRecipesRegistered = false;
        visibleLootFabricatorRecipes = java.util.List.of();
        lootFabricatorRecipesRegistered = false;
        visibleMineralExtractorRecipes = java.util.List.of();
        mineralExtractorRecipesRegistered = false;
        visibleGelCatalysisRecipes = List.of();
        GOO_DISPLAYS.clear();
        TAG_DISPLAYS.clear();
        com.jdte.client.MineralSurveyClientCache.reset();
    }

    public static void refreshGelCatalysisRecipes() {
        if (runtime == null) {
            return;
        }
        var next = GelCatalysisJeiRecipe.getRecipes();
        if (next.equals(visibleGelCatalysisRecipes)) {
            return;
        }
        Set<GelCatalysisJeiRecipe> current = new HashSet<>(next);
        Set<GelCatalysisJeiRecipe> previous = new HashSet<>(visibleGelCatalysisRecipes);
        var removed = previous.stream().filter(recipe -> !current.contains(recipe)).toList();
        var incoming = next.stream().filter(recipe -> !previous.contains(recipe)).toList();
        refreshDisplayList(removed, incoming, false, GooSpreadRecipeCategory.TYPE, GOO_DISPLAYS, NativeGooDisplay::new);
        refreshDisplayList(removed, incoming, true, GooSpreadRecipeTagCategory.TYPE, TAG_DISPLAYS, NativeGooDisplay.Tagged::new);
        visibleGelCatalysisRecipes = next;
    }

    private static <T> void refreshDisplayList(List<GelCatalysisJeiRecipe> removed, List<GelCatalysisJeiRecipe> incoming,
            boolean tagged, RecipeType<T> type, java.util.Map<GelCatalysisJeiRecipe,T> cache,
            java.util.function.Function<GelCatalysisJeiRecipe,T> create) {
        var manager = runtime.getRecipeManager();
        var hidden = removed.stream().filter(r -> r.tagged() == tagged).map(cache::get).filter(java.util.Objects::nonNull).toList();
        var restored = incoming.stream().filter(cache::containsKey).map(cache::get).toList();
        var added = incoming.stream().filter(r -> r.tagged() == tagged && !cache.containsKey(r))
                .map(r -> cache.computeIfAbsent(r, create)).toList();
        if (!hidden.isEmpty()) manager.hideRecipes(type, hidden);
        if (!restored.isEmpty()) manager.unhideRecipes(type, restored);
        if (!added.isEmpty()) manager.addRecipes(type, added);
    }

    public static void refreshSpawnEggRecipes() {
        if (runtime == null) {
            return;
        }
        if (!com.jdte.client.SpawnEggRecipeClientCache.isSynced()) {
            return;
        }

        java.util.List<InfusionJeiRecipe> currentSpawnEggRecipes = InfusionJeiRecipe.getSpawnEggRecipes();
        if (!infusionRecipesRegistered) {
            runtime.getRecipeManager().addRecipes(InfusionRecipeCategory.RECIPE_TYPE, InfusionJeiRecipe.getOrderedRecipes());
            visibleSpawnEggRecipes = currentSpawnEggRecipes;
            infusionRecipesRegistered = true;
            return;
        }

        java.util.List<InfusionJeiRecipe> removed = visibleSpawnEggRecipes.stream()
                .filter(recipe -> !currentSpawnEggRecipes.contains(recipe))
                .toList();
        java.util.List<InfusionJeiRecipe> added = currentSpawnEggRecipes.stream()
                .filter(recipe -> !visibleSpawnEggRecipes.contains(recipe))
                .toList();
        if (!removed.isEmpty()) {
            runtime.getRecipeManager().hideRecipes(InfusionRecipeCategory.RECIPE_TYPE, removed);
        }
        if (!added.isEmpty()) {
            runtime.getRecipeManager().addRecipes(InfusionRecipeCategory.RECIPE_TYPE, added);
        }
        visibleSpawnEggRecipes = currentSpawnEggRecipes;
    }

    public static void refreshLootFabricatorRecipes() {
        if (runtime == null || !com.jdte.client.LootFabricatorLootClientCache.isSynced()) return;
        JDTEContentControl control = JDTEContentControl.current();
        if (!dynamicEnabled(control, JDTEContentControl.DynamicRecipeFamily.LOOT_FABRICATOR)
                || !control.isBlockEnabled(JDTE.id("loot_fabricator"))) {
            if (lootFabricatorRecipesRegistered && !visibleLootFabricatorRecipes.isEmpty()) {
                runtime.getRecipeManager().hideRecipes(LootFabricatorRecipeCategory.RECIPE_TYPE,
                        visibleLootFabricatorRecipes);
            }
            visibleLootFabricatorRecipes = java.util.List.of();
            lootFabricatorRecipesRegistered = false;
            return;
        }
        java.util.List<LootFabricatorJeiRecipe> current = LootFabricatorJeiRecipe.getRecipes();
        if (!lootFabricatorRecipesRegistered) {
            runtime.getRecipeManager().addRecipes(LootFabricatorRecipeCategory.RECIPE_TYPE, current);
            visibleLootFabricatorRecipes = current;
            lootFabricatorRecipesRegistered = true;
            return;
        }
        java.util.List<LootFabricatorJeiRecipe> removed = visibleLootFabricatorRecipes.stream()
                .filter(recipe -> !current.contains(recipe)).toList();
        java.util.List<LootFabricatorJeiRecipe> added = current.stream()
                .filter(recipe -> !visibleLootFabricatorRecipes.contains(recipe)).toList();
        if (!removed.isEmpty()) runtime.getRecipeManager().hideRecipes(LootFabricatorRecipeCategory.RECIPE_TYPE, removed);
        if (!added.isEmpty()) runtime.getRecipeManager().addRecipes(LootFabricatorRecipeCategory.RECIPE_TYPE, added);
        visibleLootFabricatorRecipes = current;
    }

    private static boolean dynamicEnabled(JDTEContentControl control,
                                          JDTEContentControl.DynamicRecipeFamily family) {
        return control.isDynamicRecipeGenerationEnabled(family);
    }

    private static boolean greenhouseBlockEnabled(JDTEContentControl control) {
        return control.isBlockEnabled(JDTE.id("greenhouse"))
                || control.isBlockEnabled(JDTE.id("large_greenhouse"));
    }

    public static void refreshMineralExtractorRecipes() {
        if (runtime == null || !com.jdte.client.MineralSurveyClientCache.isSynced()) return;
        JDTEContentControl control = JDTEContentControl.current();
        if (!mineralExtractorBlockEnabled(control)) {
            if (mineralExtractorRecipesRegistered && !visibleMineralExtractorRecipes.isEmpty()) {
                runtime.getRecipeManager().hideRecipes(MineralExtractorRecipeCategory.RECIPE_TYPE,
                        visibleMineralExtractorRecipes);
            }
            visibleMineralExtractorRecipes = java.util.List.of();
            mineralExtractorRecipesRegistered = false;
            return;
        }
        java.util.List<MineralExtractorJeiRecipe> current = MineralExtractorJeiRecipe.getRecipes();
        if (!mineralExtractorRecipesRegistered) {
            runtime.getRecipeManager().addRecipes(MineralExtractorRecipeCategory.RECIPE_TYPE, current);
            visibleMineralExtractorRecipes = current;
            mineralExtractorRecipesRegistered = true;
            return;
        }
        java.util.List<MineralExtractorJeiRecipe> removed = visibleMineralExtractorRecipes.stream()
                .filter(recipe -> !current.contains(recipe)).toList();
        java.util.List<MineralExtractorJeiRecipe> added = current.stream()
                .filter(recipe -> !visibleMineralExtractorRecipes.contains(recipe)).toList();
        if (!removed.isEmpty()) runtime.getRecipeManager().hideRecipes(MineralExtractorRecipeCategory.RECIPE_TYPE, removed);
        if (!added.isEmpty()) runtime.getRecipeManager().addRecipes(MineralExtractorRecipeCategory.RECIPE_TYPE, added);
        visibleMineralExtractorRecipes = current;
    }

    private static boolean mineralExtractorBlockEnabled(JDTEContentControl control) {
        return control.isBlockEnabled(JDTE.id("mineral_extractor"))
                || control.isBlockEnabled(JDTE.id("large_mineral_extractor"));
    }
}
