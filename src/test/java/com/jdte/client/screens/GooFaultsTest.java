package com.jdte.client.screens;

import com.jdte.common.blockentities.GooControllerBE.Label;
import com.jdte.common.blockentities.GooControllerBE.Row;
import com.jdte.common.blockentities.GooRoute;
import com.jdte.common.blockentities.GooTraffic;
import com.jdte.common.blockentities.GooWire;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.Blocks;
import org.junit.jupiter.api.Test;
import static com.jdte.common.blockentities.GooRoute.Medium.*;
import static org.junit.jupiter.api.Assertions.*;

class GooFaultsTest {
    private static Row row(int id, GooRoute route, int activity) {
        return new Row(BlockPos.ZERO.east(id), Blocks.BARREL, route, 0xfff, false, false, false,
                new Label(id, "", 0), activity);
    }

    @Test void distinguishIdleBlockedAndUnpowered() {
        var a = row(1, GooRoute.DEFAULT, 0);
        var b = row(2, GooRoute.DEFAULT, 4096);
        var item = new GooWire(a.pos(), b.pos(), ITEM, null, null, List.of());
        var power = new GooWire(a.pos(), b.pos(), ENERGY, null, null, List.of());
        var wires = List.of(item, power);
        var idle = new GooFaults(List.of(a, b), wires, key -> key == GooTraffic.direct(1) ? 40 : 0);
        assertTrue(idle.list.isEmpty());
        var faults = new GooFaults(List.of(a, b), wires, key -> key == GooTraffic.direct(0) ? -1 : 0);
        assertEquals("blocked", faults.on(item).key());
        assertEquals("no_power", faults.on(power).key());
        assertEquals(2, faults.at(b.pos()).size());
        assertEquals("lost_node", new GooFaults(List.of(b), wires, key -> 0).on(item).key());
    }

    @Test void hubsKeepMediaSeparateAndPreserveAcceleration() {
        var route = GooRoute.DEFAULT.boosted(true).withChannel(ITEM, true, 2);
        assertEquals(GooRoute.Mode.COMBINED, route.mode());
        var a = row(1, route, 0);
        var b = row(2, GooRoute.DEFAULT.withChannel(ENERGY, false, 2), 0);
        var faults = new GooFaults(List.of(a, b), List.of(), key -> 0);
        assertEquals("no_target", faults.on(a.pos(), ITEM, 2).key());
        assertEquals("no_source", faults.on(b.pos(), ENERGY, 2).key());
        var c = row(3, GooRoute.DEFAULT.withChannel(ITEM, false, 2), 0);
        var graph = new GooGraph(List.of(a, c), List.of());
        var layout = graph.layout(false, p -> 50);
        var hub = layout.hubs().get(new GooGraph.Bus(ITEM, 2));
        assertTrue(layout.devices().get(a.pos()).x < hub.x && hub.x < layout.devices().get(c.pos()).x);
        assertTrue(graph.walk(List.of(a.pos()), true).contains(c.pos()));
        assertTrue(new GooFaults(List.of(a, c), List.of(), key -> 0).list.isEmpty());
        assertEquals(GooRoute.Mode.ACCELERATE, route.withChannel(ITEM, true, 0).boosted(true).mode());
    }
}
