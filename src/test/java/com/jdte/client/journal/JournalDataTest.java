package com.jdte.client.journal;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import static org.junit.jupiter.api.Assertions.*;

class JournalDataTest {
    @TempDir Path folder;

    @Test void roundTripAndErase() {
        var path = folder.resolve("test.json");
        var data = JournalData.load(path);
        data.toggle("glow-goo/1");
        data.note("glow-goo/1", "一楼\n7 级");
        for (int i = 0; i < 55; i++) data.remember("upgrades/" + i);
        data.remember("upgrades/25");
        assertTrue(data.save());
        data = JournalData.load(path);
        assertEquals(40, data.history.size());
        assertEquals("upgrades/25", data.history.getFirst());
        assertEquals("一楼\n7 级", data.notes.get("glow-goo/1"));
        assertTrue(data.bookmarks.contains("glow-goo/1"));
        data.note("glow-goo/1", " ");
        data.toggle("glow-goo/1");
        assertTrue(data.save());
        assertTrue(JournalData.load(path).notes.isEmpty());
        assertTrue(JournalData.load(path).bookmarks.isEmpty());
    }

    @Test void corruptFileIsNotOverwritten() throws Exception {
        var path = folder.resolve("bad.json");
        Files.writeString(path, "{");
        var data = JournalData.load(path);
        data.toggle("glow-goo/0");
        assertFalse(data.save());
        assertEquals("{", Files.readString(path));
    }

    @Test void parseBilingualDocument() {
        var a = JournalLibrary.parse("test", 2,
                "---\r\nnavigation:\r\n  title: 荧光\r\nitem_ids:\r\n  - jdte:glow_goo\r\n---\r\n正文", "Glow Goo");
        assertEquals(List.of("jdte:glow_goo"), a.items());
        assertEquals("荧光", a.title());
        assertEquals("正文", a.body());
        assertTrue(a.keywords().contains("glow goo"));
    }
}
