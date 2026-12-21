package com.jdte.common.manager;

import com.jdte.common.blocks.GooSoilBlock;
import com.jdte.setup.JDTEAttachments;
import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import it.unimi.dsi.fastutil.longs.LongArrayList;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.capabilities.BlockCapabilityCache;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.items.ItemHandlerHelper;

/** Transient per-level field index. No per-soil block entities, ticking listeners or saved routes. */
public final class GooSoilManager {
    private static final Direction[] FACES = Direction.values();
    private static final int SEARCH_BUDGET = 1024;
    private final Long2ObjectOpenHashMap<Field> fields = new Long2ObjectOpenHashMap<>();
    private final Long2ObjectOpenHashMap<Set<Field>> byChunk = new Long2ObjectOpenHashMap<>();
    // Only populated during a cold scan that spans several ticks. No crop or inventory data is queued.
    private final Long2ObjectOpenHashMap<LongOpenHashSet> deferred = new Long2ObjectOpenHashMap<>();
    private Field building;
    private long lastTick = Long.MIN_VALUE;
    private int remaining;

    private record Port(BlockPos target, Direction side) {}

    private static final class Field {
        // The member list doubles as a FIFO during discovery.
        final LongArrayList members = new LongArrayList();
        final LongOpenHashSet chunks = new LongOpenHashSet();
        final LinkedHashMap<Port, BlockCapabilityCache<IItemHandler, Direction>> ports = new LinkedHashMap<>();
        List<BlockCapabilityCache<IItemHandler, Direction>> snapshot;
        int cursor;
        boolean valid = true;

        void updatePort(ServerLevel level, BlockPos target, Direction face, BlockState state) {
            // Watch sided block entities even if their input side is disabled at discovery.
            boolean candidate = state.hasBlockEntity() || (!state.isAir() && !(state.getBlock() instanceof GooSoilBlock)
                    && level.getCapability(Capabilities.ItemHandler.BLOCK, target, state, null, face) != null);
            if (candidate) {
                ports.computeIfAbsent(new Port(target.immutable(), face), key -> {
                    snapshot = null;
                    return BlockCapabilityCache.create(Capabilities.ItemHandler.BLOCK, level, key.target(), face, () -> valid, () -> {});
                });
            } else if (!ports.isEmpty() && ports.remove(new Port(target, face)) != null) {
                snapshot = null;
            }
        }
    }

    public static GooSoilManager get(ServerLevel level) {
        return level.getData(JDTEAttachments.SOIL_FIELDS);
    }

    private void add(Field field, BlockPos pos) {
        fields.put(pos.asLong(), field);
        field.members.add(pos.asLong());
    }

    private void watch(Field field, long chunk) {
        if (field.chunks.add(chunk)) byChunk.computeIfAbsent(chunk, key -> new HashSet<>()).add(field);
    }

    /** Continue a cold search on demand, even for fields larger than the per-tick allowance. */
    public boolean prepare(ServerLevel level, BlockPos soil) {
        Field current = fields.get(soil.asLong());
        if (current != null && current != building) return true;
        if (level.getGameTime() != lastTick) {
            lastTick = level.getGameTime();
            remaining = SEARCH_BUDGET;
        }
        while (remaining > 0) {
            if (building == null) {
                building = new Field();
                add(building, soil);
                watch(building, ChunkPos.asLong(soil));
            }
            var field = building;
            while (field.cursor < field.members.size() && remaining > 0) {
                BlockPos pos = BlockPos.of(field.members.getLong(field.cursor++));
                remaining--;
                for (Direction face : FACES) {
                    BlockPos next = pos.relative(face);
                    if (fields.get(next.asLong()) == field) continue;
                    long chunk = ChunkPos.asLong(next);
                    // Include unloaded neighbors so loading a bridge or container invalidates this field.
                    watch(field, chunk);
                    var loaded = level.getChunkSource().getChunkNow(ChunkPos.getX(chunk), ChunkPos.getZ(chunk));
                    if (loaded == null) continue;
                    var state = loaded.getBlockState(next);
                    if (state.getBlock() instanceof GooSoilBlock) {
                        var previous = fields.get(next.asLong());
                        if (previous != null) invalidate(previous);
                        add(field, next);
                    } else {
                        field.updatePort(level, next, face.getOpposite(), state);
                    }
                }
            }
            if (field.cursor < field.members.size()) return false;
            building = null;
            if (fields.containsKey(soil.asLong())) return true;
        }
        return false;
    }

    /** Feed each sided handler only the actual remainder. An insertion may itself change the field. */
    public void insert(BlockPos soil, List<ItemStack> drops) {
        var field = fields.get(soil.asLong());
        if (field == null || field == building || field.ports.isEmpty()) return;
        if (field.snapshot == null) field.snapshot = List.copyOf(field.ports.values());
        for (var port : field.snapshot) {
            if (!field.valid) return;
            var handler = port.getCapability();
            if (handler == null) continue;
            boolean left = false;
            for (int i = 0; i < drops.size(); i++) {
                var stack = drops.get(i);
                if (stack.isEmpty()) continue;
                var remainder = ItemHandlerHelper.insertItem(handler, stack, false);
                drops.set(i, remainder);
                if (!field.valid) return;
                left |= !remainder.isEmpty();
            }
            if (!left) return;
        }
    }

    public void deferGrowth(BlockPos pos) {
        deferred.computeIfAbsent(ChunkPos.asLong(pos), key -> new LongOpenHashSet()).add(pos.asLong());
    }

    public boolean takeGrowth(BlockPos pos) {
        if (deferred.isEmpty()) return false;
        long key = ChunkPos.asLong(pos);
        var pending = deferred.get(key);
        if (pending == null || !pending.remove(pos.asLong())) return false;
        if (pending.isEmpty()) deferred.remove(key);
        return true;
    }

    public void soilChanged(BlockPos pos) {
        takeGrowth(pos);
        invalidate(fields.get(pos.asLong()));
        for (Direction face : FACES) invalidate(fields.get(pos.relative(face).asLong()));
    }

    public void neighborChanged(ServerLevel level, BlockPos soil, BlockPos neighbor, Direction face, BlockState state) {
        Field field = fields.get(soil.asLong());
        if (field != null) field.updatePort(level, neighbor, face.getOpposite(), state);
    }

    void chunkChanged(long chunk) {
        deferred.remove(chunk);
        var affected = byChunk.remove(chunk);
        if (affected != null) affected.forEach(this::invalidate);
    }

    private void invalidate(Field field) {
        if (field == null || !field.valid) return;
        if (field == building) building = null;
        field.valid = false;
        for (long member : field.members) fields.remove(member);
        for (long key : field.chunks) {
            var set = byChunk.get(key);
            if (set != null && set.remove(field) && set.isEmpty()) byChunk.remove(key);
        }
    }
}
