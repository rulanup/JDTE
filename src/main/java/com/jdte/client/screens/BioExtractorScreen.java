package com.jdte.client.screens;

import com.direwolf20.justdirethings.client.screens.basescreens.BaseMachineScreen;
import com.direwolf20.justdirethings.util.MiscTools;
import com.jdte.client.screens.util.MachineGuiStyle;
import com.jdte.common.containers.BioExtractorContainer;
import com.jdte.common.upgrades.UpgradeSlot;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Bio Extractor GUI. The machine harvests the animals standing in its work area, so the screen reads top to
 * bottom as: the work area (JDT radius/offset controls and option buttons), then one stage on the same column
 * as the filter row and the player inventory - a pasture window showing the harvestable animals that are
 * actually inside that area, the harvest chevrons and the product store - with the collected fluid in the
 * tank on the right.
 */
public abstract class BioExtractorScreen<T extends BioExtractorContainer> extends BaseMachineScreen<T> {
    /** Stage band (pasture, chevrons, store), relative to guiTop; sits between the option buttons and the filter row. */
    public static final int STAGE_Y = -5;
    public static final int STAGE_H = 54;
    private static final int PASTURE_X0 = 7;
    private Map<Integer, Integer> snapshot;

    private final List<LivingEntity> targets = new ArrayList<>();
    private final Map<EntityType<?>, Integer> targetCounts = new LinkedHashMap<>();


    protected BioExtractorScreen(T container, Inventory inv, Component name) {
        super(container, inv, name);
    }

    @Override
    public void setTopSection() {
        extraWidth = 60;
        extraHeight = 20;
        this.topPos = MachineGuiStyle.centeredTopPos(this.height, extraHeight);
    }

    @Override
    public void renderInventorySection(GuiGraphics graphics, int relX, int relY) {
        super.renderInventorySection(graphics, getGuiLeft(), getGuiTop());
    }

    @Override
    public int getEnergyBarOffset() {
        return 6;
    }

    @Override
    public int getFluidBarOffset() {
        return 212;
    }

    /** The extractor works on its own scan interval, so the JDT tick-speed button would do nothing here. */
    @Override
    public void addTickSpeedButton() {
    }

    @Override
    protected void drawMachineSlot(GuiGraphics graphics, Slot slot) {
        if (slot instanceof UpgradeSlot) {
            super.drawMachineSlot(graphics, slot);
            return;
        }
        graphics.blitSprite(MachineGuiStyle.SLOT_SPRITE, getGuiLeft() + slot.x - 1, getGuiTop() + slot.y - 1, 18, 18);
    }

    @Override
    public void init() {
        super.init();
        relocateOptionButtons();
        scanTargets();
    }

    /**
     * JDT puts the filter, redstone and render-area buttons in one row across the panel, right where the stage
     * now sits. Stack the filter buttons (allowlist, compare NBT, block/item) under the energy bar and the
     * redstone and render-area buttons under the fluid bar instead.
     */
    private void relocateOptionButtons() {
        int row = topSectionTop + 62;
        int belowBars = topSectionTop + 5 + 72 + 2;
        int energyX = topSectionLeft + getEnergyBarOffset() + 1;
        int fluidX = topSectionLeft + getFluidBarOffset() + 1;
        int leftCount = 0;
        int rightCount = 0;
        for (var child : children()) {
            if (!(child instanceof AbstractWidget widget) || widget.getY() != row) continue;
            int relX = widget.getX() - getGuiLeft();
            if (relX == 8 || relX == 26 || relX == 44) {
                widget.setX(energyX);
                widget.setY(belowBars + leftCount++ * 17);
            } else if (relX == 134 || relX == 152) {
                widget.setX(fluidX);
                widget.setY(belowBars + rightCount++ * 17);
            }
        }
    }

    @Override
    protected void containerTick() {
        super.containerTick();
        scanTargets();
    }

    private void scanTargets() {
        if (minecraft == null || minecraft.level == null || snapshot == getMenu().preview) return;
        snapshot = getMenu().preview;
        targets.clear();
        targetCounts.clear();
        snapshot.forEach((id, count) -> {
            var type = net.minecraft.core.registries.BuiltInRegistries.ENTITY_TYPE.byId(id);
            if (type == null) return;
            targetCounts.put(type, count);
            if (type.create(minecraft.level) instanceof LivingEntity living) targets.add(living);
        });
    }

