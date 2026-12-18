package com.jdte.client.screens;

import com.direwolf20.justdirethings.util.MiscTools;
import com.jdte.common.containers.SolarPanelContainer;
import java.text.NumberFormat;
import java.util.List;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;

/** Authentic JDT-style solar panel status GUI matching Just Dyna Things (power bar + environment status). */
public class SolarPanelScreen extends AbstractContainerScreen<SolarPanelContainer> {
    private static final ResourceLocation BACKGROUND =
            ResourceLocation.fromNamespaceAndPath("justdirethings", "background");
    private static final ResourceLocation POWERBAR =
            ResourceLocation.fromNamespaceAndPath("justdirethings", "textures/gui/powerbar.png");
    private static final ResourceLocation SLOT = ResourceLocation.withDefaultNamespace("container/slot");

    private static final int BAR_X = 10;
    private static final int BAR_Y = 8;
    private static final int BAR_W = 18;
    private static final int BAR_H = 72;

    public SolarPanelScreen(SolarPanelContainer menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        imageWidth = 176;
        imageHeight = 174;
        inventoryLabelY = 81;
    }

    private static String fmt(int value) {
        return NumberFormat.getIntegerInstance().format(value);
    }

    @Override
    protected void renderBg(GuiGraphics graphics, float partialTicks, int mouseX, int mouseY) {
        // JDT top status panel + recessed player inventory panel
        graphics.blitSprite(BACKGROUND, leftPos, topPos, imageWidth, 86);
        graphics.blitSprite(BACKGROUND, leftPos, topPos + 84, imageWidth, 90);
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                graphics.blitSprite(SLOT, leftPos + 7 + col * 18, topPos + 91 + row * 18, 18, 18);
            }
        }
        for (int col = 0; col < 9; col++) {
            graphics.blitSprite(SLOT, leftPos + 7 + col * 18, topPos + 149, 18, 18);
        }

        // JDT vertical FE power bar
        int bx = leftPos + BAR_X;
        int by = topPos + BAR_Y;
        graphics.blit(POWERBAR, bx, by, 0, 0, BAR_W, BAR_H, 36, 72);
        long stored = menu.isCreative() ? 1L : Math.max(0, menu.storedEnergy());
        long cap = menu.isCreative() ? 1L : Math.max(1, menu.capacity());
        int fill = (int) Math.clamp(stored * 70L / cap, 0L, 70L);
        if (fill > 0) {
            graphics.blit(POWERBAR, bx + 1, by + 71 - fill, 19, 70 - fill, 16, fill, 36, 72);
        }

        // Pure JDT text status directly on the #C6C6C6 panel
        int tx = leftPos + 34;
        int ty = topPos + 20;
        if (menu.isCreative()) {
            graphics.drawString(font, Component.translatable("jdte.screen.solar_panel.infinite"),
                    tx, ty, 0xFF306030, false);
            graphics.drawString(font, Component.translatable("jdte.screen.solar_panel.active"),
                    tx, ty + 14, 0xFF306030, false);
            return;
        }
        graphics.drawString(font, Component.translatable("jdte.screen.solar_panel.output",
                fmt(menu.currentGeneration())), tx, ty, menu.canGenerate() ? 0xFF306030 : 0xFF404040, false);
        graphics.drawString(font, Component.translatable("jdte.screen.solar_panel.base",
                fmt(menu.baseGeneration())), tx, ty + 12, 0xFF404040, false);
        graphics.drawString(font, Component.translatable(menu.isDay()
                        ? "jdte.screen.solar_panel.day" : "jdte.screen.solar_panel.night"),
                tx, ty + 26, menu.isDay() ? 0xFF306030 : 0xFF8C2A2A, false);
        graphics.drawString(font, Component.translatable(menu.seesSky()
                        ? "jdte.screen.solar_panel.sky_clear" : "jdte.screen.solar_panel.sky_blocked"),
                tx, ty + 38, menu.seesSky() ? 0xFF306030 : 0xFF8C2A2A, false);
        graphics.drawString(font, Component.translatable("jdte.screen.solar_panel.bonus",
                menu.neighbors(), menu.heightPercent()), tx, ty + 50, 0xFF404040, false);
    }

    @Override
    protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
        graphics.drawString(font, title, 34, 8, 0xFF404040, false);
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTicks) {
        super.render(graphics, mouseX, mouseY, partialTicks);
        renderTooltip(graphics, mouseX, mouseY);
        if (MiscTools.inBounds(leftPos + BAR_X, topPos + BAR_Y, BAR_W, BAR_H, mouseX, mouseY)) {
            Component energyText = menu.isCreative()
                    ? Component.translatable("jdte.screen.solar_panel.infinite")
                    : Component.translatable("jdte.screen.solar_panel.storage",
                    fmt(menu.storedEnergy()), fmt(menu.capacity()));
            graphics.renderComponentTooltip(font, List.of(energyText), mouseX, mouseY);
        }
    }
}
