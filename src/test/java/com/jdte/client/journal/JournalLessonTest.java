package com.jdte.client.journal;

import com.google.gson.JsonParser;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import static com.jdte.client.journal.JournalLesson.Action.*;
import static org.junit.jupiter.api.Assertions.*;

class JournalLessonTest {
    @TempDir Path folder;

    @Test void replayPackagedLessons() throws Exception {
        com.google.gson.JsonObject scripts;
        try (var input = JournalLessonTest.class.getResourceAsStream("/assets/jdte/journal/lessons.json")) {
            assertNotNull(input);
            scripts = JsonParser.parseString(new String(input.readAllBytes(), StandardCharsets.UTF_8)).getAsJsonObject();
        }
        for (var name : new String[]{"glow-goo", "rockmarrow-goo", "creative-energy-cell"}) assertTrue(scripts.has(name));
        for (var entry : scripts.entrySet()) {
            for (boolean chinese : new boolean[]{false,true}) {
                var lesson = JournalLesson.parse(entry.getValue().getAsJsonArray(), chinese);
                var state = new LessonState();
                for (var step : lesson.steps()) assertTrue(state.accept(step.action()), entry.getKey());
                assertNull(state.panel);
                switch (entry.getKey()) {
                    case "glow-goo" -> {
                        assertEquals(13, state.light);
                        assertEquals(PAINT, lesson.steps().getLast().action());
                    }
                    case "creative-energy-cell" -> assertTrue(state.instant && state.uncapped);
                    case "rockmarrow-goo" -> {
                        assertEquals(HARVEST, lesson.steps().getLast().action());
                        assertFalse(state.cluster);
                        assertTrue(state.accept(GROW));
                    }
                }
            }
        }
    }

    @Test void recordedDraftSurvivesRestart() {
        var file = folder.resolve("journal.json");
        var script = JournalLesson.read("""
                [["brush","开","Open",38,315],["dim","减","Dim"],["save","好","Save"]]
                """, true);
        assertTrue(JournalData.load(file).draft("test", script));
        assertEquals(script, JournalLesson.read(JournalData.load(file).drafts.get("test"),true));
        assertEquals("Open", JournalLesson.read(JournalLesson.export(script.steps()).toString(),false).steps().getFirst().caption());
    }

    @Test void rejectsInvalidScripts() {
        for (var row : new String[]{"harvest","save","open","brighten","unknown","brush"}) {
            assertThrows(IllegalArgumentException.class, () -> JournalLesson.read(
                    "[[\""+row+"\",\"好\",\"ok\"]]", true));
        }
        for (var args : new String[]{"20","401","30,360","30,-1","30,0,0","32.2","null"})
            assertThrows(IllegalArgumentException.class, () -> JournalLesson.read(
                    "[[\"wall\",\"墙\",\"Wall\","+args+"]]",false));
    }
    @Test void stampsFollowActionsAcrossLocalesButNotRevisedTasks() {
        var path = folder.resolve("progress.json");
        var lesson = JournalLesson.read("""
                [["wall","砌墙","Wall"]]
                """, true);
        var data = JournalData.load(path);
        assertFalse(data.stamped("glow",lesson));
        assertTrue(data.stamp("glow",lesson));
        var saved = JournalData.load(path);
        assertTrue(saved.stamped("glow",JournalLesson.read("""
                [["wall","砌石墙","Build",75,28]]
                """, false)));
        assertFalse(saved.stamped("glow", JournalLesson.read("""
                [["cell","放置","Place"]]
                """, true)));
        assertFalse(saved.stamped("other",lesson));
    }
}
