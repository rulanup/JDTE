package com.jdte.setup;

import com.jdte.JDTE;
import com.jdte.common.recipes.GelCatalysisRecipe;
import com.jdte.common.recipes.InfusionRecipe;
import com.jdte.common.recipes.GreenhouseRecipe;
import com.jdte.common.recipes.BioFactoryRecipe;
import com.jdte.common.recipes.BioGrowthRecipe;
import com.jdte.common.recipes.LifeSynthesisRecipe;
import com.jdte.common.recipes.LargePortableContainerRecipe;
import com.jdte.common.recipes.MineralExtractorResourcesRecipe;
import com.jdte.common.recipes.AEExtractionSmithingRecipe;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

import java.util.function.Supplier;

public class JDTERecipes {
    public static final DeferredRegister<RecipeType<?>> RECIPE_TYPES = DeferredRegister.create(Registries.RECIPE_TYPE, JDTE.MODID);
    public static final DeferredRegister<RecipeSerializer<?>> RECIPE_SERIALIZERS = DeferredRegister.create(Registries.RECIPE_SERIALIZER, JDTE.MODID);
    public static final DeferredHolder<RecipeType<?>, RecipeType<GelCatalysisRecipe>> GEL_CATALYSIS =
            RECIPE_TYPES.register("gel_catalysis", () -> RecipeType.simple(JDTE.id("gel_catalysis")));
    public static final Supplier<GelCatalysisRecipe.Serializer> GEL_CATALYSIS_SERIALIZER =
            RECIPE_SERIALIZERS.register("gel_catalysis", GelCatalysisRecipe.Serializer::new);
    public static final DeferredHolder<RecipeType<?>, RecipeType<BioGrowthRecipe>> BIO_GROWTH =
            RECIPE_TYPES.register("bio_growth", () -> RecipeType.simple(JDTE.id("bio_growth")));
    public static final Supplier<BioGrowthRecipe.Serializer> BIO_GROWTH_SERIALIZER =
            RECIPE_SERIALIZERS.register("bio_growth", BioGrowthRecipe.Serializer::new);


    public static final DeferredHolder<RecipeType<?>, RecipeType<InfusionRecipe>> INFUSION_RECIPE_TYPE = RECIPE_TYPES.register(
            "infusion", () -> RecipeType.simple(com.jdte.JDTE.id("infusion")));

    public static final Supplier<InfusionRecipe.Serializer> INFUSION_RECIPE_SERIALIZER = RECIPE_SERIALIZERS.register(
            "infusion", InfusionRecipe.Serializer::new);

    public static final DeferredHolder<RecipeType<?>, RecipeType<GreenhouseRecipe>> GREENHOUSE_RECIPE_TYPE = RECIPE_TYPES.register(
            "greenhouse", () -> RecipeType.simple(com.jdte.JDTE.id("greenhouse")));

    public static final Supplier<GreenhouseRecipe.Serializer> GREENHOUSE_RECIPE_SERIALIZER = RECIPE_SERIALIZERS.register(
            "greenhouse", GreenhouseRecipe.Serializer::new);

    public static final DeferredHolder<RecipeType<?>, RecipeType<BioFactoryRecipe>> BIO_FACTORY_RECIPE_TYPE = RECIPE_TYPES.register(
            "bio_factory", () -> RecipeType.simple(com.jdte.JDTE.id("bio_factory")));

    public static final Supplier<BioFactoryRecipe.Serializer> BIO_FACTORY_RECIPE_SERIALIZER = RECIPE_SERIALIZERS.register(
            "bio_factory", BioFactoryRecipe.Serializer::new);

    public static final DeferredHolder<RecipeType<?>, RecipeType<LifeSynthesisRecipe>> LIFE_SYNTHESIS_RECIPE_TYPE = RECIPE_TYPES.register(
            "life_synthesis", () -> RecipeType.simple(com.jdte.JDTE.id("life_synthesis")));

    public static final Supplier<LifeSynthesisRecipe.Serializer> LIFE_SYNTHESIS_RECIPE_SERIALIZER = RECIPE_SERIALIZERS.register(
            "life_synthesis", LifeSynthesisRecipe.Serializer::new);

    public static final DeferredHolder<RecipeType<?>, RecipeType<MineralExtractorResourcesRecipe>> MINERAL_EXTRACTOR_RESOURCES_RECIPE_TYPE = RECIPE_TYPES.register(
            "mineral_extractor_resources", () -> RecipeType.simple(com.jdte.JDTE.id("mineral_extractor_resources")));

