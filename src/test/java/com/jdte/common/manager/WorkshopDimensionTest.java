package com.jdte.common.manager;

import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import static org.junit.jupiter.api.Assertions.*;

class WorkshopDimensionTest {
    @Test void recoveryRequiresMatchingMarkerAndGeneratedName(@TempDir Path root) throws Exception {
        Path room = Files.createDirectory(root.resolve("brush-101"));
        assertFalse(WorkshopDimension.owned(room));
        Path marker = room.resolve(".jdte-brush-workshop-v1");
        Files.writeString(marker, "brush-102");
        assertFalse(WorkshopDimension.owned(room));
        Files.writeString(marker, "brush-101");
        assertTrue(WorkshopDimension.owned(room));
        Path save = Files.createDirectory(root.resolve("brush-personal"));
        Files.writeString(save.resolve(marker.getFileName()), "brush-personal");
        assertFalse(WorkshopDimension.owned(save));
    }
}
