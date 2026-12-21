package com.jdte.client.screens.util;

import com.jdte.JDTE;
import com.mojang.blaze3d.platform.Lighting;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.entity.EntityRenderDispatcher;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.client.extensions.common.IClientFluidTypeExtensions;
import net.neoforged.neoforge.fluids.FluidStack;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/**
 * Shared JDT / vanilla brewing-stand-style engraved drawing primitives, vertical centering math,
 * fluid pipe coloring, and clipped 3D entity preview rendering for productive machine GUIs.
 */
public final class MachineGuiStyle {
    public static final ResourceLocation WIDGETS = JDTE.id("textures/gui/greenhouse_widgets.png");
    public static final int WIDGETS_W = 128;
    public static final int WIDGETS_H = 32;
    /** Hand-shaded stage sprites (infusion vat, mixing flask, product trough); see blockbench/design/gui/machines6.py. */
    public static final ResourceLocation STAGE = JDTE.id("textures/gui/machine_stage_widgets.png");
    public static final ResourceLocation SLOT_SPRITE = ResourceLocation.withDefaultNamespace("container/slot");
    public static final ResourceLocation PULL_ITEMS_ICON =
            ResourceLocation.fromNamespaceAndPath("justdirethings", "textures/gui/buttons/pullitems.png");

    // Engraved vanilla bevel palette
    public static final int COL_DARK = 0xFF8B8B8B;
    public static final int COL_SHADOW = 0xFF373737;
    public static final int COL_WHITE = 0xFFFFFFFF;
    public static final int COL_LOCKED_BG = 0xFFBABABA;
    public static final int COL_LOCKED_SH = 0xFFA0A0A0;
    public static final int COL_LOCKED_HI = 0xFFE2E2E2;

    // Standard animated fill colors
    public static final int COL_WATER = 0xFF3468D6;
    public static final int COL_WATER_HI = 0xFF78AAFA;
    public static final int COL_GOLD = 0xFFF0B028;
    public static final int COL_GOLD_HI = 0xFFFFE882;
    public static final int COL_GREEN = 0xFF68C848;
    public static final int COL_GREEN_SH = 0xFF38822C;
    public static final int COL_RED = 0xFFD64234;
    public static final int COL_RED_SH = 0xFF962820;
    public static final int COL_AMBER = 0xFFE89424;
    public static final int COL_AMBER_SH = 0xFF9E5A10;
    public static final int COL_CRIMSON = 0xFFD82848;
    public static final int COL_CRIMSON_HI = 0xFFFF7A90;
    public static final int COL_CYAN = 0xFF288CC4;
    public static final int COL_CYAN_HI = 0xFF7BE2FF;
    public static final int COL_ENERGY = 0xFFC82828;
    public static final int COL_ENERGY_HI = 0xFFFF7850;
    public static final int COL_IDLE = 0xFF707870;
    public static final int COL_IDLE_SH = 0xFF525852;

    private MachineGuiStyle() {
    }

    /**
     * Computes {@code topPos} so the entire JDT machine screen — from title bar top
     * ({@code topPos - extraHeight - 46}) to player inventory bottom ({@code topPos + 168}) —
     * sits centered vertically in the viewport without clipping the top title bar.
     */
    public static int centeredTopPos(int screenHeight, int extraHeight) {
        int visualTopOffset = extraHeight + 46;
        int visualHeight = visualTopOffset + 168;
        int desiredTop = Math.max(2, (screenHeight - visualHeight) / 2);
        return desiredTop + visualTopOffset;
    }

    public static void drawRecess(GuiGraphics graphics, int x0, int y0, int x1, int y1) {
        graphics.fill(x0, y0, x1, y1, COL_DARK);
        graphics.fill(x0, y0, x1 - 1, y0 + 1, COL_SHADOW);
        graphics.fill(x0, y0, x0 + 1, y1 - 1, COL_SHADOW);
        graphics.fill(x0 + 1, y1 - 1, x1, y1, COL_WHITE);
        graphics.fill(x1 - 1, y0 + 1, x1, y1, COL_WHITE);
    }

