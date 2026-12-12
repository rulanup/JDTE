package com.jdte.common.recipes;

import com.jdte.setup.JDTERecipes;
import com.jdte.common.blocks.MineralMotherRockBlock;
import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.SingleRecipeInput;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;

import java.util.Optional;

public record GelCatalysisRecipe(Block input, Block output, int ticks, int tier, int growthTicks,
                                 Optional<ItemStack> harvest) implements Recipe<SingleRecipeInput> {
    // Tier zero is the separate architectural branch. It shares tier-four food only.
    public static final int MORPH = 0;
    public static final int DEFAULT_GROWTH_TICKS = 200;

    public boolean acceptsTier(int gooTier) {
        return gooTier == tier || tier != MORPH && gooTier > tier && output instanceof MineralMotherRockBlock;
    }

    @Override
    public boolean matches(SingleRecipeInput input, Level level) {
        return input.item().is(this.input.asItem());
    }

    @Override
    public ItemStack assemble(SingleRecipeInput input, HolderLookup.Provider registries) {
        return getResultItem(registries);
    }

    @Override
    public ItemStack getResultItem(HolderLookup.Provider registries) {
        return new ItemStack(output);
    }

    @Override
    public boolean canCraftInDimensions(int width, int height) {
        return false;
    }

    @Override
    public boolean isSpecial() {
        return true;
    }

    @Override
    public RecipeSerializer<?> getSerializer() {
        return JDTERecipes.GEL_CATALYSIS_SERIALIZER.get();
    }

    @Override
    public RecipeType<?> getType() {
        return JDTERecipes.GEL_CATALYSIS.get();
    }

    public static final class Serializer implements RecipeSerializer<GelCatalysisRecipe> {
        private static final MapCodec<GelCatalysisRecipe> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
                BuiltInRegistries.BLOCK.byNameCodec().fieldOf("input").forGetter(GelCatalysisRecipe::input),
                BuiltInRegistries.BLOCK.byNameCodec().fieldOf("output").forGetter(GelCatalysisRecipe::output),
                Codec.intRange(1, Integer.MAX_VALUE).fieldOf("ticks").forGetter(GelCatalysisRecipe::ticks),
                Codec.intRange(MORPH, 4).optionalFieldOf("tier", 1).forGetter(GelCatalysisRecipe::tier),
                Codec.intRange(20, 72_000).optionalFieldOf("growth_ticks", DEFAULT_GROWTH_TICKS)
                        .forGetter(GelCatalysisRecipe::growthTicks),
                ItemStack.STRICT_CODEC.optionalFieldOf("harvest").forGetter(GelCatalysisRecipe::harvest)
        ).apply(instance, GelCatalysisRecipe::new));
        private static final StreamCodec<RegistryFriendlyByteBuf, GelCatalysisRecipe> STREAM_CODEC = StreamCodec.composite(
                ByteBufCodecs.registry(Registries.BLOCK), GelCatalysisRecipe::input,
                ByteBufCodecs.registry(Registries.BLOCK), GelCatalysisRecipe::output,
                ByteBufCodecs.VAR_INT, GelCatalysisRecipe::ticks,
                ByteBufCodecs.VAR_INT, GelCatalysisRecipe::tier,
                ByteBufCodecs.VAR_INT, GelCatalysisRecipe::growthTicks,
                ByteBufCodecs.optional(ItemStack.STREAM_CODEC), GelCatalysisRecipe::harvest,
                GelCatalysisRecipe::new
        );

        @Override
        public MapCodec<GelCatalysisRecipe> codec() {
            return CODEC;
        }

        @Override
        public StreamCodec<RegistryFriendlyByteBuf, GelCatalysisRecipe> streamCodec() {
            return STREAM_CODEC;
        }
    }
}
