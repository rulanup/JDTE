package com.jdte.common.blocks;

import com.jdte.common.blockentities.MineralGrowthBE;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.AmethystClusterBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

public final class MineralCrystalClusterBlock extends AmethystClusterBlock implements EntityBlock {
    public static final IntegerProperty AGE = BlockStateProperties.AGE_2;
    public static final BooleanProperty TINY = BooleanProperty.create("tiny");
    public static final int MATURE_AGE = 2;
    private static final VoxelShape[] TINY_SHAPES = shapes(6, 10, 3);
    private static final VoxelShape[][] SHAPES = {shapes(5, 11, 5), shapes(3, 13, 9), shapes(2, 14, 14)};

    public MineralCrystalClusterBlock() {
        super(7.0F, 3.0F, Properties.of().strength(1.5F).sound(SoundType.AMETHYST_CLUSTER)
                .noOcclusion().requiresCorrectToolForDrops());
        registerDefaultState(defaultBlockState().setValue(TINY, false).setValue(AGE, 0));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder);
        builder.add(TINY, AGE);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return (state.getValue(TINY) ? TINY_SHAPES : SHAPES[state.getValue(AGE)])[state.getValue(FACING).ordinal()];
    }

    private static VoxelShape[] shapes(int min, int max, int height) {
        return new VoxelShape[]{
                box(min, 16 - height, min, max, 16, max),
                box(min, 0, min, max, height, max),
                box(min, min, 16 - height, max, max, 16),
                box(min, min, 0, max, max, height),
                box(16 - height, min, min, 16, max, max),
                box(0, min, min, height, max, max)
        };
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new MineralGrowthBE(pos, state);
    }

    @Override
    protected List<ItemStack> getDrops(BlockState state, LootParams.Builder builder) {
        if (state.getValue(AGE) != MATURE_AGE
                || !(builder.getOptionalParameter(LootContextParams.BLOCK_ENTITY) instanceof MineralGrowthBE crystal)) {
            return List.of();
        }
        Block source = crystal.sourceBlock();
        var rule = crystal.growthRule(builder.getLevel());
        if (source == null || rule == null) {
            return List.of();
        }
        var sourceState = source.defaultBlockState();
        ItemStack tool = builder.getParameter(LootContextParams.TOOL);
        if (sourceState.requiresCorrectToolForDrops() && !tool.isCorrectToolForDrops(sourceState)) {
            return List.of();
        }
        var silkTouch = builder.getLevel().registryAccess().holderOrThrow(Enchantments.SILK_TOUCH);
        if (rule.harvest().isPresent() && EnchantmentHelper.getItemEnchantmentLevel(silkTouch, tool) == 0) {
            return List.of(rule.harvest().orElseThrow().copy());
        }
        return sourceState.getDrops(builder.withOptionalParameter(LootContextParams.BLOCK_ENTITY, null));
    }
}
