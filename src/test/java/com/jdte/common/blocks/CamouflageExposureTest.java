package com.jdte.common.blocks;

import java.util.HashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class CamouflageExposureTest {
    @Test void sectionRebuildsOnlyVisitNonOccludingFinishes() {
        var paint = new CamouflageData();
        var glass = ResourceLocation.withDefaultNamespace("glass");
        var brick = ResourceLocation.withDefaultNamespace("stone_bricks");
        for (int i=0;i<512;i++) paint.applySynced(new BlockPos(i%16,i/16,0).asLong(),brick);
        var at = new BlockPos(4,6,0);
        paint.applySynced(at.asLong(),glass);
        var seen = new HashMap<Long,ResourceLocation>();
        paint.forEachNonOccluding(seen::put);
        assertEquals(java.util.Map.of(at.asLong(),glass),seen);
        paint.applySynced(at.asLong(),brick);
        paint.forEachNonOccluding((k,id)->fail("Stale glass after repaint"));
        assertEquals(brick,paint.material(at));
        paint.applySynced(at.asLong(),glass);
        paint.applySynced(at.asLong(),null);
        paint.forEachNonOccluding((k,id)->fail("Stale glass after restoration"));
        assertNull(paint.material(at));
    }
}