    /** 4px engraved horizontal pipe with optional colored fluid fill and animated flow highlights. */
    public static void drawPipeH(GuiGraphics graphics, int x0, int x1, int y,
                                 int[] colors, boolean filled, boolean flowing, long animMs, boolean leftToRight) {
        if (x1 <= x0) return;
        graphics.fill(x0, y, x1, y + 1, COL_SHADOW);
        graphics.fill(x0, y + 1, x1, y + 3, COL_DARK);
        graphics.fill(x0, y + 3, x1, y + 4, COL_WHITE);
        if (!filled) return;
        graphics.fill(x0, y + 1, x1, y + 3, colors[0]);
        if (flowing) {
            int step = (int) ((animMs / 110L) % 6L);
            int phase = leftToRight ? step : (5 - step);
            for (int px = x0 + phase; px < x1 - 1; px += 6) {
                graphics.fill(px, y + 1, Math.min(x1, px + 2), y + 2, colors[1]);
            }
        }
    }

    /** 4px engraved vertical pipe with optional colored fluid fill and animated flow highlights. */
    public static void drawPipeV(GuiGraphics graphics, int x, int y0, int y1,
                                 int[] colors, boolean filled, boolean flowing, long animMs, boolean downward) {
        if (y1 <= y0) return;
        graphics.fill(x, y0, x + 1, y1, COL_SHADOW);
        graphics.fill(x + 1, y0, x + 3, y1, COL_DARK);
        graphics.fill(x + 3, y0, x + 4, y1, COL_WHITE);
        if (!filled) return;
        graphics.fill(x + 1, y0, x + 3, y1, colors[0]);
        if (flowing) {
            int step = (int) ((animMs / 110L) % 6L);
            int phase = downward ? step : (5 - step);
            for (int py = y0 + phase; py < y1 - 1; py += 6) {
                graphics.fill(x + 1, py, x + 2, Math.min(y1, py + 2), colors[1]);
            }
        }
    }

    /** Draws a 4x2 irrigation/infusion nozzle whose core matches the fluid color when active. */
    public static void drawNozzle(GuiGraphics graphics, int x, int y, boolean active, int[] fluidColors) {
        graphics.fill(x, y, x + 4, y + 2, COL_SHADOW);
        graphics.fill(x + 1, y, x + 3, y + 2, active ? fluidColors[0] : COL_DARK);
        graphics.fill(x + 3, y + 1, x + 4, y + 2, COL_WHITE);
    }

    /** 4px engraved horizontal progress gauge. */
    public static void drawGauge(GuiGraphics graphics, int x0, int x1, int y, float frac, int topCol, int botCol) {
        graphics.fill(x0, y, x1, y + 1, COL_SHADOW);
        graphics.fill(x0, y + 1, x1, y + 3, COL_DARK);
        graphics.fill(x0, y + 3, x1, y + 4, COL_WHITE);
        int end = x0 + (int) ((x1 - x0) * Math.clamp(frac, 0.0F, 1.0F));
        if (end > x0) {
            graphics.fill(x0, y + 1, end, y + 2, topCol);
            graphics.fill(x0, y + 2, end, y + 3, botCol);
        }
    }

    /** Row of engraved down-chevrons that light up gold as progress advances. */
    public static void drawChevrons(GuiGraphics graphics, int x0, int y, int width, float frac) {
        int count = width / 10;
        int lit = Math.clamp((int) (count * Math.clamp(frac, 0.0F, 1.0F) + 1e-4F), 0, count);
        for (int k = 0; k < count; k++) {
            int cx = x0 + k * 10 + 1;
            int u = k < lit ? 8 : 0;
            graphics.blit(WIDGETS, cx, y, u, 0, 7, 6, WIDGETS_W, WIDGETS_H);
        }
    }

    public static void drawLockedSlot(GuiGraphics graphics, int sx, int sy) {
        graphics.fill(sx - 1, sy - 1, sx + 17, sy + 17, COL_LOCKED_BG);
        graphics.fill(sx - 1, sy - 1, sx + 16, sy, COL_LOCKED_SH);
        graphics.fill(sx - 1, sy - 1, sx, sy + 16, COL_LOCKED_SH);
        graphics.fill(sx, sy + 16, sx + 17, sy + 17, COL_LOCKED_HI);
        graphics.fill(sx + 16, sy, sx + 17, sy + 17, COL_LOCKED_HI);
    }

