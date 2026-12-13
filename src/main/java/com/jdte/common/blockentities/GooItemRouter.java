package com.jdte.common.blockentities;

import com.jdte.common.integrations.MekanismGooIntegration;
import com.jdte.common.integrations.SophisticatedGooIntegration;
import com.jdte.common.integrations.ae2.GooMEInputHandler;
import com.jdte.common.manager.ExtendedTimeAccelerationManager;
import it.unimi.dsi.fastutil.objects.Object2IntOpenHashMap;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.AbstractFurnaceBlock;
import net.minecraft.world.level.block.Block;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.capabilities.BlockCapabilityCache;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.items.IItemHandler;

final class GooItemRouter {
    private static final Direction[] SIDES = Direction.values();
    private static final ResourceLocation ME_INTERFACE = ResourceLocation.parse("ae2:interface");
    private static final int SOURCE_WINDOW = 32;
    private static final int TARGET_WINDOW = 16;
    private static final int MAX_PROBES = 4096;
    private static final int MAX_BATCHES = 512;
    private static final long SLICE_NANOS = 750_000L;
    private final List<Device> sources = new ArrayList<>();
    private final Map<Integer, Channel> destinations = new HashMap<>();
    private int nextSource;
    private int probes;
    private int batches;
    private long deadline;
    private long moved;

    // Resolve a filtered destination in constant time even on lines with hundreds of distinct items.
    private static final class Channel {
        final Targets open = new Targets();
        final Map<Item, Targets> filtered = new HashMap<>();

        void add(Device device) {
            var filter = device.route.input().filter();
            var targets = filter == null ? open : filtered.computeIfAbsent(BuiltInRegistries.ITEM.get(filter), key -> new Targets());
            targets.devices.add(device);
        }
    }

    private static final class Targets {
        final List<Device> devices = new ArrayList<>();
        private Object2IntOpenHashMap<Item> byItem;
        private int cursor;

        Device next(Item item) {
            int count = devices.size();
            if (count <= 4) {
                var target = devices.get(cursor);
                cursor = (cursor + 1) % count;
                return target;
            }
            // Independent cursors prevent alternating items from always testing the same four machines.
            if (byItem == null) byItem = new Object2IntOpenHashMap<>();
            int index = byItem.getInt(item);
            byItem.put(item, (index + 1) % count);
            return devices.get(index);
        }
    }

    static final class Device {
        final BlockPos pos;
        final Block block;
        final boolean canAccelerate;
        int number;
        GooRoute route;
        final Map<Direction, BlockCapabilityCache<IItemHandler, Direction>> faces = new EnumMap<>(Direction.class);
        private final IItemHandler[] meInputs;
        private final boolean mekanismBin;
        private final boolean sophisticatedStorage;
        private Direction sourceFace;
        private int nextFace;
        private int repeatSlot;
        private int uniqueFaces;
        private int preferredFace;
        private final int[] nextExtract = new int[SIDES.length];
        private final int[] nextInsert = new int[SIDES.length];
        private final Map<Item, int[]> slotsByItem = new HashMap<>();
        private long retryAt;
        private int misses;
        private long lastSent = Long.MIN_VALUE;
        long lastTransfer = Long.MIN_VALUE;

        Device(ServerLevel level, BlockPos pos, GooRoute route) {
            this.pos = pos;
            this.block = level.getBlockState(pos).getBlock();
            this.route = route;
            canAccelerate = ExtendedTimeAccelerationManager.canHostGoo(level, pos);
            var id = BuiltInRegistries.BLOCK.getKey(block);
            sophisticatedStorage = id.getNamespace().equals("sophisticatedstorage");
            mekanismBin = id.getNamespace().equals("mekanism") && id.getPath().endsWith("_bin")
                    && ModList.get().isLoaded("mekanism");
            if (ME_INTERFACE.equals(id) && ModList.get().isLoaded("ae2")) {
                meInputs = new IItemHandler[SIDES.length];
                for (var side : SIDES) meInputs[side.ordinal()] = new GooMEInputHandler(level, pos, side);
            } else meInputs = null;
            refreshFaces(level);
        }

