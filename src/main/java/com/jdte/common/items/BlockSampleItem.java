package com.jdte.common.items;

import com.jdte.common.blockentities.SampledStairsBE;
import com.jdte.common.blocks.CamouflageData;
import com.jdte.setup.JDTEDataComponents;
import java.util.List;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.block.Block;

public final class BlockSampleItem extends Item {
    public BlockSampleItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResult onItemUseFirst(ItemStack stack, UseOnContext context) {
        return context.getPlayer() != null && context.getPlayer().isShiftKeyDown() ? useOn(context) : InteractionResult.PASS;
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        var level = context.getLevel();
        var pos = context.getClickedPos();
        var state = level.getBlockState(pos);
        if (state.isAir()) {
            return InteractionResult.PASS;
        }
        if (!level.isClientSide) {
            var sample = level.getBlockEntity(pos) instanceof SampledStairsBE stairs && stairs.sample() != null
                    ? stairs.sample() : BuiltInRegistries.BLOCK.getKey(state.getBlock());
            var coating = CamouflageData.at(level.getChunkAt(pos), pos);
            if (coating != null) sample = coating;
            context.getItemInHand().set(JDTEDataComponents.BUILDING_SAMPLE.get(), sample);
            if (context.getPlayer() != null) {
                context.getPlayer().displayClientMessage(describe(sample), true);
            }
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        var sample = stack.get(JDTEDataComponents.BUILDING_SAMPLE.get());
        tooltip.add(sample == null ? Component.translatable("jdte.tooltip.block_sampler.empty") : describe(sample));
    }

    public static Component describe(ResourceLocation sample) {
        var name = BuiltInRegistries.BLOCK.getOptional(sample).map(Block::getName)
                .orElseGet(() -> Component.literal(sample.toString()));
        return Component.translatable("jdte.tooltip.block_sampler.sample", name);
    }
}
