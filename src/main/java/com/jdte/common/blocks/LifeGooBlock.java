package com.jdte.common.blocks;

import com.jdte.common.blockentities.LifeGooBE;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.neoforged.neoforge.fluids.FluidUtil;

public final class LifeGooBlock extends Block implements EntityBlock {
    public LifeGooBlock() { super(Properties.of().strength(1).sound(SoundType.SLIME_BLOCK)); }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) { return new LifeGooBE(pos, state); }

    @Override
    protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (level.getBlockEntity(pos) instanceof LifeGooBE goo) goo.infect(level);
    }

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos,
                                            Player player, InteractionHand hand, BlockHitResult hit) {
        if (level.getBlockEntity(pos) instanceof LifeGooBE goo && FluidUtil.getFluidHandler(stack).isPresent()) {
            if (!level.isClientSide) FluidUtil.interactWithFluidHandler(player, hand, goo.tank);
            return ItemInteractionResult.sidedSuccess(level.isClientSide);
        }
        return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
    }
}
