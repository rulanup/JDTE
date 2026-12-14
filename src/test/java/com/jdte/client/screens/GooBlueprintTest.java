package com.jdte.client.screens;

import com.jdte.common.blockentities.*;
import com.jdte.common.blockentities.GooControllerBE.Row;
import com.jdte.common.blockentities.GooRoute.Medium;
import java.util.List;
import java.util.Set;
import java.nio.file.Path;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.Blocks;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import static org.junit.jupiter.api.Assertions.*;

class GooBlueprintTest {
    private static Row device(int n,GooRoute route) {
        return new Row(BlockPos.ZERO.east(n),Blocks.BARREL,route,63,true,false,false,
                new GooControllerBE.Label(n,"",0),0);
    }

    @Test void portableRoutesAndIsolatedChannels(@TempDir Path temp) throws Exception {
        var a=device(1,GooRoute.DEFAULT.withChannel(Medium.ITEM,true,1));
        var b=device(2,GooRoute.DEFAULT.withChannel(Medium.ITEM,false,1));
        var x=device(3,GooRoute.DEFAULT);
        var y=device(4,GooRoute.DEFAULT);
        var rows=List.of(a,b,x,y);
        var filter=GooFilter.exact(List.of(ResourceLocation.parse("minecraft:apple")));
        var wire=new GooWire(a.pos(),b.pos(),Medium.ITEM,null,null,filter);
        var boundary=new GooWire(b.pos(),x.pos(),Medium.ITEM,null,null,filter);
        var captured=GooBlueprint.capture("苹果",rows,List.of(wire,boundary),Set.of(a.pos(),b.pos()));
        var path=temp.resolve("lines.nbt");
        GooBlueprint.save(path,List.of(captured));
        var bp=GooBlueprint.load(path).getFirst();
        assertEquals(captured,bp);
        var mapped=bp.map(List.of(x,y),rows,List.of(wire));
        assertEquals("",mapped.issue());
        assertEquals(List.of(new GooWire(x.pos(),y.pos(),Medium.ITEM,null,null,filter)),mapped.links());
        assertEquals(2,mapped.routes().get(x.pos()).output().channel());
        assertEquals(2,mapped.routes().get(y.pos()).input().channel());
        assertEquals("occupied",bp.map(List.of(x,y),rows,List.of(boundary)).issue());
        assertEquals("duplicate",bp.map(List.of(x,x),rows,List.of()).issue());
    }
}
