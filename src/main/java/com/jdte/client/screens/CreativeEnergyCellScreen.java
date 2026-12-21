package com.jdte.client.screens;

import com.direwolf20.justdirethings.client.screens.basescreens.BaseMachineScreen;
import com.direwolf20.justdirethings.client.screens.widgets.GrayscaleButton;
import com.jdte.JDTE;
import com.jdte.client.screens.util.MachineEnergyBarRenderer;
import com.jdte.client.screens.util.MachineGuiStyle;
import com.jdte.common.containers.CreativeEnergyCellContainer;
import com.jdte.common.network.data.CreativeEnergyCellPayload;
import net.minecraft.Util;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * Creative Energy Cell GUI: a full, inexhaustible energy bar, the cell core in the middle and the two transfer
 * options on the right — per-second transfer (one full top-up a second) and ignoring the transfer limit.
 */
public class CreativeEnergyCellScreen extends BaseMachineScreen<CreativeEnergyCellContainer> {
    private static final ResourceLocation INSTANT_ICON = JDTE.id("textures/item/overclock_upgrade.png");
    private static final ResourceLocation LIMIT_ICON = JDTE.id("textures/item/energy_overload_upgrade.png");

    // JDT's BaseScreen already draws a GrayscaleButton's own tooltip (enabled / disabled text), so the screen
    // must not draw a second one over it.
    private static final Component INSTANT_ON = Component.translatable("jdte.screen.creative_energy_cell.instant.on");
    private static final Component INSTANT_OFF = Component.translatable("jdte.screen.creative_energy_cell.instant.off");
    private static final Component LIMIT_ON = Component.translatable("jdte.screen.creative_energy_cell.limit.on");
    private static final Component LIMIT_OFF = Component.translatable("jdte.screen.creative_energy_cell.limit.off");

    private static final int BUTTON_X = 152;
    private static final int STAGE_X0 = 40;
    private static final int STAGE_X1 = 118;
    private static final int STAGE_Y0 = -3;
    private static final int STAGE_Y1 = 45;

    private final CreativeEnergyCellContainer cellContainer;
    private boolean preview;
    private boolean instant;
    private boolean ignoreLimit;
    private GrayscaleButton instantButton;
    private GrayscaleButton limitButton;

    public CreativeEnergyCellScreen(CreativeEnergyCellContainer container, Inventory inventory, Component title) {
        super(container, inventory, title);
        this.cellContainer = container;
    }

    @Override
    public void setTopSection() {
        extraWidth = 60;
        extraHeight = 0;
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
        return -10000;
    }

    @Override
    public void addTickSpeedButton() {
    }

    @Override
    public void addRedstoneButtons() {
    }

    @Override
    public void addFilterButtons() {
    }

    @Override
    public void init() {
        super.init();
        instant = cellContainer.isInstantTransfer();
        ignoreLimit = cellContainer.isIgnoreTransferLimit();
        instantButton = new GrayscaleButton(getGuiLeft() + BUTTON_X, getGuiTop() - 3, 16, 16,
                INSTANT_ICON, INSTANT_ON, INSTANT_OFF, instant, button -> {
                    instant = !instant;
                    instantButton.toggleActive();
                    sendOptions();
                });
        limitButton = new GrayscaleButton(getGuiLeft() + BUTTON_X, getGuiTop() + 17, 16, 16,
                LIMIT_ICON, LIMIT_ON, LIMIT_OFF, ignoreLimit, button -> {
                    ignoreLimit = !ignoreLimit;
                    limitButton.toggleActive();
                    sendOptions();
                });
        addRenderableWidget(instantButton);
        addRenderableWidget(limitButton);
    }

    /** Uses an unplaced cell and the demonstration actor's inventory. Never install this menu on a player. */
    public static CreativeEnergyCellScreen preview(Inventory inventory, boolean instant, boolean uncapped) {
        var block = com.jdte.setup.JDTEBlocks.CREATIVE_ENERGY_CELL.get();
        var pos = new net.minecraft.core.BlockPos(0, inventory.player.level().getMinBuildHeight() - 1, 0);
        var menu = new CreativeEnergyCellContainer(-1, inventory, pos);
        menu.baseMachineBE = new com.jdte.common.blockentities.CreativeEnergyCellBE(pos, block.defaultBlockState());
        menu.getCell().getCellData().set(0, instant ? 1 : 0);
        menu.getCell().getCellData().set(1, uncapped ? 1 : 0);
        var screen = new CreativeEnergyCellScreen(menu, inventory, block.getName());
        screen.preview = true;
        return screen;
    }

