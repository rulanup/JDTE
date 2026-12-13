package com.jdte.common.manager;

import com.jdte.common.blocks.GlowCoating;
import com.jdte.common.blocks.GlowGooBlock;
import com.jdte.common.fluid.GooChunkData.Source;
import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import it.unimi.dsi.fastutil.longs.LongSet;
import java.util.IdentityHashMap;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;

final class GlowFlowManager {
    private static final Direction[] FACES = Direction.values();
    private record Contact(Source source, int faces) {}
    private final Long2ObjectOpenHashMap<Contact> contacts = new Long2ObjectOpenHashMap<>();
    private final IdentityHashMap<Source, LongSet> bySource = new IdentityHashMap<>();

    boolean isEmpty() { return contacts.isEmpty(); }

    // Re-evaluate downstream cells under the normal contact budget. A second source may take over.
    void detach(Source source, LongSet pending) {
        var cells = bySource.remove(source);
        if (cells != null) pending.addAll(cells);
    }

    void remove(ServerLevel level, long key) {
        if (contacts.containsKey(key)) touch(level, BlockPos.of(key), null);
    }

    void touch(ServerLevel level, BlockPos pos, Source source) {
        long key = pos.asLong();
        var previous = contacts.get(key);
        int before = previous == null ? 0 : previous.faces();
        int after = 0;
        for (var side : FACES) {
            int bit = 1 << side.ordinal();
            if (source == null && (before & bit) == 0) continue;
            var host = pos.relative(side);
            var chunk = level.getChunkSource().getChunkNow(host.getX() >> 4, host.getZ() >> 4);
            if (chunk == null) continue;
            if (source != null && GlowGooBlock.accepts(chunk.getBlockState(host))) {
                after |= bit;
                if (!GlowCoating.hasSource(chunk, host, pos)) GlowCoating.change(chunk, List.of(host), 15, pos);
            } else if ((before & bit) != 0) {
                GlowCoating.change(chunk, List.of(host), 0, pos);
            }
        }
        if (previous != null && (previous.source() != source || after == 0)) {
            var cells = bySource.get(previous.source());
            if (cells != null && cells.remove(key) && cells.isEmpty()) bySource.remove(previous.source());
            contacts.remove(key);
        }
        if (after != 0 && (before != after || previous.source() != source)) {
            contacts.put(key, new Contact(source, after));
            bySource.computeIfAbsent(source, ignored -> new LongOpenHashSet()).add(key);
        }
    }
}
