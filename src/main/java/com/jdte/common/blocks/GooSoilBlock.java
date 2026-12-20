package com.jdte.common.blocks;

import com.direwolf20.justdirethings.common.blocks.soil.GooSoilBase;
import com.jdte.common.manager.GooSoilManager;
import com.jdte.setup.JDTEAttachments;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.BlockHitResult;

/** Inherit JDT plant support and trample protection, but never run the drying tick. */
public final class GooSoilBlock extends GooSoilBase {
    public static final BooleanProperty AUTO_HARVEST = BooleanProperty.create("auto_harvest");
    private final int tier;

    public GooSoilBlock(int tier) {
        this.tier = Math.clamp(tier, 1, 4);
        registerDefaultState(defaultBlockState().setValue(MOISTURE, MAX_MOISTURE).setValue(AUTO_HARVEST, true));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder);
        builder.add(AUTO_HARVEST);
    }

    public int tint() {
        return switch (tier) {
            case 1 -> 0xffe2ffc4;
            case 2 -> 0xffffab91;
            case 3 -> 0xffbabaff;
            default -> 0xffd199ff;
        };
    }

    @Override
    public boolean isFertile(BlockState state, BlockGetter level, BlockPos pos) {
        return true;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!player.isShiftKeyDown() || !player.getMainHandItem().isEmpty() || !player.mayBuild()) return InteractionResult.PASS;
        if (level instanceof ServerLevel server) {
            var next = state.cycle(AUTO_HARVEST);
            boolean enabled = next.getValue(AUTO_HARVEST);
            level.setBlock(pos, next, UPDATE_CLIENTS);
            if (enabled) server.scheduleTick(pos, this, 1);
            player.displayClientMessage(Component.translatable(enabled ? "jdte.goo_soil.enabled" : "jdte.goo_soil.disabled"), true);
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    public void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (state.getValue(MOISTURE) != MAX_MOISTURE)
            level.setBlock(pos, state.setValue(MOISTURE, MAX_MOISTURE), UPDATE_CLIENTS);
        GooSoilCropHelper.process(level, pos, 1 << tier, state.getValue(AUTO_HARVEST), random);
    }

    @Override
    protected void onPlace(BlockState state, Level level, BlockPos pos, BlockState old, boolean moved) {
        super.onPlace(state, level, pos, old, moved);
        if (!(old.getBlock() instanceof GooSoilBlock) && level instanceof ServerLevel server
                && server.hasData(JDTEAttachments.SOIL_FIELDS)) GooSoilManager.get(server).soilChanged(pos);
    }

    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState next, boolean moved) {
        if (!(next.getBlock() instanceof GooSoilBlock) && level instanceof ServerLevel server
                && server.hasData(JDTEAttachments.SOIL_FIELDS)) GooSoilManager.get(server).soilChanged(pos);
        super.onRemove(state, level, pos, next, moved);
    }

    @Override
    protected BlockState updateShape(BlockState state, Direction face, BlockState neighbor, LevelAccessor level,
                                     BlockPos pos, BlockPos neighborPos) {
        if (level instanceof ServerLevel server && (face != Direction.UP || neighbor.hasBlockEntity() || neighbor.isAir())
                && server.hasData(JDTEAttachments.SOIL_FIELDS)) {
            GooSoilManager.get(server).neighborChanged(server, pos, neighborPos, face, neighbor);
        }
        // Harvest external growth after the neighbor update completes. Never mutate a crop inside updateShape.
        if (face == Direction.UP && state.getValue(AUTO_HARVEST) && level instanceof ServerLevel server
                && GooSoilCropHelper.ready(neighbor)) server.scheduleTick(pos, this, 1);
        return super.updateShape(state, face, neighbor, level, pos, neighborPos);
    }

    @Override
    public void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        super.tick(state, level, pos, random);
        if (!level.getBlockState(pos).is(this)) return;
        boolean resume = level.hasData(JDTEAttachments.SOIL_FIELDS) && GooSoilManager.get(level).takeGrowth(pos);
        if (state.getValue(AUTO_HARVEST))
            GooSoilCropHelper.process(level, pos, resume ? 1 << tier : 0, true, random);
    }
}
