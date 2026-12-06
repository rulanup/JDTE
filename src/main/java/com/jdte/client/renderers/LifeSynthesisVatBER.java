package com.jdte.client.renderers;

import com.jdte.JDTE;
import com.jdte.common.blockentities.LifeSynthesisVatBE;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.Sheets;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.client.extensions.common.IClientFluidTypeExtensions;
import net.neoforged.neoforge.fluids.FluidStack;

/**
 * Client-only display for the life synthesis vat: the progress sight glass, the nutrient and life
 * fluid feeds, and the culture tank, where the input sinks, shrinks and is rendered down into a
 * rising slurry. No entities, particles or server ticks; everything comes from synced BE state.
 * The input is drawn through the item renderer, so any future input (spawn eggs, mob drops) works.
 */
public class LifeSynthesisVatBER implements BlockEntityRenderer<LifeSynthesisVatBE> {
    private static final float WIDTH = 0.6F;
    private static final float MAX_HEIGHT = 0.85F;
    private static final float BOTTOM = 0.12F;
    private static final float OFFSET = 0.501F;

    private static final int LIFE_FLUID_COLOR = 0xBBDC143C;
    private static final int DEFAULT_NUTRIENT_COLOR = 0xAA4B8BD8;
    private static final int VIEW_DISTANCE = 24;

    /** Culture tank interior in the centre cell, in blocks (matches the model's tank glass). */
    private static final float TANK_HALF = 6.0F / 16.0F;
    private static final float SLURRY_FLOOR = 6.5F / 16.0F;
    private static final float SLURRY_MIN = 1.5F / 16.0F;
    private static final float SLURRY_MAX = 17.0F / 16.0F;
    private static final ResourceLocation SLURRY_TEXTURE =
            ResourceLocation.fromNamespaceAndPath(JDTE.MODID, "block/life_synthesis_culture");
    private static final int SLURRY_COLOR = 0xD8FFFFFF;
    private static final int BUBBLE_COLOR = 0xF0FFD0D8;
    private static final float[][] BUBBLES = {
            {-0.22F, -0.15F, 0.00F}, {0.18F, 0.20F, 0.37F}, {0.05F, -0.24F, 0.71F},
            {-0.12F, 0.23F, 0.19F}, {0.25F, -0.05F, 0.55F}, {-0.26F, 0.08F, 0.88F}};

    private static final float ITEM_SCALE = 0.42F;
    private static final float ITEM_TOP = 1.32F;

    public LifeSynthesisVatBER(BlockEntityRendererProvider.Context context) {
    }

    @Override
    public void render(LifeSynthesisVatBE vat, float partialTick, PoseStack poseStack,
                       MultiBufferSource buffers, int packedLight, int packedOverlay) {
        Direction facing = vat.getBlockState().getValue(BlockStateProperties.FACING);
        if (!facing.getAxis().isHorizontal()) facing = Direction.NORTH;
        float progress = Math.min(1.0F, Math.max(0.0F, vat.getRenderProgress()));
        boolean running = vat.getSyncedRunning();
        float time = (vat.getLevel() == null ? 0L : vat.getLevel().getGameTime()) + partialTick;
        if (progress > 0.001F || running) {
            int progressColor = switch (vat.getSyncedTierCode()) {
                case 1 -> 0xCCB03A3A;
                case 2 -> 0xCC8B1A1A;
                case 3 -> 0xCC6A1A9B;
                default -> 0x66333333;
            };
            int nutrientColor = fluidColor(vat.getNutrientTank().getFluid(), DEFAULT_NUTRIENT_COLOR);
            float height = progress > 0.001F ? Math.max(0.05F, MAX_HEIGHT * progress) : 0.0F;
            renderProcessGeometry(poseStack, facing, progressColor, height, nutrientColor, running, time);
        }
        if (!running && progress <= 0.001F) return;
        float level = SLURRY_FLOOR + SLURRY_MIN + (SLURRY_MAX - SLURRY_MIN) * progress;
        renderSlurry(poseStack, buffers, facing, level, running, time);
        if (running) renderDissolvingInput(vat, poseStack, buffers, packedLight, facing, progress, level, time);
    }

