package com.jdte.client.screens;

import com.jdte.common.blockentities.GooControllerBE;
import com.jdte.common.blockentities.GooRoute;
import com.jdte.common.blockentities.GooWire;
import java.util.List;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.Blocks;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

final class GooGraphTest {
    private static GooControllerBE.Row row(int i) {
        return new GooControllerBE.Row(BlockPos.ZERO.east(i), Blocks.BARREL, GooRoute.DEFAULT, 63, false,
                false, false, new GooControllerBE.Label(i,"",0),0);
    }

    private static GooWire wire(int i,int j) {
        return new GooWire(row(i).pos(),row(j).pos(),GooRoute.Medium.ITEM,null,null,List.of());
    }

    @Test void layerBranchesAndFeedback() {
        var graph = new GooGraph(List.of(row(1),row(2),row(3),row(4),row(5)),
                List.of(wire(1,2),wire(2,3),wire(3,4),wire(4,2),wire(1,5)));
        var map=graph.arrange(false);
        assertEquals(5,map.size());
        assertTrue(map.get(row(4).pos()).x > map.get(row(2).pos()).x);
        assertEquals(Set.of(row(2).pos(),row(3).pos(),row(4).pos()),graph.walk(List.of(row(2).pos()),true));
        assertEquals(4,graph.walk(List.of(row(4).pos()),false).size());
        assertEquals(5,graph.arrange(true).values().stream().map(p->p.x).distinct().count());
    }

    @Test void largeGraphRemainsBounded() {
        var rows=new java.util.ArrayList<GooControllerBE.Row>();
        var wires=new java.util.ArrayList<GooWire>();
        for (int i=0;i<1024;i++) {
            rows.add(row(i));
            wires.add(wire(i,(i+1)%1024));
            wires.add(wire(i,(i+32)%1024));
        }
        var graph=new GooGraph(rows,wires);
        var map=graph.arrange(false);
        var index=new GooGraph.Obstacles(map.values());
        for (var wire:wires) {
            var path=GooGraph.route(map.get(wire.from()),map.get(wire.to()),index,0);
            assertTrue(path.points().size()<=6);
        }
        assertEquals(1024,graph.walk(Set.of(BlockPos.ZERO),true).size());
    }

    @Test void detourAvoidsIntermediateDevice() {
        var a=new GooGraph.Point(-176,0);
        var b=new GooGraph.Point(176,0);
        var path=GooGraph.route(a,b,List.of(a,b,new GooGraph.Point(0,0)),1);
        assertTrue(path.badge().y < -22 || path.badge().y > 42);
        for (int i=1;i<path.points().size();i++) {
            var p=path.points().get(i-1);
            var q=path.points().get(i);
            assertTrue(p.x==q.x || p.y==q.y);
            assertTrue(Math.max(p.x,q.x)<-50 || Math.min(p.x,q.x)>50 || Math.max(p.y,q.y)<-22 || Math.min(p.y,q.y)>42);
        }
    }
}
