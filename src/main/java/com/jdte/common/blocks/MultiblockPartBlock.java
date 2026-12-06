package com.jdte.common.blocks;

import com.direwolf20.justdirethings.common.blocks.baseblocks.BaseMachineBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.PushReaction;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;

import javax.annotation.Nullable;
import java.util.Locale;

/**
 * A placeholder cell of a multiblock machine. It never acts on its own: use,
 * fluid containers, breaking and pick-block all go to the controller, so every
 * cell behaves like the machine itself.
 */
public abstract class MultiblockPartBlock extends Block {
    public static final DirectionProperty FACING = BlockStateProperties.HORIZONTAL_FACING;
    public static final EnumProperty<HorizontalPart> X = EnumProperty.create("x_part", HorizontalPart.class);
    public static final EnumProperty<DepthPart> DEPTH = EnumProperty.create("depth_part", DepthPart.class);

    protected MultiblockPartBlock(Properties properties) {
        super(properties.noOcclusion().pushReaction(PushReaction.BLOCK)
                .isRedstoneConductor((state, level, pos) -> false));
    }

    public abstract MultiblockStructure structure();

    /** Height of this cell above the controller. */
    public abstract int layer(BlockState state);

    public abstract BlockState withLayer(BlockState state, int layer);

    public BlockPos getControllerPos(BlockPos pos, BlockState state) {
        return structure().controllerPosition(pos, state);
    }

    @Nullable
    public BlockEntity getControllerEntity(Level level, BlockPos pos, BlockState state) {
        BlockPos controller = structure().validController(level, pos, state);
        return controller == null ? null : level.getBlockEntity(controller);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos,
                                               Player player, BlockHitResult hit) {
        BlockPos controller = structure().validController(level, pos, state);
        if (controller == null || !(level.getBlockState(controller).getBlock() instanceof BaseMachineBlock machine)) {
            return InteractionResult.FAIL;
        }
        if (!level.isClientSide()) machine.openMenu(player, controller);
        return InteractionResult.SUCCESS;
    }

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos,
                                              Player player, InteractionHand hand, BlockHitResult hit) {
        BlockPos controller = structure().validController(level, pos, state);
        if (controller == null) return ItemInteractionResult.FAIL;
        return FluidContainerTransfer.useItemOn(stack, level, pos, controller, player, hand, hit);
    }

    @Override
    public boolean onDestroyedByPlayer(BlockState state, Level level, BlockPos pos, Player player,
                                       boolean willHarvest, FluidState fluid) {
        if (!level.isClientSide() && structure().breakFromPart(level, pos, state, player)) return true;
        return super.onDestroyedByPlayer(state, level, pos, player, willHarvest, fluid);
    }

    @Override
    public ItemStack getCloneItemStack(BlockState state, HitResult target, LevelReader level,
                                       BlockPos pos, Player player) {
        return new ItemStack(structure().controllerBlock());
    }

    @Override
    protected void onPlace(BlockState state, Level level, BlockPos pos, BlockState oldState, boolean movedByPiston) {
        super.onPlace(state, level, pos, oldState, movedByPiston);
        if (!level.isClientSide() && !oldState.is(this)) level.scheduleTick(pos, this, 2);
    }

    @Override
    protected void neighborChanged(BlockState state, Level level, BlockPos pos, Block neighborBlock,
                                   BlockPos neighborPos, boolean movedByPiston) {
        super.neighborChanged(state, level, pos, neighborBlock, neighborPos, movedByPiston);
        if (!level.isClientSide()) level.scheduleTick(pos, this, 2);
    }

    @Override
    protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        structure().removeIfOrphaned(level, pos, state);
    }

    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean isMoving) {
        if (!isMoving && !state.is(newState.getBlock())) structure().removeFromPart(level, pos, state);
        super.onRemove(state, level, pos, newState, isMoving);
    }

    public enum HorizontalPart implements StringRepresentable {
        LEFT(-1), CENTER(0), RIGHT(1);
        private final int offset;
        HorizontalPart(int offset) { this.offset = offset; }
        public int offset() { return offset; }
        public static HorizontalPart fromOffset(int offset) { return values()[offset + 1]; }
        @Override public String getSerializedName() { return name().toLowerCase(Locale.ROOT); }
    }

    public enum DepthPart implements StringRepresentable {
        FRONT(0), MIDDLE(1), BACK(2);
        private final int offset;
        DepthPart(int offset) { this.offset = offset; }
        public int offset() { return offset; }
        public static DepthPart fromOffset(int offset) { return values()[offset]; }
        @Override public String getSerializedName() { return name().toLowerCase(Locale.ROOT); }
    }
}