    public static void drawLockedTierBadge(GuiGraphics graphics, Font font, int centerX, int rowY, String label) {
        RenderSystem.enableBlend();
        graphics.blit(WIDGETS, centerX - 24, rowY, 80, 0, 16, 16, WIDGETS_W, WIDGETS_H);
        RenderSystem.disableBlend();
        drawScaledTextLeft(graphics, font, label, centerX - 4, rowY + 5, 0.75F, 0x787878);
    }

    /** Resolves {baseColor, highlightColor} for a fluid's engraved pipe/chamber visualization. */
    public static int[] resolveFluidColors(FluidStack fluidStack) {
        if (fluidStack == null || fluidStack.isEmpty()) {
            return new int[]{COL_WATER, COL_WATER_HI};
        }
        int tint = IClientFluidTypeExtensions.of(fluidStack.getFluid()).getTintColor(fluidStack);
        int rgb = tint & 0xFFFFFF;
        if (rgb == 0xFFFFFF || rgb == 0) {
            ResourceLocation id = BuiltInRegistries.FLUID.getKey(fluidStack.getFluid());
            String path = id == null ? "" : id.getPath();
            if (path.contains("life") || path.contains("blood")) {
                return new int[]{COL_CRIMSON, COL_CRIMSON_HI};
            }
            if (path.contains("time") || path.contains("polymorph")) {
                return new int[]{COL_CYAN, COL_CYAN_HI};
            }
            if (path.contains("nutrient") || path.contains("xp") || path.contains("experience") || path.contains("bio")) {
                return new int[]{0xFF42B43A, 0xFF8EF078};
            }
            if (path.contains("lava") || path.contains("fuel") || path.contains("blaze")) {
                return new int[]{0xFFE06418, 0xFFFFBE58};
            }
            if (path.contains("portal") || path.contains("unstable")) {
                return new int[]{0xFF8C3CD6, 0xFFC88EFF};
            }
            return new int[]{COL_WATER, COL_WATER_HI};
        }
        int r = rgb >> 16 & 0xFF;
        int g = rgb >> 8 & 0xFF;
        int b = rgb & 0xFF;
        int base = 0xFF000000 | (r * 215 / 255) << 16 | (g * 215 / 255) << 8 | (b * 215 / 255);
        int hi = 0xFF000000
                | Math.min(255, r + (255 - r) / 2) << 16
                | Math.min(255, g + (255 - g) / 2) << 8
                | Math.min(255, b + (255 - b) / 2);
        return new int[]{base, hi};
    }

    /** Renders a rotating 3D entity cleanly clipped inside an engraved recess box [x0, x1) x [y0, y1). */
    public static void renderEntityInBox(GuiGraphics graphics, int x0, int y0, int x1, int y1,
                                         Entity entity, float yawDegrees) {
        if (entity == null) return;
        float boxW = Math.max(8.0F, (x1 - x0) - 4.0F);
        float boxH = Math.max(8.0F, (y1 - y0) - 4.0F);
        float width = Math.max(0.45F, entity.getBbWidth() * 1.15F);
        float height = Math.max(0.45F, entity.getBbHeight());
        float scale = Math.min(boxW / width, boxH / height) * 0.72F;

        enableScissor(graphics, x0 + 1, y0 + 1, x1 - 1, y1 - 1);
        PoseStack pose = graphics.pose();
        var originalPose = pose.last();
        EntityRenderDispatcher dispatcher = Minecraft.getInstance().getEntityRenderDispatcher();
        try {
            float centerX = (x0 + x1) * 0.5F;
            float baseY = y1 - 3.0F - Math.max(0.0F, (boxH - height * scale) * 0.35F);
            Quaternionf spin = Axis.YP.rotationDegrees(yawDegrees);
            if (entity instanceof LivingEntity living) {
                // The inventory renderer flips Z. Rotate an extra half turn to keep the preview upright.
                InventoryScreen.renderEntityInInventory(graphics, centerX, baseY, scale, new Vector3f(),
                        Axis.XP.rotationDegrees(180.0F + 14.0F).mul(spin), null, living);
                return;
            }

            pose.pushPose();
            pose.translate(centerX, baseY, 50.0F);
            pose.scale(scale, -scale, scale);
            pose.mulPose(Axis.XP.rotationDegrees(14.0F).mul(spin));
            Lighting.setupForEntityInInventory();
            dispatcher.setRenderShadow(false);
            dispatcher.render(entity, 0.0D, 0.0D, 0.0D, 0.0F, 1.0F,
                    pose, graphics.bufferSource(), LightTexture.FULL_BRIGHT);
            graphics.flush();
        } catch (Throwable ignored) {
            // Never let a modded entity renderer break the machine GUI.
        } finally {
            dispatcher.setRenderShadow(true);
            while (pose.last() != originalPose && !pose.clear()) pose.popPose();
            Lighting.setupFor3DItems();
            graphics.disableScissor();
        }
    }

