package com.jdte.common.items;

import com.jdte.common.blockentities.TerrainGooBE;
import com.jdte.common.blocks.TerrainGooBlock;
import com.jdte.setup.JDTEDataComponents;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.BlockItemStateProperties;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.levelgen.Heightmap;

public final class TerrainGooItem extends BlockItem {
    public TerrainGooItem(TerrainGooBlock block) { super(block, new Properties().stacksTo(1)); }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        var player = context.getPlayer();
        if (player == null || !player.isShiftKeyDown()) return super.useOn(context);
        var level = context.getLevel();
        if (!level.isClientSide) {
            var pos = context.getClickedPos();
            var biome = level.getBiome(pos);
            var key = biome.unwrapKey().orElse(null);
            if (key == null) return InteractionResult.FAIL;
            var stack = context.getItemInHand();
            stack.set(JDTEDataComponents.BIOME_SAMPLE.get(), key.location());
            var palette = new ArrayList<ResourceLocation>(12);
            var clicked = level.getBlockState(pos);
            if (TerrainGooBE.natural(clicked)) palette.add(BuiltInRegistries.BLOCK.getKey(clicked.getBlock()));
            for (int dx = -2; dx <= 2; dx += 2) {
                for (int dz = -2; dz <= 2; dz += 2) {
                    var column = pos.offset(dx, 0, dz);
                    if (!level.hasChunkAt(column)) continue;
                    var top = level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, column).below();
                    if (pos.getY() < top.getY() - 8) top = column;
                    else if (!level.getFluidState(top).isEmpty()) top = level.getHeightmapPos(Heightmap.Types.OCEAN_FLOOR, column).below();
                    for (int depth = 0; depth <= 8 && palette.size() < 12; depth++) {
                        var candidate = top.below(depth);
                        var state = level.getBlockState(candidate);
                        if (!TerrainGooBE.natural(state)) {
                            if (state.isAir() || state.canBeReplaced() || state.is(BlockTags.LOGS)) continue;
                            break;
                        }
                        if (!level.getBiome(candidate).is(key)) break;
                        var id = BuiltInRegistries.BLOCK.getKey(state.getBlock());
                        if (!palette.contains(id)) palette.add(id);
                        break;
                    }
                }
            }
            stack.set(JDTEDataComponents.SURFACE_PALETTE.get(), List.copyOf(palette));
            stack.set(DataComponents.BLOCK_STATE, BlockItemStateProperties.EMPTY.with(TerrainGooBlock.HABITAT,
                    TerrainGooBlock.Habitat.sample(biome, pos)));
            player.displayClientMessage(Component.translatable(key.location().toLanguageKey("biome")), true);
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        var state = stack.getOrDefault(DataComponents.BLOCK_STATE, BlockItemStateProperties.EMPTY)
                .apply(getBlock().defaultBlockState());
        var biome = stack.get(JDTEDataComponents.BIOME_SAMPLE.get());
        tooltip.add(biome == null ? state.getValue(TerrainGooBlock.HABITAT).label() : Component.translatable(biome.toLanguageKey("biome")));
        if (!ItemTooltipHelper.details(stack, tooltip)) return;
        tooltip.add(Component.translatable("jdte.terrain_goo.sample"));
    }
}
