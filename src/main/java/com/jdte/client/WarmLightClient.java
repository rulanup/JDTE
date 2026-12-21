package com.jdte.client;

import com.jdte.common.manager.WarmLightSettings;
import com.jdte.common.manager.WarmLightIndex;
import com.jdte.common.network.data.WarmLightPayload;
import com.jdte.common.network.data.WarmLightRangePayload;
import com.jdte.setup.JDTEItems;
import it.unimi.dsi.fastutil.longs.LongLinkedOpenHashSet;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.SectionPos;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.InputEvent;
import net.neoforged.neoforge.event.level.LevelEvent;
import net.neoforged.neoforge.network.PacketDistributor;

public final class WarmLightClient {
    private static final Map<BlockPos, WarmLightSettings> LIGHTS = new HashMap<>();
    private static final LongLinkedOpenHashSet DIRTY = new LongLinkedOpenHashSet();

    public static void open(BlockPos pos, net.minecraft.world.level.block.state.BlockState state) {
        Minecraft.getInstance().setScreen(new com.jdte.client.screens.WarmLightScreen(pos, state));
    }

    public static void scroll(InputEvent.MouseScrollingEvent event) {
        var mc = Minecraft.getInstance();
        if (event.isCanceled() || mc.screen != null || mc.player == null || !mc.player.isShiftKeyDown()
                || event.getScrollDeltaY() == 0 || !mc.player.getMainHandItem().is(JDTEItems.WARM_LIGHT_TORCH.get())) return;
        PacketDistributor.sendToServer(new WarmLightRangePayload(event.getScrollDeltaY() > 0));
        event.setCanceled(true);
    }

    public static void unload(LevelEvent.Unload event) {
        if (event.getLevel() instanceof ClientLevel) {
            LIGHTS.clear();
            DIRTY.clear();
        }
    }

    public static void apply(WarmLightPayload payload) {
        var mc = Minecraft.getInstance();
        var level = mc.level;
        if (level == null || !level.dimension().location().equals(payload.dimension())) return;
        var index = WarmLightIndex.of(level);
        payload.lights().forEach((pos, settings) -> {
            var old = LIGHTS.getOrDefault(pos, WarmLightSettings.OFF);
            if (settings.equals(old) || !settings.valid()) return;
            if (settings.radius() == 0) LIGHTS.remove(pos);
            else LIGHTS.put(pos, settings);
            if (payload.lights().size() == 1) index.update(pos, old, settings);
            if (mc.player != null) invalidate(level, pos, Math.max(old.radius(), settings.radius()), mc.player.blockPosition(), mc.options.getEffectiveRenderDistance());
        });
        if (payload.lights().size() > 1) index.restore(LIGHTS);
    }

    private static void invalidate(ClientLevel level, BlockPos pos, int radius, BlockPos eye, int view) {
        int cx = eye.getX() >> 4;
        int cz = eye.getZ() >> 4;
        int x0 = Math.max(cx - view, (pos.getX() - radius - 1) >> 4);
        int x1 = Math.min(cx + view, (pos.getX() + radius + 1) >> 4);
        int z0 = Math.max(cz - view, (pos.getZ() - radius - 1) >> 4);
        int z1 = Math.min(cz + view, (pos.getZ() + radius + 1) >> 4);
        int y0 = Math.max(level.getMinSection(), (pos.getY() - radius / 2 - 1) >> 4);
        int y1 = Math.min(level.getMaxSection() - 1, (pos.getY() + radius / 2 + 1) >> 4);
        for (int x = x0; x <= x1; x++) {
            for (int z = z0; z <= z1; z++) {
                var chunk = level.getChunkSource().getChunkNow(x, z);
                if (chunk == null) continue;
                for (int y = y0; y <= y1; y++) {
                    if (chunk.getSection(level.getSectionIndexFromSectionY(y)).hasOnlyAir()) continue;
                    long section = SectionPos.asLong(x, y, z);
                    if (Math.abs(x - cx) <= 2 && Math.abs(z - cz) <= 2 && Math.abs(y - (eye.getY() >> 4)) <= 2) {
                        DIRTY.addAndMoveToFirst(section);
                    } else DIRTY.add(section);
                }
            }
        }
    }

    public static void tick(ClientTickEvent.Post event) {
        if (DIRTY.isEmpty()) return;
        var mc = Minecraft.getInstance();
        if (mc.level == null) return;
        for (int i = 0; i < 48 && !DIRTY.isEmpty(); i++) {
            long key = DIRTY.removeFirstLong();
            int x = SectionPos.x(key);
            int z = SectionPos.z(key);
            if (mc.level.getChunkSource().getChunkNow(x, z) != null) {
                mc.levelRenderer.setSectionDirty(x, SectionPos.y(key), z);
            }
        }
    }
}
