package com.jdte.common.blocks;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.material.FlowingFluid;
import net.minecraft.world.level.block.Blocks;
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
    // A non-water stream is a pass-through, never a stored source. Record only its incoming face.
    private static final Direction[] SIDES = Direction.values();
    private static final int INLET = 10;
    // 0 dry, 1..7 horizontal flow, 8 falling water, 9 naturally formed source.
    private static final IntegerProperty WATER = IntegerProperty.create("water", 0, 15);

    public TideGateBlock() {
        super(Properties.ofFullCopy(Blocks.GLASS).forceSolidOn());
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
        if (state.getValue(WATER) >= INLET) return Fluids.EMPTY.defaultFluidState();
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
        if (player != null || !state.getValue(OPEN) || !(fluid instanceof FlowingFluid flow)) return false;
        int code = state.getValue(WATER);
        if (flow.isSame(Fluids.WATER)) return code < INLET;
        return code == 0 && fluid == flow.getFlowing();
    }

    @Override
    public boolean placeLiquid(LevelAccessor level, BlockPos pos, BlockState state, FluidState fluid) {
        if (!canPlaceLiquid(null, level, pos, state, fluid.getType())) return false;
        if (!fluid.getType().isSame(Fluids.WATER)) {
            if (level instanceof ServerLevel server) updateInlet(server, pos, state, (FlowingFluid) fluid.getType());
            return true;
        }
        if (!level.isClientSide() && level.setBlock(pos, withFlow(state, fluid), UPDATE_ALL)) {
            level.scheduleTick(pos, fluid.getType(), fluid.getType().getTickDelay(level));
        }
        return true;
    }

    @Override
    protected boolean canBeReplaced(BlockState state, Fluid fluid) {
        return false;
    }

    // Resolve through adjacent open frames without assigning a registry-dependent block state to every fluid.
    public static FluidState stream(Level level, BlockPos pos, BlockState state) {
        return stream(level, level, pos, state);
    }

    // Section workers read only their block snapshot. The level supplies dimension-specific drop-off.
    public static FluidState stream(Level level, BlockGetter view, BlockPos pos, BlockState state) {
        if (state.getValue(WATER) < INLET) return state.getFluidState();
        int horizontal = 0;
        int outletDistance = -1;
        boolean falling = false;
        int limit = level.getHeight() + 8;
        while (state.getBlock() instanceof TideGateBlock && state.getValue(WATER) >= INLET) {
            if (--limit <= 0 || !state.getValue(OPEN)) return Fluids.EMPTY.defaultFluidState();
            Direction face = SIDES[state.getValue(WATER) - INLET];
            if (face == Direction.DOWN) return Fluids.EMPTY.defaultFluidState();
            if (face == Direction.UP) {
                if (!falling) outletDistance = horizontal;
                falling = true;
            }
            else if (++horizontal > 7) return Fluids.EMPTY.defaultFluidState();
            pos = pos.relative(face);
            if (view == level && !level.hasChunkAt(pos)) return Fluids.EMPTY.defaultFluidState();
            state = view.getBlockState(pos);
        }
        var inlet = state.getFluidState();
        if (inlet.isEmpty() || inlet.getType().isSame(Fluids.WATER) || !(inlet.getType() instanceof FlowingFluid flow))
            return Fluids.EMPTY.defaultFluidState();
        int drop = Math.max(1, ((com.jdte.mixin.TideGateFluidInvoker) flow).jdte$drop(level));
        int amount = falling ? 8 - outletDistance * drop : inlet.getAmount() - horizontal * drop;
        return amount <= 0 ? Fluids.EMPTY.defaultFluidState() : flow.getFlowing(amount, outletDistance == 0);
    }

    private void updateInlet(ServerLevel level, BlockPos pos, BlockState state, @Nullable FlowingFluid expected) {
        int best = 0;
        int code = 0;
        FlowingFluid selected = null;
        for (Direction face : SIDES) {
            if (face == Direction.DOWN) continue;
            var next = pos.relative(face);
            if (!level.hasChunkAt(next)) continue;
            var neighbor = level.getBlockState(next);
            // Downstream gate cells must never become their own supply.
            if (neighbor.is(this) && neighbor.getValue(WATER) >= INLET
                    && SIDES[neighbor.getValue(WATER) - INLET] == face.getOpposite()) continue;
            var incoming = stream(level, pos, state.setValue(WATER, INLET + face.ordinal()));
            if (incoming.isEmpty() || incoming.getAmount() <= best
                    || expected != null && !expected.isSame(incoming.getType())) continue;
            best = incoming.getAmount();
            code = INLET + face.ordinal();
            selected = (FlowingFluid) incoming.getType();
        }
        if (state.getValue(WATER) != code) level.setBlockAndUpdate(pos, state.setValue(WATER, code));
        if (selected != null) level.scheduleTick(pos, this, selected.getTickDelay(level));
    }

    @Override
    protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (!state.getValue(OPEN) || state.getValue(WATER) < INLET) return;
        var fluid = stream(level, pos, state);
        if (fluid.isEmpty()) {
            updateInlet(level, pos, state, null);
        } else {
            ((com.jdte.mixin.TideGateFluidInvoker) fluid.getType()).jdte$spread(level, pos, fluid);
        }
    }

    @Override
    protected void neighborChanged(BlockState state, Level level, BlockPos pos, Block block, BlockPos from, boolean moving) {
        super.neighborChanged(state, level, pos, block, from, moving);
        if (level instanceof ServerLevel server && state.getValue(WATER) >= INLET) {
            var current = stream(level, pos, state);
            level.scheduleTick(pos, this, current.isEmpty() ? 1 : current.getType().getTickDelay(level));
        }
        var fluid = state.getFluidState();
        if (!level.isClientSide && !fluid.isEmpty()) {
            level.scheduleTick(pos, fluid.getType(), fluid.getType().getTickDelay(level));
        }
    }
}
