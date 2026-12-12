package com.jdte.client;

import com.jdte.JDTE;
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

final class GooSpreadRenderer {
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

    static void unload(LevelEvent.Unload event) {
        if (event.getLevel() instanceof ClientLevel) BLOOMS.clear();
    }

    static void render(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_BLOCK_ENTITIES || BLOOMS.isEmpty()) return;
        var mc = Minecraft.getInstance();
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
        pose.popPose();
        buffers.endBatch(LAYER);
    }

    // One 16-frame strip keeps all visible surfaces in the same draw call.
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