    // ---------------------------------------------------------------- v5 shared grid ----
    public static final int COL_GOLD_SH = 0xFFB07818;
    public static final int COL_GLASS = 0xFFACC4CC;
    public static final int COL_DARK_GLASS = 0xFF40464A;
    public static final int COL_TEXT = 0x545454;
    private static final ResourceLocation HEART_CONTAINER = ResourceLocation.withDefaultNamespace("hud/heart/container");
    private static final ResourceLocation HEART_FULL = ResourceLocation.withDefaultNamespace("hud/heart/full");
    private static final ResourceLocation HEART_HALF = ResourceLocation.withDefaultNamespace("hud/heart/half");

    public static int lerpColor(int a, int b, float t) {
        t = Math.clamp(t, 0.0F, 1.0F);
        int ar = a >> 16 & 0xFF, ag = a >> 8 & 0xFF, ab = a & 0xFF;
        int br = b >> 16 & 0xFF, bg = b >> 8 & 0xFF, bb = b & 0xFF;
        return 0xFF000000 | (int) (ar + (br - ar) * t) << 16 | (int) (ag + (bg - ag) * t) << 8 | (int) (ab + (bb - ab) * t);
    }

    public static TextureAtlasSprite blockSprite(String name) {
        return Minecraft.getInstance().getTextureAtlas(InventoryMenu.BLOCK_ATLAS)
                .apply(ResourceLocation.withDefaultNamespace("block/" + name));
    }

    /** Tiles a block sprite over [x0,x1) x [y0,y1) on a 16 px grid anchored at (originX, originY). */
    public static void fillSprite(GuiGraphics graphics, TextureAtlasSprite sprite, int x0, int y0, int x1, int y1,
                                  int originX, int originY, int rgbTint) {
        if (x1 <= x0 || y1 <= y0) return;
        enableScissor(graphics, x0, y0, x1, y1);
        graphics.setColor((rgbTint >> 16 & 0xFF) / 255.0F, (rgbTint >> 8 & 0xFF) / 255.0F, (rgbTint & 0xFF) / 255.0F, 1.0F);
        int startX = originX + Math.floorDiv(x0 - originX, 16) * 16;
        int startY = originY + Math.floorDiv(y0 - originY, 16) * 16;
        for (int ty = startY; ty < y1; ty += 16) {
            for (int tx = startX; tx < x1; tx += 16) {
                graphics.blit(tx, ty, 0, 16, 16, sprite);
            }
        }
        graphics.setColor(1.0F, 1.0F, 1.0F, 1.0F);
        graphics.disableScissor();
    }

    private static final int[] SHALLOW_ORES = {0xFFD8AF93, 0xFF2E2E2E, 0xFFE07C4E, 0xFF2E2E2E, 0xFFD8AF93};
    private static final int[] DEEP_ORES = {0xFF5DECF5, 0xFFE0281E, 0xFF2C5FC0, 0xFFFCEE4B, 0xFFD8AF93, 0xFF17DD62};

