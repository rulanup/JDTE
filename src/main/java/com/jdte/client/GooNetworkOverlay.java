package com.jdte.client;

import com.jdte.common.blockentities.GooControllerBE.Row;
import com.jdte.common.blockentities.GooRoute;
import com.jdte.common.blockentities.GooRoute.Port;
import com.jdte.common.containers.GooControllerContainer;
import com.jdte.setup.JDTEBlocks;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.VertexFormat;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.OptionalDouble;
import java.util.Set;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.RenderStateShard;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.core.BlockPos;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.RenderGuiEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import net.neoforged.neoforge.event.level.LevelEvent;
import org.joml.Matrix4f;
import org.joml.Vector4f;

/** Client-side view of the last controller snapshot. Lines represent configured routes, not individual transfers. */
public final class GooNetworkOverlay {
    public enum View { OFF, SELECTED, ALL, NETWORK }
    private static final RenderType LINES = RenderType.create("jdte_goo_links", DefaultVertexFormat.POSITION_COLOR_NORMAL,
            VertexFormat.Mode.LINES, 16384, RenderType.CompositeState.builder()
                    .setShaderState(RenderStateShard.RENDERTYPE_LINES_SHADER)
                    .setLineState(new RenderStateShard.LineStateShard(OptionalDouble.of(2.5)))
                    .setDepthTestState(RenderStateShard.NO_DEPTH_TEST).setCullState(RenderStateShard.NO_CULL)
                    .setWriteMaskState(RenderStateShard.COLOR_WRITE)
                    .setTransparencyState(RenderStateShard.TRANSLUCENT_TRANSPARENCY).createCompositeState(false));
    private static final int MAX_LABELS = 128, MAX_LINKS = 128;
    private static final int RANGE_SQR = 96 * 96;
    private static final int INPUT = 0x63f49a, OUTPUT = 0xc99aff;
    private static final Map<BlockPos, Marker> markers = new LinkedHashMap<>();
    private static final List<Marker> visible = new ArrayList<>();
    private static final List<Link> links = new ArrayList<>();
    private static final Matrix4f projection = new Matrix4f();
    private static final Vector4f screen = new Vector4f();
    private static final int[] left = new int[MAX_LABELS], right = new int[MAX_LABELS], midY = new int[MAX_LABELS];
    private static int count;
    private static Marker highlighted;
    private static Vec3 eye;
    private static GooRoute.Medium medium = GooRoute.Medium.ITEM;
    private static View view = View.OFF;
    private static BlockPos origin, anchor, focus;
    private static Set<BlockPos> selection = Set.of();

    private record Marker(Row row, AABB box, Vec3 center, String code, String detail, int color) {}
    private record Link(Marker source, Marker target) {}

    private GooNetworkOverlay() {}

    public static int dye(int index) {
        return DyeColor.byId(index - 1).getTextureDiffuseColor() & 0xffffff;
    }

    public static View view(GooControllerContainer menu) {
        return menu.origin().equals(origin) ? view : View.OFF;
    }

    public static void clear() {
        markers.clear();
        visible.clear();
        links.clear();
        highlighted = null;
        eye = null;
        selection = Set.of();
        origin = anchor = focus = null;
        view = View.OFF;
    }

    static void unload(LevelEvent.Unload event) {
        if (event.getLevel() instanceof ClientLevel) clear();
    }

    public static void show(GooControllerContainer menu, View next, Set<BlockPos> selected, GooRoute.Medium type) {
        medium = type;
        clear();
        if (next == View.OFF) return;
        origin = menu.origin();
        view = next;
        selection = Set.copyOf(selected);
        anchor = selected.stream().findFirst().orElse(null);
        refresh(menu);
    }

    public static void refresh(GooControllerContainer menu) {
        if (view(menu) == View.OFF) return;
        markers.clear();
        visible.clear();
        highlighted = null;
        links.clear();
        focus = null;
        var inputs = new Endpoints();
        var outputs = new Endpoints();
        if (view == View.NETWORK) {
            for (var row : menu.rows()) {
                if (!row.route().logistics()) continue;
                inputs.add(row.route().input(medium));
                outputs.add(row.route().output(medium));
            }
        }
        for (var row : menu.rows()) {
            if (view == View.SELECTED && !selection.contains(row.pos())) continue;
            var route = row.route();
            int in = route.logistics() ? route.input(medium).channel() : 0;
            int out = route.logistics() ? route.output(medium).channel() : 0;
            int color = 0x96f552;
            if (view == View.NETWORK) {
                if (in > 0 && !outputs.hasPeer(route.input(medium), route.output(medium))
                        || out > 0 && !inputs.hasPeer(route.output(medium), route.input(medium))) color = 0xff584d;
                else if (route.accelerates()) color = route.logistics() ? 0x60ceff : 0xffcf43;
                else if (in > 0 && out > 0) color = 0x53edeb;
                else if (in > 0) color = INPUT;
                else if (out > 0) color = OUTPUT;
                else color = 0xb5b8c0;
            } else if (row.label().color() > 0) color = dye(row.label().color());
            String code = row.label().code();
            String detail = row.label().alias();
            if (in > 0 || out > 0) detail += "  " + (in > 0 ? in : "-") + " → " + (out > 0 ? out : "-");
            markers.put(row.pos(), new Marker(row, new AABB(row.pos()).inflate(.012), Vec3.atCenterOf(row.pos()),
                    code, detail.strip(), color));
        }
        if (markers.isEmpty()) clear();
    }

