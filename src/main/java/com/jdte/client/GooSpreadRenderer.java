package com.jdte.client;

import com.jdte.JDTE;
import com.jdte.setup.JDTEAttachments;
import com.jdte.setup.JDTEItems;
import com.jdte.common.network.data.ParasiteHostsPayload;
import net.minecraft.core.SectionPos;
import net.minecraft.util.Mth;
import net.neoforged.neoforge.event.level.ChunkEvent;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.FastColor;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import net.neoforged.neoforge.event.level.LevelEvent;

import java.util.LinkedHashMap;
import java.util.Map;

public final class GooSpreadRenderer {
    private static final Direction[] SIDES = Direction.values();
    private static final Map<Long, Map<BlockPos, Long>> HOSTS = new LinkedHashMap<>();
    private static final RenderType LAYER = RenderType.entityTranslucentEmissive(JDTE.id("textures/block/goo_spread.png"));
    private static final Map<BlockPos, Bloom> BLOOMS = new LinkedHashMap<>();
    private record Bloom(AABB surface, int rotation, int tint, long start) {}

    private GooSpreadRenderer() {}

    static void bloom(BlockPos pos, double height, int dx, int dz, int color, long start) {
        if (BLOOMS.size() >= 512) BLOOMS.remove(BLOOMS.keySet().iterator().next());
        int rotation = Math.abs(dx) > Math.abs(dz) ? (dx > 0 ? 1 : 3) : (dz > 0 ? 0 : 2);
        int tint = FastColor.ARGB32.lerp(.55f, color | 0xff000000, 0xffadffff);
        var surface = new AABB(pos.getX(), pos.getY(), pos.getZ(), pos.getX() + 1, height, pos.getZ() + 1);
        BLOOMS.put(pos, new Bloom(surface, rotation, tint, start));
    }

    public static void update(ParasiteHostsPayload packet) {
        var level = Minecraft.getInstance().level;
        if (level == null || !level.dimension().location().equals(packet.dimension())) return;
        var old = HOSTS.remove(packet.section());
        if (packet.hosts().isEmpty()) return;
        Map<BlockPos, Long> hosts = new LinkedHashMap<>();
        long now = level.getGameTime();
        for (var pos : packet.hosts()) {
            hosts.put(pos, old == null ? now : old.getOrDefault(pos, now));
        }
        HOSTS.put(packet.section(), hosts);
    }

    static void forgetChunk(ChunkEvent.Unload event) {
        if (!(event.getLevel() instanceof ClientLevel) || HOSTS.isEmpty()) return;
        var chunk = event.getChunk();
        for (int y = chunk.getMinSection(); y < chunk.getMaxSection(); y++) {
            HOSTS.remove(SectionPos.asLong(chunk.getPos().x, y, chunk.getPos().z));
        }
    }

    static void unload(LevelEvent.Unload event) {
        if (event.getLevel() instanceof ClientLevel) {
            BLOOMS.clear();
            HOSTS.clear();
        }
    }

