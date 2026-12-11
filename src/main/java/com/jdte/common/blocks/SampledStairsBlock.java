package com.jdte.common.blocks;

import com.jdte.common.blockentities.SampledStairsBE;
import com.jdte.common.items.BlockSampleItem;
import com.jdte.setup.JDTEDataComponents;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

import java.util.List;

public final class SampledStairsBlock extends StairBlock implements EntityBlock {
    public SampledStairsBlock() {
        super(Blocks.STONE.defaultBlockState(), Properties.ofFullCopy(Blocks.STONE_STAIRS));
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new SampledStairsBE(pos, state);
    }

    @Override
    public void setPlacedBy(Level level, BlockPos pos, BlockState state, @Nullable LivingEntity placer, ItemStack stack) {
        super.setPlacedBy(level, pos, state, placer, stack);
        if (!level.isClientSide && level.getBlockEntity(pos) instanceof SampledStairsBE stairs) {
            stairs.syncSample();
        }
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        var sample = stack.get(JDTEDataComponents.BUILDING_SAMPLE.get());
        if (sample != null) {
            tooltip.add(BlockSampleItem.describe(sample));
        }
    }
}
