package com.jdte.common.blocks;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.function.Supplier;

/**
 * A 3 x 3 x height machine: one controller at the front-centre bottom cell and
 * placeholder {@link MultiblockPartBlock}s everywhere else.
 *
 * <p>Every way of breaking a cell ends in the controller's own break path, so a
 * machine always drops exactly one item carrying its saved data. Parts check
 * that their controller exists and faces the same way before they act on it,
 * and remove themselves when it is gone.
 */
public final class MultiblockStructure {
    public static final int WIDTH = 3;
    public static final int DEPTH = 3;

    private static final ThreadLocal<Boolean> REMOVING = ThreadLocal.withInitial(() -> false);

    private final Supplier<? extends Block> controller;
    private final Supplier<? extends MultiblockPartBlock> part;
    private final int height;
    private final int sweepHeight;
    private final boolean controllerNeighbors;

    /**
     * @param legacyHeight        height of older saves whose extra layer is still swept on removal
     * @param controllerNeighbors whether the controller cell's own sides count as structure boundary
     */
    public MultiblockStructure(Supplier<? extends Block> controller, Supplier<? extends MultiblockPartBlock> part,
                               int height, int legacyHeight, boolean controllerNeighbors) {
        this.controller = controller;
        this.part = part;
        this.height = height;
        this.sweepHeight = Math.max(height, legacyHeight);
        this.controllerNeighbors = controllerNeighbors;
    }

    public int height() {
        return height;
    }

    public int partCount() {
        return WIDTH * DEPTH * height;
    }

    public Block controllerBlock() {
        return controller.get();
    }

    public static Direction horizontalFacing(BlockState state) {
        Direction facing = state.hasProperty(BlockStateProperties.FACING)
                ? state.getValue(BlockStateProperties.FACING)
                : state.hasProperty(BlockStateProperties.HORIZONTAL_FACING)
                ? state.getValue(BlockStateProperties.HORIZONTAL_FACING) : Direction.NORTH;
        return facing.getAxis().isHorizontal() ? facing : Direction.NORTH;
    }

    public static BlockPos position(BlockPos controller, Direction facing, int x, int depth, int y) {
        return controller.relative(facing.getClockWise(), x).relative(facing.getOpposite(), depth).above(y);
    }

    /** Where the controller would be, from the offsets stored in the part block state. */
    public BlockPos controllerPosition(BlockPos partPos, BlockState state) {
        return position(partPos, state.getValue(MultiblockPartBlock.FACING),
                -state.getValue(MultiblockPartBlock.X).offset(),
                -state.getValue(MultiblockPartBlock.DEPTH).offset(),
                -part.get().layer(state));
    }

    /** The controller this part belongs to, or null when it is missing or faces another way. */
    @Nullable
    public BlockPos validController(BlockGetter level, BlockPos partPos, BlockState partState) {
        if (!partState.is(part.get())) return null;
        BlockPos pos = controllerPosition(partPos, partState);
        BlockState controllerState = level.getBlockState(pos);
        if (!controllerState.is(controller.get())
                || horizontalFacing(controllerState) != partState.getValue(MultiblockPartBlock.FACING)) return null;
        return pos;
    }

    public boolean canPlace(Level level, BlockPos controllerPos, Direction facing) {
        for (int y = 0; y < height; y++) {
            for (int depth = 0; depth < DEPTH; depth++) {
                for (int x = -1; x <= 1; x++) {
                    if (isController(x, depth, y)) continue;
                    BlockPos pos = position(controllerPos, facing, x, depth, y);
                    if (!level.isAreaLoaded(pos, 0)
                            || !level.getWorldBorder().isWithinBounds(pos)
                            || !level.getBlockState(pos).canBeReplaced()) return false;
                }
            }
        }
        return true;
    }

    public boolean placeParts(Level level, BlockPos controllerPos, Direction facing) {
        MultiblockPartBlock block = part.get();
        BlockState template = block.defaultBlockState().setValue(MultiblockPartBlock.FACING, facing);
        List<BlockPos> placed = new ArrayList<>(partCount() - 1);
        for (int y = 0; y < height; y++) {
            for (int depth = 0; depth < DEPTH; depth++) {
                for (int x = -1; x <= 1; x++) {
                    if (isController(x, depth, y)) continue;
                    BlockPos pos = position(controllerPos, facing, x, depth, y);
                    BlockState state = block.withLayer(template
                            .setValue(MultiblockPartBlock.X, MultiblockPartBlock.HorizontalPart.fromOffset(x))
                            .setValue(MultiblockPartBlock.DEPTH, MultiblockPartBlock.DepthPart.fromOffset(depth)), y);
                    if (!level.setBlock(pos, state, Block.UPDATE_ALL)) {
                        silently(() -> {
                            for (BlockPos rollback : placed) {
                                level.removeBlock(rollback, false);
                                level.invalidateCapabilities(rollback);
                            }
                        });
                        return false;
                    }
                    level.invalidateCapabilities(pos);
                    placed.add(pos);
                }
            }
        }
        return true;
    }

    /** Called when the controller is removed by any means: clear its parts. */
    public void removeFromController(Level level, BlockPos controllerPos, Direction facing) {
        if (REMOVING.get()) return;
        silently(() -> removeParts(level, controllerPos, facing));
    }