        void resetRouting() {
            retryAt = 0;
            misses = 0;
            slotsByItem.clear();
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
            // A machine often returns the same handler on every face. Probe it just once on Auto.
            uniqueFaces = 0;
            for (var side : SIDES) {
                if (!faces.containsKey(side)) continue;
                var handler = faces.get(side).getCapability();
                boolean duplicate = false;
                for (int i = 0; i < side.ordinal(); i++) {
                    if ((uniqueFaces & (1 << i)) != 0 && faces.get(SIDES[i]).getCapability() == handler) {
                        duplicate = true;
                        break;
                    }
                }
                if (!duplicate) uniqueFaces |= 1 << side.ordinal();
            }
            return changed;
        }

        boolean supports(GooRoute.Port port) {
            return !faces.isEmpty() && (port.channel() == 0 || port.side() == null || faces.containsKey(port.side()));
        }

        boolean available(ServerLevel level) {
            return level.shouldTickBlocksAt(pos) && level.getBlockState(pos).is(block);
        }

        int[] insertionCursors(Item item, int slots) {
            if (slots <= TARGET_WINDOW) return nextInsert;
            var cursors = slotsByItem.get(item);
            if (cursors == null) {
                if (slotsByItem.size() >= 2048) return nextInsert;
                cursors = nextInsert.clone();
                slotsByItem.put(item, cursors);
            }
            return cursors;
        }
    }

    void add(Device device) {
        var route = device.route;
        if (!route.logistics() || device.faces.isEmpty()) return;
        if (route.output().channel() > 0) sources.add(device);
        if (route.input().channel() > 0) {
            destinations.computeIfAbsent(route.input().channel(), ignored -> new Channel()).add(device);
        }
    }

    // Charge for unsuccessful scans too. Finish an in-flight transfer before yielding to the next tick.
    private boolean probe() {
        if (++probes > MAX_PROBES) return false;
        if ((probes & 15) == 0 && System.nanoTime() - deadline >= 0) {
            probes = MAX_PROBES;
            return false;
        }
        return true;
    }

    long pulse(ServerLevel level) {
        if (sources.isEmpty() || destinations.isEmpty()) return 0;
        long now = level.getGameTime();
        deadline = System.nanoTime() + SLICE_NANOS;
        moved = 0;
        probes = batches = 0;
        int idle = 0;
        while (idle < sources.size() && batches < MAX_BATCHES && probe()) {
            var from = sources.get(nextSource);
            nextSource = (nextSource + 1) % sources.size();
            idle++;
            if (from.retryAt > now) continue;
            // A line that feeds itself must not bounce its inventory repeatedly in a single tick.
            if (from.lastSent == now && from.route.input().channel() == from.route.output().channel()) continue;
            var channel = destinations.get(from.route.output().channel());
            if (channel == null || !from.available(level)) continue;
            long before = moved;
            transfer(level, from, channel);
            if (moved != before) {
                idle = 0;
                from.misses = 0;
            } else if (probes < MAX_PROBES) {
                from.misses = Math.min(4, from.misses + 1);
                from.retryAt = now + from.misses;
            }
        }
        return moved;
    }

    private void transfer(ServerLevel level, Device from, Channel channel) {
        var output = from.route.output();
        var side = output.side();
        // Other furnace faces allow extraction of ingredients and fuel.
        if (side == null && from.block instanceof AbstractFurnaceBlock) side = Direction.DOWN;
        int window = SOURCE_WINDOW;
        int start = side == null ? from.nextFace : side.ordinal();
        for (int f = 0; f < (side == null ? SIDES.length : 1); f++) {
            int face = (start + f) % SIDES.length;
            if (side == null && (from.uniqueFaces & (1 << face)) == 0) continue;
            var cache = from.faces.get(SIDES[face]);
            if (cache == null) continue;
            var source = cache.getCapability();
            if (source == null) continue;
            from.sourceFace = SIDES[face];
            int size = source.getSlots();
            int remaining = size == 0 ? 0 : size - from.nextExtract[face] % size;
            int scan = Math.min(remaining, window);
            for (int i = 0; i < scan; i++) {
                if (!probe()) {
                    from.nextFace = face;
                    return;
                }
                int slot = from.nextExtract[face] % size;
                from.nextExtract[face] = (slot + 1) % size;
                if (side == null) from.nextFace = from.nextExtract[face] == 0 ? (face + 1) % SIDES.length : face;
                var stack = extract(level, from, source, slot, Integer.MAX_VALUE, true);
                if (!output.accepts(stack)) continue;
                var exact = channel.filtered.get(stack.getItem());
                if (exact != null && send(level, from, source, slot, stack, exact)
                        || send(level, from, source, slot, stack, channel.open)) {
                    // Stack-limited handlers may expose a huge reservoir behind a single slot.
                    // Drain short bursts, then let other item types and other faces take a turn.
                    if (size > 1 && from.repeatSlot < 7 && slot < source.getSlots()
                            && ItemStack.isSameItemSameComponents(stack, source.getStackInSlot(slot))) {
                        from.nextExtract[face] = slot;
                        from.nextFace = face;
                        from.repeatSlot++;
                    } else from.repeatSlot = 0;
                    return;
                }
                if (probes >= MAX_PROBES) {
                    // The budget may have expired before even reaching the matching input.
                    from.nextExtract[face] = slot;
                    from.nextFace = face;
                    return;
                }
            }
            // Small sided inventories can try every distinct face in one turn. A large face
            // shares the same probe allowance and resumes at its own cursor on the next turn.
            window -= scan;
            if (window == 0) {
                from.nextFace = (face + 1) % SIDES.length;
                if (from.nextExtract[face] != 0 || Integer.bitCount(from.uniqueFaces) > 1) from.misses = 0;
                return;
            }
        }
    }

