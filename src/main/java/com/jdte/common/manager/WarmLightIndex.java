package com.jdte.common.manager;

import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import java.util.Arrays;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LightLayer;

public final class WarmLightIndex {
    public interface Access {
        WarmLightIndex jdte$warmLight();
    }

    public static WarmLightIndex of(Level level) {
        var engine = level.getLightEngine().getLayerListener(LightLayer.BLOCK);
        return ((Access) engine).jdte$warmLight();
    }

    private record Area(BlockPos center, int radius) {
        boolean contains(BlockPos pos) {
            return Math.abs(pos.getY() - center.getY()) <= radius / 2
                    && Math.abs(pos.getX() - center.getX()) <= radius
                    && Math.abs(pos.getZ() - center.getZ()) <= radius;
        }
    }

    // Publish immutable tiles to mesh workers. Only the level thread updates the index.
    private static final int TILE_SHIFT = 6;
    private volatile Long2ObjectOpenHashMap<Area[]> tiles = new Long2ObjectOpenHashMap<>();

    public boolean covers(BlockPos pos) {
        var snapshot = tiles;
        if (snapshot.isEmpty()) return false;
        var areas = snapshot.get(ChunkPos.asLong(pos.getX() >> TILE_SHIFT, pos.getZ() >> TILE_SHIFT));
        if (areas == null) return false;
        for (var area : areas) if (area.contains(pos)) return true;
        return false;
    }

    public void update(BlockPos pos, int oldRadius, int radius) {
        if (oldRadius == radius) return;
        var next = tiles.clone();
        if (oldRadius > 0) change(next, new Area(pos, oldRadius), false);
        if (radius > 0) change(next, new Area(pos.immutable(), radius), true);
        tiles = next;
    }

    public void restore(java.util.Map<BlockPos, Integer> lights) {
        var next = new Long2ObjectOpenHashMap<Area[]>();
        lights.forEach((pos, radius) -> change(next, new Area(pos, radius), true));
        tiles = next;
    }

    private static void change(Long2ObjectOpenHashMap<Area[]> next, Area area, boolean add) {
        var pos = area.center();
        int radius = area.radius();
        int lastX = (pos.getX() + radius) >> TILE_SHIFT;
        int lastZ = (pos.getZ() + radius) >> TILE_SHIFT;
        for (int x = (pos.getX() - radius) >> TILE_SHIFT; x <= lastX; x++) {
            for (int z = (pos.getZ() - radius) >> TILE_SHIFT; z <= lastZ; z++) {
                long key = ChunkPos.asLong(x, z);
                var old = next.get(key);
                if (add) {
                    var updated = old == null ? new Area[1] : Arrays.copyOf(old, old.length + 1);
                    updated[updated.length - 1] = area;
                    next.put(key, updated);
                } else if (old != null) {
                    var updated = Arrays.stream(old).filter(other -> !other.center().equals(pos)).toArray(Area[]::new);
                    if (updated.length == 0) next.remove(key);
                    else next.put(key, updated);
                }
            }
        }
    }
}
