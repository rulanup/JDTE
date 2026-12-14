package com.jdte.common.blocks;

import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.block.FarmBlock;
import net.minecraft.world.level.block.state.BlockState;

/** Tiered farmland that gives the crop above additional vanilla growth ticks. */
public final class GooSoilBlock extends FarmBlock {
    private final int tier;

    public GooSoilBlock(int tier, Properties properties) {
        super(properties.randomTicks());
        this.tier = Math.clamp(tier, 1, 4);
    }

    @Override
    protected void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        super.randomTick(state, level, pos, random);
        BlockPos cropPos = pos.above();
        BlockState crop = level.getBlockState(cropPos);
        if (crop.isRandomlyTicking()) {
            for (int i = 0; i < tier; i++) crop.randomTick(level, cropPos, random);
        }
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("jdte.goo_soil.tooltip", tier + 1));
    }
}