    public GrayscaleButton optionButton(boolean limit) { return limit ? limitButton : instantButton; }

    public GrayscaleButton previewTarget(boolean limit) {
        return preview ? (limit ? limitButton : instantButton) : null;
    }

    public void renderPreview(GuiGraphics graphics, float partial) {
        if (!preview) return;
        renderBg(graphics, partial, -999, -999);
        instantButton.render(graphics, -999, -999, partial);
        limitButton.render(graphics, -999, -999, partial);
    }

    private void sendOptions() {
        if (preview) {
            var data = cellContainer.getCell().getCellData();
            data.set(0, instant ? 1 : 0);
            data.set(1, ignoreLimit ? 1 : 0);
            return;
        }
        PacketDistributor.sendToServer(new CreativeEnergyCellPayload(instant, ignoreLimit));
    }

    @Override
    protected void containerTick() {
        super.containerTick();
        if (instantButton != null && cellContainer.isInstantTransfer() != instant) {
            instant = cellContainer.isInstantTransfer();
            instantButton.toggleActive();
        }
        if (limitButton != null && cellContainer.isIgnoreTransferLimit() != ignoreLimit) {
            ignoreLimit = cellContainer.isIgnoreTransferLimit();
            limitButton.toggleActive();
        }
    }

    @Override
    protected void renderBg(GuiGraphics graphics, float partialTicks, int mouseX, int mouseY) {
        super.renderBg(graphics, partialTicks, mouseX, mouseY);
        int left = getGuiLeft();
        int top = getGuiTop();
        long animMs = Util.getMillis();

        // energy is always full; draw the bar ourselves since the cell is not a PoweredMachineBE
        MachineEnergyBarRenderer.renderBar(graphics, 1000, 1000, topSectionLeft + 6, topSectionTop + 5);

        int x0 = left + STAGE_X0;
        int y0 = top + STAGE_Y0;
        int x1 = left + STAGE_X1;
        int y1 = top + STAGE_Y1;
        int cx = (x0 + x1) / 2;
        int cy = (y0 + y1) / 2 - 4;
        MachineGuiStyle.drawRecess(graphics, x0, y0, x1, y1);
        graphics.fill(x0 + 1, y0 + 1, x1 - 1, y1 - 1, 0xFF2A1A38);

        // pulsing creative core: expanding rings of magenta light around a white-hot centre
        int pulse = (int) ((animMs / 90L) % 12L);
        for (int r = 14; r >= 0; r--) {
            int alpha = 0x40 + (14 - r) * 7;
            int color = MachineGuiStyle.lerpColor(0xFF8C3CD6, 0xFFFF9AF0, (15 - r) / 15.0F) & 0xFFFFFF | alpha << 24;
            graphics.fill(cx - r, cy - r / 2, cx + r + 1, cy + r / 2 + 1, color);
        }
        graphics.fill(cx - 3, cy - 3, cx + 4, cy + 4, 0xFFF8E6FF);
        int arc = (pulse + 6) % 12;
        graphics.fill(cx - arc, cy - 1, cx - arc + 3, cy + 1, 0xFFFFD6FA);

        MachineGuiStyle.drawScaledTextCentered(graphics, font, "infinity FE", cx, y1 + 3, 0.75F, 0xFF7A4A96);
        String transferred = "→ " + cellContainer.getLastTransferred() + " FE/s";
        MachineGuiStyle.drawScaledTextCentered(graphics, font, transferred, cx, y1 + 12, 0.75F, 0xFF5A5A5A);
        String mode = Component.translatable(instant
                ? "jdte.screen.creative_energy_cell.mode_second"
                : "jdte.screen.creative_energy_cell.mode_tick").getString();
        MachineGuiStyle.drawScaledTextCentered(graphics, font, mode, cx, y1 + 21, 0.75F, 0xFF7A4A96);
    }
}