    // One pass per snapshot. A device cannot supply itself, even on the same channel.
    private static final class Endpoints {
        private final int[] total = new int[GooRoute.CHANNELS + 1];
        private final Map<Port, Integer> counts = new HashMap<>();

        void add(Port port) {
            if (port.channel() == 0) return;
            total[port.channel()]++;
            counts.merge(new Port(port.channel(), null, port.filter()), 1, Integer::sum);
        }

        boolean hasPeer(Port port, Port self) {
            int line = port.channel();
            int matches = port.filter() == null ? total[line]
                    : counts.getOrDefault(new Port(line, null, null), 0)
                    + counts.getOrDefault(new Port(line, null, port.filter()), 0);
            return matches > (connects(port, self) ? 1 : 0);
        }
    }

    private static boolean connects(Port out, Port in) {
        return out.channel() > 0 && out.channel() == in.channel()
                && (out.filter() == null || in.filter() == null || out.filter().equals(in.filter()));
    }

    // Only draw the focused device's connections, even when a channel has hundreds of endpoints.
    private static void focus(BlockPos pos) {
        if (java.util.Objects.equals(pos, focus)) return;
        focus = pos;
        links.clear();
        var center = markers.get(pos);
        if (center == null || !center.row.route().logistics()) return;
        var route = center.row.route();
        for (var other : markers.values()) {
            if (other == center || !other.row.route().logistics()) continue;
            if (connects(route.output(medium), other.row.route().input(medium))) links.add(new Link(center, other));
            if (connects(other.row.route().output(medium), route.input(medium))) links.add(new Link(other, center));
        }
    }

    private static boolean present(ClientLevel level, Marker marker) {
        var pos = marker.row.pos();
        return level.hasChunkAt(pos) && level.getBlockState(pos).is(marker.row.block());
    }

    static void render(RenderLevelStageEvent event) {
        if (view == View.OFF || event.getStage() != RenderLevelStageEvent.Stage.AFTER_BLOCK_ENTITIES) return;
        var mc = Minecraft.getInstance();
        var level = mc.level;
        if (level == null || mc.screen != null || mc.options.hideGui) return;
        if (level.hasChunkAt(origin) && !level.getBlockState(origin).is(JDTEBlocks.GOO_CONTROLLER.get())) {
            clear();
            return;
        }
        var pointed = mc.hitResult instanceof BlockHitResult hit && markers.containsKey(hit.getBlockPos())
                ? hit.getBlockPos() : anchor;
        if (view == View.NETWORK) focus(pointed);
        var camera = event.getCamera();
        eye = camera.getPosition();
        projection.set(event.getProjectionMatrix()).mul(event.getModelViewMatrix());
        highlighted = null;
        var buffers = mc.renderBuffers().bufferSource();
        var pose = event.getPoseStack();
        visible.clear();
        pose.pushPose();
        pose.translate(-eye.x, -eye.y, -eye.z);
        var lines = buffers.getBuffer(LINES);
        float pulse = (float) (.72 + .22 * Math.sin(level.getGameTime() * .22));
        for (var marker : markers.values()) {
            var pos = marker.row.pos();
            if (eye.distanceToSqr(marker.center) > RANGE_SQR || !event.getFrustum().isVisible(marker.box)
                    || !present(level, marker)) continue;
            if (pos.equals(pointed) || markers.size() == 1) highlighted = marker;
            else visible.add(marker);
            int rgb = marker.color;
            LevelRenderer.renderLineBox(pose, lines, marker.box, (rgb >> 16) / 255f, ((rgb >> 8) & 255) / 255f,
                    (rgb & 255) / 255f, pos.equals(pointed) ? 1f : pulse);
        }
        int drawn = 0;
        double phase = (level.getGameTime() % 24 + event.getPartialTick().getGameTimeDeltaPartialTick(false)) / 24.0;
        for (var link : links) {
            if (drawn >= MAX_LINKS) break;
            var a = link.source.center;
            var b = link.target.center;
            if (eye.distanceToSqr(a) > RANGE_SQR || eye.distanceToSqr(b) > RANGE_SQR
                    || !present(level, link.source) || !present(level, link.target)) continue;
            segment(lines, pose, a, b, 0x9966dfff);
            segment(lines, pose, a.lerp(b, phase * .83), a.lerp(b, phase * .83 + .17), 0xffffffff);
            drawn++;
        }
        buffers.endBatch(LINES);
        pose.popPose();
    }

