package com.jdte.common.worldgen;

import com.google.gson.*;
import com.mojang.serialization.JsonOps;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.storage.loot.LootTable;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class GelRuinsDataTest {
    private JsonObject read(String path) throws Exception {
        try (var stream = getClass().getResourceAsStream("/data/jdte/" + path)) {
            assertNotNull(stream, path);
            return JsonParser.parseReader(new InputStreamReader(stream, StandardCharsets.UTF_8)).getAsJsonObject();
        }
    }

    @Test void hiddenBonusIsOneMutuallyExclusiveLuckIndependentFiveOneNinetyFourRoll() throws Exception {
        var hidden = read("loot_table/chests/gel_ruins/hidden.json");
        var pools = hidden.getAsJsonArray("pools");
        var special = pools.get(2).getAsJsonObject();
        assertEquals(1, special.get("rolls").getAsInt());
        assertEquals(0, special.get("bonus_rolls").getAsInt());
        var entries = special.getAsJsonArray("entries");
        assertEquals(3, entries.size());
        assertEquals("jdte:creative_upgrade", entries.get(0).getAsJsonObject().get("name").getAsString());
        assertEquals("jdte:creative_energy_cell", entries.get(1).getAsJsonObject().get("name").getAsString());
        assertEquals(5, entries.get(0).getAsJsonObject().get("weight").getAsInt());
        assertEquals(1, entries.get(1).getAsJsonObject().get("weight").getAsInt());
        assertEquals(94, entries.get(2).getAsJsonObject().get("weight").getAsInt());
        for (var entry : entries) assertEquals(0, entry.getAsJsonObject().get("quality").getAsInt());
    }

    @Test void allLootTablesDecodeAndEveryItemExists() throws Exception {
        for (String name : new String[]{"supplies", "hidden", "valuables", "maintenance"}) {
            var json = read("loot_table/chests/gel_ruins/" + name + ".json");
            assertTrue(LootTable.DIRECT_CODEC.parse(JsonOps.INSTANCE, json).isSuccess(), name);
            int modItems = 0, jdtItems = 0, vanillaItems = 0;
            for (var pool : json.getAsJsonArray("pools")) for (var value : pool.getAsJsonObject().getAsJsonArray("entries")) {
                var entry = value.getAsJsonObject();
                if (!entry.has("name")) continue;
                var id = ResourceLocation.parse(entry.get("name").getAsString());
                assertTrue(BuiltInRegistries.ITEM.containsKey(id), "Missing loot item " + id);
                if (!name.equals("hidden")) assertFalse(id.getPath().startsWith("creative_"), "Creative loot leaked into normal chest");
                switch (id.getNamespace()) {
                    case "jdte" -> modItems++;
                    case "justdirethings" -> jdtItems++;
                    case "minecraft" -> vanillaItems++;
                }
            }
            if (name.equals("supplies")) assertTrue(modItems > 0 && jdtItems > 0 && vanillaItems > 0);
        }
    }

    @Test void allDimensionsHaveSeparateSparsePlacementAndBiomeTags() throws Exception {

        var salts = new java.util.HashSet<Integer>();
        for (String dimension : new String[]{"overworld", "nether", "end"}) {
            var structure = read("worldgen/structure/gel_ruins_" + dimension + ".json");
            assertEquals("jdte:gel_ruins", structure.get("type").getAsString());
            assertEquals(dimension, structure.get("variant").getAsString());
            assertEquals("none", structure.get("terrain_adaptation").getAsString());
            var placement = read("worldgen/structure_set/gel_ruins_" + dimension + ".json").getAsJsonObject("placement");
            int spacing = placement.get("spacing").getAsInt();
            assertTrue(spacing >= 20 && spacing <= 120);
            var monsters = structure.getAsJsonObject("spawn_overrides").getAsJsonObject("monster");
            assertEquals("full", monsters.get("bounding_box").getAsString());
            assertTrue(monsters.getAsJsonArray("spawns").isEmpty());
            assertTrue(placement.get("separation").getAsInt() < spacing);
            assertTrue(placement.get("frequency").getAsDouble() < 1);
            assertTrue(salts.add(placement.get("salt").getAsInt()));

            assertFalse(read("tags/worldgen/biome/has_structure/gel_ruins_" + dimension + ".json").getAsJsonArray("values").isEmpty());
        }
    }
}
