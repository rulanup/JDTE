package com.jdte.common.worldgen;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.EmptyBlockGetter;
import net.minecraft.world.level.block.StairBlock;

import java.util.Arrays;

/** One short-lived 16 by 16 column. Overlapping architectural fills collapse to a single final write per voxel. */
public final class GelRuinsCanvas {
    private final int minX;
    private final int minZ;
    private final GelRuinsPlan.Voxel[] voxels = new GelRuinsPlan.Voxel[16 * 16 * (GelRuinsPlan.MAX_Y - GelRuinsPlan.MIN_Y + 1)];

    public GelRuinsCanvas(int tileX, int tileZ) {
        minX = tileX * 16;
        minZ = tileZ * 16;
    }

    public void draw(GelRuinsPlan.Fill fill) {
        int x1 = Math.max(minX, fill.x1()), x2 = Math.min(minX + 15, fill.x2());
        int z1 = Math.max(minZ, fill.z1()), z2 = Math.min(minZ + 15, fill.z2());
        if (x1 > x2 || z1 > z2) return;
        for (int y = fill.y1(); y <= fill.y2(); y++) for (int z = z1; z <= z2; z++) {
            int start = index(x1 - minX, y, z - minZ);
            Arrays.fill(voxels, start, start + x2 - x1 + 1, fill.voxel());
        }
    }

    // Four by four fixed probes per storey, after overlay placement. No world scan or ticking lights.
    void illuminateFloors() {
        for (int y : new int[]{-12, 0, 16, 20, 28, 32, 48, 61, 73}) {
            for (int z=2;z<16;z+=4) for (int x=2;x<16;x+=4) {
                var floor = at(x,y,z);
                if (floor == null || floor.data()!=null || floor.light()>0) continue;
                var above = at(x,y+1,z);
                if (above!=null && !above.state().isAir()) continue;
                var state = floor.state();
                if (state.isAir() || !state.isCollisionShapeFullBlock(EmptyBlockGetter.INSTANCE, BlockPos.ZERO)
                        || state.hasBlockEntity() || state.isRandomlyTicking()
                        || state.getBlock() instanceof StairBlock) continue;
                voxels[index(x,y,z)] = new GelRuinsPlan.Voxel(state, floor.skin(), 15, null, false);
            }
        }
    }

    private static int index(int x, int y, int z) { return ((y - GelRuinsPlan.MIN_Y) * 16 + z) * 16 + x; }
    public GelRuinsPlan.Voxel at(int x, int y, int z) { return voxels[index(x, y, z)]; }
}