    public static final Supplier<MineralExtractorResourcesRecipe.Serializer> MINERAL_EXTRACTOR_RESOURCES_RECIPE_SERIALIZER = RECIPE_SERIALIZERS.register(
            "mineral_extractor_resources", MineralExtractorResourcesRecipe.Serializer::new);

    public static final Supplier<AEExtractionSmithingRecipe.Serializer> AE_EXTRACTION_SMITHING_RECIPE_SERIALIZER =
            RECIPE_SERIALIZERS.register("ae_extraction_smithing", AEExtractionSmithingRecipe.Serializer::new);

    public static final Supplier<LargePortableContainerRecipe.Serializer> LARGE_PORTABLE_CONTAINER_RECIPE_SERIALIZER =
            RECIPE_SERIALIZERS.register("large_portable_container", LargePortableContainerRecipe.Serializer::new);

    public static final Supplier<com.jdte.common.recipes.EntityAccelerationSmithingRecipe.Serializer> ENTITY_ACCELERATION_SMITHING_RECIPE_SERIALIZER =
            RECIPE_SERIALIZERS.register("entity_acceleration_smithing", com.jdte.common.recipes.EntityAccelerationSmithingRecipe.Serializer::new);

    public static final Supplier<com.jdte.common.recipes.UltimateTimeWandUpgradeRecipe.Serializer> ULTIMATE_TIME_WAND_UPGRADE_RECIPE_SERIALIZER =
            RECIPE_SERIALIZERS.register("ultimate_time_wand_entity_upgrade", com.jdte.common.recipes.UltimateTimeWandUpgradeRecipe.Serializer::new);

    public static final DeferredHolder<RecipeType<?>, RecipeType<com.jdte.common.recipes.FluidMixerRecipe>> FLUID_MIXER_RECIPE_TYPE = RECIPE_TYPES.register(
            "fluid_mixer", () -> RecipeType.simple(com.jdte.JDTE.id("fluid_mixer")));

    public static final Supplier<com.jdte.common.recipes.FluidMixerRecipe.Serializer> FLUID_MIXER_RECIPE_SERIALIZER = RECIPE_SERIALIZERS.register(
            "fluid_mixer", com.jdte.common.recipes.FluidMixerRecipe.Serializer::new);

    public static final DeferredHolder<RecipeType<?>, RecipeType<com.jdte.common.recipes.LootFabricatorRecipe>> LOOT_FABRICATOR_RECIPE_TYPE = RECIPE_TYPES.register(
            "loot_fabricator", () -> RecipeType.simple(com.jdte.JDTE.id("loot_fabricator")));

    public static final Supplier<com.jdte.common.recipes.LootFabricatorRecipe.Serializer> LOOT_FABRICATOR_RECIPE_SERIALIZER = RECIPE_SERIALIZERS.register(
            "loot_fabricator", com.jdte.common.recipes.LootFabricatorRecipe.Serializer::new);

    public static final DeferredHolder<RecipeType<?>, RecipeType<com.jdte.common.recipes.LifeExtractorRecipe>> LIFE_EXTRACTOR_RECIPE_TYPE = RECIPE_TYPES.register(
            "life_extractor", () -> RecipeType.simple(com.jdte.JDTE.id("life_extractor")));

    public static final Supplier<com.jdte.common.recipes.LifeExtractorRecipe.Serializer> LIFE_EXTRACTOR_RECIPE_SERIALIZER = RECIPE_SERIALIZERS.register(
            "life_extractor", com.jdte.common.recipes.LifeExtractorRecipe.Serializer::new);

    public static final DeferredHolder<RecipeType<?>, RecipeType<com.jdte.common.recipes.BioExtractorRecipe>> BIO_EXTRACTOR_RECIPE_TYPE = RECIPE_TYPES.register(
            "bio_extractor", () -> RecipeType.simple(com.jdte.JDTE.id("bio_extractor")));

    public static final Supplier<com.jdte.common.recipes.BioExtractorRecipe.Serializer> BIO_EXTRACTOR_RECIPE_SERIALIZER = RECIPE_SERIALIZERS.register(
            "bio_extractor", com.jdte.common.recipes.BioExtractorRecipe.Serializer::new);
}