    /** Scissor in GUI coordinates that also honours the current pose translation (JEI draws translated). */
    public static void enableScissor(GuiGraphics graphics, int x0, int y0, int x1, int y1) {
        org.joml.Matrix4f pose = graphics.pose().last().pose();
        org.joml.Vector3f a = pose.transformPosition(x0, y0, 0.0F, new org.joml.Vector3f());
        org.joml.Vector3f b = pose.transformPosition(x1, y1, 0.0F, new org.joml.Vector3f());
        graphics.enableScissor(Math.round(a.x), Math.round(a.y), Math.round(b.x), Math.round(b.y));
    }

    /** Ground cross-section; the drill string sinks from the surface into the deepslate with {@code frac}. */
    public static void drawStrata(GuiGraphics graphics, Font font, int x0, int y0, int x1, int y1, float frac, String label) {
        drawRecess(graphics, x0, y0, x1, y1);
        int ix0 = x0 + 1;
        int ix1 = x1 - 1;
        int height = y1 - y0;
        int surface = y0 + Math.max(5, height / 8);
        int dirtEnd = surface + 3 + Math.max(4, height / 9);
        int stoneEnd = dirtEnd + height / 3;
        graphics.fill(ix0, y0 + 1, ix1, surface, COL_GLASS);
        fillSprite(graphics, blockSprite("grass_block_top"), ix0, surface, ix1, surface + 3, x0, surface, 0x7CBD6B);
        fillSprite(graphics, blockSprite("dirt"), ix0, surface + 3, ix1, dirtEnd, x0, surface + 3, 0xFFFFFF);
        fillSprite(graphics, blockSprite("stone"), ix0, dirtEnd, ix1, stoneEnd, x0, dirtEnd, 0xFFFFFF);
        fillSprite(graphics, blockSprite("deepslate"), ix0, stoneEnd, ix1, y1 - 1, x0, stoneEnd, 0xFFFFFF);

        int cx = (x0 + x1) / 2;
        int columns = Math.max(2, (x1 - x0 - 8) / 13);
        int step = (x1 - x0 - 12) / columns;
        for (int band = 0; band < 2; band++) {
            int[] ores = band == 0 ? SHALLOW_ORES : DEEP_ORES;
            int ya = band == 0 ? dirtEnd + 2 : stoneEnd + 3;
            int span = Math.max(3, (band == 0 ? stoneEnd : y1 - 3) - ya - 4);
            for (int k = 0; k < columns; k++) {
                int ox = x0 + 4 + k * step + (k * 7 + band * 3) % 6;
                if (Math.abs(ox + 2 - cx) < 8 || ox + 6 > ix1) continue;
                int oy = ya + (k * 11 + band * 5) % span;
                int col = ores[k % ores.length];
                graphics.fill(ox, oy, ox + 2, oy + 2, col);
                graphics.fill(ox + 3, oy + 1, ox + 5, oy + 3, col);
                graphics.fill(ox + 1, oy + 3, ox + 3, oy + 4, col);
            }
        }

        int depth = surface + (int) ((y1 - 8 - surface) * Math.clamp(frac, 0.0F, 1.0F));
        graphics.fill(cx - 3, surface, cx + 3, depth, 0xFF242428);
        graphics.fill(cx - 1, y0 + 3, cx + 1, depth, 0xFFB0B0B0);
        graphics.fill(cx - 6, y0 + 2, cx + 6, y0 + 4, 0xFF5A5A60);
        graphics.fill(cx - 6, y0 + 4, cx - 5, surface, 0xFF5A5A60);
        graphics.fill(cx + 5, y0 + 4, cx + 6, surface, 0xFF5A5A60);
        for (int k = 0; k < 5; k++) {
            graphics.fill(cx - 3 + k / 2, depth + k, cx + 3 - k / 2, depth + k + 1, k < 3 ? COL_GOLD_HI : COL_GOLD_SH);
        }
        if (label != null) {
            drawScaledTextRight(graphics, font, label, x1 - 3, y0 + 2, 0.5F, 0xFF464646);
        }
    }