    private static boolean viewerAvailable() {
        var mods = net.neoforged.fml.ModList.get();
        return mods.isLoaded("emi") || mods.isLoaded("jei");
    }

    private boolean overPreview(double x, double y) {
        return x >= getGuiLeft() + PASTURE_X0 && x < getGuiLeft() + storeLeft() - 1
                && y >= getGuiTop() + STAGE_Y && y < getGuiTop() + STAGE_Y + STAGE_H;
    }

    @Override public boolean mouseClicked(double x, double y, int button) {
        if (button == 0 && overPreview(x, y)) {
            var mods = net.neoforged.fml.ModList.get();
            if (mods.isLoaded("emi") && com.jdte.client.emi.EmiViewer.showExtractor()) return true;
            if (mods.isLoaded("jei") && com.jdte.client.jei.JDTEJeiPlugin.showExtractor()) return true;
        }
        return super.mouseClicked(x, y, button);
    }

    private int totalTargets() {
        int total = 0;
        for (int count : targetCounts.values()) total += count;
        return total;
    }

    private int storeLeft() {
        int left = Integer.MAX_VALUE;
        for (Slot slot : container.slots) {
            if (slot.y >= STAGE_Y && slot.y < STAGE_Y + STAGE_H && !(slot instanceof UpgradeSlot)) {
                left = Math.min(left, slot.x);
            }
        }
        return left == Integer.MAX_VALUE ? 116 : left;
    }

    /** Room between pasture and store: three chevrons beside the 3-wide store, one beside the 6-wide store. */
    private int chevronGap() {
        return storeLeft() > 100 ? 26 : 10;
    }

    @Override
    protected void renderBg(GuiGraphics graphics, float partialTicks, int mouseX, int mouseY) {
        super.renderBg(graphics, partialTicks, mouseX, mouseY);
        int left = getGuiLeft();
        int top = getGuiTop();
        int y0 = top + STAGE_Y;
        int y1 = y0 + STAGE_H;
        int storeX = left + storeLeft() - 1;
        int gap = chevronGap();
        int chevronX0 = storeX - gap + 2;
        int px0 = left + PASTURE_X0;
        int px1 = storeX - gap;

        MachineGuiStyle.drawPasture(graphics, px0, y0, px1, y1);
        int total = totalTargets();
        long gameTime = minecraft != null && minecraft.level != null ? minecraft.level.getGameTime() : 0L;
        if (!targets.isEmpty()) {
            LivingEntity shown = targets.get((int) ((gameTime / 50L) % targets.size()));
            if (shown.isAlive()) {
                MachineGuiStyle.renderEntityInBox(graphics, px0 + 2, y0 + 2, px1 - 2, y1 - 5, shown,
                        (gameTime * 2.0F + partialTicks * 2.0F) % 360.0F);
            }
        }
        MachineGuiStyle.drawScaledTextRight(graphics, font, "x" + total, px1 - 3, y0 + 3, 0.75F,
                total > 0 ? 0xFF2E5E2A : 0xFF6E6E6E);

        boolean working = total > 0 && container.getEnergy() > 0;
        float frac = working ? ((gameTime % 20L) + 1) / 20.0F : 0.0F;
        MachineGuiStyle.drawChevronsRight(graphics, chevronX0, storeX, y0 + STAGE_H / 2 - 3, frac);
    }

    @Override
    protected void renderTooltip(GuiGraphics graphics, int mouseX, int mouseY) {
        super.renderTooltip(graphics, mouseX, mouseY);
        if (!overPreview(mouseX, mouseY)) return;
        List<Component> lines = new ArrayList<>();
        if (targetCounts.isEmpty()) {
            lines.add(Component.translatable("jdte.screen.bio_extractor.no_targets").withStyle(ChatFormatting.GRAY));
        } else {
            lines.add(Component.translatable("jdte.screen.bio_extractor.targets", totalTargets())
                    .withStyle(ChatFormatting.GREEN));
            targetCounts.forEach((type, count) -> lines.add(Component.literal("  ")
                    .append(type.getDescription()).append(" x" + count).withStyle(ChatFormatting.GRAY)));
        }
        if (viewerAvailable()) lines.add(Component.translatable("jdte.screen.bio_extractor.recipes").withStyle(ChatFormatting.YELLOW));
        graphics.renderComponentTooltip(font, lines, mouseX, mouseY);
    }
}
