package com.jdte.common.blockentities;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.AbstractFurnaceBlock;
import net.minecraft.world.level.block.Block;
import net.neoforged.neoforge.capabilities.BlockCapabilityCache;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.items.IItemHandler;

final class GooItemRouter {
    private static final Direction[] SIDES = Direction.values();
    private static final int SLOT_WINDOW = 16;
    private final List<Device> sources = new ArrayList<>();
    private final Map<Integer, List<Device>> destinations = new HashMap<>();
    private int nextSource;

    static final class Device {
        final BlockPos pos;
        final Block block;
        final boolean canAccelerate;
        GooRoute route;
        final Map<Direction, BlockCapabilityCache<IItemHandler, Direction>> faces = new EnumMap<>(Direction.class);
        int nextTarget;
        int nextFace;
        final int[] nextExtract = new int[SIDES.length];
        final int[] nextInsert = new int[SIDES.length];
        long lastTransfer = Long.MIN_VALUE;

        Device(ServerLevel level, BlockPos pos, GooRoute route) {
            this.pos = pos;
            this.block = level.getBlockState(pos).getBlock();
            this.route = route;
            canAccelerate = com.jdte.common.manager.ExtendedTimeAccelerationManager.canHostGoo(level, pos);
            refreshFaces(level);
        }

        boolean refreshFaces(ServerLevel level) {
            boolean changed = false;
            for (var side : SIDES) {
                boolean present = level.getCapability(Capabilities.ItemHandler.BLOCK, pos, side) != null;
                if (faces.containsKey(side) == present) continue;
                if (present) faces.put(side, BlockCapabilityCache.create(Capabilities.ItemHandler.BLOCK, level, pos, side));
                else faces.remove(side);
                changed = true;
            }
            return changed;
        }

        boolean supports(GooRoute.Port port) {
            return !faces.isEmpty() && (port.channel() == 0 || port.side() == null || faces.containsKey(port.side()));
        }

        boolean available(ServerLevel level) {
            return level.shouldTickBlocksAt(pos) && level.getBlockState(pos).is(block);
        }
    }

    void add(Device device) {
        var route = device.route;
        if (!route.logistics() || device.faces.isEmpty()) return;
        if (route.output().channel() > 0) sources.add(device);
        if (route.input().channel() > 0) {
            destinations.computeIfAbsent(route.input().channel(), ignored -> new ArrayList<>()).add(device);
        }
    }

    void pulse(ServerLevel level) {
        if (destinations.isEmpty()) return;
        int attempts = Math.min(8, sources.size());
        for (int i = 0; i < attempts; i++) {
            var from = sources.get(nextSource);
            nextSource = (nextSource + 1) % sources.size();
            var targets = destinations.get(from.route.output().channel());
            if (targets == null || !from.available(level)) continue;
            var to = targets.get(from.nextTarget);
            from.nextTarget = (from.nextTarget + 1) % targets.size();
            if (to == from || !to.available(level)) continue;
            if (transfer(level, from, to)) from.lastTransfer = to.lastTransfer = level.getGameTime();
        }
    }

    private static boolean transfer(ServerLevel level, Device from, Device to) {
        var output = from.route.output();
        // Vanilla sided furnace handlers allow extracting ingredients and fuel via the other faces.
        var side = output.side();
        if (side == null && from.block instanceof AbstractFurnaceBlock) side = Direction.DOWN;
        int candidates = 0;
        for (int f = 0; f < SIDES.length; f++) {
            int faceIndex = from.nextFace;
            from.nextFace = (faceIndex + 1) % SIDES.length;
            if (side != null && side != SIDES[faceIndex]) continue;
            var cache = from.faces.get(SIDES[faceIndex]);
            if (cache == null) continue;
            var source = cache.getCapability();
            if (source == null) continue;
            int size = source.getSlots();
            for (int i = 0; i < Math.min(size, SLOT_WINDOW); i++) {
                int slot = from.nextExtract[faceIndex] % size;
                from.nextExtract[faceIndex] = (slot + 1) % size;
                var stack = source.extractItem(slot, 64, true);
                if (!output.accepts(stack) || !to.route.input().accepts(stack)) continue;
                if (insert(level, from, source, slot, stack, to)) return true;
                if (++candidates == 2) return false;
            }
        }
        return false;
    }

    private static boolean insert(ServerLevel level, Device from, IItemHandler source, int slot, ItemStack stack, Device to) {
        var input = to.route.input();
        for (var target : to.faces.entrySet()) {
            if (input.side() != null && input.side() != target.getKey()) continue;
            var dest = target.getValue().getCapability();
            if (dest == null || dest == source) continue;
            int face = target.getKey().ordinal();
            int slots = dest.getSlots();
            for (int j = 0; j < Math.min(slots, SLOT_WINDOW); j++) {
                int index = to.nextInsert[face] % slots;
                to.nextInsert[face] = (index + 1) % slots;
                int amount = stack.getCount() - dest.insertItem(index, stack, true).getCount();
                if (amount <= 0) continue;
                var actual = source.extractItem(slot, amount, false);
                if (actual.isEmpty()) return false;
                int count = actual.getCount();
                var remainder = ItemStack.isSameItemSameComponents(actual, stack)
                        ? dest.insertItem(index, actual, false) : actual;
                boolean moved = remainder.getCount() < count;
                if (moved) to.nextInsert[face] = index;
                if (!remainder.isEmpty()) {
                    // A modded handler can change between simulation and commit.
                    var rejected = source.insertItem(slot, remainder, false);
                    if (!rejected.isEmpty()) {
                        level.addFreshEntity(new net.minecraft.world.entity.item.ItemEntity(level,
                                from.pos.getX() + .5, from.pos.getY() + 1.1, from.pos.getZ() + .5, rejected));
                    }
                }
                return moved;
            }
        }
        return false;
    }
}
