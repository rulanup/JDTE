package com.jdte.common.items;

import com.jdte.common.blockentities.SampledStairsBE;
import com.jdte.common.blocks.CamouflageData;
import com.jdte.setup.JDTEDataComponents;
import java.util.List;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.HitResult;
import com.jdte.common.fluid.GooFluid;
import com.jdte.common.manager.GooFlowManager;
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
        if (context.getPlayer() != null && !context.getPlayer().isShiftKeyDown()
                && sampleFluid(context.getLevel(), context.getPlayer(), stack)) return InteractionResult.sidedSuccess(context.getLevel().isClientSide);
        return context.getPlayer() != null && context.getPlayer().isShiftKeyDown() ? useOn(context) : InteractionResult.PASS;
    }

    private boolean sampleFluid(Level level, Player player, ItemStack stack) {
        var sample = stack.get(JDTEDataComponents.BUILDING_SAMPLE.get());
        if (sample == null || player.isShiftKeyDown()) return false;
        var hit = getPlayerPOVHitResult(level, player, ClipContext.Fluid.SOURCE_ONLY);
        var pos = hit.getBlockPos();
        if (hit.getType() != HitResult.Type.BLOCK || !level.getBlockState(pos).is(GooFluid.PATTERN.block.get())
                || !level.mayInteract(player, pos)) return false;
        if (level instanceof net.minecraft.server.level.ServerLevel server && GooFlowManager.samplePattern(server, pos, sample)) {
            player.displayClientMessage(describe(sample), true);
        }
        return true;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        var stack = player.getItemInHand(hand);
        return sampleFluid(level, player, stack) ? InteractionResultHolder.sidedSuccess(stack, level.isClientSide)
                : InteractionResultHolder.pass(stack);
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
