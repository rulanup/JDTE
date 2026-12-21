package com.jdte.common.recipes;

import com.jdte.setup.JDTERecipes;
import com.jdte.common.blocks.MineralMotherRockBlock;
import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.SingleRecipeInput;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;

import java.util.Optional;

public record GelCatalysisRecipe(Block input, Outcome outcome, int ticks, int tier, int growthTicks,
                                 Optional<ItemStack> harvest) implements Recipe<SingleRecipeInput> {
    // Tier zero is the separate architectural branch. It shares tier-four food only.
    public static final int MORPH = 0;
    public static final int DEFAULT_GROWTH_TICKS = 200;

    public GelCatalysisRecipe(Block input, Block output, int ticks, int tier, int growthTicks,
                              Optional<ItemStack> harvest) {
        this(input, new Outcome(output, Optional.empty(), 1), ticks, tier, growthTicks, harvest);
    }

    public record Outcome(Block block, Optional<Item> item, int oneIn) {
        private static final MapCodec<Outcome> CODEC = RecordCodecBuilder.<Outcome>mapCodec(instance -> instance.group(
                BuiltInRegistries.BLOCK.byNameCodec().optionalFieldOf("output", Blocks.AIR).forGetter(Outcome::block),
                BuiltInRegistries.ITEM.byNameCodec().optionalFieldOf("item_output").forGetter(Outcome::item),
                Codec.intRange(1, Integer.MAX_VALUE).optionalFieldOf("one_in", 1).forGetter(Outcome::oneIn)
        ).apply(instance, Outcome::new)).validate(result ->
                (result.block == Blocks.AIR) == result.item.isPresent() && result.item.orElse(null) != net.minecraft.world.item.Items.AIR
                        ? DataResult.success(result) : DataResult.error(() -> "Expected one block or item output"));

        private static final StreamCodec<RegistryFriendlyByteBuf, Outcome> STREAM_CODEC = StreamCodec.composite(
                ByteBufCodecs.registry(Registries.BLOCK), Outcome::block,
                ByteBufCodecs.optional(ByteBufCodecs.registry(Registries.ITEM)), Outcome::item,
                ByteBufCodecs.VAR_INT, Outcome::oneIn, Outcome::new);

        public ItemStack stack() {
            return item.isPresent() ? new ItemStack(item.get()) : new ItemStack(block);
        }
    }

    public Block output() {
        return outcome.block();
    }

    public boolean requiresWorld() {
        return outcome.oneIn() > 1 || outcome.item().isPresent();
    }

    public boolean acceptsTier(int gooTier) {
        return gooTier == tier || tier != MORPH && gooTier > tier && output() instanceof MineralMotherRockBlock;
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
        return outcome.stack();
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
                Outcome.CODEC.forGetter(GelCatalysisRecipe::outcome),
                Codec.intRange(1, Integer.MAX_VALUE).fieldOf("ticks").forGetter(GelCatalysisRecipe::ticks),
                Codec.intRange(MORPH, 4).optionalFieldOf("tier", 1).forGetter(GelCatalysisRecipe::tier),
                Codec.intRange(20, 72_000).optionalFieldOf("growth_ticks", DEFAULT_GROWTH_TICKS)
                        .forGetter(GelCatalysisRecipe::growthTicks),
                ItemStack.STRICT_CODEC.optionalFieldOf("harvest").forGetter(GelCatalysisRecipe::harvest)
        ).apply(instance, GelCatalysisRecipe::new));
        private static final StreamCodec<RegistryFriendlyByteBuf, GelCatalysisRecipe> STREAM_CODEC = StreamCodec.composite(
                ByteBufCodecs.registry(Registries.BLOCK), GelCatalysisRecipe::input,
                Outcome.STREAM_CODEC, GelCatalysisRecipe::outcome,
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