    /** Small pasture backdrop (grey back wall, fence, grass strip) for windows that show a live animal. */
    public static void drawPasture(GuiGraphics graphics, int x0, int y0, int x1, int y1) {
        drawRecess(graphics, x0, y0, x1, y1);
        graphics.fill(x0 + 1, y0 + 1, x1 - 1, y1 - 1, 0xFF9EA4A8);
        TextureAtlasSprite planks = blockSprite("oak_planks");
        for (int ry : new int[]{y1 - 26, y1 - 17}) {
            if (ry > y0 + 2) fillSprite(graphics, planks, x0 + 1, ry, x1 - 1, ry + 3, x0, ry, 0xFFFFFF);
        }
        for (int fx = x0 + 6; fx < x1 - 6; fx += 18) {
            fillSprite(graphics, planks, fx, Math.max(y0 + 1, y1 - 30), fx + 4, y1 - 8, fx, y1 - 30, 0xFFFFFF);
        }
        fillSprite(graphics, blockSprite("grass_block_top"), x0 + 1, y1 - 9, x1 - 1, y1 - 4, x0, y1 - 9, 0x7CBD6B);
        fillSprite(graphics, blockSprite("dirt"), x0 + 1, y1 - 4, x1 - 1, y1 - 1, x0, y1 - 4, 0xFFFFFF);
    }

    /** Right-pointing engraved chevrons (8 px pitch, 7 px tall) lighting gold left to right. */
    public static void drawChevronsRight(GuiGraphics graphics, int x0, int x1, int y, float frac) {
        int count = (x1 - x0) / 8;
        int lit = Math.clamp((int) (count * Math.clamp(frac, 0.0F, 1.0F) + 1e-4F), 0, count);
        for (int k = 0; k < count; k++) {
            int x = x0 + k * 8;
            boolean on = k < lit;
            for (int i = 0; i < 7; i++) {
                int d = 3 - Math.abs(i - 3);
                graphics.fill(x + d, y + i, x + d + 1, y + i + 1, on ? COL_GOLD_HI : COL_SHADOW);
                graphics.fill(x + d + 1, y + i, x + d + 2, y + i + 1, on ? COL_GOLD : COL_DARK);
                graphics.fill(x + d + 2, y + i, x + d + 3, y + i + 1, on ? COL_GOLD_SH : COL_WHITE);
            }
        }
    }

    /** Small 4x7 flow triangle pointing right. */
    public static void drawTriangle(GuiGraphics graphics, int x, int y, boolean on) {
        for (int i = 0; i < 4; i++) {
            graphics.fill(x + i, y + i, x + i + 1, y + 7 - i, on ? COL_GOLD : COL_DARK);
        }
        graphics.fill(x, y, x + 1, y + 7, on ? COL_GOLD_HI : COL_SHADOW);
    }

    /** Row of vanilla hearts filling left to right (half-heart steps). */
    public static void drawHearts(GuiGraphics graphics, int x, int y, int count, float frac) {
        int value = (int) (Math.clamp(frac, 0.0F, 1.0F) * count * 2 + 1e-4F);
        for (int k = 0; k < count; k++) {
            graphics.blitSprite(HEART_CONTAINER, x + k * 8, y, 9, 9);
            if (value >= 2 * k + 2) {
                graphics.blitSprite(HEART_FULL, x + k * 8, y, 9, 9);
            } else if (value >= 2 * k + 1) {
                graphics.blitSprite(HEART_HALF, x + k * 8, y, 9, 9);
            }
        }
    }

    /** A few translucent bubbles rising inside [x0,x1) x [y0,y1). */
    public static void drawBubbles(GuiGraphics graphics, int x0, int y0, int x1, int y1, long animMs, int count) {
        int w = x1 - x0 - 4;
        int h = y1 - y0 - 2;
        if (w <= 0 || h <= 2) return;
        for (int i = 0; i < count; i++) {
            int bx = x0 + 2 + (i * 37 + 11) % w;
            int by = y1 - 2 - (int) ((animMs / 90L + i * 13L) % h);
            int col = 0xA0FFFFFF;
            if (i % 2 == 0) {
                graphics.fill(bx, by, bx + 1, by + 1, col);
            } else {
                graphics.fill(bx, by - 1, bx + 1, by, col);
                graphics.fill(bx - 1, by, bx, by + 1, col);
                graphics.fill(bx + 1, by, bx + 2, by + 1, col);
                graphics.fill(bx, by + 1, bx + 1, by + 2, col);
            }
        }
    }

