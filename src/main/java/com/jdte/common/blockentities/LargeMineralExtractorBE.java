package com.jdte.common.blockentities;

import com.jdte.common.blocks.LargeMineralExtractorPartBlock;
import com.jdte.common.blocks.LargeMineralExtractorStructure;
import com.jdte.setup.JDTEBlocks;
import net.minecraft.world.level.block.Block;
import com.jdte.setup.JDTEBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.state.BlockState;

import java.util.List;

public final class LargeMineralExtractorBE extends MineralExtractorBE {
    public static final int SURVEY_SLOTS = 4;
    public static final int BASE_SPEED_MULTIPLIER = 4;

    private Direction cachedBoundaryFacing;
    private List<com.jdte.common.blocks.MultiblockStructure.BoundaryNeighbor> cachedBoundaryNeighbors = List.of();

    public LargeMineralExtractorBE(BlockPos pos, BlockState state) {
        super(JDTEBlockEntities.LARGE_MINERAL_EXTRACTOR.get(), pos, state);
    }

    public List<com.jdte.common.blocks.MultiblockStructure.BoundaryNeighbor> getBoundaryNeighbors() {
        Direction facing = LargeMineralExtractorStructure.horizontalFacing(getBlockState());
        if (cachedBoundaryFacing != facing) {
            cachedBoundaryFacing = facing;
            cachedBoundaryNeighbors = LargeMineralExtractorStructure.boundaryNeighbors(worldPosition, facing);
        }
        return cachedBoundaryNeighbors;
    }

    /** Flips the running overlay on the parts; only when the running flag actually changes. */
    @Override
    protected void onStateChanged(State next) {
        if (level == null || level.isClientSide()) return;
        boolean on = next == State.RUNNING;
        Direction facing = LargeMineralExtractorStructure.horizontalFacing(getBlockState());
        for (int y = 0; y < LargeMineralExtractorStructure.HEIGHT; y++) {
            for (int depth = 0; depth < LargeMineralExtractorStructure.DEPTH; depth++) {
                for (int x = -1; x <= 1; x++) {
                    if (x == 0 && depth == 0 && y == 0) continue;
                    BlockPos pos = LargeMineralExtractorStructure.position(worldPosition, facing, x, depth, y);
                    if (!level.isLoaded(pos)) continue;
                    BlockState part = level.getBlockState(pos);
                    if (!part.is(JDTEBlocks.LARGE_MINERAL_EXTRACTOR_PART.get())
                            || part.getValue(LargeMineralExtractorPartBlock.RUNNING) == on) continue;
                    level.setBlock(pos, part.setValue(LargeMineralExtractorPartBlock.RUNNING, on), Block.UPDATE_CLIENTS);
                }
            }
        }
    }

    @Override public int surveySlotCount() { return SURVEY_SLOTS; }
    @Override protected long baseWorkPerTick() { return BASE_SPEED_MULTIPLIER; }
}