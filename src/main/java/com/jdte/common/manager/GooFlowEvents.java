package com.jdte.common.manager;

import com.jdte.JDTE;
import com.jdte.setup.JDTEAttachments;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.phys.HitResult;
import com.jdte.setup.JDTEFluids;
import com.jdte.common.fluid.GooFluid;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.fluids.FluidUtil;
import net.minecraft.world.level.chunk.LevelChunk;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.level.ChunkEvent;
import net.neoforged.neoforge.event.tick.LevelTickEvent;

@EventBusSubscriber(modid = JDTE.MODID)
public final class GooFlowEvents {
    @SubscribeEvent
    public static void load(ChunkEvent.Load event) {
        onChunk(event);
        if (event.getLevel() instanceof ServerLevel && event.getChunk() instanceof LevelChunk chunk)
            com.jdte.common.blocks.GlowCoating.restore(chunk);
    }

    @SubscribeEvent
    public static void unload(ChunkEvent.Unload event) { onChunk(event); }

    private static void onChunk(ChunkEvent event) {
        if (event.getLevel() instanceof ServerLevel server && event.getChunk() instanceof LevelChunk chunk
                && chunk.hasData(JDTEAttachments.GOO_FLOWS)) {
            GooFlowManager.get(server).chunkChanged(chunk, event instanceof ChunkEvent.Load);
        }
    }

    @SubscribeEvent
    public static void fuelSource(PlayerInteractEvent.RightClickItem event) {
        if (!event.getItemStack().is(JDTEFluids.LIFE_FLUID_BUCKET.get())) return;
        var player = event.getEntity();
        var level = player.level();
        var start = player.getEyePosition();
        var end = start.add(player.getLookAngle().scale(player.blockInteractionRange()));
        var hit = level.clip(new ClipContext(start, end, ClipContext.Block.OUTLINE, ClipContext.Fluid.SOURCE_ONLY, player));
        var pos = hit.getBlockPos();
        if (hit.getType() != HitResult.Type.BLOCK || !level.getBlockState(pos).is(GooFluid.LIFE.block.get())
                || !level.mayInteract(player, pos)) return;
        if (!level.isClientSide) FluidUtil.interactWithFluidHandler(player, event.getHand(), level, pos, hit.getDirection());
        event.setCancellationResult(InteractionResult.sidedSuccess(level.isClientSide));
        event.setCanceled(true);
    }

    @SubscribeEvent
    public static void tick(LevelTickEvent.Post event) {
        if (event.getLevel() instanceof ServerLevel server && server.hasData(JDTEAttachments.GOO_RUNTIME)) {
            GooFlowManager.get(server).tick(server);
        }
    }
}
