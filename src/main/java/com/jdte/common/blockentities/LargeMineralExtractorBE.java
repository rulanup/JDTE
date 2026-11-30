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

    /**
     * The production state flips between RUNNING and short stalls (energy, output, settlement gaps),
     * so the running overlay stays on for a grace period after the last RUNNING state instead of
     * following every flip. Parts are only touched when the debounced flag changes.
     */
    private static final int RUNNING_GRACE_TICKS = 100;
    private static final int RUNNING_CHECK_INTERVAL = 10;
    private boolean runningNow;
    private long lastRunningTime = Long.MIN_VALUE / 2;
    /** Null until the first check, so a stale overlay left from before a reload is corrected. */
    private Boolean partsRunning;

    @Override
    protected void onStateChanged(State next) {
        runningNow = next == State.RUNNING;
        if (runningNow && level != null) lastRunningTime = level.getGameTime();
    }

    @Override
    public void tickServer() {
        super.tickServer();
        if (level == null || level.isClientSide()) return;
        long now = level.getGameTime();
        if (runningNow) lastRunningTime = now;
        if (now % RUNNING_CHECK_INTERVAL != 3) return;
        boolean on = now - lastRunningTime < RUNNING_GRACE_TICKS;
        if (partsRunning != null && partsRunning == on) return;
        partsRunning = on;
        updateRunningParts(on);
    }

    private void updateRunningParts(boolean on) {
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