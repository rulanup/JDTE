package com.jdte.common.blocks;

import com.jdte.common.manager.WarmLightData;
import com.jdte.common.manager.WarmLightSettings;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.BlockHitResult;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.BlockItemStateProperties;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.WallTorchBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;

public final class WarmLightTorchBlock extends Block {
    public static final DirectionProperty FACING = DirectionProperty.create("facing", direction -> direction != Direction.DOWN);
    public static final IntegerProperty RANGE = IntegerProperty.create("range", 1, 4);
    public static final IntegerProperty BRIGHTNESS = IntegerProperty.create("brightness", 0, 15);
    public static final BooleanProperty FALLOFF = BooleanProperty.create("falloff");
    private static final int DEFAULT_RANGE = 3;

    public WarmLightTorchBlock() {
        super(Properties.ofFullCopy(Blocks.TORCH).lightLevel(state -> state.getValue(BlockStateProperties.POWERED) ? 0 : state.getValue(BRIGHTNESS)));
        registerDefaultState(defaultBlockState().setValue(FACING, Direction.UP).setValue(RANGE, DEFAULT_RANGE)
                .setValue(BRIGHTNESS, 14).setValue(FALLOFF, false)
                .setValue(BlockStateProperties.POWERED, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, RANGE, BRIGHTNESS, FALLOFF, BlockStateProperties.POWERED);
    }

    public static int range(ItemStack stack) {
        Integer range = stack.getOrDefault(DataComponents.BLOCK_STATE, BlockItemStateProperties.EMPTY).get(RANGE);
        return range == null ? DEFAULT_RANGE : range;
    }

    public static Component description(int range) {
        int radius = 16 << range;
        return Component.translatable("jdte.warm_light.range", radius, radius / 2);
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, List<Component> lines, TooltipFlag flag) {
        lines.add(description(range(stack)));
        var options = settings(stack.getOrDefault(DataComponents.BLOCK_STATE, BlockItemStateProperties.EMPTY).apply(defaultBlockState()));
        lines.add(Component.translatable("jdte.warm_light.summary", options.brightness(),
                Component.translatable(options.falloff() ? "jdte.warm_light.fade" : "jdte.warm_light.uniform")));
        if (com.jdte.common.items.ItemTooltipHelper.details(stack, lines))
            lines.add(Component.translatable("jdte.warm_light.controls"));
    }

    public static WarmLightSettings settings(BlockState state) {
        return new WarmLightSettings(state.getValue(RANGE), state.getValue(BRIGHTNESS), state.getValue(FALLOFF));
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (player.isSpectator() || !player.mayBuild() || !level.mayInteract(player, pos)) return InteractionResult.PASS;
        if (level.isClientSide) com.jdte.client.WarmLightClient.open(pos, state);
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    private static BlockState torch(BlockState state) {
        var facing = state.getValue(FACING);
        return facing == Direction.UP ? Blocks.TORCH.defaultBlockState()
                : Blocks.WALL_TORCH.defaultBlockState().setValue(WallTorchBlock.FACING, facing);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return torch(state).getShape(level, pos, context);
    }

    @Override
    protected boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
        return torch(state).canSurvive(level, pos);
    }

    @Override
    public @Nullable BlockState getStateForPlacement(BlockPlaceContext context) {
        var level = context.getLevel();
        var pos = context.getClickedPos();
        var state = defaultBlockState().setValue(RANGE, range(context.getItemInHand()))
                .setValue(BlockStateProperties.POWERED, level.hasNeighborSignal(pos));
        for (var support : context.getNearestLookingDirections()) {
            if (support == Direction.UP) continue;
            var candidate = state.setValue(FACING, support.getOpposite());
            if (candidate.canSurvive(level, pos)) return candidate;
        }
        return null;
    }

    @Override
    protected BlockState updateShape(BlockState state, Direction side, BlockState neighbor, LevelAccessor level, BlockPos pos, BlockPos from) {
        if (side == state.getValue(FACING).getOpposite() && !state.canSurvive(level, pos)) return Blocks.AIR.defaultBlockState();
        return state;
    }

    @Override
    protected void onPlace(BlockState state, Level level, BlockPos pos, BlockState old, boolean moved) {
        if (level instanceof ServerLevel server) {
            var settings = settings(state);
            WarmLightData.update(server, pos, state.getValue(BlockStateProperties.POWERED) || settings.brightness() == 0
                    ? WarmLightSettings.OFF : settings);
        }
    }

    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState replacement, boolean moved) {
        if (!replacement.is(this) && level instanceof ServerLevel server) WarmLightData.update(server, pos, WarmLightSettings.OFF);
        super.onRemove(state, level, pos, replacement, moved);
    }

    @Override
    protected void neighborChanged(BlockState state, Level level, BlockPos pos, Block block, BlockPos from, boolean moving) {
        if (!level.isClientSide && state.getValue(BlockStateProperties.POWERED) != level.hasNeighborSignal(pos)) {
            level.setBlockAndUpdate(pos, state.cycle(BlockStateProperties.POWERED));
        }
    }

    @Override
    protected BlockState rotate(BlockState state, Rotation rotation) {
        return state.setValue(FACING, rotation.rotate(state.getValue(FACING)));
    }

    @Override
    protected BlockState mirror(BlockState state, Mirror mirror) {
        return state.setValue(FACING, mirror.mirror(state.getValue(FACING)));
    }

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        if (state.getValue(BlockStateProperties.POWERED)) return;
        var torch = torch(state);
        torch.getBlock().animateTick(torch, level, pos, random);
    }
}
