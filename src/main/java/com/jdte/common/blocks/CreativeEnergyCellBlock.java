package com.jdte.common.blocks;

import com.direwolf20.justdirethings.common.blocks.baseblocks.BaseMachineBlock;
import com.jdte.common.blockentities.CreativeEnergyCellBE;
import com.jdte.common.containers.CreativeEnergyCellContainer;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

import javax.annotation.Nullable;

public class CreativeEnergyCellBlock extends BaseMachineBlock {
    public CreativeEnergyCellBlock() {
        super(Properties.of()
                .sound(SoundType.METAL)
                .strength(2.5f, 3_600_000.0f)
                .isRedstoneConductor(BaseMachineBlock::never)
        );
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new CreativeEnergyCellBE(pos, state);
    }

    @Override
    public void openMenu(Player player, BlockPos blockPos) {
        player.openMenu(new SimpleMenuProvider(
                (windowId, playerInventory, playerEntity) ->
                        new CreativeEnergyCellContainer(windowId, playerInventory, blockPos),
                Component.translatable("block.jdte.creative_energy_cell")), buf -> buf.writeBlockPos(blockPos));
    }

    @Override
    public boolean isValidBE(BlockEntity blockEntity) {
        return blockEntity instanceof CreativeEnergyCellBE;
    }
}
