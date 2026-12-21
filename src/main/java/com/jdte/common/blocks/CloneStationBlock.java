package com.jdte.common.blocks;

import com.jdte.common.blockentities.CloneStationBE;
import com.jdte.common.items.ConsciousnessCoreItem;
import com.jdte.setup.JDTEItems;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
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

public final class CloneStationBlock extends Block implements EntityBlock {
    public CloneStationBlock() {
        super(Properties.of().strength(3).sound(SoundType.METAL));
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) { return new CloneStationBE(pos, state); }

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos,
                                              Player player, InteractionHand hand, BlockHitResult hit) {
        if (!(level.getBlockEntity(pos) instanceof CloneStationBE station)) return ItemInteractionResult.FAIL;
        if (stack.getItem() instanceof ConsciousnessCoreItem || stack.is(JDTEItems.PLAYER_CLONE_MODULE.get())) {
            if (player instanceof ServerPlayer owner && !owner.isFakePlayer() && level.mayInteract(owner, pos)) {
                owner.displayClientMessage(station.interact(owner, stack), true);
            }
        } else if (FluidUtil.getFluidHandler(stack).isPresent()) {
            if (!level.isClientSide) FluidUtil.interactWithFluidHandler(player, hand, station.tank);
        } else {
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        }
        return ItemInteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!level.isClientSide && level.getBlockEntity(pos) instanceof CloneStationBE station) {
            player.displayClientMessage(Component.translatable("jdte.clone.resources", station.tank.getFluidAmount(),
                    station.energy.getEnergyStored()), true);
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }
}
