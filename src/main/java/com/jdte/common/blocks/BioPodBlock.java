package com.jdte.common.blocks;

import com.jdte.common.blockentities.BioMotherRockBE;
import com.jdte.common.recipes.BioGrowthRecipe;
import com.jdte.setup.JDTEBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.AmethystClusterBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;

import java.util.List;

public final class BioPodBlock extends AmethystClusterBlock {
    public static final IntegerProperty AGE = BlockStateProperties.AGE_2;
    public static final BooleanProperty FIBROUS = BooleanProperty.create("fibrous");
    public static final int MATURE_AGE = 2;

    public BioPodBlock() {
        super(9.0F, 4.0F, Properties.of().strength(0.4F).sound(SoundType.MOSS).noOcclusion());
        registerDefaultState(defaultBlockState().setValue(AGE, 0).setValue(FIBROUS, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder);
        builder.add(AGE, FIBROUS);
    }

    @Override
    protected boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
        return level.getBlockState(pos.relative(state.getValue(FACING).getOpposite())).is(JDTEBlocks.BIO_MOTHER_ROCK.get());
    }

    @Override
    protected List<ItemStack> getDrops(BlockState state, LootParams.Builder builder) {
        if (state.getValue(AGE) < MATURE_AGE) {
            return List.of();
        }
        var level = builder.getLevel();
        BlockPos pod = BlockPos.containing(builder.getParameter(LootContextParams.ORIGIN));
        BlockPos support = pod.relative(state.getValue(FACING).getOpposite());
        if (!level.hasChunkAt(support) || !(level.getBlockEntity(support) instanceof BioMotherRockBE mother)
                || mother.sample() == null) {
            return List.of();
        }
        var sample = mother.sample();
        var recipe = BioGrowthRecipe.find(level, sample);
        return recipe == null ? List.of() : recipe.harvest(sample);
    }
}
