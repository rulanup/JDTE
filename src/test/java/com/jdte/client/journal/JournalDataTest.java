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

    @Test void mathHasStackedFractionsAndBoundedNesting() {
        var box = JournalFormula.layout("\\frac{a_2}{\\sqrt{b}} \\times x^3", String::length);
        assertEquals(2, box.parts().stream().filter(p -> p.bar() > 0).count());
        assertTrue(box.top() < -5 && box.bottom() > 6);
        assertTrue(box.parts().stream().anyMatch(p -> p.text().equals("×")));
        for (var bad : List.of("{".repeat(100), "\\frac{a}", "\\sqrt")) {
            assertEquals(bad, JournalFormula.layout(bad, String::length).parts().getFirst().text());
        }
    }

    @Test void scriptsRequireMatchingControls() {
        var script = com.google.gson.JsonParser.parseString("""
                [["brush","打开","Open"],["dim","减一","Dim"],["save","确认","Save"]]
                """).getAsJsonArray();
        assertEquals("减一", JournalLesson.parse(script, true).steps().get(1).caption());
        assertEquals("Dim", JournalLesson.parse(script, false).steps().get(1).caption());
        script.remove(0);
        assertThrows(IllegalArgumentException.class, () -> JournalLesson.parse(script, true));
        var invalid = com.google.gson.JsonParser.parseString("""
                [["open","打开","Open"],["save","完成","Done"]]
                """).getAsJsonArray();
        assertThrows(IllegalArgumentException.class, () -> JournalLesson.parse(invalid, true));
    }
}
