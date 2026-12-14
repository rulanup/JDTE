package com.jdte.common.blocks;

import com.jdte.common.blockentities.CatalysisGooBE;
import com.jdte.common.blockentities.PatternGooBE;
import com.jdte.common.items.BlockSampleItem;
import com.jdte.setup.JDTEBlockEntities;
import com.jdte.setup.JDTEBlocks;
import com.jdte.setup.JDTEDataComponents;
import com.jdte.setup.JDTEItems;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import org.jetbrains.annotations.Nullable;

import java.util.List;

public final class PatternGooBlock extends CatalysisGooBlock {
    public PatternGooBlock() {
        super(2);
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new PatternGooBE(pos, state);
    }

    @Override
    protected BlockEntityType<? extends CatalysisGooBE> catalysisBlockEntityType() {
        return JDTEBlockEntities.PATTERN_GOO.get();
    }

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos,
                                              Player player, InteractionHand hand, BlockHitResult hit) {
        var sample = stack.get(JDTEDataComponents.BUILDING_SAMPLE.get());
        if (this == JDTEBlocks.PATTERN_GOO.get() && stack.is(JDTEItems.BLOCK_SAMPLER.get()) && sample != null
                && level.getBlockEntity(pos) instanceof PatternGooBE goo) {
            if (!level.isClientSide) {
                goo.setSample(sample);
                player.displayClientMessage(BlockSampleItem.describe(sample), true);
            }
            return ItemInteractionResult.sidedSuccess(level.isClientSide);
        }
        return super.useItemOn(stack, state, level, pos, player, hand, hit);
    }

    @Override
    public void setPlacedBy(Level level, BlockPos pos, BlockState state, @Nullable LivingEntity placer, ItemStack stack) {
        super.setPlacedBy(level, pos, state, placer, stack);
        if (!level.isClientSide && level.getBlockEntity(pos) instanceof PatternGooBE goo && goo.sample() != null) {
            goo.markDirtyClient();
        }
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        super.appendHoverText(stack, context, tooltip, flag);
        var sample = stack.get(JDTEDataComponents.BUILDING_SAMPLE.get());
        if (sample != null) {
            tooltip.add(BlockSampleItem.describe(sample));
        }
    }
}
