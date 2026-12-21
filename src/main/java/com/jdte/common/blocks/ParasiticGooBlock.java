package com.jdte.common.blocks;

import com.jdte.common.blockentities.ParasiticGooBE;
import com.jdte.common.manager.ExtendedTimeAccelerationManager;
import com.jdte.common.region.GooBoundaryHelper;
import com.jdte.setup.JDTEBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.AmethystClusterBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.BlockHitResult;
import org.jetbrains.annotations.Nullable;

public final class ParasiticGooBlock extends AmethystClusterBlock implements EntityBlock {
    public static final BooleanProperty ENABLED = BlockStateProperties.ENABLED;
    public static final BooleanProperty POWERED = BlockStateProperties.POWERED;

    public ParasiticGooBlock() {
        super(3, 2, Properties.of().strength(0.6F).sound(SoundType.SLIME_BLOCK).noOcclusion());
        registerDefaultState(defaultBlockState().setValue(ENABLED, true).setValue(POWERED, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder);
        builder.add(ENABLED, POWERED);
    }

    @Override
    protected boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
        var host = pos.relative(state.getValue(FACING).getOpposite());
        return !level.isAreaLoaded(host, 0) || level.getBlockState(host).hasBlockEntity();
    }

    @Override
    @Nullable
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        var state = super.getStateForPlacement(context);
        var host = context.getClickedPos().relative(context.getClickedFace().getOpposite());
        if (context.getLevel() instanceof ServerLevel server && !ExtendedTimeAccelerationManager.canHostGoo(server, host)) {
            return null;
        }
        return state == null ? null : state.setValue(POWERED, context.getLevel().hasNeighborSignal(context.getClickedPos()));
    }

    @Override
    protected void neighborChanged(BlockState state, Level level, BlockPos pos, Block block, BlockPos fromPos, boolean moving) {
        super.neighborChanged(state, level, pos, block, fromPos, moving);
        if (level.isClientSide) return;
        boolean powered = level.hasNeighborSignal(pos);
        if (state.getValue(POWERED) != powered) {
            level.setBlock(pos, state.setValue(POWERED, powered), Block.UPDATE_CLIENTS);
        }
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (player instanceof ServerPlayer viewer && level.getBlockEntity(pos) instanceof ParasiticGooBE goo) {
            if (player.isShiftKeyDown()) {
                level.setBlockAndUpdate(pos, state.cycle(ENABLED));
            }
            GooBoundaryHelper.show(viewer, goo.hostPos(), ParasiticGooBE.RADIUS, ParasiticGooBE.RADIUS);
            player.displayClientMessage(Component.translatable(goo.isActive() ? "jdte.parasitic_goo.active" : "jdte.parasitic_goo.paused",
                    goo.targetCount(), ParasiticGooBE.RADIUS), true);
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) { return new ParasiticGooBE(pos, state); }

    @Override
    @Nullable
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return !level.isClientSide && type == JDTEBlockEntities.PARASITIC_GOO.get()
                ? (world, pos, block, be) -> ((ParasiticGooBE) be).tick((ServerLevel) world) : null;
    }
}
