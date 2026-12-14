package com.jdte.common.blocks;

import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.CropBlock;
import net.neoforged.neoforge.common.util.TriState;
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
        registerDefaultState(defaultBlockState().setValue(MOISTURE, MAX_MOISTURE));
    }

    public int tint() {
        return switch (tier) {
            case 1 -> 0xffe2ffc4;
            case 2 -> 0xffffab91;
            case 3 -> 0xffbabaff;
            default -> 0xffd199ff;
        };
    }

    private static boolean isCrop(BlockState plant) {
        return plant.getBlock() instanceof CropBlock || plant.is(BlockTags.CROPS);
    }

    @Override
    public TriState canSustainPlant(BlockState state, BlockGetter level, BlockPos pos, Direction face, BlockState plant) {
        return face == Direction.UP && plant.getBlock() instanceof CropBlock ? TriState.TRUE : TriState.DEFAULT;
    }

    @Override
    public boolean isFertile(BlockState state, BlockGetter level, BlockPos pos) {
        return true;
    }

    @Override
    protected void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        BlockPos cropPos = pos.above();
        BlockState crop = level.getBlockState(cropPos);
        if (!crop.isRandomlyTicking() || !isCrop(crop)) return;
        var original = crop.getBlock();
        for (int i = 0; i < tier; i++) {
            crop.randomTick(level, cropPos, random);
            crop = level.getBlockState(cropPos);
            if (!crop.is(original) || !crop.isRandomlyTicking() || !level.getBlockState(pos).is(this)) break;
        }
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("jdte.goo_soil.tooltip", tier));
    }
}
