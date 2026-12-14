package com.jdte.common.blockentities;

import java.util.List;
import net.minecraft.core.BlockPos;
import org.junit.jupiter.api.Test;
import static com.jdte.common.blockentities.GooRoute.Medium.*;
import static org.junit.jupiter.api.Assertions.*;

class GooTrafficTest {
    @Test void directAndSharedAreSeparateAndExpire() {
        var metrics=new GooTraffic();
        var wire=new GooWire(BlockPos.ZERO,BlockPos.ZERO.east(),FLUID,null,null,List.of());
        var meter=metrics.bind(wire);
        var links=List.of(wire);
        meter.add(15,750);
        meter.add(19,250);
        meter.add(20,80);
        metrics.add(ITEM,3,17,2_000_000_000L);
        metrics.add(ITEM,3,18,2_000_000_000L);
        var sample=metrics.snapshot(20,links);
        assertEquals(1_000L,sample.get(GooTraffic.direct(0)));
        assertEquals(4_000_000_000L,sample.get(GooTraffic.channel(ITEM,3)));
        assertSame(sample,metrics.snapshot(30,links));
        assertEquals(80L,metrics.snapshot(40,links).get(GooTraffic.direct(0)));
        meter.offer(55);
        assertEquals(-1L,metrics.snapshot(60,links).get(GooTraffic.direct(0)));
        assertTrue(metrics.snapshot(80,links).isEmpty());
    }

    @Test void totalsSaturate() {
        var meter=new GooTraffic.Meter();
        meter.add(0,Long.MAX_VALUE-1);
        meter.add(1,500);
        assertEquals(Long.MAX_VALUE,meter.rate(20));
    }
}
