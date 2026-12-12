package com.jdte.client;

import com.jdte.common.network.data.TerrainBloomPayload;
import com.jdte.common.region.TerrainInfectionHelper;
import net.minecraft.client.Minecraft;
import net.minecraft.core.particles.DustColorTransitionOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.levelgen.Heightmap;
import org.joml.Vector3f;

public final class TerrainBloomEffects {
    private TerrainBloomEffects() {}

    public static void show(TerrainBloomPayload pulse) {
        var mc = Minecraft.getInstance();
        var level = mc.level;
        if (level == null || pulse.start() < 0 || pulse.start() > 248 || !level.hasChunkAt(pulse.carrier())
                || mc.player == null || mc.player.distanceToSqr(pulse.carrier().getCenter()) > 96 * 96) return;
        var chunk = new ChunkPos(pulse.carrier());
        int rgb = pulse.color();
        var color = new Vector3f((rgb >> 16 & 255) / 255f, (rgb >> 8 & 255) / 255f, (rgb & 255) / 255f);
        var dust = new DustColorTransitionOptions(new Vector3f(.72f, .94f, 1f), color, 1.2f);
        for (int i = pulse.start(); i < pulse.start() + 8; i++) {
            int column = TerrainInfectionHelper.column(i);
            int x = chunk.getMinBlockX() + (column & 15), z = chunk.getMinBlockZ() + (column >> 4);
            int y = level.getHeight(Heightmap.Types.OCEAN_FLOOR, x, z);
            double angle = i * 2.4;
            for (int arc = 0; arc < 4; arc++, angle += .8) {
                level.addParticle(dust, x + .5 + .42 * Math.cos(angle), y + .12 + arc * .16,
                        z + .5 + .42 * Math.sin(angle), 0, .025, 0);
            }
            level.addParticle(ParticleTypes.END_ROD, x + .5, y + .25, z + .5, .008 * Math.cos(angle), .06, .008 * Math.sin(angle));
        }
    }
}
