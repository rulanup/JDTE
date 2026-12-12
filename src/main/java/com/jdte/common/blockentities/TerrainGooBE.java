package com.jdte.common.blockentities;

import com.jdte.common.manager.TerrainGooManager;
import com.jdte.setup.JDTEBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

public final class TerrainGooBE extends BlockEntity {
    public TerrainGooBE(BlockPos pos, BlockState state) { super(JDTEBlockEntities.TERRAIN_GOO.get(), pos, state); }

    @Override
    public void onLoad() {
        super.onLoad();
        if (level instanceof ServerLevel server) {
            TerrainGooManager.register(server, this);
            server.scheduleTick(worldPosition, getBlockState().getBlock(), 20);
        }
    }

    @Override
    public void setRemoved() {
        if (level instanceof ServerLevel server) TerrainGooManager.remove(server, this);
        super.setRemoved();
    }

    @Override
    public void onChunkUnloaded() {
        if (level instanceof ServerLevel server) TerrainGooManager.remove(server, this);
        super.onChunkUnloaded();
    }
}
