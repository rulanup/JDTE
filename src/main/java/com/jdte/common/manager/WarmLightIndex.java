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

    private record Area(BlockPos center, WarmLightSettings settings) {
        int lightAt(BlockPos pos) {
            int distance = Math.max(Math.abs(pos.getX() - center.getX()), Math.abs(pos.getZ() - center.getZ()));
            distance = Math.max(distance, Math.abs(pos.getY() - center.getY()) * 2);
            int radius = settings.radius();
            if (distance > radius) return 0;
            // Scale distance to the same box as uniform mode. The last lit layer has level one.
            return settings.falloff() ? settings.brightness() - distance * settings.brightness() / (radius + 1)
                    : settings.brightness();
        }
    }

    // Publish immutable tiles to mesh workers. Only the level thread updates the index.
    private static final int TILE_SHIFT = 6;
    private volatile Long2ObjectOpenHashMap<Area[]> tiles = new Long2ObjectOpenHashMap<>();

    public int lightAt(BlockPos pos, int light) {
        var snapshot = tiles;
        if (snapshot.isEmpty()) return light;
        var areas = snapshot.get(ChunkPos.asLong(pos.getX() >> TILE_SHIFT, pos.getZ() >> TILE_SHIFT));
        if (areas == null) return light;
        for (var area : areas) {
            light = Math.max(light, area.lightAt(pos));
            if (light == 15) break;
        }
        return light;
    }

    public void update(BlockPos pos, WarmLightSettings previous, WarmLightSettings settings) {
        if (previous.equals(settings)) return;
        var next = tiles.clone();
        if (previous.radius() > 0) change(next, new Area(pos, previous), false);
        if (settings.radius() > 0) change(next, new Area(pos.immutable(), settings), true);
        tiles = next;
    }

    public void restore(java.util.Map<BlockPos, WarmLightSettings> lights) {
        var next = new Long2ObjectOpenHashMap<Area[]>();
        lights.forEach((pos, settings) -> change(next, new Area(pos, settings), true));
        tiles = next;
    }

    private static void change(Long2ObjectOpenHashMap<Area[]> next, Area area, boolean add) {
        var pos = area.center();
        int radius = area.settings().radius();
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
