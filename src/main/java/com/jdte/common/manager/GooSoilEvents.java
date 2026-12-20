package com.jdte.common.manager;

import com.jdte.JDTE;
import com.jdte.setup.JDTEAttachments;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.chunk.LevelChunk;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.level.ChunkEvent;

@EventBusSubscriber(modid = JDTE.MODID)
public final class GooSoilEvents {
    @SubscribeEvent
    public static void load(ChunkEvent.Load event) {
        chunkChanged(event);
    }

    @SubscribeEvent
    public static void unload(ChunkEvent.Unload event) {
        chunkChanged(event);
    }

    private static void chunkChanged(ChunkEvent event) {
        if (event.getLevel() instanceof ServerLevel level && event.getChunk() instanceof LevelChunk chunk
                && level.hasData(JDTEAttachments.SOIL_FIELDS)) {
            GooSoilManager.get(level).chunkChanged(chunk.getPos().toLong());
        }
    }
}
