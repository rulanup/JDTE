package com.jdte.common.blocks;

import com.jdte.common.blockentities.GlowGooBE;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.BlockHitResult;

public final class GlowGooBlock extends AmethystClusterBlock implements EntityBlock {
    public GlowGooBlock() {
        super(3, 2, Properties.of().strength(.6F).sound(SoundType.SLIME_BLOCK).noOcclusion());
        registerDefaultState(defaultBlockState().setValue(BlockStateProperties.LEVEL, 15));
    }

    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder);
        builder.add(BlockStateProperties.LEVEL);
    }

    public static boolean accepts(BlockState state) {
        return !state.isAir() && !(state.getBlock() instanceof net.minecraft.world.level.block.LiquidBlock) && !(state.getBlock() instanceof GlowGooBlock);
    }

    @Override protected boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
        var host = pos.relative(state.getValue(FACING).getOpposite());
        return !level.isAreaLoaded(host, 0) || accepts(level.getBlockState(host));
    }

    @Override public BlockEntity newBlockEntity(BlockPos pos, BlockState state) { return new GlowGooBE(pos, state); }

    @Override protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (level.getBlockEntity(pos) instanceof GlowGooBE goo) goo.spread(level);
    }

    @Override protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (player.isSpectator() || !player.mayBuild() || !level.mayInteract(player, pos)) return InteractionResult.PASS;
        if (level.isClientSide) com.jdte.client.screens.GlowGooScreen.open(pos, state.getValue(BlockStateProperties.LEVEL));
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override public void appendHoverText(ItemStack stack, Item.TooltipContext context, java.util.List<Component> lines, TooltipFlag flag) {
        lines.add(Component.translatable("jdte.glow.help"));
    }
}
