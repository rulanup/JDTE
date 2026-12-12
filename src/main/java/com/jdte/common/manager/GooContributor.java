package com.jdte.common.manager;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.state.BlockState;

public interface GooContributor {
    boolean isActive();
    boolean hasHost(ServerLevel level, BlockPos pos);
    BlockState getBlockState();
}
