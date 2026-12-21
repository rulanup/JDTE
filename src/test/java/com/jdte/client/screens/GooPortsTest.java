package com.jdte.client.screens;

import com.jdte.common.blockentities.GooControllerBE;
import com.jdte.common.blockentities.GooFilter;
import com.jdte.common.blockentities.GooProfile;
import com.jdte.common.blockentities.GooProfile.Material;
import com.jdte.common.blockentities.GooRoute;
import com.jdte.common.blockentities.GooWire;
import java.util.List;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.Blocks;
import org.junit.jupiter.api.Test;
import static com.jdte.common.blockentities.GooRoute.Medium.*;
import static org.junit.jupiter.api.Assertions.*;

final class GooPortsTest {
    private static final ResourceLocation HYDROGEN = ResourceLocation.parse("mekanism:hydrogen");
    private static final ResourceLocation OXYGEN = ResourceLocation.parse("mekanism:oxygen");
    private static final ResourceLocation WATER = ResourceLocation.parse("minecraft:water");
    private static final BlockPos TANK = BlockPos.ZERO, SEPARATOR = TANK.east(), BURNER = TANK.east(2);

    private static GooControllerBE.Row row(BlockPos pos, Material... samples) {
        return new GooControllerBE.Row(pos, Blocks.BARREL, GooRoute.DEFAULT, 0xffffff, false, false, false,
                new GooControllerBE.Label(1, "", 0), 0, new GooProfile(0, 0, 0, List.of(samples)));
    }

    private static GooWire wire(BlockPos from, BlockPos to, GooRoute.Medium medium, ResourceLocation id) {
        return new GooWire(from, to, medium, null, null, id == null ? GooFilter.EMPTY : GooFilter.resource(id));
    }

    @Test void everyMaterialGetsItsOwnConnector() {
        var water = wire(TANK, SEPARATOR, FLUID, WATER);
        var hydrogen = wire(SEPARATOR, BURNER, CHEMICAL, HYDROGEN);
        var ports = new GooPorts(row(SEPARATOR, new Material(CHEMICAL, HYDROGEN, 4), new Material(CHEMICAL, OXYGEN, 8)),
                List.of(hydrogen), List.of(water));
        assertEquals(List.of(WATER), ports.rows.stream().filter(p -> p.kind() == GooPorts.Kind.INPUT).map(GooPorts.Port::material).map(Material::id).toList());
        assertEquals(List.of(HYDROGEN, OXYGEN), ports.rows.stream().filter(p -> p.kind() == GooPorts.Kind.OUTPUT).map(GooPorts.Port::material).map(Material::id).toList());
        int in = ports.entry(water);
        int first = ports.exit(hydrogen);
        int second = ports.exit(wire(SEPARATOR, BURNER, CHEMICAL, OXYGEN));
        assertEquals(3, List.of(in, first, second).stream().distinct().count());
        assertTrue(GooPorts.dy(second) - GooPorts.dy(first) >= 12, "Connectors overlap");
        assertTrue(GooPorts.dy(second) < ports.low());
    }

    @Test void filteredLinkKeepsItsPortWhileTheMachineIsEmpty() {
        var hydrogen = wire(SEPARATOR, BURNER, CHEMICAL, HYDROGEN);
        var ports = new GooPorts(row(SEPARATOR), List.of(hydrogen), List.of());
        assertEquals(4, ports.exit(hydrogen));
    }

    @Test void unfilteredAndCompoundLinksUseTheSharedPort() {
        var any = wire(TANK, SEPARATOR, FLUID, null);
        var two = new GooWire(TANK, SEPARATOR, ITEM, null, null,
                List.of(ResourceLocation.parse("minecraft:coal"), ResourceLocation.parse("minecraft:raw_iron")));
        assertNull(GooPorts.material(any));
        assertNull(GooPorts.material(two));
        var ports = new GooPorts(row(SEPARATOR), List.of(), List.of(any, two));
        assertEquals(4, ports.rows.size());
        assertEquals(ports.medium(ITEM), ports.entry(two));
        assertEquals(ports.medium(FLUID), ports.entry(any));
        assertTrue(GooPorts.dy(-1) < 0);
        assertEquals(new GooPorts(row(TANK), List.of(), List.of()).low(), ports.low());
    }

    @Test void linksLeaveAndEnterAtTheirOwnPorts() {
        var a = new GooGraph.Point(0, 0);
        var b = new GooGraph.Point(GooGraph.WIDTH, 0);
        var nodes = Map.of(TANK, a, SEPARATOR, b);
        var index = new GooGraph.Obstacles(nodes, pos -> 80);
        var upper = GooGraph.route(new GooGraph.Anchor(a, GooPorts.dy(0), 80), new GooGraph.Anchor(b, GooPorts.dy(1), 80), index, 0).points();
        var lower = GooGraph.route(new GooGraph.Anchor(a, GooPorts.dy(1), 80), new GooGraph.Anchor(b, GooPorts.dy(0), 80), index, 0).points();
        assertEquals(GooPorts.dy(0), upper.getFirst().y);
        assertEquals(GooPorts.dy(1), upper.getLast().y);
        assertNotEquals(upper.getFirst().y, lower.getFirst().y);
        for (var path : List.of(upper, lower)) for (int i = 1; i < path.size(); i++)
            assertTrue(path.get(i - 1).x == path.get(i).x || path.get(i - 1).y == path.get(i).y);
    }

    @Test void tallNodesAreSpacedAndAvoided() {
        var rows = List.of(row(TANK), row(SEPARATOR), row(BURNER));
        var graph = new GooGraph(rows, List.of(wire(TANK, SEPARATOR, FLUID, null), wire(TANK, BURNER, FLUID, null)));
        var map = graph.arrange(false, pos -> 140);
        int gap = Math.abs(map.get(SEPARATOR).y - map.get(BURNER).y);
        assertTrue(gap >= 140 + 22 + 30, "Tall nodes overlap: " + gap);
        // A segment through the lower half of a tall node is blocked, though it clears a default one.
        var tall = new GooGraph.Obstacles(Map.of(TANK, new GooGraph.Point(0, 0)), pos -> 140);
        var plain = new GooGraph.Obstacles(List.of(new GooGraph.Point(0, 0)));
        assertFalse(tall.clear(-100, 100, 100, 100));
        assertTrue(plain.clear(-100, 100, 100, 100));
    }

    @Test void materialColoursStayReadable() {
        // Grey stone with a few saturated specks reads as the speck colour (pixels are ABGR).
        int ore = GooPorts.average(4, 4, (x, y) -> x == 0 && y == 0 ? 0xff2020e0 : 0xff808080);
        assertTrue((ore >> 16 & 255) > (ore & 255) + 40, Integer.toHexString(ore));
        assertEquals(0xffffff, GooPorts.average(2, 2, (x, y) -> 0));
        int dark = GooPorts.legible(0x101830);
        assertEquals(0xff, dark >>> 24);
        assertTrue(Math.max(dark >> 16 & 255, Math.max(dark >> 8 & 255, dark & 255)) >= 160);
        assertEquals(0xff33ccff, GooPorts.legible(0x33ccff));
    }
}
