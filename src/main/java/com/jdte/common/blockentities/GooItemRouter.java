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
        final int[] nextExtract = new int[SIDES.length];
        final int[] nextInsert = new int[SIDES.length];
        long lastTransfer = Long.MIN_VALUE;

        Device(ServerLevel level, BlockPos pos, GooRoute route) {
            this.pos = pos;
            this.block = level.getBlockState(pos).getBlock();
            this.route = route;
            canAccelerate = com.jdte.common.manager.ExtendedTimeAccelerationManager.canHostGoo(level, pos);
            for (var side : SIDES) {
                if (level.getCapability(Capabilities.ItemHandler.BLOCK, pos, side) != null) {
                    faces.put(side, BlockCapabilityCache.create(Capabilities.ItemHandler.BLOCK, level, pos, side));
                }
            }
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
        var input = to.route.input();
        for (var face : from.faces.entrySet()) {
            if (output.side() != null && output.side() != face.getKey()) continue;
            var source = face.getValue().getCapability();
            if (source == null || source.getSlots() == 0) continue;
            int faceIndex = face.getKey().ordinal();
            int size = source.getSlots();
            for (int i = 0; i < Math.min(size, SLOT_WINDOW); i++) {
                int slot = from.nextExtract[faceIndex] % size;
                from.nextExtract[faceIndex] = (slot + 1) % size;
                var stack = source.extractItem(slot, 64, true);
                if (!output.accepts(stack) || !input.accepts(stack)) continue;
                for (var target : to.faces.entrySet()) {
                    if (input.side() != null && input.side() != target.getKey()) continue;
                    var dest = target.getValue().getCapability();
                    if (dest == null || dest == source || dest.getSlots() == 0) continue;
                    int targetIndex = target.getKey().ordinal();
                    int slots = dest.getSlots();
                    for (int j = 0; j < Math.min(slots, SLOT_WINDOW); j++) {
                        int index = to.nextInsert[targetIndex] % slots;
                        to.nextInsert[targetIndex] = (index + 1) % slots;
                        int amount = stack.getCount() - dest.insertItem(index, stack, true).getCount();
                        if (amount <= 0) continue;
                        var actual = source.extractItem(slot, amount, false);
                        if (actual.isEmpty()) return false;
                        int count = actual.getCount();
                        var remainder = ItemStack.isSameItemSameComponents(actual, stack)
                                ? dest.insertItem(index, actual, false) : actual;
                        boolean moved = remainder.getCount() < count;
                        if (!remainder.isEmpty()) {
                            // A modded handler can change between simulation and commit. Return or eject only the unpaid balance.
                            var rejected = source.insertItem(slot, remainder, false);
                            if (!rejected.isEmpty()) Block.popResource(level, from.pos.above(), rejected);
                        }
                        return moved;
                    }
                }
            }
        }
        return false;
    }
}
