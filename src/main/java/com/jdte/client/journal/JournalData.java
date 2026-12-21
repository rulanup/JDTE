package com.jdte.client.journal;

import com.google.gson.Gson;
import com.mojang.logging.LogUtils;
import java.io.IOException;
import java.nio.file.*;
import java.util.*;

final class JournalData {
    private static final Gson JSON = new Gson();
    private transient Path file;
    private transient boolean dirty;
    private transient boolean readOnly;
    Set<String> bookmarks = new LinkedHashSet<>();
    Map<String, String> notes = new LinkedHashMap<>();
    Map<String, String> completed = new HashMap<>();
    Set<String> liveCompleted = new HashSet<>();
    Map<String, String> drafts = new LinkedHashMap<>();
    List<String> history = new ArrayList<>();

    static JournalData load(Path path) {
        var data = new JournalData();
        if (Files.exists(path)) {
            try {
                var saved = JSON.fromJson(Files.readString(path), JournalData.class);
                if (saved == null || saved.bookmarks == null || saved.notes == null || saved.history == null || saved.drafts == null || saved.completed == null)
                    throw new IOException("Incomplete journal");
                if (saved.liveCompleted == null) saved.liveCompleted = new HashSet<>();
                data = saved;
            } catch (IOException | RuntimeException e) {
                LogUtils.getLogger().warn("Unable to read journal {}", path, e);
                data.readOnly = true;
            }
        }
        data.file = path;
        return data;
    }

    static String key(String id, int page) { return id + "/" + page; }

    void remember(String key) {
        if (!history.isEmpty() && history.getFirst().equals(key)) return;
        history.remove(key);
        history.addFirst(key);
        while (history.size() > 40) history.removeLast();
        dirty = true;
    }

    void toggle(String key) {
        if (!bookmarks.remove(key)) bookmarks.add(key);
        dirty = true;
    }

    void note(String key, String value) {
        if (value.isBlank()) notes.remove(key);
        else notes.put(key, value);
        dirty = true;
    }

    boolean stamped(String id, JournalLesson lesson) {
        return lesson.signature().equals(completed.get(id));
    }

    static boolean revisedLesson(String course) {
        return course.equals("bio_factory") || course.equals("advanced_potion_brewer")
                || course.equals("advanced_item_collector") || course.equals("large_greenhouse") || course.equals("life_breeder");
    }

    static String liveVersion(String course) { return revisedLesson(course) ? "v2" : "v1"; }

    boolean liveStamped(String id) {
        if (id.equals("item-glow_goo_brush")) return liveStamped("glow-goo");
        if (id.startsWith("item-")) {
            String item = id.substring(5);
            return com.jdte.common.journal.MachineCourse.all().stream().anyMatch(course -> course.teaches(item)
                    && liveCompleted.contains(course.id() + ":" + liveVersion(course.id())));
        }
        return liveCompleted.contains(id + ":" + liveVersion(id)) || com.jdte.common.journal.MachineCourse.all().stream()
                .anyMatch(course -> course.article().equals(id) && liveCompleted.contains(course.id() + ":" + liveVersion(course.id())));
    }

    void completeLive(String id, String version) {
        liveCompleted.add(id + ":" + version);
        dirty = true;
    }

    boolean stamp(String id, JournalLesson lesson) {
        var previous = completed.put(id, lesson.signature());
        dirty = true;
        if (save()) return true;
        if (previous == null) completed.remove(id);
        else completed.put(id, previous);
        return false;
    }

    boolean draft(String id, JournalLesson lesson) {
        drafts.put(id, JournalLesson.export(lesson.steps()).toString());
        dirty = true;
        return save();
    }

    boolean save() {
        if (readOnly) return false;
        if (!dirty) return true;
        try {
            Files.createDirectories(file.getParent());
            var tmp = file.resolveSibling(file.getFileName() + ".tmp");
            Files.writeString(tmp, JSON.toJson(this));
            try {
                Files.move(tmp, file, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
            } catch (AtomicMoveNotSupportedException unsupported) {
                Files.move(tmp, file, StandardCopyOption.REPLACE_EXISTING);
            }
            dirty = false;
            return true;
        } catch (IOException e) {
            LogUtils.getLogger().warn("Cannot save journal {}", file, e);
            return false;
        }
    }
}