    /** Rising slurry column with a gentle surface wobble and bubbles while running. */
    private static void renderSlurry(PoseStack poseStack, MultiBufferSource buffers, Direction facing,
                                     float level, boolean running, float time) {
        TextureAtlasSprite sprite = Minecraft.getInstance().getTextureAtlas(InventoryMenu.BLOCK_ATLAS).apply(SLURRY_TEXTURE);
        VertexConsumer consumer = buffers.getBuffer(Sheets.translucentCullBlockSheet());
        float cx = 0.5F - facing.getStepX();
        float cz = 0.5F - facing.getStepZ();
        float top = level + (running ? 0.012F * (float) Math.sin(time * 0.15F) : 0.0F);
        PoseStack.Pose pose = poseStack.last();
        cube(consumer, pose, sprite, cx - TANK_HALF, SLURRY_FLOOR, cz - TANK_HALF,
                cx + TANK_HALF, top, cz + TANK_HALF, SLURRY_COLOR, false);
        if (!running) return;
        float depth = top - SLURRY_FLOOR;
        for (float[] bubble : BUBBLES) {
            float rise = (time * 0.018F + bubble[2]) % 1.0F;
            float y = SLURRY_FLOOR + 0.03F + rise * Math.max(0.0F, depth - 0.08F);
            float r = 0.018F + 0.014F * rise;
            float bx = cx + bubble[0] + 0.02F * (float) Math.sin(time * 0.2F + bubble[2] * 9.0F);
            float bz = cz + bubble[1];
            cube(consumer, pose, sprite, bx - r, y - r, bz - r, bx + r, y + r, bz + r, BUBBLE_COLOR, true);
        }
    }

    /**
     * The input hovers in the throat, then sinks into the slurry as progress rises, shrinking and
     * tumbling; once it is under the surface it takes the red hurt tint, so it reads as being
     * dissolved rather than just hidden.
     */
    private static void renderDissolvingInput(LifeSynthesisVatBE vat, PoseStack poseStack, MultiBufferSource buffers,
                                              int packedLight, Direction facing, float progress, float level, float time) {
        ItemStack stack = vat.getRenderInputItem();
        if (stack.isEmpty()) return;
        float remaining = 1.0F - (float) Math.pow(progress, 1.4D);
        float scale = ITEM_SCALE * (0.15F + 0.85F * remaining);
        if (scale < 0.02F) return;
        float sink = Math.min(1.0F, progress * 1.6F);
        float y = ITEM_TOP + (level - 0.05F - ITEM_TOP) * sink + 0.03F * (float) Math.sin(time * 0.12F);
        boolean submerged = y < level;
        poseStack.pushPose();
        poseStack.translate(0.5D - facing.getStepX(), y, 0.5D - facing.getStepZ());
        poseStack.mulPose(Axis.YP.rotationDegrees(time * 1.5F % 360.0F));
        poseStack.mulPose(Axis.ZP.rotationDegrees(progress * 50.0F * (float) Math.sin(time * 0.05F)));
        // Squash a little as it breaks down.
        poseStack.scale(scale, scale * (0.7F + 0.3F * remaining), scale);
        int overlay = submerged ? OverlayTexture.pack(OverlayTexture.u(0.0F), OverlayTexture.v(true))
                : OverlayTexture.NO_OVERLAY;
        Minecraft.getInstance().getItemRenderer().renderStatic(stack, ItemDisplayContext.FIXED,
                Math.max(packedLight, LightTexture.pack(9, 9)), overlay, poseStack, buffers, vat.getLevel(), 0);
        poseStack.popPose();
    }

