package com.jdte.client.journal;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Random;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;
import java.util.zip.ZipOutputStream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import static org.junit.jupiter.api.Assertions.*;

class LessonFramesTest {
    @TempDir Path temp;

    @Test void pixelExactAfterSeekingAcrossAnchorBoundaries() throws IOException {
        int w=127, h=83;
        byte[] frame = new byte[w*h*3];
        new Random(4).nextBytes(frame);
        var path = temp.resolve("recording.zip");
        var encoder = new LessonFrames();
        try (var out = new ZipOutputStream(Files.newOutputStream(path))) {
            for (int id=0;id<51;id++) {
                var changed = frame.clone();
                changed[id] = (byte) id;
                encoder.write(out,id,w,h,changed);
            }
        }
        var decoder = new LessonFrames();
        try (var zip = new ZipFile(path.toFile())) {
            assertTrue(zip.getEntry("1.diff").getCompressedSize() < frame.length/10);
            for (int id : new int[]{50, 24, 25, 23, 0, 1, 47, 48}) {
                var img = decoder.read(zip,id);
                assertEquals(w,img.width());
                assertEquals(h,img.height());
                var expected = frame.clone();
                expected[id] = (byte) id;
                for (int i=0;i<expected.length;i++) {
                    int shift = 16 - i % 3 * 8;
                    assertEquals(expected[i]&255, img.argb()[i/3] >> shift & 255);
                }
            }
            assertThrows(IOException.class, () -> decoder.read(zip,51));
        }
    }

    @Test void rejectsInvalidDimensionsBeforeAllocating() throws IOException {
        var path = temp.resolve("bad.zip");
        try (var out = new ZipOutputStream(Files.newOutputStream(path))) {
            out.putNextEntry(new ZipEntry("0.rgb"));
            out.write(new byte[]{-1,-1,-1,-1});
        }
        try (var zip = new ZipFile(path.toFile())) {
            assertThrows(IOException.class, () -> new LessonFrames().read(zip,0));
        }
    }
}
