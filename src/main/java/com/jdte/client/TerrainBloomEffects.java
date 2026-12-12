package com.jdte.client;

import com.jdte.common.network.data.TerrainBloomPayload;
import com.jdte.common.region.TerrainInfectionHelper;
import net.minecraft.client.Minecraft;
import net.minecraft.core.particles.DustColorTransitionOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.core.BlockPos;
import org.joml.Vector3f;

public final class TerrainBloomEffects {
    private TerrainBloomEffects() {}

    public static void show(TerrainBloomPayload pulse) {
        var mc = Minecraft.getInstance();
        var level = mc.level;
        if (level == null || pulse.start() < 0 || pulse.start() + pulse.heights().size() > 256 || !level.hasChunkAt(pulse.carrier())
                || mc.player == null || mc.player.distanceToSqr(pulse.carrier().getCenter()) > 96 * 96) return;
        var chunk = new ChunkPos(pulse.carrier());
        int rgb = pulse.color();
        var color = new Vector3f((rgb >> 16 & 255) / 255f, (rgb >> 8 & 255) / 255f, (rgb & 255) / 255f);
        var dust = new DustColorTransitionOptions(new Vector3f(.72f, .94f, 1f), color, 1.2f);
        for (int i = pulse.start(); i < pulse.start() + pulse.heights().size(); i++) {
            int column = TerrainInfectionHelper.column(i);
            int x = chunk.getMinBlockX() + (column & 15), z = chunk.getMinBlockZ() + (column >> 4);
            var pos = new BlockPos(x, pulse.heights().get(i - pulse.start()), z);
            var state = level.getBlockState(pos);
            if (state.isAir()) continue;
            var shape = state.getShape(level, pos);
            double y = pos.getY() + (shape.isEmpty() ? 1 : shape.bounds().maxY);
            int dx = 2 * (column & 15) - 15;
            int dz = 2 * (column >> 4) - 15;
            GooSpreadRenderer.bloom(pos, y, dx, dz, rgb, level.getGameTime());
            double angle = i * 2.4;
            for (int arc = 0; arc < 2; arc++, angle += .8) {
                level.addParticle(dust, x + .5 + .42 * Math.cos(angle), y + .12 + arc * .16,
                        z + .5 + .42 * Math.sin(angle), 0, .025, 0);
            }
            level.addParticle(ParticleTypes.END_ROD, x + .5, y + .25, z + .5, .008 * Math.cos(angle), .06, .008 * Math.sin(angle));
        }
    }
}
