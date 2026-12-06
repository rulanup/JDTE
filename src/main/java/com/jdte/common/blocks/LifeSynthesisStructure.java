package com.jdte.common.blocks;

import com.jdte.setup.JDTEBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

import java.util.List;

/** 3x3x2 layout of this machine; the shared logic lives in {@link MultiblockStructure}. */
public final class LifeSynthesisStructure {
    public static final int WIDTH = MultiblockStructure.WIDTH;
    public static final int DEPTH = MultiblockStructure.DEPTH;
    public static final int HEIGHT = 2;
    public static final int PART_COUNT = WIDTH * DEPTH * HEIGHT;
    public static final MultiblockStructure SHAPE = new MultiblockStructure(
            JDTEBlocks.LIFE_SYNTHESIS_VAT, JDTEBlocks.LIFE_SYNTHESIS_PART, HEIGHT, 3, true);

    private LifeSynthesisStructure() {
    }

    public static Direction horizontalFacing(BlockState state) {
        return MultiblockStructure.horizontalFacing(state);
    }

    public static BlockPos position(BlockPos controller, Direction facing, int x, int depth, int y) {
        return MultiblockStructure.position(controller, facing, x, depth, y);
    }

    public static BlockPos controllerPosition(BlockPos partPos, BlockState state) {
        return SHAPE.controllerPosition(partPos, state);
    }

    public static boolean canPlace(Level level, BlockPos controller, Direction facing) {
        return SHAPE.canPlace(level, controller, facing);
    }

    public static boolean placeParts(Level level, BlockPos controller, Direction facing) {
        return SHAPE.placeParts(level, controller, facing);
    }

    public static void removeFromController(Level level, BlockPos controller, Direction facing) {
        SHAPE.removeFromController(level, controller, facing);
    }

    public static List<MultiblockStructure.BoundaryNeighbor> boundaryNeighbors(BlockPos controller, Direction facing) {
        return SHAPE.boundaryNeighbors(controller, facing);
    }

    /** Silently removes the third layer of pre-0.5.6 saves; false while it is not loaded. */
    public static boolean removeLegacyRoof(Level level, BlockPos controller, Direction facing) {
        return SHAPE.removeLegacyLayer(level, controller, facing);
    }
}