    /**
     * Round mixing vessel: fluids A and B spiral into each other, the product colour spreads from the centre
     * with progress. Pass {@code null} for a missing input fluid.
     */
    public static void drawStage(GuiGraphics graphics, int x, int y, int u, int v, int w, int h) {
        RenderSystem.enableBlend();
        graphics.blit(STAGE, x, y, u, v, w, h, 128, 128);
        RenderSystem.disableBlend();
    }

    public static void drawSwirlVessel(GuiGraphics graphics, int cx, int cy, int r, int[] colA, int[] colB,
                                       int[] colOut, float progress, float phase) {
        drawSwirl(graphics, cx, cy, r, colA, colB, colOut, progress, phase, true);
    }

    public static void drawSwirl(GuiGraphics graphics, int cx, int cy, int r, int[] colA, int[] colB,
                                 int[] colOut, float progress, float phase, boolean ring) {
        int[] a = colA == null ? new int[]{COL_DARK_GLASS, COL_DARK_GLASS} : colA;
        int[] b = colB == null ? new int[]{COL_DARK_GLASS, COL_DARK_GLASS} : colB;
        for (int y = -r; y <= r; y++) {
            int runStart = 0;
            int runCol = 0;
            for (int x = -r; x <= r + 1; x++) {
                int col = 0;
                double d = Math.hypot(x, y);
                if (x <= r && d <= r - 0.2D) {
                    double v = Math.sin((Math.atan2(y, x) - d * 0.38D + phase) * 2.0D);
                    col = v > 0 ? a[0] : b[0];
                    if (Math.abs(v) < 0.35D) col = lerpColor(a[0], b[0], 0.5F);
                    if (v > 0.85D) col = a[1];
                    else if (v < -0.92D) col = b[1];
                    float k = Math.clamp((float) ((progress * (r + 5) - d) / 5.0D), 0.0F, 1.0F);
                    if (k > 0.0F) col = lerpColor(col, colOut[0], k);
                    if (k > 0.95F && Math.floorMod(x * 3 + y * 5, 11) == 0) col = colOut[1];
                }
                if (col != runCol) {
                    if (runCol != 0) graphics.fill(cx + runStart, cy + y, cx + x, cy + y + 1, runCol);
                    runStart = x;
                    runCol = col;
                }
            }
        }
        if (!ring) return;
        for (int y = -r - 1; y <= r + 1; y++) {
            for (int x = -r - 1; x <= r + 1; x++) {
                double d = Math.hypot(x, y);
                if (d > r - 0.2D && d <= r + 0.8D) {
                    graphics.fill(cx + x, cy + y, cx + x + 1, cy + y + 1, x + y < 0 ? COL_SHADOW : COL_WHITE);
                }
            }
        }
    }

    /** Horizontal dark-glass tank recess; draw the fluid inside, then {@link #drawHTankTicks}. */
    public static void drawHTankFrame(GuiGraphics graphics, int x0, int y0, int x1, int y1) {
        drawRecess(graphics, x0, y0, x1, y1);
        graphics.fill(x0 + 1, y0 + 1, x1 - 1, y1 - 1, COL_DARK_GLASS);
    }

    public static void drawHTankTicks(GuiGraphics graphics, int x0, int y0, int x1, int y1) {
        for (int k = 1; k < 4; k++) {
            int xx = x0 + 1 + (x1 - x0 - 2) * k / 4;
            graphics.fill(xx, y1 - 4, xx + 1, y1 - 1, 0xFF282828);
        }
        graphics.fill(x0 + 3, y0 + 2, x1 - 3, y0 + 3, 0x46FFFFFF);
    }

    /** Output store: row-major slots, locked tiers ghosted with one capacity card + "+N" each. */
    public static void drawStore(GuiGraphics graphics, Font font, int x, int y, int cols, int rows,
                                 int activeSlots, int perTier) {
        int total = cols * rows;
        for (int i = 0; i < total; i++) {
            int sx = x + (i % cols) * 18;
            int sy = y + (i / cols) * 18;
            if (i < activeSlots) {
                graphics.blitSprite(SLOT_SPRITE, sx - 1, sy - 1, 18, 18);
            } else {
                drawLockedSlot(graphics, sx, sy);
            }
        }
        for (int start = 0; start < total; start += perTier) {
            if (start >= activeSlots) {
                int centerX = x + (start % cols) * 18 + perTier * 9 - 1;
                drawLockedTierBadge(graphics, font, centerX, y + (start / cols) * 18, "+" + perTier);
            }
        }
    }

