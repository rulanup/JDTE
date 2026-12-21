package com.jdte.client.journal;

import com.google.gson.JsonParser;
import com.jdte.common.journal.MachineCourse;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.item.BlockItem;
import java.io.IOException;
import java.util.HashSet;
import java.util.List;
import java.util.TreeSet;
import net.minecraft.core.registries.BuiltInRegistries;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class JournalItemsTest {
    private static String read(String file) throws IOException {
        try (var input = JournalItemsTest.class.getResourceAsStream("/assets/jdte/journal/"+file+".json")) {
            assertNotNull(input);
            return new String(input.readAllBytes(), java.nio.charset.StandardCharsets.UTF_8);
        }
    }

    @Test void everyRegisteredItemHasItsOwnBilingualEntry() throws IOException {
        var ids = new TreeSet<String>();
        for (var key : BuiltInRegistries.ITEM.keySet()) if (key.getNamespace().equals("jdte")) ids.add(key.getPath());
        var entries = JsonParser.parseString(read("items")).getAsJsonObject();
        assertFalse(ids.isEmpty());
        assertEquals(ids,new TreeSet<>(entries.keySet()));
        var topics = new HashSet<String>();
        for (var chapter : JsonParser.parseString(read("chapters")).getAsJsonArray())
            for (var name : chapter.getAsJsonArray()) topics.add(name.getAsString());
        for (var lang : List.of("zh","en")) {
            var descriptions = new HashSet<String>();
            for (var id : ids) {
                var row = entries.getAsJsonObject(id);
                assertTrue(topics.contains(row.get("topic").getAsString()),id);
                String text = row.get(lang).getAsString().strip();
                assertTrue(!text.isEmpty() && descriptions.add(text),id);
            }
        }
    }

    @Test void machinesLeadToTheirOwnFunctionalLesson() throws IOException {
        var entries = JsonParser.parseString(read("items")).getAsJsonObject();
        var covered = new TreeSet<String>();
        for (var course : MachineCourse.all()) {
            switch (course.task()) {
                case INSTALL, WRENCH, LINK -> { continue; }
                default -> {}
            }
            var id = course.machineId();
            assertTrue(covered.add(id), id);
            assertTrue(course.teaches(id), id);
            assertEquals(course.article(), entries.getAsJsonObject(id).get("topic").getAsString(), id);
            assertEquals("jdte:" + id, BuiltInRegistries.ITEM.getKey(course.block().asItem()).toString());
        }
        for (String id : entries.keySet()) {
            if (id.endsWith("_goo") || id.endsWith("_mother_rock") || id.equals("sampled_stairs")
                    || id.equals("mineral_crystal_cluster") || id.equals("bio_pod")) continue;
            var item = BuiltInRegistries.ITEM.get(com.jdte.JDTE.id(id));
            if (item instanceof BlockItem b && b.getBlock() instanceof EntityBlock)
                assertTrue(covered.contains(id), id);
        }
    }
}
