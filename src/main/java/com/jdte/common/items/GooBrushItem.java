package com.jdte.common.items;

import com.jdte.common.blocks.GooCoating;
import com.jdte.setup.JDTEBlocks;
import com.jdte.setup.JDTEDataComponents;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.chunk.LevelChunk;

public final class GooBrushItem extends Item {
    public GooBrushItem() { super(new Properties().stacksTo(1)); }

    @Override
    public InteractionResult onItemUseFirst(ItemStack stack, UseOnContext context) {
        return useOn(context);
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        var player = context.getPlayer();
        if (player == null || !player.mayBuild()) return InteractionResult.FAIL;
        if (!(context.getLevel() instanceof ServerLevel level)) return InteractionResult.SUCCESS;
        var stack = context.getItemInHand();
        var key = JDTEDataComponents.COATING_START.get();
        var start = stack.remove(key);
        var end = context.getClickedPos();
        if (start == null || !level.dimension().equals(start.dimension())) {
            stack.set(key, GlobalPos.of(level.dimension(), end));
            player.displayClientMessage(Component.translatable("message.jdte.wrench_selection.first", end.toShortString()), true);
        } else {
            boolean erase = player.isShiftKeyDown();
            int count = paint(level, player, start.pos(), end, erase);
            player.displayClientMessage(Component.translatable(count < 0 ? "jdte.goo.limit"
                    : erase ? "jdte.goo.erased" : "jdte.goo.painted", count), true);
        }
        return InteractionResult.CONSUME;
    }

    static int paint(ServerLevel level, Player player, BlockPos first, BlockPos last, boolean erase) {
        var min = BlockPos.min(first, last);
        var max = BlockPos.max(first, last);
        var size = max.subtract(min);
        if (!level.isInWorldBounds(min) || !level.isInWorldBounds(max) || size.getX() >= 64 || size.getY() >= 64
                || size.getZ() >= 64 || (size.getX() + 1) * (size.getY() + 1) * (size.getZ() + 1) > 512) return -1;
        var batches = new HashMap<LevelChunk, List<BlockPos>>();
        for (var pos : BlockPos.betweenClosed(min, max)) {
            var chunk = level.getChunkSource().getChunkNow(pos.getX() >> 4, pos.getZ() >> 4);
            if (chunk == null || !level.mayInteract(player, pos)) return -1;
            var state = chunk.getBlockState(pos);
            if (state.isAir() || state.liquid() || state.is(JDTEBlocks.PARASITIC_GOO.get())
                    || GooCoating.contains(chunk, pos) != erase) continue;
            batches.computeIfAbsent(chunk, ignored -> new ArrayList<>()).add(pos.immutable());
        }
        int total = 0;
        for (var entry : batches.entrySet()) total += GooCoating.paint(entry.getKey(), entry.getValue(), erase);
        return total;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        var stack = player.getItemInHand(hand);
        if (!stack.has(JDTEDataComponents.COATING_START.get())) return InteractionResultHolder.pass(stack);
        if (!level.isClientSide) {
            stack.remove(JDTEDataComponents.COATING_START.get());
            player.displayClientMessage(Component.translatable("message.jdte.wrench_selection.cancelled"), true);
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> lines, TooltipFlag flag) {
        var start = stack.get(JDTEDataComponents.COATING_START.get());
        if (start != null) lines.add(Component.translatable("message.jdte.wrench_selection.first", start.pos().toShortString()));
        lines.add(Component.translatable("jdte.goo.brush_help").withStyle(ChatFormatting.GRAY));
    }
}
