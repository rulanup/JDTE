package com.jdte.common.recipes;

import com.jdte.common.items.EntitySample;
import com.jdte.setup.JDTEDataComponents;
import com.jdte.setup.JDTERecipes;
import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.SingleRecipeInput;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

public record BioGrowthRecipe(ResourceLocation species, List<ItemStack> products, boolean dyedWool,
                              int growthTicks) implements Recipe<SingleRecipeInput> {
    @Nullable
    public static BioGrowthRecipe find(Level level, EntitySample sample) {
        if (!BuiltInRegistries.ENTITY_TYPE.containsKey(sample.type())) {
            return null;
        }
        for (var holder : level.getRecipeManager().getAllRecipesFor(JDTERecipes.BIO_GROWTH.get())) {
            if (holder.value().species().equals(sample.type())) {
                return holder.value();
            }
        }
        return null;
    }

    public List<ItemStack> harvest(EntitySample sample) {
        List<ItemStack> result = new ArrayList<>(products.stream().map(ItemStack::copy).toList());
        if (dyedWool) {
            String color = sample.color().orElse(DyeColor.WHITE).getName();
            result.add(new ItemStack(BuiltInRegistries.ITEM.get(ResourceLocation.withDefaultNamespace(color + "_wool"))));
        }
        return result;
    }

    @Override
    public boolean matches(SingleRecipeInput input, Level level) {
        EntitySample sample = input.item().get(JDTEDataComponents.ENTITY_SAMPLE.get());
        return sample != null && sample.type().equals(species);
    }

    @Override
    public ItemStack assemble(SingleRecipeInput input, HolderLookup.Provider registries) {
        EntitySample sample = input.item().get(JDTEDataComponents.ENTITY_SAMPLE.get());
        if (sample == null) {
            return ItemStack.EMPTY;
        }
        var drops = harvest(sample);
        return drops.isEmpty() ? ItemStack.EMPTY : drops.getFirst();
    }

    @Override
    public ItemStack getResultItem(HolderLookup.Provider registries) {
        return products.isEmpty() ? ItemStack.EMPTY : products.getFirst().copy();
    }

    @Override public boolean canCraftInDimensions(int width, int height) { return false; }
    @Override public boolean isSpecial() { return true; }
    @Override public RecipeSerializer<?> getSerializer() { return JDTERecipes.BIO_GROWTH_SERIALIZER.get(); }
    @Override public RecipeType<?> getType() { return JDTERecipes.BIO_GROWTH.get(); }

    public static final class Serializer implements RecipeSerializer<BioGrowthRecipe> {
        private static final MapCodec<BioGrowthRecipe> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
                ResourceLocation.CODEC.fieldOf("species").forGetter(BioGrowthRecipe::species),
                ItemStack.STRICT_CODEC.listOf(0, 8).optionalFieldOf("products", List.of()).forGetter(BioGrowthRecipe::products),
                Codec.BOOL.optionalFieldOf("dyed_wool", false).forGetter(BioGrowthRecipe::dyedWool),
                Codec.intRange(20, 72_000).optionalFieldOf("growth_ticks", 240).forGetter(BioGrowthRecipe::growthTicks)
        ).apply(instance, BioGrowthRecipe::new));
        private static final StreamCodec<RegistryFriendlyByteBuf, BioGrowthRecipe> STREAM_CODEC = StreamCodec.composite(
                ResourceLocation.STREAM_CODEC, BioGrowthRecipe::species,
                ItemStack.STREAM_CODEC.apply(ByteBufCodecs.list(8)), BioGrowthRecipe::products,
                ByteBufCodecs.BOOL, BioGrowthRecipe::dyedWool,
                ByteBufCodecs.VAR_INT, BioGrowthRecipe::growthTicks,
                BioGrowthRecipe::new);

        @Override public MapCodec<BioGrowthRecipe> codec() { return CODEC; }
        @Override public StreamCodec<RegistryFriendlyByteBuf, BioGrowthRecipe> streamCodec() { return STREAM_CODEC; }
    }
}
