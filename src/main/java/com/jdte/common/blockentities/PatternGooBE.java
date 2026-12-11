package com.jdte.common.blockentities;

import com.google.common.base.Suppliers;
import com.jdte.JDTE;
import com.jdte.common.recipes.GelCatalysisRecipe;
import com.jdte.setup.JDTEBlockEntities;
import com.jdte.setup.JDTEBlocks;
import com.jdte.setup.JDTEDataComponents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.component.DataComponentMap;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.function.Supplier;

public final class PatternGooBE extends CatalysisGooBE {
    private static final Supplier<RecipeHolder<GelCatalysisRecipe>> STAIRS = Suppliers.memoize(() ->
            new RecipeHolder<>(JDTE.id("pattern_goo/stone_stairs"),
                    new GelCatalysisRecipe(Blocks.STONE_STAIRS, JDTEBlocks.SAMPLED_STAIRS.get(), 160, 2,
                            GelCatalysisRecipe.DEFAULT_GROWTH_TICKS, Optional.empty())));
    @Nullable
    private ResourceLocation sample;

    public PatternGooBE(BlockPos pos, BlockState state) {
        super(JDTEBlockEntities.PATTERN_GOO.get(), pos, state);
    }

    @Nullable
    public ResourceLocation sample() {
        return sample;
    }

    public void setSample(ResourceLocation sample) {
        if (!Objects.equals(this.sample, sample)) {
            this.sample = sample;
            clearJobs();
        }
    }

    @Override
    protected RecipeHolder<GelCatalysisRecipe> findRecipe(ServerLevel level,
                                                          List<RecipeHolder<GelCatalysisRecipe>> recipes,
                                                          BlockState input) {
        return sample != null && BuiltInRegistries.BLOCK.containsKey(sample) && input.is(Blocks.STONE_STAIRS)
                ? STAIRS.get() : null;
    }

    @Override
    protected boolean convert(ServerLevel level, BlockPos target, Direction side, BlockState input,
                              GelCatalysisRecipe recipe, ResourceLocation inputId) {
        if (sample == null || !level.setBlockAndUpdate(target, recipe.output().withPropertiesOf(input))) {
            return false;
        }
        if (level.getBlockEntity(target) instanceof SampledStairsBE stairs) {
            stairs.setSample(sample);
        }
        return true;
    }

    @Override
    public void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        if (sample != null) {
            tag.putString("sample", sample.toString());
        }
    }

    @Override
    public void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        sample = ResourceLocation.tryParse(tag.getString("sample"));
    }

    @Override
    protected void applyImplicitComponents(DataComponentInput input) {
        super.applyImplicitComponents(input);
        sample = input.get(JDTEDataComponents.BUILDING_SAMPLE.get());
    }

    @Override
    protected void collectImplicitComponents(DataComponentMap.Builder components) {
        super.collectImplicitComponents(components);
        if (sample != null) {
            components.set(JDTEDataComponents.BUILDING_SAMPLE.get(), sample);
        }
    }
}
