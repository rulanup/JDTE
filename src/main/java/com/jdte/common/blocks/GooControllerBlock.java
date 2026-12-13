package com.jdte.common.blocks;

import com.jdte.common.blockentities.GooControllerBE;
import com.jdte.common.manager.GooLinkManager;
import com.jdte.setup.JDTEBlockEntities;
import com.jdte.common.containers.GooControllerContainer;
import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

public final class GooControllerBlock extends Block implements EntityBlock {
    public GooControllerBlock() {
        super(Properties.of().strength(3, 6).requiresCorrectToolForDrops().sound(SoundType.METAL));
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) { return new GooControllerBE(pos, state); }

    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return !level.isClientSide && type == JDTEBlockEntities.GOO_CONTROLLER.get()
                ? (world, pos, block, be) -> ((GooControllerBE) be).tick((ServerLevel) world) : null;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!level.isClientSide && level.mayInteract(player, pos) && level.getBlockEntity(pos) instanceof GooControllerBE core) {
            player.openMenu(new SimpleMenuProvider((id, inventory, viewer) ->
                    new GooControllerContainer(id, inventory, core), getName()), buf -> buf.writeBlockPos(pos));
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    protected void onPlace(BlockState state, Level level, BlockPos pos, BlockState old, boolean moving) {
        super.onPlace(state, level, pos, old, moving);
        if (level instanceof ServerLevel server) GooLinkManager.invalidate(server, pos);
    }

    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState next, boolean moving) {
        super.onRemove(state, level, pos, next, moving);
        if (level instanceof ServerLevel server) GooLinkManager.invalidate(server, pos);
    }
}