    /**
     * Called when a part disappears without a player breaking it (explosion,
     * command, another mod). The controller is destroyed with its normal drop.
     */
    public void removeFromPart(Level level, BlockPos partPos, BlockState state) {
        if (REMOVING.get()) return;
        BlockPos controllerPos = validController(level, partPos, state);
        BlockPos sweepFrom = controllerPos != null ? controllerPos : controllerPosition(partPos, state);
        Direction facing = state.getValue(MultiblockPartBlock.FACING);
        silently(() -> {
            if (controllerPos != null) level.destroyBlock(controllerPos, true);
            removeParts(level, sweepFrom, facing);
        });
    }

    /**
     * Breaks the controller on behalf of a player who broke one of its parts,
     * with the same steps as mining the controller directly: same tool, same
     * loot (and saved data), nothing dropped in creative.
     *
     * @return true when the machine was removed
     */
    public boolean breakFromPart(Level level, BlockPos partPos, BlockState partState, Player player) {
        if (REMOVING.get()) return false;
        BlockPos controllerPos = validController(level, partPos, partState);
        if (controllerPos == null) return false;
        BlockState controllerState = level.getBlockState(controllerPos);
        Block block = controllerState.getBlock();
        BlockEntity blockEntity = level.getBlockEntity(controllerPos);
        ItemStack tool = player.getMainHandItem().copy();
        BlockState destroyed = block.playerWillDestroy(level, controllerPos, controllerState, player);
        // Removing the controller clears every part, including the one being broken.
        if (!level.removeBlock(controllerPos, false)) return false;
        block.destroy(level, controllerPos, destroyed);
        if (!player.isCreative() && player.hasCorrectToolForDrops(destroyed, level, controllerPos)) {
            block.playerDestroy(level, player, controllerPos, destroyed, blockEntity, tool);
        }
        return true;
    }

    /** Removes a part whose controller is gone, without drops. Skips unloaded controllers. */
    public void removeIfOrphaned(ServerLevel level, BlockPos pos, BlockState state) {
        if (REMOVING.get() || !state.is(part.get())) return;
        if (!level.isLoaded(controllerPosition(pos, state))) return;
        if (validController(level, pos, state) != null) return;
        silently(() -> {
            level.removeBlock(pos, false);
            level.invalidateCapabilities(pos);
        });
    }

    /**
     * Silently removes the extra layer left by older, taller saves.
     *
     * @return false while that layer is not loaded; the caller retries later
     */
    public boolean removeLegacyLayer(Level level, BlockPos controllerPos, Direction facing) {
        if (sweepHeight <= height) return true;
        if (REMOVING.get()) return false;
        List<BlockPos> layer = new ArrayList<>();
        for (int y = height; y < sweepHeight; y++) {
            for (int depth = 0; depth < DEPTH; depth++) {
                for (int x = -1; x <= 1; x++) {
                    BlockPos pos = position(controllerPos, facing, x, depth, y);
                    if (!level.isAreaLoaded(pos, 0)) return false;
                    layer.add(pos);
                }
            }
        }
        silently(() -> {
            for (BlockPos pos : layer) {
                BlockState state = level.getBlockState(pos);
                if (state.is(part.get()) && controllerPosition(pos, state).equals(controllerPos)) {
                    level.removeBlock(pos, false);
                    level.invalidateCapabilities(pos);
                }
            }
        });
        return true;
    }

    private void removeParts(Level level, BlockPos controllerPos, Direction facing) {
        for (int y = 0; y < sweepHeight; y++) {
            for (int depth = 0; depth < DEPTH; depth++) {
                for (int x = -1; x <= 1; x++) {
                    if (isController(x, depth, y)) continue;
                    BlockPos pos = position(controllerPos, facing, x, depth, y);
                    BlockState state = level.getBlockState(pos);
                    if (state.is(part.get()) && controllerPosition(pos, state).equals(controllerPos)) {
                        level.removeBlock(pos, false);
                        level.invalidateCapabilities(pos);
                    }
                }
            }
        }
    }

    public List<BoundaryNeighbor> boundaryNeighbors(BlockPos controllerPos, Direction facing) {
        List<BlockPos> members = new ArrayList<>(partCount());
        Set<BlockPos> occupied = new HashSet<>(partCount());
        for (int y = 0; y < height; y++) {
            for (int depth = 0; depth < DEPTH; depth++) {
                for (int x = -1; x <= 1; x++) {
                    BlockPos member = position(controllerPos, facing, x, depth, y);
                    members.add(member);
                    occupied.add(member);
                }
            }
        }
        List<BoundaryNeighbor> neighbors = new ArrayList<>();
        for (BlockPos member : members) {
            if (!controllerNeighbors && member.equals(controllerPos)) continue;
            for (Direction exposedSide : Direction.values()) {
                BlockPos neighbor = member.relative(exposedSide);
                if (!occupied.contains(neighbor)) neighbors.add(new BoundaryNeighbor(neighbor, exposedSide));
            }
        }
        return List.copyOf(neighbors);
    }

    private static void silently(Runnable action) {
        boolean outer = REMOVING.get();
        REMOVING.set(true);
        try {
            action.run();
        } finally {
            REMOVING.set(outer);
        }
    }

    private static boolean isController(int x, int depth, int y) {
        return x == 0 && depth == 0 && y == 0;
    }

    public record BoundaryNeighbor(BlockPos pos, Direction exposedSide) {
    }
}