    private static void cube(VertexConsumer c, PoseStack.Pose pose, TextureAtlasSprite s,
                             float x0, float y0, float z0, float x1, float y1, float z1, int color, boolean bottom) {
        float u0 = s.getU0(), u1 = s.getU1(), v0 = s.getV0(), v1 = s.getV1();
        float vh = s.getV(Math.min(1.0F, (y1 - y0) * 0.75F));
        int light = LightTexture.FULL_BRIGHT;
        face(c, pose, color, light, 0, 1, 0, u0, v0, u1, v1,
                x0, y1, z0, x0, y1, z1, x1, y1, z1, x1, y1, z0);
        if (bottom) face(c, pose, color, light, 0, -1, 0, u0, v0, u1, v1,
                x0, y0, z1, x0, y0, z0, x1, y0, z0, x1, y0, z1);
        face(c, pose, color, light, 0, 0, -1, u0, v0, u1, vh,
                x1, y1, z0, x1, y0, z0, x0, y0, z0, x0, y1, z0);
        face(c, pose, color, light, 0, 0, 1, u0, v0, u1, vh,
                x0, y1, z1, x0, y0, z1, x1, y0, z1, x1, y1, z1);
        face(c, pose, color, light, -1, 0, 0, u0, v0, u1, vh,
                x0, y1, z0, x0, y0, z0, x0, y0, z1, x0, y1, z1);
        face(c, pose, color, light, 1, 0, 0, u0, v0, u1, vh,
                x1, y1, z1, x1, y0, z1, x1, y0, z0, x1, y1, z0);
    }

    /** Quad in order top-left, bottom-left, bottom-right, top-right of the texture. */
    private static void face(VertexConsumer c, PoseStack.Pose pose, int color, int light, float nx, float ny, float nz,
                             float u0, float v0, float u1, float v1,
                             float ax, float ay, float az, float bx, float by, float bz,
                             float cx, float cy, float cz, float dx, float dy, float dz) {
        vertex(c, pose, ax, ay, az, u0, v0, color, light, nx, ny, nz);
        vertex(c, pose, bx, by, bz, u0, v1, color, light, nx, ny, nz);
        vertex(c, pose, cx, cy, cz, u1, v1, color, light, nx, ny, nz);
        vertex(c, pose, dx, dy, dz, u1, v0, color, light, nx, ny, nz);
    }

    private static void vertex(VertexConsumer c, PoseStack.Pose pose, float x, float y, float z, float u, float v,
                               int color, int light, float nx, float ny, float nz) {
        c.addVertex(pose, x, y, z).setColor(color).setUv(u, v).setOverlay(OverlayTexture.NO_OVERLAY)
                .setLight(light).setNormal(pose, nx, ny, nz);
    }

    private void renderProcessGeometry(PoseStack poseStack, Direction facing, int progressColor, float height,
                                       int nutrientColor, boolean running, float time) {
        Direction right = facing.getClockWise();
        double centerX = 0.5D - facing.getStepX();
        double centerZ = 0.5D - facing.getStepZ();
        double pulse = 0.03D * Math.sin(time * 0.25D);

        RenderSystem.setShader(GameRenderer::getPositionColorShader);
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.disableCull();
        PoseStack.Pose pose = poseStack.last();
        BufferBuilder buffer = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);

        if (height > 0.0F) {
            double windowX = 0.5D + facing.getStepX() * OFFSET;
            double windowZ = 0.5D + facing.getStepZ() * OFFSET;
            float halfWidth = WIDTH / 2.0F;
            float top = BOTTOM + height;
            addVertex(buffer, pose, windowX + right.getStepX() * halfWidth, 0.5D + top,
                    windowZ + right.getStepZ() * halfWidth, progressColor);
            addVertex(buffer, pose, windowX - right.getStepX() * halfWidth, 0.5D + top,
                    windowZ - right.getStepZ() * halfWidth, progressColor);
            addVertex(buffer, pose, windowX - right.getStepX() * halfWidth, 0.5D + BOTTOM,
                    windowZ - right.getStepZ() * halfWidth, progressColor);
            addVertex(buffer, pose, windowX + right.getStepX() * halfWidth, 0.5D + BOTTOM,
                    windowZ + right.getStepZ() * halfWidth, progressColor);
        }

