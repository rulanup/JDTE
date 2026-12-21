package com.jdte.common.region;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerPlayer;

public final class GooBoundaryHelper {
    private GooBoundaryHelper() {}

    public static void show(ServerPlayer viewer, BlockPos center, int radius, int verticalRadius) {
        for (int x = -radius; x <= radius + 1; x++) {
            for (int z = -radius; z <= radius + 1; z++) {
                boolean edgeX = x == -radius || x == radius + 1;
                boolean edgeZ = z == -radius || z == radius + 1;
                if (!edgeX && !edgeZ) continue;
                for (int y = -verticalRadius; y <= verticalRadius + 1; y++) {
                    if (edgeX && edgeZ || y == -verticalRadius || y == verticalRadius + 1) {
                        viewer.serverLevel().sendParticles(viewer, ParticleTypes.END_ROD, false,
                                center.getX() + x, center.getY() + y, center.getZ() + z, 1, 0, 0, 0, 0);
                    }
                }
            }
        }
    }
}
