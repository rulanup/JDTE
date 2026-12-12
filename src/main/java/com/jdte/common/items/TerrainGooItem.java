package com.jdte.common.items;

import com.jdte.common.blocks.TerrainGooBlock;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.BlockItemStateProperties;
import net.minecraft.world.item.context.UseOnContext;
import java.util.List;

public final class TerrainGooItem extends BlockItem {
    public TerrainGooItem(TerrainGooBlock block) { super(block, new Properties().stacksTo(1)); }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        var player = context.getPlayer();
        if (player == null || !player.isShiftKeyDown()) return super.useOn(context);
        var level = context.getLevel();
        if (!level.isClientSide) {
            var pos = context.getClickedPos();
            var habitat = TerrainGooBlock.Habitat.sample(level.getBiome(pos), pos);
            if (habitat == TerrainGooBlock.Habitat.BLANK) {
                player.displayClientMessage(Component.translatable("jdte.terrain_goo.unsuitable"), true);
            } else {
                context.getItemInHand().set(DataComponents.BLOCK_STATE,
                        BlockItemStateProperties.EMPTY.with(TerrainGooBlock.HABITAT, habitat));
                player.displayClientMessage(habitat.label(), true);
            }
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        var state = stack.getOrDefault(DataComponents.BLOCK_STATE, BlockItemStateProperties.EMPTY)
                .apply(getBlock().defaultBlockState());
        tooltip.add(state.getValue(TerrainGooBlock.HABITAT).label());
        tooltip.add(Component.translatable("jdte.terrain_goo.sample"));
    }
}
