package com.jdte.client.screens;

import com.direwolf20.justdirethings.client.screens.widgets.GrayscaleButton;
import com.direwolf20.justdirethings.util.MiscTools;
import com.jdte.JDTE;
import com.jdte.common.containers.CraftingPatternContainer;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;

public final class CraftingPatternScreen extends AbstractContainerScreen<CraftingPatternContainer> {
    private static final ResourceLocation BACKGROUND = JDTE.id("textures/gui/crafting_pattern.png");
    private static final ResourceLocation BUTTON_BG =
            ResourceLocation.fromNamespaceAndPath("justdirethings", "textures/gui/buttons/blankbutton.png");
    private static final ResourceLocation SAVE_ICON = JDTE.id("textures/gui/pattern_save.png");
    private static final ResourceLocation CLEAR_ICON = JDTE.id("textures/gui/pattern_clear.png");

    private static final int ARROW_X = 93;
    private static final int ARROW_Y = 40;
    private static final int ARROW_W = 20;
    private static final int ARROW_H = 12;

    private GrayscaleButton save;
    private boolean saveActive;

    public CraftingPatternScreen(CraftingPatternContainer menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        imageWidth = 176;
        imageHeight = 196;
        titleLabelX = 8;
        titleLabelY = 6;
        inventoryLabelX = 8;
        inventoryLabelY = 102;
    }

    private GrayscaleButton framedIconButton(int x, int y, ResourceLocation icon, Component onTip, Component offTip,
                                             boolean initial, Runnable onPress) {
        return new GrayscaleButton(x, y, 16, 16, icon, onTip, offTip, initial, b -> onPress.run()) {
            @Override
            public void renderWidget(GuiGraphics graphics, int mouseX, int mouseY, float partialTicks) {
                graphics.blit(BUTTON_BG, getX(), getY(), 0, 0, 16, 16, 16, 16);
                graphics.pose().pushPose();
                graphics.pose().translate(getX() + 2, getY() + 2, 0.0F);
                graphics.pose().scale(0.75F, 0.75F, 1.0F);
                if (!getButtonActive()) {
                    graphics.setColor(0.42F, 0.42F, 0.42F, 1.0F);
                }
                graphics.blit(icon, 0, 0, 0, 0, 16, 16, 16, 16);
                graphics.setColor(1.0F, 1.0F, 1.0F, 1.0F);
                graphics.pose().popPose();
                if (isHoveredOrFocused() && active) {
                    graphics.fill(getX() + 1, getY() + 1, getX() + 15, getY() + 15, 0x40FFFFFF);
                }
            }
        };
    }

    @Override
    protected void init() {
        super.init();
        saveActive = menu.hasValidRecipe();
        addRenderableWidget(framedIconButton(leftPos + 114, topPos + 64, CLEAR_ICON,
                Component.translatable("jdte.screen.crafting_pattern.clear"),
                Component.translatable("jdte.screen.crafting_pattern.clear"), true, () -> {
                    if (minecraft != null && minecraft.gameMode != null) {
                        minecraft.gameMode.handleInventoryButtonClick(menu.containerId, 1);
                    }
                }));
        save = addRenderableWidget(framedIconButton(leftPos + 134, topPos + 64, SAVE_ICON,
                Component.translatable("jdte.screen.crafting_pattern.save"),
                Component.translatable("jdte.screen.crafting_pattern.invalid"), saveActive, () -> {
                    if (menu.hasValidRecipe() && minecraft != null && minecraft.gameMode != null) {
                        minecraft.gameMode.handleInventoryButtonClick(menu.containerId, 0);
                    }
                }));
        save.active = saveActive;
    }

    @Override
    protected void renderBg(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        graphics.blit(BACKGROUND, leftPos, topPos, 0, 0, imageWidth, imageHeight, imageWidth, imageHeight);
        drawRecipeArrow(graphics, leftPos + ARROW_X, topPos + ARROW_Y, menu.hasValidRecipe());
    }

    private static void drawRecipeArrow(GuiGraphics graphics, int x, int y, boolean valid) {
        int outline = valid ? 0xFF1F5436 : 0xFF555555;
        int fill = valid ? 0xFF39BA70 : 0xFF8B8B8B;
        int hi = valid ? 0xFF8EF0B6 : 0xFFB8B8B8;
        // Engraved shaft + triangular chevron head
        graphics.fill(x, y + 3, x + 13, y + 9, outline);
        graphics.fill(x + 1, y + 4, x + 13, y + 8, fill);
        graphics.fill(x + 1, y + 4, x + 12, y + 5, hi);
        for (int col = 0; col <= 6; col++) {
            int top = y + col;
            int bot = y + 12 - col;
            graphics.fill(x + 12 + col, top, x + 13 + col, bot, outline);
            if (col < 5) {
                graphics.fill(x + 12 + col, top + 1, x + 13 + col, bot - 1, fill);
                if (col < 2) {
                    graphics.fill(x + 12 + col, top + 1, x + 13 + col, top + 2, hi);
                }
            }
        }
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        boolean valid = menu.hasValidRecipe();
        if (save != null && valid != saveActive) {
            saveActive = valid;
            save.toggleActive();
        }
        if (save != null) {
            save.active = valid;
        }
        super.render(graphics, mouseX, mouseY, partialTick);
        if (MiscTools.inBounds(leftPos + ARROW_X, topPos + ARROW_Y, ARROW_W, ARROW_H, mouseX, mouseY)) {
            graphics.renderTooltip(font, Component.translatable(valid
                    ? "jdte.screen.crafting_pattern.valid" : "jdte.screen.crafting_pattern.invalid"), mouseX, mouseY);
        } else {
            renderTooltip(graphics, mouseX, mouseY);
        }
    }
}
