package com.jdte.common.blocks;

import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.LiquidBlockContainer;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;

public final class TideGateBlock extends PhaseBlock implements LiquidBlockContainer {
    // 0 dry, 1..7 horizontal flow, 8 falling water, 9 naturally formed source.
    private static final IntegerProperty WATER = IntegerProperty.create("water", 0, 9);

    public TideGateBlock() {
        registerDefaultState(defaultBlockState().setValue(WATER, 0));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder);
        builder.add(WATER);
    }

    @Override
    protected VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return Shapes.empty();
    }

    @Override
    protected BlockState withPower(BlockState state, boolean powered) {
        return super.withPower(state, powered).setValue(WATER, 0);
    }

    @Override
    protected FluidState getFluidState(BlockState state) {
        return switch (state.getValue(WATER)) {
            case 0 -> Fluids.EMPTY.defaultFluidState();
            case 9 -> Fluids.WATER.getSource(false);
            case 8 -> Fluids.WATER.getFlowing(8, true);
            default -> Fluids.WATER.getFlowing(state.getValue(WATER), false);
        };
    }

    public static BlockState withFlow(BlockState gate, FluidState water) {
        int amount = water.isSource() ? 9 : water.getAmount();
        return gate.setValue(WATER, amount);
    }

    @Override
    public boolean canPlaceLiquid(@Nullable Player player, BlockGetter level, BlockPos pos, BlockState state, Fluid fluid) {
        return state.getValue(OPEN) && (fluid == Fluids.FLOWING_WATER || fluid == Fluids.WATER && player == null);
    }

    @Override
    public boolean placeLiquid(LevelAccessor level, BlockPos pos, BlockState state, FluidState fluid) {
        if (!canPlaceLiquid(null, level, pos, state, fluid.getType())) return false;
        if (!level.isClientSide() && level.setBlock(pos, withFlow(state, fluid), UPDATE_ALL)) {
            level.scheduleTick(pos, fluid.getType(), fluid.getType().getTickDelay(level));
        }
        return true;
    }

    @Override
    protected void neighborChanged(BlockState state, Level level, BlockPos pos, Block block, BlockPos from, boolean moving) {
        super.neighborChanged(state, level, pos, block, from, moving);
        var fluid = state.getFluidState();
        if (!level.isClientSide && !fluid.isEmpty()) {
            level.scheduleTick(pos, fluid.getType(), fluid.getType().getTickDelay(level));
        }
    }
}