    // Project once per visible device. Fixed-size labels stay legible through walls and with custom fonts.
    static void labels(RenderGuiEvent.Post event) {
        if (view == View.OFF) return;
        var mc = Minecraft.getInstance();
        if (mc.screen != null || mc.options.hideGui || mc.level == null || eye == null) return;
        var g = event.getGuiGraphics();
        count = 0;
        if (highlighted != null) drawLabel(g, highlighted, true);
        else if (view == View.SELECTED && markers.size() == 1) {
            var marker = markers.get(anchor);
            if (marker != null && eye.distanceToSqr(marker.center) > RANGE_SQR) drawLabel(g, marker, true);
            else if (marker != null && present(mc.level, marker)) direction(g, marker);
        }
        for (var marker : visible) {
            if (count == left.length) break;
            drawLabel(g, marker, false);
        }
    }

    private static void direction(GuiGraphics g, Marker marker) {
        var center = marker.center;
        projection.transform(screen.set((float) (center.x - eye.x), (float) (center.y - eye.y), (float) (center.z - eye.z), 1));
        boolean horizontal = screen.w < 0 || Math.abs(screen.x) > Math.abs(screen.y);
        String arrow = horizontal ? (screen.x < 0 ? "←" : "→") : (screen.y < 0 ? "↓" : "↑");
        String title = arrow + "  " + marker.code + "  " + Math.round(eye.distanceTo(center)) + " m";
        int half = Minecraft.getInstance().font.width(title) / 2 + 4;
        int x = horizontal ? (screen.x < 0 ? half + 6 : g.guiWidth() - half - 6) : g.guiWidth() / 2;
        int y = horizontal ? g.guiHeight() / 2 : (screen.y < 0 ? g.guiHeight() - 70 : 36);
        background(g, x, y, half, 0xeb21421b);
        g.drawCenteredString(Minecraft.getInstance().font, title, x, y - 4, 0xffffffff);
    }

    private static void drawLabel(GuiGraphics g, Marker marker, boolean detail) {
        var font = Minecraft.getInstance().font;
        var center = marker.center;
        projection.transform(screen.set((float) (center.x - eye.x), (float) (center.y - eye.y), (float) (center.z - eye.z), 1));
        if (screen.w <= 0) {
            if (view == View.SELECTED && markers.size() == 1) direction(g, marker);
            return;
        }
        int x = Math.round((1 + screen.x / screen.w) * g.guiWidth() / 2);
        int y = Math.round((1 - screen.y / screen.w) * g.guiHeight() / 2) - 10;
        int w = font.width(marker.code) / 2 + 3;
        if (x < w || x > g.guiWidth() - w || y < 6 || y > g.guiHeight() - 6) {
            if (view == View.SELECTED && markers.size() == 1) direction(g, marker);
            return;
        }
        for (int i = 0; i < count; i++) {
            if (x + w >= left[i] && x - w <= right[i] && Math.abs(y - midY[i]) < 13) return;
        }
        if (detail) {
            String name = font.plainSubstrByWidth(marker.detail, g.guiWidth() - 64);
            String description = (name.isEmpty() ? "" : name + "  ") + Math.round(eye.distanceTo(center)) + " m";
            int half = font.width(description) / 2 + 3;
            int dx = Math.clamp(x, half, g.guiWidth() - half);
            int dy = y > 21 ? y - 15 : y + 15;
            background(g, dx, dy, half, 0xdd131415);
            g.drawCenteredString(font, description, dx, dy - 4, 0xffffffff);
        }
        background(g, x, y, w, detail ? 0xfa25431c : 0xe0151617);
        g.drawCenteredString(font, marker.code, x, y - 4, 0xffffffff);
    }

    private static void background(GuiGraphics g, int x, int y, int half, int color) {
        left[count] = x - half;
        right[count] = x + half;
        midY[count++] = y;
        g.fill(x - half, y - 6, x + half, y + 6, color);
    }

    private static void segment(VertexConsumer lines, PoseStack pose, Vec3 a, Vec3 b, int color) {
        var normal = b.subtract(a).normalize();
        var matrix = pose.last();
        lines.addVertex(matrix, (float) a.x, (float) a.y, (float) a.z).setColor(color)
                .setNormal(matrix, (float) normal.x, (float) normal.y, (float) normal.z);
        lines.addVertex(matrix, (float) b.x, (float) b.y, (float) b.z).setColor(color)
                .setNormal(matrix, (float) normal.x, (float) normal.y, (float) normal.z);
    }
}
