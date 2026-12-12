package com.jdte.common.blocks;

import com.direwolf20.justdirethings.common.blocks.baseblocks.BaseMachineBlock;
import com.jdte.common.blockentities.AdvancedItemReceiverBE;
import com.jdte.common.containers.AdvancedItemReceiverContainer;
import net.minecraft.core.BlockPos;
import com.jdte.common.containers.PagedMachineContainer;
import net.minecraft.network.chat.Component;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

import javax.annotation.Nullable;

public class AdvancedItemReceiverBlock extends BaseMachineBlock {
    public AdvancedItemReceiverBlock() {
        super(Properties.of()
                .sound(SoundType.METAL)
                .strength(2.5f)
                .isRedstoneConductor(BaseMachineBlock::never)
        );
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new AdvancedItemReceiverBE(pos, state);
    }

    @Override
    public void openMenu(Player player, BlockPos blockPos) {
        player.openMenu(new SimpleMenuProvider(
                (windowId, playerInventory, playerEntity) -> new AdvancedItemReceiverContainer(windowId, playerInventory, blockPos), Component.translatable("block.jdte.advanced_item_receiver")), buf -> PagedMachineContainer.writeOpeningData(buf, player, blockPos));
    }

    @Override
    public boolean isValidBE(BlockEntity blockEntity) {
        return blockEntity instanceof AdvancedItemReceiverBE;
    }
}
