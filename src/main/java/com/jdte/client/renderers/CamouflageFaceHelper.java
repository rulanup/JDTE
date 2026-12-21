package com.jdte.client.renderers;

import java.util.List;
import java.util.function.UnaryOperator;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.core.Direction;
import net.neoforged.neoforge.client.model.IQuadTransformer;

/** Clip each CTM tile onto the plane of a stair tread, fence rail, or other rectangular face. */
final class CamouflageFaceHelper {
    private CamouflageFaceHelper() {}

    private record Rectangle(float minX, float minY, float maxX, float maxY) {
        Rectangle intersect(Rectangle other) {
            return new Rectangle(Math.max(minX, other.minX), Math.max(minY, other.minY),
                    Math.min(maxX, other.maxX), Math.min(maxY, other.maxY));
        }
        boolean hasArea() { return maxX - minX > 0.00001F && maxY - minY > 0.00001F; }
    }

    private static float value(int[] data, int vertex, int field) {
        return Float.intBitsToFloat(data[vertex * IQuadTransformer.STRIDE + field]);
    }

    private static Rectangle bounds(int[] data, int x, int y) {
        float loX = Float.POSITIVE_INFINITY, loY = loX, hiX = Float.NEGATIVE_INFINITY, hiY = hiX;
        for (int i = 0; i < 4; i++) {
            float px = value(data, i, x), py = value(data, i, y);
            loX = Math.min(loX, px); hiX = Math.max(hiX, px);
            loY = Math.min(loY, py); hiY = Math.max(hiY, py);
        }
        return new Rectangle(loX, loY, hiX, hiY);
    }

    static boolean fullFace(BakedQuad face) {
        var direction = face.getDirection();
        int normal = switch (direction.getAxis()) { case X -> 0; case Y -> 1; case Z -> 2; };
        int[] data = face.getVertices();
        int corners = 0;
        for (int i = 0; i < 4; i++) {
            if (value(data, i, normal) != (direction.getAxisDirection() == Direction.AxisDirection.POSITIVE ? 1 : 0)) return false;
            float x = value(data, i, (normal + 1) % 3), y = value(data, i, (normal + 2) % 3);
            if ((x != 0 && x != 1) || (y != 0 && y != 1)) return false;
            corners |= 1 << ((int)x * 2 + (int)y);
        }
        return corners == 15;
    }

    static boolean project(BakedQuad face, List<BakedQuad> tiles, List<BakedQuad> out, UnaryOperator<BakedQuad> tint) {
        var axis = face.getDirection().getAxis();
        int x = axis == Direction.Axis.X ? 2 : 0;
        int y = axis == Direction.Axis.Y ? 2 : 1;
        int normal = 3 - x - y;
        int[] host = face.getVertices();
        Rectangle area = bounds(host, x, y);
        if (!area.hasArea()) return false;
        for (int i = 0; i < 4; i++) {
            float px = value(host, i, x), py = value(host, i, y);
            if (Math.abs(value(host, i, normal) - value(host, 0, normal)) > .00001F
                    || px != area.minX && px != area.maxX || py != area.minY && py != area.maxY) return false;
        }
        int before = out.size();
        for (var tile : tiles) {
            int[] donor = tile.getVertices();
            Rectangle clipped = area.intersect(bounds(donor, x, y));
            if (!clipped.hasArea()) continue;
            float ax = value(donor, 1, x) - value(donor, 0, x), ay = value(donor, 1, y) - value(donor, 0, y);
            float bx = value(donor, 3, x) - value(donor, 0, x), by = value(donor, 3, y) - value(donor, 0, y);
            float det = ax * by - ay * bx;
            if (Math.abs(det) < .000001F) continue;
            int[] data = host.clone();
            for (int i = 0; i < 4; i++) {
                int offset = i * IQuadTransformer.STRIDE;
                float px = value(host,i,x) == area.minX ? clipped.minX : clipped.maxX;
                float py = value(host,i,y) == area.minY ? clipped.minY : clipped.maxY;
                data[offset + x] = Float.floatToRawIntBits(px);
                data[offset + y] = Float.floatToRawIntBits(py);
                float dx = px - value(donor,0,x), dy = py - value(donor,0,y);
                float a = (dx*by - dy*bx)/det, b = (ax*dy - ay*dx)/det;
                for (int field = IQuadTransformer.UV0; field <= IQuadTransformer.UV0 + 1; field++) {
                    float base = value(donor,0,field);
                    data[offset + field] = Float.floatToRawIntBits(base + a*(value(donor,1,field)-base)
                            + b*(value(donor,3,field)-base));
                }
            }
            out.add(tint.apply(new BakedQuad(data, tile.getTintIndex(), face.getDirection(), tile.getSprite(),
                    face.isShade(), face.hasAmbientOcclusion())));
        }
        return out.size() != before;
    }
}
