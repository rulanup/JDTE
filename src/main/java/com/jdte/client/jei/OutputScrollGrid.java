package com.jdte.client.jei;

import com.jdte.client.emi.EmiViewer;
import com.jdte.client.screens.util.MachineGuiStyle;
import com.mojang.blaze3d.platform.InputConstants;
import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import mezz.jei.api.gui.builder.ITooltipBuilder;
import mezz.jei.api.gui.widgets.IRecipeExtrasBuilder;
import mezz.jei.api.recipe.RecipeIngredientRole;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.neoforged.fml.ModList;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.BiConsumer;

/**
 * Scrollable output grid for recipe pages whose product list can be longer than one screen.
 * <p>
 * Under JEI this is JEI's own scroll grid widget (real slots, mouse wheel, draggable scrollbar). EMI shows JEI
 * categories through its compatibility layer, which lays slots out once and never forwards the wheel, so when
 * EMI is installed the grid is drawn by the category itself and scrolled by clicking its scrollbar; the stacks
 * are still registered as invisible outputs so recipe lookups keep working.
 */
public final class OutputScrollGrid {
    /** Width reserved to the right of the slots for the scrollbar (JEI's own bar needs 16 px). */
    public static final int SCROLLBAR_SPACE = 16;

    private static final boolean SELF_DRAWN = ModList.get().isLoaded("emi");
    private static final Map<ResourceLocation, Integer> FIRST_ROWS = new HashMap<>();
    private static final int BAR_W = 8;
    private static final int ARROW_H = 8;

    private static final String OUTPUT_PREFIX = "jdte_grid_";
    private final int x;
    private final int y;
    private final int columns;
    private final int rows;

    public OutputScrollGrid(int x, int y, int columns, int rows) {
        this.x = x;
        this.y = y;
        this.columns = columns;
        this.rows = rows;
    }

    public void addOutputs(IRecipeLayoutBuilder builder, List<ItemStack> stacks,
                           BiConsumer<Integer, ITooltipBuilder> tooltips) {
        if (SELF_DRAWN) {
            builder.addInvisibleIngredients(RecipeIngredientRole.OUTPUT).addItemStacks(stacks);
            return;
        }
        for (int i = 0; i < stacks.size(); i++) {
            int index = i;
            builder.addOutputSlot().setSlotName(OUTPUT_PREFIX + i)
                    .addItemStack(stacks.get(i))
                    .addRichTooltipCallback((view, tooltip) -> tooltips.accept(index, tooltip));
        }
    }

    public void addWidget(IRecipeExtrasBuilder builder) {
        if (SELF_DRAWN) return;
        // Bio Factory also has a fixed fluid output outside this grid.
        var slots = builder.getRecipeSlots().getSlots(RecipeIngredientRole.OUTPUT).stream()
                .filter(slot -> slot.getSlotName().orElse("").startsWith(OUTPUT_PREFIX))
                .toList();
        if (!slots.isEmpty()) {
            builder.addScrollGridWidget(slots, columns, rows).setPosition(x, y);
        }
    }