    static void render(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_BLOCK_ENTITIES) return;
        var mc = Minecraft.getInstance();
        boolean inspect = mc.player != null && (mc.player.isHolding(JDTEItems.GOO_BRUSH.get())
                || mc.player.isHolding(JDTEItems.PARASITIC_GOO.get()));
        boolean brush = mc.player != null && mc.player.isHolding(JDTEItems.GLOW_GOO_BRUSH.get());
        var level = mc.level;
        if (level == null) return;
        var buffers = mc.renderBuffers().bufferSource();
        var vertices = buffers.getBuffer(LAYER);
        var pose = event.getPoseStack();
        var camera = event.getCamera().getPosition();
        pose.pushPose();
        pose.translate(-camera.x, -camera.y, -camera.z);
        var iterator = BLOOMS.entrySet().iterator();
        while (iterator.hasNext()) {
            var entry = iterator.next();
            var bloom = entry.getValue();
            int age = (int) (level.getGameTime() - bloom.start());
            if (age >= 44 || !level.hasChunkAt(entry.getKey())) {
                iterator.remove();
                continue;
            }
            if (!event.getFrustum().isVisible(bloom.surface())) continue;
            int alpha = Math.min(240, (44 - age) * 9);
            int tint = FastColor.ARGB32.lerp(Math.min(1f, age / 16f), 0xffffffff, bloom.tint());
            face(vertices, pose, bloom.surface(), Direction.UP, bloom.rotation(), Math.min(14, age),
                    FastColor.ARGB32.color(alpha, tint));
        }
        if (inspect) {
            var center = mc.player.chunkPosition();
            int budget = 512;
            chunks: for (int x = center.x - 2; x <= center.x + 2; x++) {
                for (int z = center.z - 2; z <= center.z + 2; z++) {
                    var chunk = level.getChunkSource().getChunkNow(x, z);
                    if (chunk == null) continue;
                    var coating = chunk.getExistingDataOrNull(JDTEAttachments.GOO_COATING.get());
                    if (coating == null) continue;
                    var points = coating.iterator();
                    while (points.hasNext()) {
                        var pos = BlockPos.of(points.nextLong());
                        var box = new AABB(pos);
                        if (!event.getFrustum().isVisible(box)) continue;
                        var shape = chunk.getBlockState(pos).getShape(level, pos);
                        if (!shape.isEmpty()) box = shape.bounds().move(pos);
                        for (var side : SIDES) face(vertices, pose, box, side, 0, 15, 0xd042ffee);
                        if (--budget == 0) break chunks;
                    }
                }
            }
        }
        if (mc.player != null) {
            var center = mc.player.chunkPosition();
            int budget = 512;
            int checked = 2048;
            long now = level.getGameTime();
            chunks: for (int r = 0; r <= 3; r++) {
                for (int dx = -r; dx <= r; dx++) for (int dz = -r; dz <= r; dz++) {
                    if (Math.max(Math.abs(dx), Math.abs(dz)) != r) continue;
                    var chunk = level.getChunkSource().getChunkNow(center.x + dx, center.z + dz);
                    if (chunk == null) continue;
                    var glow = chunk.getExistingDataOrNull(JDTEAttachments.GLOW_COATING.get());
                    if (glow == null) continue;
                    var points = glow.visible(brush);
                    while (points.hasNext()) {
                        if (--checked < 0) break chunks;
                        long key = points.nextLong();
                        var pos = BlockPos.of(key);
                        if (!pos.closerToCenterThan(camera, 48) || !event.getFrustum().isVisible(new AABB(pos))) continue;
                        var state = chunk.getBlockState(pos);
                        if (state.isAir()) continue;
                        var shape = state.getShape(level, pos);
                        var box = shape.isEmpty() ? new AABB(pos) : shape.bounds().move(pos);
                        int frame = glow.frame(key, now);
                        boolean painted = brush && com.jdte.common.blocks.GlowCoating.isPainted(chunk, pos);
                        int tint = painted ? 0xf0ffae28 : FastColor.ARGB32.color(
                                189 + (int) (32 * Mth.sin((now % 48) * Mth.TWO_PI / 48)), 0xffffe974);
                        for (var side : SIDES) face(vertices, pose, box, side, 0, frame, tint);
                        if (--budget == 0) break chunks;
                    }
                }
            }
        }
        int remaining = 512;
        for (var hosts : HOSTS.values()) {
            for (var host : hosts.entrySet()) {
                var pos = host.getKey();
                if (!pos.closerToCenterThan(camera, 64) || !event.getFrustum().isVisible(new AABB(pos))) continue;
                var state = level.getBlockState(pos);
                if (!state.hasBlockEntity()) continue;
                var shape = state.getShape(level, pos);
                var box = shape.isEmpty() ? new AABB(pos) : shape.bounds().move(pos);
                long age = level.getGameTime() - host.getValue();
                int frame = (int) Math.clamp(age, 0L, 15L);
                int alpha = age < 15 ? 210 : 178 + (int) (55 * Mth.sin((age % 48) * Mth.TWO_PI / 48));
                int tint = FastColor.ARGB32.color(alpha, 0xffc6ff91);
                for (var side : SIDES) face(vertices, pose, box, side, 0, frame, tint);
                if (--remaining == 0) break;
            }
            if (remaining == 0) break;
        }
        pose.popPose();
        buffers.endBatch(LAYER);
    }

    // One 16-frame strip keeps all visible surfaces in the same draw call.
    public static void drawSample(net.minecraft.client.gui.GuiGraphics graphics, BlockPos pos, int frame) {
        var out = graphics.bufferSource().getBuffer(LAYER);
        var box = new AABB(pos);
        for (var side : SIDES) face(out, graphics.pose(), box, side, 0, frame, 0xf0ffae28);
    }

    private static void face(VertexConsumer out, PoseStack poses, AABB box, Direction side, int rotation, int frame, int tint) {
        poses.pushPose();
        poses.translate(box.minX + box.getXsize() / 2, box.minY + box.getYsize() / 2, box.minZ + box.getZsize() / 2);
        poses.scale((float) box.getXsize(), (float) box.getYsize(), (float) box.getZsize());
        if (side != Direction.UP) poses.mulPose(side.getRotation());
        for (int i = 0; i < 4; i++) {
            int uv = (i + rotation) & 3;
            float u = uv >= 2 ? 1 : 0;
            float v = uv == 1 || uv == 2 ? 1 : 0;
            out.addVertex(poses.last(), i >= 2 ? .5f : -.5f, .503f, i == 1 || i == 2 ? .5f : -.5f)
                    .setColor(tint).setUv(u, (frame + v) / 16f).setOverlay(OverlayTexture.NO_OVERLAY)
                    .setLight(LightTexture.FULL_BRIGHT).setNormal(poses.last(), 0, 1, 0);
        }
        poses.popPose();
    }
}
