package com.jdte.common.blocks;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.TransparentBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;

public class PhaseBlock extends TransparentBlock {
    public static final BooleanProperty OPEN = BlockStateProperties.OPEN;
    private static final BooleanProperty POWERED = BlockStateProperties.POWERED;
    private static final BooleanProperty CLOSING = BooleanProperty.create("closing");
    private static final Direction[] SIDES = Direction.values();

    public PhaseBlock() {
        this(Properties.ofFullCopy(Blocks.GLASS));
    }

    protected PhaseBlock(Properties properties) {
        super(properties.strength(1.5F, 6).isRedstoneConductor((s, l, p) -> false));
        registerDefaultState(defaultBlockState().setValue(OPEN, false).setValue(POWERED, false).setValue(CLOSING, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(OPEN, POWERED, CLOSING);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (player.isShiftKeyDown() || player.getMainHandItem().is(this.asItem()) || !level.mayInteract(player, pos)) {
            return InteractionResult.PASS;
        }
        if (level instanceof ServerLevel server) {
            switchGroup(server, pos, state.getValue(CLOSING) || !state.getValue(OPEN));
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    protected void onPlace(BlockState state, Level level, BlockPos pos, BlockState previous, boolean moving) {
        if (previous.is(this) || !(level instanceof ServerLevel server)) return;
        if (server.hasNeighborSignal(pos)) {
            switchGroup(server, pos, true);
            return;
        }
        // Building an unpowered wall only costs six local checks per placement.
        for (var side : SIDES) {
            var neighbor = pos.relative(side);
            if (!server.hasChunkAt(neighbor)) continue;
            var adjacent = server.getBlockState(neighbor);
            if (adjacent.is(this) && adjacent.getValue(OPEN) && !adjacent.getValue(CLOSING)) {
                switchGroup(server, pos, true);
                return;
            }
        }
    }

    @Override
    protected void neighborChanged(BlockState state, Level level, BlockPos pos, Block block, BlockPos from, boolean moving) {
        if (!(level instanceof ServerLevel server)) return;
        if (block == this) {
            // Removing a bridge may leave one half without a source. Ignore mode and water updates.
            if (state.getValue(OPEN) && !server.getBlockState(from).is(this)) switchGroup(server, pos, null);
        } else if (server.hasNeighborSignal(pos) != state.getValue(POWERED)) {
            switchGroup(server, pos, null);
        }
    }

    @Override
    protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (state.getValue(CLOSING)) apply(level, pos, state, false);
    }

    // Only signal edges, topology changes and clicks visit the connected component.
    // Record local power separately so ordinary neighbor updates preserve manual toggles.
    private void switchGroup(ServerLevel level, BlockPos start, Boolean manual) {
        var members = new ArrayList<BlockPos>();
        var seen = new HashSet<BlockPos>();
        members.add(start.immutable());
        seen.add(start.immutable());
        boolean powered = false;
        for (int i = 0; i < members.size(); i++) {
            var pos = members.get(i);
            var state = level.getBlockState(pos);
            boolean signal = level.hasNeighborSignal(pos);
            powered |= signal;
            if (signal != state.getValue(POWERED)) level.setBlock(pos, state.setValue(POWERED, signal), UPDATE_CLIENTS);
            for (var side : SIDES) {
                var next = pos.relative(side);
                if (seen.add(next) && level.hasChunkAt(next) && level.getBlockState(next).is(this)) members.add(next);
            }
        }
        for (var pos : members) {
            var state = level.getBlockState(pos);
            if (state.is(this)) apply(level, pos, state, manual == null ? powered : manual);
        }
    }

    private void apply(ServerLevel level, BlockPos pos, BlockState state, boolean open) {
        if (open == state.getValue(OPEN) && !state.getValue(CLOSING)) return;
        var next = withPower(state, open).setValue(CLOSING, false);
        if (!open && !next.getCollisionShape(level, pos).isEmpty()
                && !level.getEntities((Entity) null, new AABB(pos), e -> e.blocksBuilding && !e.isSpectator()).isEmpty()) {
            if (!state.getValue(CLOSING)) level.setBlock(pos, state.setValue(CLOSING, true), UPDATE_CLIENTS);
            level.scheduleTick(pos, this, 5);
            return;
        }
        level.setBlockAndUpdate(pos, next);
    }

    protected BlockState withPower(BlockState state, boolean powered) {
        return state.setValue(OPEN, powered);
    }

    @Override
    protected VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return state.getValue(OPEN) ? Shapes.empty() : Shapes.block();
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable(getDescriptionId() + ".tooltip"));
    }
}
