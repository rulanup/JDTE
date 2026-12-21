package com.jdte.common.items;

import com.jdte.common.blocks.GlowCoating;
import com.jdte.common.blocks.GlowGooBlock;
import com.jdte.common.blocks.GooCoating;
import com.jdte.setup.JDTEBlocks;
import com.jdte.setup.JDTEDataComponents;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Comparator;
import java.util.PriorityQueue;
import net.minecraft.core.Direction;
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
    private enum Mode { AREA, STROKE, PATH }

    private static Mode mode(ItemStack stack) {
        return Mode.values()[Math.floorMod(stack.getOrDefault(JDTEDataComponents.BRUSH_MODE.get(), 0), Mode.values().length)];
    }

    public static boolean isArea(ItemStack stack) {
        return stack.getItem() instanceof GooBrushItem && mode(stack) == Mode.AREA;
    }

    public static boolean validSize(BlockPos a, BlockPos b) {
        long x = Math.abs((long) a.getX() - b.getX()) + 1;
        long y = Math.abs((long) a.getY() - b.getY()) + 1;
        long z = Math.abs((long) a.getZ() - b.getZ()) + 1;
        return x <= 64 && y <= 64 && z <= 64 && x * y * z <= 512;
    }

    private static Component description(ItemStack stack) {
        return Component.translatable("jdte.goo.brush_" + mode(stack).name().toLowerCase(java.util.Locale.ROOT));
    }

    public static int light(ItemStack stack) {
        return Math.clamp(stack.getOrDefault(JDTEDataComponents.BRUSH_LIGHT.get(), 15), 0, 15);
    }

    private final boolean glow;

    public GooBrushItem(boolean glow) {
        super(new Properties().stacksTo(1));
        this.glow = glow;
    }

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
        int brightness = glow ? light(stack) : 15;
        boolean erase = player.isShiftKeyDown() || brightness == 0;
        if (mode(stack) == Mode.STROKE) {
            paintArea(level, player, end, end, erase, brightness);
        } else if (start == null || !level.dimension().equals(start.dimension())) {
            stack.set(key, GlobalPos.of(level.dimension(), end));
            player.displayClientMessage(Component.translatable("message.jdte.wrench_selection.first", end.toShortString()), true);
        } else {
            int count;
            if (mode(stack) == Mode.PATH) {
                var path = connect(level, player, start.pos(), end);
                if (path.isEmpty()) {
                    player.displayClientMessage(Component.translatable("jdte.goo.no_path"), true);
                    return InteractionResult.CONSUME;
                }
                count = paint(level, player, path, erase, brightness);
            } else {
                count = paintArea(level, player, start.pos(), end, erase, brightness);
            }
            player.displayClientMessage(Component.translatable(count < 0 ? "jdte.goo.limit"
                    : erase ? "jdte.goo.erased" : glow ? "jdte.glow.painted" : "jdte.goo.painted", count), true);
        }
        return InteractionResult.CONSUME;
    }

    int paintArea(ServerLevel level, Player player, BlockPos first, BlockPos last, boolean erase, int brightness) {
        var min = BlockPos.min(first, last);
        var max = BlockPos.max(first, last);
        if (!level.isInWorldBounds(min) || !level.isInWorldBounds(max) || !validSize(min, max)) return -1;
        return paint(level, player, BlockPos.betweenClosed(min, max), erase, brightness);
    }

    private int paint(ServerLevel level, Player player, Iterable<BlockPos> points, boolean erase, int brightness) {
        var batches = new HashMap<LevelChunk, List<BlockPos>>();
        for (var pos : points) {
            var chunk = level.getChunkSource().getChunkNow(pos.getX() >> 4, pos.getZ() >> 4);
            if (chunk == null || !level.mayInteract(player, pos)) return -1;
            var state = chunk.getBlockState(pos);
            if (glow) {
                if (!GlowGooBlock.accepts(state) || erase && !GlowCoating.isPainted(chunk, pos)) continue;
            } else if (state.isAir() || state.getBlock() instanceof net.minecraft.world.level.block.LiquidBlock || state.is(JDTEBlocks.PARASITIC_GOO.get())
                    || state.is(JDTEBlocks.GOO_CONTROLLER.get())
                    || GooCoating.contains(chunk, pos) != erase) continue;
            batches.computeIfAbsent(chunk, ignored -> new ArrayList<>()).add(pos.immutable());
        }
        int total = 0;
        for (var entry : batches.entrySet()) total += glow
                ? GlowCoating.paint(entry.getKey(), entry.getValue(), erase ? 0 : brightness)
                : GooCoating.paint(entry.getKey(), entry.getValue(), erase);
        if (glow && total > 0 && player instanceof net.minecraft.server.level.ServerPlayer owner)
            com.jdte.common.manager.WorkshopManager.painted(owner);
        return total;
    }

    private record Step(BlockPos pos, int cost, int estimate, Step parent) {}

    // A bounded surface search. Existing links cost less than painting a new block.
    private List<BlockPos> connect(ServerLevel level, Player player, BlockPos start, BlockPos end) {
        if (!level.isInWorldBounds(start) || !level.isInWorldBounds(end) || start.distManhattan(end) > 48
                || !level.isLoaded(start) || level.getBlockState(start).isAir()) return List.of();
        var queue = new PriorityQueue<>(Comparator.comparingInt(Step::estimate));
        var costs = new HashMap<BlockPos, Integer>();
        queue.add(new Step(start, 0, start.distManhattan(end), null));
        costs.put(start, 0);
        int budget = 512;
        while (!queue.isEmpty() && budget-- > 0) {
            var current = queue.remove();
            if (current.cost() != costs.get(current.pos())) continue;
            if (current.pos().equals(end)) {
                var path = new ArrayList<BlockPos>();
                for (var step = current; step != null; step = step.parent()) path.add(step.pos());
                return path;
            }
            for (var side : Direction.values()) {
                var pos = current.pos().relative(side);
                if (!level.isInWorldBounds(pos) || !level.isLoaded(pos) || !level.mayInteract(player, pos)) continue;
                var chunk = level.getChunkAt(pos);
                var state = chunk.getBlockState(pos);
                if (glow ? !GlowGooBlock.accepts(state)
                        : state.isAir() || state.getBlock() instanceof net.minecraft.world.level.block.LiquidBlock || state.is(JDTEBlocks.PARASITIC_GOO.get())) continue;
                boolean coated = glow ? GlowCoating.isPainted(chunk, pos) : GooCoating.contains(chunk, pos);
                if (!coated && !pos.equals(end) && (state.hasBlockEntity() || !exposed(level, pos))) continue;
                int cost = current.cost() + (coated ? 1 : 2);
                if (cost > 128 || cost >= costs.getOrDefault(pos, Integer.MAX_VALUE)) continue;
                costs.put(pos, cost);
                queue.add(new Step(pos, cost, cost + pos.distManhattan(end) * 2, current));
            }
        }
        return List.of();
    }

    private static boolean exposed(ServerLevel level, BlockPos pos) {
        for (var side : Direction.values()) {
            var neighbor = pos.relative(side);
            if (level.isLoaded(neighbor) && level.getBlockState(neighbor).isAir()) return true;
        }
        return false;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        var stack = player.getItemInHand(hand);
        if (player.isShiftKeyDown()) {
            if (!level.isClientSide) {
                stack.remove(JDTEDataComponents.COATING_START.get());
                stack.set(JDTEDataComponents.BRUSH_MODE.get(), (mode(stack).ordinal() + 1) % Mode.values().length);
                player.displayClientMessage(description(stack), true);
            }
            return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
        }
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
        if (glow) lines.add(Component.translatable("jdte.tooltip.brush_brightness", light(stack)).withStyle(ChatFormatting.GOLD));
        lines.add(description(stack).copy().withStyle(ChatFormatting.AQUA));
        if (!ItemTooltipHelper.details(stack, lines)) return;
        if (glow) lines.add(Component.translatable("jdte.glow.brush_help", light(stack)).withStyle(ChatFormatting.GRAY));
        lines.add(Component.translatable("jdte.goo.brush_help").withStyle(ChatFormatting.GRAY));
    }
}
