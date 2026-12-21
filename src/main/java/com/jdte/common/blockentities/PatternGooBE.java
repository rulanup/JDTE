package com.jdte.common.blockentities;

import com.jdte.JDTE;
import com.jdte.common.blocks.CamouflageData;
import com.jdte.common.recipes.GelCatalysisRecipe;
import com.jdte.setup.JDTEBlockEntities;
import com.jdte.setup.JDTEDataComponents;
import java.util.IdentityHashMap;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.component.DataComponentMap;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

public final class PatternGooBE extends CatalysisGooBE {
    private final Map<Block, RecipeHolder<GelCatalysisRecipe>> coatings =
            new IdentityHashMap<>();
    @Nullable
    private ResourceLocation sample;

    private boolean restoring() {
        return getBlockState().is(com.jdte.setup.JDTEBlocks.PATTERN_RESTORE_GOO.get());
    }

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
                                                          BlockPos pos, BlockState input) {
        if (input.isAir() || input.getBlock() instanceof LiquidBlock) return null;
        var current = CamouflageData.at(level.getChunkAt(pos), pos);
        if (restoring() ? current == null : sample == null || !BuiltInRegistries.BLOCK.containsKey(sample)
                || sample.equals(current)) return null;
        if (coatings.size() >= 12 && !coatings.containsKey(input.getBlock())) coatings.clear();
        return coatings.computeIfAbsent(input.getBlock(), block -> new RecipeHolder<>(JDTE.id("pattern_goo/coating"),
                new GelCatalysisRecipe(block, block, 160, 2, GelCatalysisRecipe.DEFAULT_GROWTH_TICKS, Optional.empty())));
    }

    @Override
    protected boolean convert(ServerLevel level, BlockPos target, Direction side, BlockState input,
                              GelCatalysisRecipe recipe, ResourceLocation inputId) {
        if (!restoring() && sample == null) return false;
        CamouflageData.paint(level.getChunkAt(target), target, restoring() ? null : sample);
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
        sample = tag.contains("sample") ? ResourceLocation.tryParse(tag.getString("sample")) : null;
        if (sample != null && sample.getPath().isBlank()) sample = null;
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
