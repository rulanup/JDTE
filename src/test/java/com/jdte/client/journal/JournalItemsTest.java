package com.jdte.client.journal;

import com.google.gson.JsonParser;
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
}
