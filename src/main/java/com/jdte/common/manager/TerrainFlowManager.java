package com.jdte.common.manager;

import com.jdte.common.blockentities.TerrainGooBE;
import com.jdte.common.fluid.GooChunkData;
import com.jdte.setup.JDTEAttachments;
import com.jdte.setup.JDTEDataComponents;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.chunk.LevelChunk;

final class TerrainFlowManager {
    private record Job(BlockPos carrier, GooChunkData.Source source) {}
    private final Map<ChunkPos, Job> jobs = new LinkedHashMap<>();

    void enter(ServerLevel level, BlockPos pos, GooChunkData.Source source) {
        var biome = source.contents().get(JDTEDataComponents.BIOME_SAMPLE.get());
        if (biome == null) return;
        var chunk = level.getChunkAt(pos);
        if (jobs.containsKey(chunk.getPos())) return;
        var data = chunk.getData(JDTEAttachments.GOO_FLOWS);
        if (!biome.equals(data.biome)) {
            data.biome = biome;
            data.progress = 0;
            chunk.setUnsaved(true);
        }
        if (data.progress < 256) jobs.put(chunk.getPos(), new Job(pos, source));
    }

    void unload(LevelChunk chunk) { jobs.remove(chunk.getPos()); }

    void tick(ServerLevel level) {
        if (jobs.isEmpty() || level.getGameTime() % 8 != 0) return;
        int count = Math.min(8, jobs.size());
        for (int i = 0; i < count && GooInfectionBudget.TERRAIN.admit(level); i++) {
            var key = jobs.keySet().iterator().next();
            var job = jobs.remove(key);
            var chunk = level.getChunkSource().getChunkNow(key.x, key.z);
            if (chunk == null || !chunk.hasData(JDTEAttachments.GOO_FLOWS) || job.source().expires() <= level.getGameTime()) continue;
            var data = chunk.getData(JDTEAttachments.GOO_FLOWS);
            var contents = job.source().contents();
            if (data.biome == null || !data.biome.equals(contents.get(JDTEDataComponents.BIOME_SAMPLE.get()))) continue;
            List<net.minecraft.resources.ResourceLocation> palette = contents.getOrDefault(JDTEDataComponents.SURFACE_PALETTE.get(), List.of());
            data.progress = TerrainGooBE.pulse(level, job.carrier(), data.biome, palette, data.progress);
            if (data.progress < 256) jobs.put(key, job);
        }
    }
}
