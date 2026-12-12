package com.jdte.common.manager;

import com.jdte.common.blockentities.TerrainGooBE;
import com.jdte.common.blocks.TerrainGooBlock;
import com.jdte.common.blocks.TerrainGooBlock.Habitat;
import com.jdte.common.region.RegionChunkIndex;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.event.entity.living.MobSpawnEvent;
import net.neoforged.neoforge.event.level.LevelEvent;

public final class TerrainGooManager {
    private static final RegionChunkIndex<TerrainGooBE, TerrainGooBE> FIELDS = new RegionChunkIndex<>();

    private TerrainGooManager() {}

    public static void register(ServerLevel level, TerrainGooBE goo) {
        FIELDS.add(level, goo, goo, new AABB(goo.getBlockPos()).inflate(
                TerrainGooBlock.RADIUS, TerrainGooBlock.HEIGHT_RADIUS, TerrainGooBlock.RADIUS));
    }

    public static void remove(ServerLevel level, TerrainGooBE goo) { FIELDS.remove(level, goo); }

    public static void onLevelUnload(LevelEvent.Unload event) { FIELDS.clear(event.getLevel()); }

    public static boolean covers(Level level, BlockPos pos, Habitat habitat) {
        for (var goo : FIELDS.entriesAt(level, pos.getX(), pos.getZ())) {
            BlockPos center = goo.getBlockPos();
            if (!goo.isRemoved() && goo.getBlockState().getValue(TerrainGooBlock.HABITAT) == habitat
                    && Math.abs(center.getX() - pos.getX()) <= TerrainGooBlock.RADIUS
                    && Math.abs(center.getZ() - pos.getZ()) <= TerrainGooBlock.RADIUS
                    && Math.abs(center.getY() - pos.getY()) <= TerrainGooBlock.HEIGHT_RADIUS) return true;
        }
        return false;
    }

    public static void onSpawn(MobSpawnEvent.PositionCheck event) {
        var mob = event.getEntity();
        if (event.getSpawnType() == MobSpawnType.NATURAL && mob.getType().getCategory() == MobCategory.MONSTER
                && covers(mob.level(), mob.blockPosition(), Habitat.MYCELIUM)) {
            event.setResult(MobSpawnEvent.PositionCheck.Result.FAIL);
        }
    }
}
