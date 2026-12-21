package com.jdte.common.manager;

import com.jdte.common.blocks.GooCoating;
import com.jdte.common.blockentities.GooControllerBE;
import java.lang.ref.WeakReference;
import com.jdte.setup.JDTEAttachments;
import java.util.ArrayDeque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;
import java.util.function.Predicate;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.chunk.LevelChunk;

/** Runtime-only chunk index. A network watches the chunks on its boundary as well as its members. */
public final class GooLinkManager {
    public static final int MAX_LINKS = 1024;
    private static final Direction[] SIDES = Direction.values();
    private final Set<BlockPos> infected = new HashSet<>();
    private long revision;
    private final Map<BlockPos, WeakReference<GooControllerBE>> routes = new HashMap<>();

    public static void bind(ServerLevel level, BlockPos pos, GooControllerBE controller) {
        var chunk = level.getChunkSource().getChunkNow(pos.getX() >> 4, pos.getZ() >> 4);
        if (chunk == null) return;
        var routes = chunk.getData(JDTEAttachments.GOO_LINKS).routes;
        routes.put(pos, new WeakReference<>(controller));
    }

    public static GooControllerBE controller(ServerLevel level, BlockPos pos) {
        var chunk = level.getChunkSource().getChunkNow(pos.getX() >> 4, pos.getZ() >> 4);
        if (chunk == null) return null;
        var links = chunk.getExistingDataOrNull(JDTEAttachments.GOO_LINKS.get());
        if (links == null) return null;
        var reference = links.routes.get(pos);
        return reference == null ? null : reference.get();
    }

    public static void unbind(ServerLevel level, BlockPos pos, GooControllerBE owner) {
        if (controller(level, pos) == owner) level.getChunkAt(pos).getData(JDTEAttachments.GOO_LINKS).routes.remove(pos);
    }

    public static void invalidate(ServerLevel level, BlockPos pos) {
        var chunk = level.getChunkSource().getChunkNow(pos.getX() >> 4, pos.getZ() >> 4);
        if (chunk != null) chunk.getData(JDTEAttachments.GOO_LINKS).changed();
    }

    public void changed() { revision++; }

    static void infection(ServerLevel level, BlockPos pos, boolean active) {
        var chunk = level.getChunkSource().getChunkNow(pos.getX() >> 4, pos.getZ() >> 4);
        if (chunk == null) return;
        var links = chunk.getData(JDTEAttachments.GOO_LINKS);
        if (active ? links.infected.add(pos) : links.infected.remove(pos)) links.changed();
    }

    private record Watch(GooLinkManager index, long revision) {
        static Watch at(LevelChunk chunk) {
            if (chunk == null) return new Watch(null, 0);
            var index = chunk.getData(JDTEAttachments.GOO_LINKS);
            return new Watch(index, index.revision);
        }
    }

    public static final class Network {
        private final Map<ChunkPos, Watch> watches = new HashMap<>();
        private final Set<BlockPos> links = new LinkedHashSet<>();
        private boolean overflow;

        public Set<BlockPos> links() { return java.util.Collections.unmodifiableSet(links); }
        public boolean overflow() { return overflow; }

        public boolean valid(ServerLevel level) {
            for (var entry : watches.entrySet()) {
                var pos = entry.getKey();
                var chunk = level.getChunkSource().getChunkNow(pos.x, pos.z);
                var watch = entry.getValue();
                if (chunk == null) {
                    if (watch.index != null) return false;
                } else if (watch.index == null || chunk.getExistingDataOrNull(JDTEAttachments.GOO_LINKS.get()) != watch.index
                        || watch.revision != watch.index.revision) return false;
            }
            return true;
        }
    }

    public static Network discover(ServerLevel level, BlockPos start, Predicate<BlockState> controller) {
        var result = new Network();
        var seen = new HashSet<BlockPos>();
        var queue = new ArrayDeque<BlockPos>();
        seen.add(start);
        queue.add(start);
        var source = level.getChunkSource();
        while (!queue.isEmpty()) {
            var pos = queue.remove();
            var key = new ChunkPos(pos);
            var chunk = source.getChunkNow(key.x, key.z);
            var watch = result.watches.computeIfAbsent(key, ignored -> Watch.at(chunk));
            if (chunk == null || !level.isInWorldBounds(pos)) continue;
            if (!watch.index.infected.contains(pos) && !GooCoating.contains(chunk, pos)
                    && !controller.test(chunk.getBlockState(pos))) continue;
            if (result.links.size() == MAX_LINKS) {
                result.overflow = true;
                break;
            }
            result.links.add(pos);
            for (var side : SIDES) {
                var next = pos.relative(side);
                if (seen.add(next)) queue.add(next);
            }
        }
        return result;
    }
}
