package com.jdte.client.screens;

import com.direwolf20.justdirethings.client.screens.basescreens.BaseMachineScreen;
import com.direwolf20.justdirethings.client.screens.standardbuttons.ToggleButtonFactory;
import com.direwolf20.justdirethings.client.screens.widgets.GrayscaleButton;
import com.direwolf20.justdirethings.client.screens.widgets.NumberButton;
import com.direwolf20.justdirethings.client.screens.widgets.ToggleButton;
import com.direwolf20.justdirethings.util.MiscHelpers;
import com.direwolf20.justdirethings.util.MiscTools;
import com.jdte.client.screens.util.GreenhouseSlotCountRenderer;
import com.jdte.client.screens.util.MachineFluidBarRenderer;
import com.jdte.client.screens.util.MachineGuiStyle;
import com.jdte.common.blockentities.MineralExtractorBE;
import com.jdte.common.containers.MineralExtractorContainer;
import com.jdte.common.network.data.GreenhouseCollectPayload;
import com.jdte.common.network.data.TimeAcceleratorPayload;
import com.jdte.common.recipes.MineralExtractorResourceResolver;
import com.jdte.common.upgrades.UpgradeSlot;
import com.jdte.setup.JDTEItems;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.locale.Language;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FormattedText;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.List;
import java.util.Locale;

/**
 * Mineral Extractor and Large Mineral Extractor GUI (v5 grid): tanks, survey slot column, a ground
 * cross-section whose drill sinks from the surface to the deepslate over one cycle, the 3x3 filter block,
 * the button column and the fixed 16x4 store.
 */
public class MineralExtractorScreen extends BaseMachineScreen<MineralExtractorContainer> {
    private static final int BAND_Y = -81;
    private static final int EXP_X = -36;
    private static final int TIME_X = -16;

    private static final int STRATA_X0 = 28;
    private static final int STRATA_Y0 = BAND_Y;
    private static final int STRATA_X1 = 152;
    private static final int STRATA_Y1 = BAND_Y + 72;

    /** Ground cross-section = JEI recipe click area. */
    public static final int CHEVRON_X = STRATA_X0;
    public static final int CHEVRON_Y = STRATA_Y0;
    public static final int CHEVRON_W = STRATA_X1 - STRATA_X0;
    public static final int CHEVRON_H = 8;

    /** 3x3 filter block; the base-screen mixin places the filter slots and the pager from these. */
    public static final int FILTER_X = 157;
    public static final int FILTER_Y = BAND_Y + 1;
    public static final int FILTER_COLUMNS = 3;
    public static final int FILTER_PAGER_Y = BAND_Y + 58;

    private static final int SIDE_BTN_X = 214;
    private static final int SPEED_X = 213;

    private static final int[] SHALLOW_ORES = {0xFFD8AF93, 0xFF2E2E2E, 0xFFE07C4E, 0xFF2E2E2E, 0xFFD8AF93};
    private static final int[] DEEP_ORES = {0xFF5DECF5, 0xFFE0281E, 0xFF2C5FC0, 0xFFFCEE4B, 0xFFD8AF93, 0xFF17DD62};

    private final MineralExtractorContainer extractorContainer;
    private NumberButton multiplierButton;
    private GrayscaleButton collectButton;
    private boolean collectButtonActive;

    public MineralExtractorScreen(MineralExtractorContainer container, Inventory inventory, Component title) {
        super(container, inventory, title);
        extractorContainer = container;
    }

