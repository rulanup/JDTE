package com.jdte.common.worldgen;

import org.junit.jupiter.api.Test;
import java.util.HashSet;
import static org.junit.jupiter.api.Assertions.*;

class GelRuinsSelectionsTest {
    @Test void specimenWeightsFavorCommonResourcesAndExcludeBosses() {
        assertEquals(1000, GelRuinsSelections.MINERALS.stream().mapToInt(GelRuinsSelections.Sample::weight).sum());
        assertEquals(1000, GelRuinsSelections.BIOLOGICAL.stream().mapToInt(GelRuinsSelections.Sample::weight).sum());
        int coal = 0, diamonds = 0, debris = 0;
        for (int i = 0; i < 1000; i++) {
            String sample = GelRuinsSelections.sample(GelRuinsSelections.MINERALS, i).id();
            if (sample.equals("coal_ore")) coal++;
            if (sample.equals("diamond_ore")) diamonds++;
            if (sample.equals("ancient_debris")) debris++;
            assertFalse(GelRuinsSelections.sample(GelRuinsSelections.BIOLOGICAL, i).id().matches("wither|ender_dragon|elder_guardian"));
        }
        assertEquals(200, coal);
        assertEquals(20, diamonds);
        assertEquals(5, debris);
    }

    @Test void hiddenRoomsHaveThreeToFiveDistinctLocationsAndStayStable() {
        var counts = new HashSet<Integer>();
        for (long seed = -100; seed < 100; seed++) {
            int count = 0;
            for (int i = 0; i < 5; i++) {
                if (GelRuinsSelections.hidden(seed, i)) count++;
                assertEquals(GelRuinsSelections.hidden(seed, i), GelRuinsSelections.hidden(seed, i));
            }
            assertTrue(count >= 3 && count <= 5);
            counts.add(count);
        }
        assertEquals(java.util.Set.of(3, 4, 5), counts);
    }

    @Test void farmsMatchDimensionProbabilitiesAndSoilTiers() {
        int[] totals = new int[3];
        for (var variant : GelRuinsVariant.values()) {
            int full = 0, partial = 0;
            for (int roll = 0; roll < 100; roll++) {
                int size = variant.farmSize(roll);
                if (size == 64) full++;
                if (size == 16) partial++;
            }
            totals[variant.ordinal()] = full + partial;
        }
        assertArrayEquals(new int[]{85, 60, 70}, totals);
        var soils = new java.util.HashMap<String, Integer>();
        for (int i = 0; i < 100; i++) soils.merge(GelRuinsSelections.soil(i, 0), 1, Integer::sum);
        assertEquals(40, soils.get("justdirethings:goosoil_tier1"));
        assertEquals(30, soils.get("jdte:rockmarrow_soil"));
        assertEquals(18, soils.get("jdte:embercalyx_soil"));
        assertEquals(7, soils.get("justdirethings:goosoil_tier3"));
        assertEquals(4, soils.get("jdte:starpendant_soil"));
        assertEquals(1, soils.get("jdte:dusktide_soil"));
    }
}
