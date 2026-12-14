package com.jdte.client.journal;

import java.io.*;
import java.util.zip.*;

/** RGB bytes at capture resolution. Each delta refers directly to one anchor for bounded seeking. */
final class LessonFrames {
    static final int WIDTH = 1920, HEIGHT = 1080;
    private static final int PERIOD = 24;
    private static final int LIMIT = 64 * 1024 * 1024;
    private static final String EXT = ".rgb";
    private byte[] anchor;
    private int anchorId = -1;
    private int bytes;
    private int width, height;

    private static int size(int w, int h) throws IOException {
        if (w < 1 || w > WIDTH || h < 1 || h > HEIGHT) throw new IOException("Invalid frame dimensions");
        return 3*w*h;
    }

    private boolean changedScene(byte[] rgb) {
        if (anchor == null) return true;
        // Sample only to choose the predictor. Every pixel is still encoded.
        int changed = 0, total = 0;
        for (int i=1;i<rgb.length;i+=3*67) {
            total++;
            if (rgb[i] != anchor[i]) changed++;
        }
        return changed * 3 > total;
    }

    // Subtract the anchor, then the previous pixel on the same scanline. ZIP handles the zero runs.
    void write(ZipOutputStream zip, int id, int w, int h, byte[] rgb) throws IOException {
        if (size(w,h) != rgb.length) throw new IOException("Invalid frame");
        if (id == 0) { width = w; height = h; }
        if (w != width || h != height) throw new IOException("Recording resized");
        boolean key = id % PERIOD == 0 || changedScene(rgb);
        if (key) {
            anchor = rgb.clone();
        } else {
            for (int i=0;i<rgb.length;i++) rgb[i] -= anchor[i];
        }
        int stride = 3*w;
        for (int end=rgb.length;end>0;end-=stride)
            for (int i=end-1;i>=end-stride+3;i--) rgb[i] -= rgb[i-3];

        var entry = new ZipEntry(id+(key ? EXT : ".diff"));
        zip.putNextEntry(entry);
        var out = new DataOutputStream(zip);
        out.writeShort(w);
        out.writeShort(h);
        out.write(rgb);
        zip.closeEntry();
        bytes += Math.toIntExact(entry.getCompressedSize());
        if (bytes > LIMIT) throw new IOException("Recording exceeds 64 MiB");
    }

    record Image(int width, int height, int[] argb) {}

    Image read(ZipFile zip, int id) throws IOException {
        int base = id;
        while (base % PERIOD != 0 && zip.getEntry(base+EXT) == null) base--;
        if (anchorId != base) {
            anchor = unpack(zip,base,true);
            anchorId = base;
        }
        byte[] data = anchor;
        if (id != base) {
            data = unpack(zip,id,false);
            for (int i=0;i<data.length;i++) data[i] += anchor[i];
        }
        int[] result = new int[width*height];
        for (int i=0,j=0;i<result.length;i++,j+=3)
            result[i] = 0xff000000 | (data[j]&255)<<16 | (data[j+1]&255)<<8 | (data[j+2]&255);
        return new Image(width,height,result);
    }

    private byte[] unpack(ZipFile zip, int id, boolean key) throws IOException {
        var entry = zip.getEntry(id+(key ? EXT : ".diff"));
        if (entry == null) throw new IOException("Missing frame");
        try (var input = new DataInputStream(new BufferedInputStream(zip.getInputStream(entry)))) {
            int w = input.readUnsignedShort(), h = input.readUnsignedShort();
            int length = size(w,h);
            if (entry.getSize() != length+4 || !key && (width != w || height != h))
                throw new IOException("Invalid frame size");
            byte[] rgb = new byte[length];
            input.readFully(rgb);
            int stride = 3*w;
            for (int row=0;row<length;row+=stride)
                for (int i=row+3;i<row+stride;i++) rgb[i] += rgb[i-3];
            width = w;
            height = h;
            return rgb;
        }
    }
}
