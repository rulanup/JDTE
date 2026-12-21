package com.jdte.common.blocks;

import com.direwolf20.justdirethings.common.blocks.gooblocks.GooBlock_Base;
import com.direwolf20.justdirethings.datagen.JustDireItemTags;
import com.jdte.common.blockentities.CatalysisGooBE;
import com.jdte.setup.JDTEBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

import java.util.List;

public class CatalysisGooBlock extends GooBlock_Base {
    private static final List<TagKey<Item>> FOOD_TAGS = List.of(
            JustDireItemTags.GOO_REVIVE_TIER_1, JustDireItemTags.GOO_REVIVE_TIER_2,
            JustDireItemTags.GOO_REVIVE_TIER_3, JustDireItemTags.GOO_REVIVE_TIER_4);
    private final int tier;

    public CatalysisGooBlock(int tier) {
        this.tier = tier;
    }

    public int tier() {
        return tier;
    }

    @Override
    public boolean validRevivalItem(ItemStack stack) {
        return stack.is(FOOD_TAGS.get(tier - 1));
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new CatalysisGooBE(pos, state);
    }

    @Override
    @Nullable
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        if (level.isClientSide || type != catalysisBlockEntityType()) {
            return null;
        }
        return (world, pos, blockState, blockEntity) -> ((CatalysisGooBE) blockEntity).tick((ServerLevel) world);
    }

    protected BlockEntityType<? extends CatalysisGooBE> catalysisBlockEntityType() {
        return JDTEBlockEntities.MINERAL_GOO.get();
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("jdte.tooltip." + BuiltInRegistries.BLOCK.getKey(this).getPath()));
    }
}
