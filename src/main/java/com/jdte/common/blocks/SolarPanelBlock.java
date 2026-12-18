package com.jdte.common.blocks;

import com.jdte.common.blockentities.SolarPanelBE;
import com.jdte.common.containers.SolarPanelContainer;
import com.jdte.common.solar.SolarPanelTier;
import com.jdte.setup.JDTEBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

import javax.annotation.Nullable;

public class SolarPanelBlock extends Block implements EntityBlock {
    public static final BooleanProperty ACTIVE = BooleanProperty.create("active");
    private static final VoxelShape PANEL_SHAPE = Block.box(0, 0, 0, 16, 4, 16);

    private final SolarPanelTier tier;

    public SolarPanelBlock(SolarPanelTier tier) {
        super(Properties.of().strength(2.0F, 3.0F).sound(SoundType.CHAIN).noOcclusion()
                .requiresCorrectToolForDrops()
                .isRedstoneConductor((state, level, pos) -> false));
        this.tier = tier;
        registerDefaultState(defaultBlockState().setValue(ACTIVE, false));
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos,
                                               Player player, BlockHitResult hitResult) {
        if (!level.isClientSide && level.getBlockEntity(pos) instanceof SolarPanelBE) {
            player.openMenu(new SimpleMenuProvider(
                    (id, inv, ignored) -> new SolarPanelContainer(id, inv, pos),
                    state.getBlock().getName()), pos);
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    public SolarPanelTier tier() {
        return tier;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(ACTIVE);
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new SolarPanelBE(JDTEBlockEntities.SOLAR_PANEL.get(), pos, state);
    }

    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state,
                                                                    BlockEntityType<T> type) {
        if (level.isClientSide() || type != JDTEBlockEntities.SOLAR_PANEL.get()) return null;
        return (tickLevel, tickPos, tickState, blockEntity) ->
                SolarPanelBE.tickServer(tickLevel, tickPos, tickState, (SolarPanelBE) blockEntity);
    }

    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean isMoving) {
        if (!state.is(newState.getBlock())) {
            level.removeBlockEntity(pos);
        }
        super.onRemove(state, level, pos, newState, isMoving);
    }

    @Override
    protected float getShadeBrightness(BlockState state, BlockGetter level, BlockPos pos) {
        return 1.0F;
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos,
                                  CollisionContext context) {
        return PANEL_SHAPE;
    }

    @Override
    protected VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos,
                                           CollisionContext context) {
        return PANEL_SHAPE;
    }
}
