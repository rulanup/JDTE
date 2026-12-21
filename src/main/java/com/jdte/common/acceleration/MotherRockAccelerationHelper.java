package com.jdte.common.acceleration;

import com.jdte.common.blocks.BioMotherRockBlock;
import com.jdte.common.blocks.MineralMotherRockBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import org.jetbrains.annotations.Nullable;

public final class MotherRockAccelerationHelper {
    private MotherRockAccelerationHelper() {
    }

    // Mother rocks only store samples in their block entities. Mineral clusters share the
    // same entity type as mineral mother rocks, so check the actual block here.
    public static boolean growsByRandomTick(@Nullable BlockEntity entity) {
        if (entity == null || entity.isRemoved()) return false;
        var block = entity.getBlockState().getBlock();
        return block instanceof MineralMotherRockBlock || block instanceof BioMotherRockBlock;
    }
}
