package com.jdte.client.journal;

import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import static org.junit.jupiter.api.Assertions.*;

class BrushClassroomTest {
    @Test void ordinarySaveIsNeverAClassroom(@TempDir Path root) throws Exception {
        var folder = root.resolve(BrushClassroom.SAVE);
        assertFalse(ClassroomEvents.owned(folder));
        Files.createDirectory(folder);
        Files.createFile(folder.resolve("level.dat"));
        assertFalse(ClassroomEvents.owned(folder));
        Files.createFile(folder.resolve("jdte-brush-classroom-v1"));
        assertTrue(ClassroomEvents.owned(folder));
    }

    @Test void cameraAndPointerEaseWaitAndStopAtTheirTargets() {
        assertEquals(0f, BrushLessonInput.ease(-10f / 48));
        assertEquals(1f, BrushLessonInput.ease(83f / 48));
        float last = 0;
        for (int frame = 1; frame <= 48; frame++) {
            float next = BrushLessonInput.ease(frame / 48f);
            assertTrue(next > last && next <= 1);
            assertTrue(next - last < .032f);
            last = next;
        }
    }

    @Test void emptyOrMovingCursorDoesNotAdvertiseAClick() {
        var pointer = new LessonPointer();
        assertFalse(pointer.settled());
        pointer.left = 11;
        pointer.top = 23;
        pointer.width = 90;
        pointer.height = 20;
        pointer.x = 56;
        pointer.y = 32;
        assertFalse(pointer.settled());
        pointer.y = 33;
        assertTrue(pointer.settled());
        pointer.left++;
        assertFalse(pointer.settled());
    }

    @Test void cornersAreReachableFromStandingEye() {
        var eye = BrushClassroom.START.add(0,1.62,0);
        for (var corner : java.util.List.of(BrushClassroom.FIRST, BrushClassroom.LAST)) {
            assertTrue(eye.distanceTo(corner.getCenter().add(0,0,-.5)) < 4.5);
        }
        int count = 0;
        for (int x=-3; x<=3; x++) for (int y=-1; y<=3; y++)
            if (BrushClassroom.target(x,y)) count++;
        assertEquals(15, count);
    }
}
