package com.jdte.common.manager;

import com.jdte.JDTE;
import com.jdte.setup.JDTEAttachments;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.chunk.LevelChunk;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.level.ChunkEvent;
import net.neoforged.neoforge.event.tick.LevelTickEvent;

@EventBusSubscriber(modid = JDTE.MODID)
public final class GooFlowEvents {
    @SubscribeEvent
    public static void load(ChunkEvent.Load event) { onChunk(event); }

    @SubscribeEvent
    public static void unload(ChunkEvent.Unload event) { onChunk(event); }

    private static void onChunk(ChunkEvent event) {
        if (event.getLevel() instanceof ServerLevel server && event.getChunk() instanceof LevelChunk chunk
                && chunk.hasData(JDTEAttachments.GOO_FLOWS)) {
            GooFlowManager.get(server).chunkChanged(chunk, event instanceof ChunkEvent.Load);
        }
    }

    @SubscribeEvent
    public static void tick(LevelTickEvent.Post event) {
        if (event.getLevel() instanceof ServerLevel server && server.hasData(JDTEAttachments.GOO_RUNTIME)) {
            GooFlowManager.get(server).tick(server);
        }
    }
}