    @Override
    public void setTopSection() {
        extraWidth = 124;
        extraHeight = 60;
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
    public void init() {
        super.init();
        collectButtonActive = extractorContainer.countOccupiedOutputSlots() > 0;
        collectButton = new GrayscaleButton(
                getGuiLeft() + SIDE_BTN_X, getGuiTop() + BAND_Y + 34, 16, 16,
                MachineGuiStyle.PULL_ITEMS_ICON,
                Component.translatable("jdte.screen.greenhouse.collect_outputs"),
                collectButtonActive,
                button -> {
                    if (extractorContainer.countOccupiedOutputSlots() > 0) {
                        PacketDistributor.sendToServer(new GreenhouseCollectPayload());
                    }
                });
        addRenderableWidget(collectButton);
    }

    @Override
    public void addTickSpeedButton() {
        multiplierButton = addRenderableWidget(new NumberButton(
                getGuiLeft() + SPEED_X, getGuiTop() + BAND_Y + 20, 22, 12,
                extractorContainer.getMultiplier(), 1, extractorContainer.getMaxMultiplier(),
                Component.translatable("jdte.screen.mineral_extractor.multiplier"), button ->
                PacketDistributor.sendToServer(new TimeAcceleratorPayload(((NumberButton) button).getValue()))));
    }

    @Override
    public void addFilterButtons() {
        addRenderableWidget(ToggleButtonFactory.ALLOWLISTBUTTON(
                getGuiLeft() + SIDE_BTN_X, getGuiTop() + BAND_Y + 56, filterData.allowlist, button -> {
                    filterData.allowlist = !filterData.allowlist;
                    saveSettings();
                }));
    }

    @Override
    public void addRedstoneButtons() {
        addRenderableWidget(ToggleButtonFactory.REDSTONEBUTTON(
                getGuiLeft() + SIDE_BTN_X, getGuiTop() + BAND_Y, redstoneMode.ordinal(), button -> {
                    redstoneMode = MiscHelpers.RedstoneMode.values()[((ToggleButton) button).getTexturePosition()];
                    saveSettings();
                }));
    }

    @Override
    protected void containerTick() {
        super.containerTick();
        if (multiplierButton != null) {
            multiplierButton.max = extractorContainer.getMaxMultiplier();
            multiplierButton.setValue(Math.min(extractorContainer.getMultiplier(), multiplierButton.max));
        }
        boolean hasOutputs = extractorContainer.countOccupiedOutputSlots() > 0;
        if (collectButton != null && hasOutputs != collectButtonActive) {
            collectButtonActive = hasOutputs;
            collectButton.toggleActive();
        }
    }

    @Override
    protected void drawMachineSlot(GuiGraphics graphics, Slot slot) {
        if (slot instanceof UpgradeSlot) {
            super.drawMachineSlot(graphics, slot);
        }
    }

    @Override
    protected void renderSlotContents(GuiGraphics graphics, ItemStack stack, Slot slot, String countLabel) {
        if (extractorContainer.isOutputSlot(slot) && stack.getCount() > 1) {
            GreenhouseSlotCountRenderer.render(graphics, font, stack, slot, imageWidth, countLabel);
            return;
        }
        super.renderSlotContents(graphics, stack, slot, countLabel);
    }

    @Override
    protected void renderBg(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        super.renderBg(graphics, partialTick, mouseX, mouseY);
        int left = getGuiLeft();
        int top = getGuiTop();

        boolean running = isRunning();
        float frac = running
                ? Math.clamp(extractorContainer.getProgress() / (float) Math.max(1, extractorContainer.getProgressMax()), 0.0F, 1.0F)
                : 0.0F;

        FluidDisplays displays = fluidDisplays();
        MachineFluidBarRenderer.renderBar(graphics,
                displays.experience().renderedFluid(), displays.experience().amount(),
                displays.experience().capacity(), displays.experience().configuredGhost(),
                left + EXP_X, top + BAND_Y);
        MachineFluidBarRenderer.renderBar(graphics,
                displays.acceleration().renderedFluid(), displays.acceleration().amount(),
                displays.acceleration().capacity(), displays.acceleration().configuredGhost(),
                left + TIME_X, top + BAND_Y);

        // survey slot column
        int surveySlots = extractorContainer.getSurveySlotCount();
        for (int i = 0; i < surveySlots; i++) {
            Slot s = container.slots.get(i);
            graphics.blitSprite(MachineGuiStyle.SLOT_SPRITE, left + s.x - 1, top + s.y - 1, 18, 18);
            if (!s.hasItem()) {
                MachineGuiStyle.drawGhostItem(graphics, new ItemStack(JDTEItems.MINERAL_SURVEY.get()),
                        left + s.x, top + s.y, 0.3F);
            }
        }

        renderStrata(graphics, left + STRATA_X0, top + STRATA_Y0, left + STRATA_X1, top + STRATA_Y1, frac, running);

        int activeSlots = extractorContainer.getActiveOutputSlots();
        MachineGuiStyle.drawStore(graphics, font, left + MineralExtractorContainer.OUTPUT_START_X,
                top + MineralExtractorContainer.OUTPUT_START_Y, MineralExtractorContainer.OUTPUT_COLUMNS,
                MineralExtractorContainer.OUTPUT_ROWS, activeSlots, 16);
        int used = extractorContainer.countOccupiedOutputSlots();
        MachineGuiStyle.drawScaledTextCentered(graphics, font, used + "/" + activeSlots,
                left + SIDE_BTN_X + 8, top + BAND_Y + 51, 0.5F, 0x606060);
    }

    /** Ground cross-section; the drill string sinks from the surface into the deepslate over one cycle. */
    private void renderStrata(GuiGraphics graphics, int x0, int y0, int x1, int y1, float frac, boolean running) {
        MachineGuiStyle.drawRecess(graphics, x0, y0, x1, y1);
        int ix0 = x0 + 1;
        int ix1 = x1 - 1;
        int surface = y0 + 9;
        graphics.fill(ix0, y0 + 1, ix1, surface, MachineGuiStyle.COL_GLASS);
        MachineGuiStyle.fillSprite(graphics, MachineGuiStyle.blockSprite("grass_block_top"),
                ix0, surface, ix1, surface + 3, x0, surface, 0x7CBD6B);
        MachineGuiStyle.fillSprite(graphics, MachineGuiStyle.blockSprite("dirt"),
                ix0, surface + 3, ix1, surface + 11, x0, surface + 3, 0xFFFFFF);
        MachineGuiStyle.fillSprite(graphics, MachineGuiStyle.blockSprite("stone"),
                ix0, surface + 11, ix1, surface + 35, x0, surface + 11, 0xFFFFFF);
        MachineGuiStyle.fillSprite(graphics, MachineGuiStyle.blockSprite("deepslate"),
                ix0, surface + 35, ix1, y1 - 1, x0, surface + 35, 0xFFFFFF);

        // ore specks, fixed pattern
        int cx = (x0 + x1) / 2;
        int step = (x1 - x0 - 14) / 9;
        for (int band = 0; band < 2; band++) {
            int[] ores = band == 0 ? SHALLOW_ORES : DEEP_ORES;
            int ya = band == 0 ? surface + 13 : surface + 38;
            int span = band == 0 ? 16 : Math.max(4, y1 - 9 - ya);
            for (int k = 0; k < 9; k++) {
                int ox = x0 + 4 + k * step + (k * 7 + band * 3) % 6;
                if (Math.abs(ox + 2 - cx) < 9) continue;
                int oy = ya + (k * 11 + band * 5) % span;
                int col = ores[k % ores.length];
                graphics.fill(ox, oy, ox + 2, oy + 2, col);
                graphics.fill(ox + 3, oy + 1, ox + 5, oy + 3, col);
                graphics.fill(ox + 1, oy + 3, ox + 3, oy + 4, col);
            }
        }

        // derrick + drill string
        int depth = surface + (int) ((y1 - 8 - surface) * frac);
        graphics.fill(cx - 3, surface, cx + 3, depth, 0xFF242428);
        graphics.fill(cx - 1, y0 + 3, cx + 1, depth, 0xFFB0B0B0);
        graphics.fill(cx - 6, y0 + 2, cx + 6, y0 + 4, 0xFF5A5A60);
        graphics.fill(cx - 6, y0 + 4, cx - 5, surface, 0xFF5A5A60);
        graphics.fill(cx + 5, y0 + 4, cx + 6, surface, 0xFF5A5A60);
        for (int k = 0; k < 5; k++) {
            graphics.fill(cx - 3 + k / 2, depth + k, cx + 3 - k / 2, depth + k + 1,
                    k < 3 ? MachineGuiStyle.COL_GOLD_HI : MachineGuiStyle.COL_GOLD_SH);
        }
        MachineGuiStyle.drawScaledTextRight(graphics, font, running ? (int) (frac * 100) + "%" : "--",
                x1 - 3, y0 + 2, 0.5F, 0xFF464646);
    }

    private boolean isRunning() {
        return extractorContainer.getStateId() == MineralExtractorBE.State.RUNNING.ordinal();
    }

    private FluidDisplays fluidDisplays() {
        var roles = MineralExtractorResourceResolver.resolve(
                minecraft == null || minecraft.level == null ? null : minecraft.level.getRecipeManager());
        int capacity = extractorContainer.getFluidCapacity();
        return new FluidDisplays(
                MineralExtractorFluidDisplay.create(
                        extractorContainer.getExperienceFluidType(),
                        BuiltInRegistries.FLUID.getOptional(roles.fortuneFluid()).orElse(Fluids.EMPTY),
                        extractorContainer.getExperienceFluid(), capacity),
                MineralExtractorFluidDisplay.create(
                        extractorContainer.getTimeFluidType(),
                        BuiltInRegistries.FLUID.getOptional(roles.accelerationFluid()).orElse(Fluids.EMPTY),
                        extractorContainer.getTimeFluid(), capacity));
    }

    static List<FormattedText> experienceTooltip(MineralExtractorFluidDisplay display, int fortunePercent) {
        return List.of(
                display.tooltipName(),
                Component.translatable("jdte.screen.mineral_extractor.experience_fluid",
                        display.amount(), display.capacity(), fortunePercent),
                Component.translatable("jdte.screen.mineral_extractor.fortune_optional")
                        .withStyle(ChatFormatting.GRAY),
                Component.translatable("jdte.screen.mineral_extractor.base_power_only")
                        .withStyle(ChatFormatting.DARK_GRAY));
    }

    static List<FormattedText> accelerationTooltip(MineralExtractorFluidDisplay display) {
        return List.of(
                display.tooltipName(),
                Component.translatable("jdte.screen.mineral_extractor.time_fluid",
                        display.amount(), display.capacity()),
                Component.translatable("jdte.screen.mineral_extractor.acceleration_optional")
                        .withStyle(ChatFormatting.GRAY),
                Component.translatable("jdte.screen.mineral_extractor.base_power_only")
                        .withStyle(ChatFormatting.DARK_GRAY));
    }

    @Override
    protected void renderTooltip(GuiGraphics graphics, int mouseX, int mouseY) {
        super.renderTooltip(graphics, mouseX, mouseY);
        int left = getGuiLeft();
        int top = getGuiTop();
        Slot hoveredSurveySlot = hoveredEmptySurveySlot(mouseX, mouseY);
        if (MiscTools.inBounds(left + EXP_X, top + BAND_Y, 18, 72, mouseX, mouseY)) {
            graphics.renderTooltip(font, Language.getInstance().getVisualOrder(
                            experienceTooltip(fluidDisplays().experience(), extractorContainer.getFortunePercent())),
                    mouseX, mouseY);
            return;
        }
        if (MiscTools.inBounds(left + TIME_X, top + BAND_Y, 18, 72, mouseX, mouseY)) {
            graphics.renderTooltip(font, Language.getInstance().getVisualOrder(
                    accelerationTooltip(fluidDisplays().acceleration())), mouseX, mouseY);
            return;
        }
        if (hoveredSurveySlot != null) {
            graphics.renderTooltip(font, Language.getInstance().getVisualOrder(List.of(
                    Component.translatable("jdte.screen.mineral_extractor.survey_slot.title"),
                    Component.translatable("jdte.screen.mineral_extractor.survey_slot.description")
                            .withStyle(ChatFormatting.GRAY),
                    Component.translatable("jdte.screen.mineral_extractor.survey_slot.local")
                            .withStyle(ChatFormatting.DARK_GRAY),
                    Component.translatable("jdte.screen.mineral_extractor.source.local")
                            .withStyle(ChatFormatting.AQUA),
                    Component.translatable("jdte.screen.mineral_extractor.minerals",
                                    extractorContainer.getMineralCount())
                            .withStyle(ChatFormatting.GRAY)
            )), mouseX, mouseY);
            return;
        }
        if (MiscTools.inBounds(left + STRATA_X0, top + STRATA_Y0 + CHEVRON_H, STRATA_X1 - STRATA_X0,
                STRATA_Y1 - STRATA_Y0 - CHEVRON_H,
                mouseX, mouseY)) {
            graphics.renderTooltip(font, Language.getInstance().getVisualOrder(List.<FormattedText>of(
                    Component.translatable(stateTranslation())
                            .withStyle(isRunning() ? ChatFormatting.GREEN : ChatFormatting.RED),
                    Component.translatable("jdte.screen.mineral_extractor.minerals",
                            extractorContainer.getMineralCount()).withStyle(ChatFormatting.GRAY),
                    Component.literal("+" + extractorContainer.getFortunePercent() + "%")
                            .withStyle(ChatFormatting.GOLD)
            )), mouseX, mouseY);
            return;
        }
        int gx = left + MineralExtractorContainer.OUTPUT_START_X;
        int gy = top + MineralExtractorContainer.OUTPUT_START_Y;
        if (MachineGuiStyle.isLockedStoreSlot(gx, gy, MineralExtractorContainer.OUTPUT_COLUMNS,
                MineralExtractorContainer.OUTPUT_ROWS, extractorContainer.getActiveOutputSlots(), mouseX, mouseY)) {
            graphics.renderComponentTooltip(font, List.of(
                    Component.translatable("jdte.screen.greenhouse.locked_row.title").withStyle(ChatFormatting.YELLOW),
                    Component.translatable("jdte.screen.greenhouse.locked_row.desc").withStyle(ChatFormatting.GRAY)
            ), mouseX, mouseY);
        }
    }

    private Slot hoveredEmptySurveySlot(int mouseX, int mouseY) {
        for (int index = 0; index < extractorContainer.getSurveySlotCount(); index++) {
            Slot slot = container.slots.get(index);
            if (!slot.hasItem() && MiscTools.inBounds(
                    getGuiLeft() + slot.x, getGuiTop() + slot.y, 16, 16, mouseX, mouseY)) {
                return slot;
            }
        }
        return null;
    }

    private String stateTranslation() {
        MineralExtractorBE.State state = MineralExtractorBE.State.values()[Math.floorMod(
                extractorContainer.getStateId(), MineralExtractorBE.State.values().length)];
        return "jdte.screen.mineral_extractor.compact_state."
                + state.name().toLowerCase(Locale.ROOT);
    }

    private record FluidDisplays(MineralExtractorFluidDisplay experience,
                                 MineralExtractorFluidDisplay acceleration) {
    }
}
