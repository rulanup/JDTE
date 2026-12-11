package com.jdte.common.blocks;

import com.jdte.common.blockentities.MineralGrowthBE;
import net.minecraft.core.BlockPos;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.AmethystClusterBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;

import java.util.List;

public final class MineralCrystalClusterBlock extends AmethystClusterBlock implements EntityBlock {
    public static final IntegerProperty AGE = BlockStateProperties.AGE_2;
    public static final EnumProperty<GrowthShape> GROWTH_SHAPE = EnumProperty.create("growth_shape", GrowthShape.class);
    public static final int MATURE_AGE = 2;

    public MineralCrystalClusterBlock() {
        super(7.0F, 3.0F, Properties.of().strength(1.5F).sound(SoundType.AMETHYST_CLUSTER)
                .noOcclusion().requiresCorrectToolForDrops());
        registerDefaultState(defaultBlockState().setValue(AGE, 0).setValue(GROWTH_SHAPE, GrowthShape.PLATE));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder);
        builder.add(AGE, GROWTH_SHAPE);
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
        return source == null ? List.of() : source.defaultBlockState().getDrops(builder);
    }

    public static GrowthShape shapeFor(Block source) {
        if (source == Blocks.COPPER_ORE || source == Blocks.DEEPSLATE_COPPER_ORE) {
            return GrowthShape.BRANCH;
        }
        if (source == Blocks.COAL_ORE || source == Blocks.DEEPSLATE_COAL_ORE) {
            return GrowthShape.NODULE;
        }
        return GrowthShape.PLATE;
    }

    public enum GrowthShape implements StringRepresentable {
        PLATE("plate"),
        BRANCH("branch"),
        NODULE("nodule");

        private final String name;

        GrowthShape(String name) {
            this.name = name;
        }

        @Override
        public String getSerializedName() {
            return name;
        }
    }
}