    private boolean send(ServerLevel level, Device from, IItemHandler source, int slot, ItemStack stack, Targets targets) {
        int count = targets.devices.size();
        for (int i = 0; i < Math.min(4, count) && probe(); i++) {
            var to = targets.next(stack.getItem());
            if (to == from || !to.available(level)) continue;
            var side = to.route.input().side();
            int start = side == null ? to.preferredFace : side.ordinal();
            for (int f = 0; f < (side == null ? SIDES.length : 1); f++) {
                int face = (start + f) % SIDES.length;
                if (side == null && (to.uniqueFaces & (1 << face)) == 0) continue;
                var cache = to.faces.get(SIDES[face]);
                if (cache == null || !probe()) continue;
                var dest = cache.getCapability();
                if (dest == null || dest == source) continue;
                if (to.meInputs != null) dest = to.meInputs[face];
                int slots = dest.getSlots();
                var cursors = to.insertionCursors(stack.getItem(), slots);
                for (int j = 0; j < Math.min(slots, TARGET_WINDOW); j++) {
                    if (!probe()) return false;
                    int index = cursors[face] % slots;
                    cursors[face] = (index + 1) % slots;
                    int amount = stack.getCount() - dest.insertItem(index, stack, true).getCount();
                    if (amount <= 0) continue;
                    int accepted = commit(level, from, source, slot, stack, dest, index, amount);
                    if (accepted <= 0) return false;
                    to.preferredFace = face;
                    to.nextInsert[face] = cursors[face];
                    cursors[face] = index;
                    from.lastTransfer = from.lastSent = to.lastTransfer = level.getGameTime();
                    to.retryAt = 0;
                    moved += accepted;
                    batches++;
                    return true;
                }
                if (to.meInputs != null) break;
            }
        }
        return false;
    }

    private static ItemStack extract(ServerLevel level, Device from, IItemHandler source, int slot, int amount, boolean simulate) {
        if (from.sophisticatedStorage) {
            return SophisticatedGooIntegration.extract(source, slot, amount, simulate);
        }
        if (from.mekanismBin && slot == 0) {
            return MekanismGooIntegration.extract(level, from.pos, from.sourceFace, source, amount, simulate);
        }
        if (source instanceof GooBulkOutputHandler bulk) return bulk.extractBatch(slot, amount, simulate);
        return source.extractItem(slot, amount, simulate);
    }

    private static int commit(ServerLevel level, Device from, IItemHandler source, int slot, ItemStack stack,
                              IItemHandler dest, int index, int amount) {
        var actual = extract(level, from, source, slot, amount, false);
        if (actual.isEmpty()) return 0;
        int count = actual.getCount();
        var remainder = ItemStack.isSameItemSameComponents(actual, stack) ? dest.insertItem(index, actual, false) : actual;
        int accepted = count - remainder.getCount();
        if (!remainder.isEmpty()) {
            var rejected = source instanceof GooBulkOutputHandler bulk ? bulk.restoreBatch(slot, remainder)
                    : source.insertItem(slot, remainder, false);
            if (!rejected.isEmpty()) {
                level.addFreshEntity(new ItemEntity(level, from.pos.getX() + .5, from.pos.getY() + 1.1,
                        from.pos.getZ() + .5, rejected));
            }
        }
        return accepted;
    }
}
