package com.jdte.client;

import com.jdte.common.items.GooBrushItem;
import com.jdte.setup.JDTEDataComponents;
import com.jdte.setup.JDTEItems;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.network.chat.Component;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.neoforged.neoforge.client.event.RenderGuiEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;

final class GooBrushPreview {
    private static Component caption;
    private static int color;

    static void render(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_BLOCK_ENTITIES) return;
        caption = null;
        var mc = Minecraft.getInstance();
        if (mc.player == null || mc.level == null || mc.options.hideGui || mc.screen != null) return;
        var stack = mc.player.getMainHandItem();
        if (!(stack.getItem() instanceof GooBrushItem)) stack = mc.player.getOffhandItem();
        if (!GooBrushItem.isArea(stack)) return;
        var start = stack.get(JDTEDataComponents.COATING_START.get());
        if (start == null || !mc.level.dimension().equals(start.dimension())) return;

        var first = start.pos();
        boolean targeting = mc.hitResult instanceof BlockHitResult && mc.hitResult.getType() == HitResult.Type.BLOCK;
        var last = targeting ? ((BlockHitResult) mc.hitResult).getBlockPos() : first;
        boolean valid = GooBrushItem.validSize(first, last);
        boolean erase = mc.player.isShiftKeyDown() || stack.is(JDTEItems.GLOW_GOO_BRUSH.get()) && GooBrushItem.light(stack) == 0;
        color = !valid ? 0xffff5555 : erase ? 0xffff9450 : stack.is(JDTEItems.GLOW_GOO_BRUSH.get()) ? 0xffffdd49 : 0xff42ffee;
        var box = new AABB(first).minmax(new AABB(last));
        if (targeting) {
            String key = !valid ? "limit" : erase ? "erase" : "paint";
            caption = Component.translatable("jdte.goo.preview." + key)
                    .append("  " + (int) box.getXsize() + " × " + (int) box.getYsize() + " × " + (int) box.getZsize());
        }
        var pose = event.getPoseStack();
        var camera = event.getCamera().getPosition();
        var buffers = mc.renderBuffers().bufferSource();
        var lines = buffers.getBuffer(GooNetworkOverlay.LINES);
        pose.pushPose();
        pose.translate(-camera.x, -camera.y, -camera.z);
        LevelRenderer.renderLineBox(pose, lines, box.inflate(.008), (color >> 16 & 255) / 255f,
                (color >> 8 & 255) / 255f, (color & 255) / 255f, 1);
        if (!first.equals(last)) LevelRenderer.renderLineBox(pose, lines, new AABB(first).deflate(.035), 1, 1, 1, .8f);
        pose.popPose();
        buffers.endBatch(GooNetworkOverlay.LINES);
    }

    static void label(RenderGuiEvent.Post event) {
        if (caption == null) return;
        var g = event.getGuiGraphics();
        var font = Minecraft.getInstance().font;
        int x = g.guiWidth() / 2, y = g.guiHeight() / 2 + 19, w = font.width(caption) / 2 + 5;
        g.fill(x - w, y - 4, x + w, y + font.lineHeight + 3, 0xbe101014);
        g.drawCenteredString(font, caption, x, y, color);
    }
}
