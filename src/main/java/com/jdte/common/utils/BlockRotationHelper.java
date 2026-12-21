package com.jdte.common.utils;

import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;

public final class BlockRotationHelper {
    private BlockRotationHelper() {}

    /** Templates and packed machines have no level or destination position yet. */
    @SuppressWarnings("deprecation")
    public static BlockState rotateDetached(BlockState state, Rotation rotation) {
        return state.rotate(rotation);
    }
}