    public static boolean isLockedStoreSlot(int x, int y, int cols, int rows, int activeSlots, int mouseX, int mouseY) {
        int dx = mouseX - (x - 1);
        int dy = mouseY - (y - 1);
        if (dx < 0 || dy < 0 || dx >= cols * 18 || dy >= rows * 18) return false;
        return (dy / 18) * cols + dx / 18 >= activeSlots;
    }

    /** Item drawn translucent as a "goes here / comes out here" hint. */
    public static void drawGhostItem(GuiGraphics graphics, ItemStack stack, int x, int y, float alpha) {
        if (stack.isEmpty()) return;
        RenderSystem.enableBlend();
        RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, alpha);
        graphics.renderFakeItem(stack, x, y);
        graphics.flush();
        RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
    }

    /** Spawner cage back: recessed grey cell with a soul-cyan floor glow and thin bars behind the mob. */
    public static void drawCageBack(GuiGraphics graphics, int x, int y, int w, int h, boolean glowing) {
        drawRecess(graphics, x, y, x + w, y + h);
        int back = 0xFF74747C;
        graphics.fill(x + 1, y + 1, x + w - 1, y + h - 1, back);
        if (glowing) {
            for (int k = 0; k < 8; k++) {
                graphics.fill(x + 1, y + h - 2 - k, x + w - 1, y + h - 1 - k,
                        lerpColor(back, 0xFF60C8D2, 0.45F * (1 - k / 8.0F)));
            }
        }
        for (int bx = x + 5; bx < x + w - 4; bx += 9) {
            graphics.fill(bx, y + 4, bx + 1, y + h - 4, 0xFF4A4C58);
        }
    }

    /** Spawner-textured cage frame drawn over the mob. */
    public static void drawCageFrame(GuiGraphics graphics, int x, int y, int w, int h) {
        TextureAtlasSprite spawner = blockSprite("spawner");
        int ix0 = x + 1, iy0 = y + 1, ix1 = x + w - 1, iy1 = y + h - 1;
        int[][] strips = {{ix0, iy0, ix1, iy0 + 3}, {ix0, iy1 - 3, ix1, iy1}, {ix0, iy0 + 3, ix0 + 3, iy1 - 3},
                {ix1 - 3, iy0 + 3, ix1, iy1 - 3}};
        graphics.pose().pushPose();
        graphics.pose().translate(0.0F, 0.0F, 150.0F);
        for (int[] s : strips) {
            graphics.fill(s[0], s[1], s[2], s[3], 0xFF1B2A3A);
            fillSprite(graphics, spawner, s[0], s[1], s[2], s[3], ix0, iy0, 0xFFFFFF);
        }
        graphics.pose().popPose();
    }

    public static void drawScaledTextLeft(GuiGraphics graphics, Font font, String text, int x, int y, float scale, int color) {
        graphics.pose().pushPose();
        graphics.pose().translate(x, y, 0.0F);
        graphics.pose().scale(scale, scale, 1.0F);
        graphics.drawString(font, text, 0, 0, color, false);
        graphics.pose().popPose();
    }

    public static void drawScaledTextRight(GuiGraphics graphics, Font font, String text, int rightX, int y, float scale, int color) {
        graphics.pose().pushPose();
        graphics.pose().translate(rightX, y, 0.0F);
        graphics.pose().scale(scale, scale, 1.0F);
        graphics.drawString(font, text, -font.width(text), 0, color, false);
        graphics.pose().popPose();
    }

    public static void drawScaledTextCentered(GuiGraphics graphics, Font font, String text, int centerX, int y, float scale, int color) {
        graphics.pose().pushPose();
        graphics.pose().translate(centerX, y, 0.0F);
        graphics.pose().scale(scale, scale, 1.0F);
        graphics.drawString(font, text, -font.width(text) / 2, 0, color, false);
        graphics.pose().popPose();
    }
}