        if (running) {
            double leftX = centerX - right.getStepX() * 0.62D;
            double leftZ = centerZ - right.getStepZ() * 0.62D;
            double rightX = centerX + right.getStepX() * 0.62D;
            double rightZ = centerZ + right.getStepZ() * 0.62D;
            addBox(buffer, pose, leftX, 0.30D, leftZ, 0.20D, 0.16D, 0.20D, nutrientColor);
            addBox(buffer, pose, leftX, 0.46D, leftZ, 0.075D, 0.72D + pulse, 0.075D, nutrientColor);
            addBox(buffer, pose, rightX, 0.30D, rightZ, 0.20D, 0.16D, 0.20D, LIFE_FLUID_COLOR);
            addBox(buffer, pose, rightX, 0.46D, rightZ, 0.075D, 0.72D - pulse, 0.075D, LIFE_FLUID_COLOR);
        }

        BufferUploader.drawWithShader(buffer.buildOrThrow());
        RenderSystem.enableCull();
        RenderSystem.disableBlend();
    }

    private static int fluidColor(FluidStack stack, int fallback) {
        if (stack.isEmpty()) return fallback;
        int color = IClientFluidTypeExtensions.of(stack.getFluid()).getTintColor(stack);
        return 0xAA000000 | color & 0x00FFFFFF;
    }

    private static void addBox(BufferBuilder buffer, PoseStack.Pose pose, double centerX, double minY,
                               double centerZ, double sizeX, double height, double sizeZ, int color) {
        double minX = centerX - sizeX / 2.0D;
        double maxX = centerX + sizeX / 2.0D;
        double maxY = minY + height;
        double minZ = centerZ - sizeZ / 2.0D;
        double maxZ = centerZ + sizeZ / 2.0D;
        quad(buffer, pose, minX, minY, minZ, maxX, minY, minZ, maxX, minY, maxZ, minX, minY, maxZ, color);
        quad(buffer, pose, minX, maxY, maxZ, maxX, maxY, maxZ, maxX, maxY, minZ, minX, maxY, minZ, color);
        quad(buffer, pose, minX, minY, maxZ, maxX, minY, maxZ, maxX, maxY, maxZ, minX, maxY, maxZ, color);
        quad(buffer, pose, maxX, minY, minZ, minX, minY, minZ, minX, maxY, minZ, maxX, maxY, minZ, color);
        quad(buffer, pose, minX, minY, minZ, minX, minY, maxZ, minX, maxY, maxZ, minX, maxY, minZ, color);
        quad(buffer, pose, maxX, minY, maxZ, maxX, minY, minZ, maxX, maxY, minZ, maxX, maxY, maxZ, color);
    }

    private static void quad(BufferBuilder buffer, PoseStack.Pose pose,
                             double x1, double y1, double z1, double x2, double y2, double z2,
                             double x3, double y3, double z3, double x4, double y4, double z4, int color) {
        addVertex(buffer, pose, x1, y1, z1, color);
        addVertex(buffer, pose, x2, y2, z2, color);
        addVertex(buffer, pose, x3, y3, z3, color);
        addVertex(buffer, pose, x4, y4, z4, color);
    }

    private static void addVertex(BufferBuilder buffer, PoseStack.Pose pose, double x, double y, double z, int color) {
        buffer.addVertex(pose.pose(), (float) x, (float) y, (float) z).setColor(color);
    }

    @Override
    public AABB getRenderBoundingBox(LifeSynthesisVatBE vat) {
        BlockPos pos = vat.getBlockPos();
        return new AABB(pos).inflate(2.0D, 1.0D, 2.0D);
    }

    @Override
    public boolean shouldRenderOffScreen(LifeSynthesisVatBE vat) {
        return false;
    }

    @Override
    public int getViewDistance() {
        return VIEW_DISTANCE;
    }
}