    public void draw(GuiGraphics graphics, ResourceLocation recipeId, List<ItemStack> stacks, double mouseX, double mouseY) {
        if (!SELF_DRAWN) return;
        int first = firstRow(recipeId, stacks.size()) * columns;
        int hovered = hoveredIndex(recipeId, stacks.size(), mouseX, mouseY);
        for (int cell = 0; cell < columns * rows; cell++) {
            int sx = x + (cell % columns) * 18;
            int sy = y + (cell / columns) * 18;
            graphics.blitSprite(MachineGuiStyle.SLOT_SPRITE, sx, sy, 18, 18);
            int index = first + cell;
            if (index >= stacks.size()) continue;
            ItemStack stack = stacks.get(index);
            graphics.renderItem(stack, sx + 1, sy + 1);
            graphics.renderItemDecorations(Minecraft.getInstance().font, stack, sx + 1, sy + 1);
            if (index == hovered) {
                graphics.fill(sx + 1, sy + 1, sx + 17, sy + 17, 0x80FFFFFF);
            }
        }

        int hidden = hiddenRows(stacks.size());
        if (hidden <= 0) return;
        int bx = barX();
        int by1 = y + rows * 18;
        MachineGuiStyle.drawRecess(graphics, bx, y, bx + BAR_W, by1);
        graphics.fill(bx + 1, y + 1, bx + BAR_W - 1, by1 - 1, MachineGuiStyle.COL_DARK);
        boolean canUp = first > 0;
        boolean canDown = first / columns < hidden;
        for (int i = 0; i < 3; i++) {
            graphics.fill(bx + 3 - i, y + 2 + i, bx + 5 + i, y + 3 + i,
                    canUp ? MachineGuiStyle.COL_WHITE : MachineGuiStyle.COL_SHADOW);
            graphics.fill(bx + 3 - i, by1 - 3 - i, bx + 5 + i, by1 - 2 - i,
                    canDown ? MachineGuiStyle.COL_WHITE : MachineGuiStyle.COL_SHADOW);
        }
        int trackY0 = y + ARROW_H;
        int trackH = rows * 18 - ARROW_H * 2;
        int thumbH = Math.max(6, trackH * rows / (rows + hidden));
        int thumbY = trackY0 + (trackH - thumbH) * (first / columns) / hidden;
        graphics.fill(bx + 1, thumbY, bx + BAR_W - 1, thumbY + thumbH, 0xFFC6C6C6);
        graphics.fill(bx + 1, thumbY, bx + BAR_W - 1, thumbY + 1, MachineGuiStyle.COL_WHITE);
        graphics.fill(bx + 1, thumbY + thumbH - 1, bx + BAR_W - 1, thumbY + thumbH, MachineGuiStyle.COL_SHADOW);
    }

    public void getTooltip(ITooltipBuilder tooltip, ResourceLocation recipeId, List<ItemStack> stacks,
                           double mouseX, double mouseY, BiConsumer<Integer, ITooltipBuilder> tooltips) {
        if (!SELF_DRAWN) return;
        int index = hoveredIndex(recipeId, stacks.size(), mouseX, mouseY);
        if (index < 0) return;
        tooltip.addAll(Screen.getTooltipFromItem(Minecraft.getInstance(), stacks.get(index)));
        tooltips.accept(index, tooltip);
    }

    /** Scrollbar clicks scroll one row; clicking a product opens its recipes (left) or uses (right). */
    public boolean handleInput(ResourceLocation recipeId, List<ItemStack> stacks, double mouseX, double mouseY,
                               InputConstants.Key key) {
        if (!SELF_DRAWN || key.getType() != InputConstants.Type.MOUSE) return false;
        int hidden = hiddenRows(stacks.size());
        int bx = barX();
        if (hidden > 0 && mouseX >= bx && mouseX < bx + BAR_W && mouseY >= y && mouseY < y + rows * 18) {
            int step = mouseY < y + rows * 9.0 ? -1 : 1;
            FIRST_ROWS.put(recipeId, Math.clamp(firstRow(recipeId, stacks.size()) + step, 0, hidden));
            return true;
        }
        int index = hoveredIndex(recipeId, stacks.size(), mouseX, mouseY);
        if (index < 0) return false;
        EmiViewer.show(stacks.get(index), key.getValue() == InputConstants.MOUSE_BUTTON_RIGHT);
        return true;
    }

    private int barX() {
        return x + columns * 18 + 2;
    }

    private int hiddenRows(int total) {
        return Math.max(0, (total + columns - 1) / columns - rows);
    }

    private int firstRow(ResourceLocation recipeId, int total) {
        return Math.clamp(FIRST_ROWS.getOrDefault(recipeId, 0), 0, hiddenRows(total));
    }

    private int hoveredIndex(ResourceLocation recipeId, int total, double mouseX, double mouseY) {
        if (mouseX < x || mouseY < y || mouseX >= x + columns * 18 || mouseY >= y + rows * 18) return -1;
        int cell = (int) ((mouseY - y) / 18) * columns + (int) ((mouseX - x) / 18);
        int index = firstRow(recipeId, total) * columns + cell;
        return index < total ? index : -1;
    }
}
