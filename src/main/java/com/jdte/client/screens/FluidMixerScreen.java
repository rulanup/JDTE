package com.jdte.client.screens;

import com.direwolf20.justdirethings.client.screens.basescreens.BaseMachineScreen;
import com.direwolf20.justdirethings.client.screens.standardbuttons.ToggleButtonFactory;
import com.direwolf20.justdirethings.client.screens.widgets.ToggleButton;
import com.direwolf20.justdirethings.util.MagicHelpers;
import com.direwolf20.justdirethings.util.MiscHelpers;
import com.direwolf20.justdirethings.util.MiscTools;
import com.jdte.client.screens.util.CompactTopSection;
import com.jdte.client.screens.util.MachineFluidBarRenderer;
import com.jdte.client.screens.util.MachineGuiStyle;
import com.jdte.common.containers.FluidMixerContainer;
import net.minecraft.ChatFormatting;
import net.minecraft.Util;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.locale.Language;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.neoforged.neoforge.fluids.FluidStack;

import java.util.Arrays;

/**
 * Fluid Mixer GUI (v5 grid), following the machine's real tank layout: A on the left, B on the right,
 * the catalyst dropping in from above, the product draining into the wide tank below. The round vessel
 * swirls both inputs and turns product-coloured from the centre as the batch progresses.
 */
public abstract class FluidMixerScreen<T extends FluidMixerContainer> extends BaseMachineScreen<T>
        implements CompactTopSection, com.jdte.client.screens.util.GuiTankLayout {
    @Override
    public int[][] getGuiTankAreas() {
        return new int[][]{com.jdte.client.screens.util.GuiTankLayout.bar(TANK_A_X, TANKS_Y), com.jdte.client.screens.util.GuiTankLayout.bar(TANK_B_X, TANKS_Y), {OUT_X0, OUT_Y0, OUT_X1 - OUT_X0, OUT_Y1 - OUT_Y0}};
    }

    public static final int TANK_A_X = 28;
    public static final int TANK_B_X = 128;
    public static final int TANKS_Y = -3;

    /** Mixing flask sprite (33x33); fluid radius 14 around its centre. */
    private static final int FLASK_X = 71;
    private static final int FLASK_Y = 19;
    private static final int VESSEL_R = 14;

    /** Mixing flask = JEI recipe click area. */
    public static final int ARROW_X = FLASK_X;
    public static final int ARROW_Y = FLASK_Y;
    public static final int ARROW_WIDTH = 33;
    public static final int ARROW_HEIGHT = 33;

    /** Product trough sprite (78x16); the glass window is x+4..x+74, y+4..y+12. */
    private static final int OUT_X0 = 48;
    private static final int OUT_Y0 = 53;
    private static final int OUT_X1 = OUT_X0 + 78;
    private static final int OUT_Y1 = OUT_Y0 + 16;

    public static final int REDSTONE_X = 152;
    public static final int REDSTONE_Y = -3;

    protected FluidMixerScreen(T container, Inventory inv, Component name) {
        super(container, inv, name);
    }

    @Override
    public void setTopSection() {
        extraWidth = 0;
        extraHeight = -18;
        this.topPos = MachineGuiStyle.centeredTopPos(this.height, extraHeight);
    }

    @Override
    public void renderInventorySection(GuiGraphics graphics, int relX, int relY) {
        super.renderInventorySection(graphics, getGuiLeft(), getGuiTop());
    }

    @Override
    public int getEnergyBarOffset() {
        return 6 + extraWidth / 2;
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
        addRenderableWidget(ToggleButtonFactory.REDSTONEBUTTON(
                getGuiLeft() + REDSTONE_X, getGuiTop() + REDSTONE_Y, redstoneMode.ordinal(), b -> {
                    redstoneMode = MiscHelpers.RedstoneMode.values()[((ToggleButton) b).getTexturePosition()];
                    saveSettings();
                }));
    }

    @Override
    protected void renderBg(GuiGraphics graphics, float partialTicks, int mouseX, int mouseY) {
        super.renderBg(graphics, partialTicks, mouseX, mouseY);
        FluidMixerContainer mixer = getMenu();
        int left = getGuiLeft();
        int top = getGuiTop();
        int progress = mixer.getProgress();
        float frac = Math.clamp(progress / (float) Math.max(1, mixer.getProgressMax()), 0.0F, 1.0F);
        boolean active = progress > 0;
        long animMs = Util.getMillis();
        int capacity = Math.max(1, mixer.getFluidCapacity());

        FluidStack fluidA = container.getFluidStack();
        FluidStack fluidB = mixer.getInputBFluidStack();
        FluidStack fluidOut = mixer.getOutputFluidStack();
        boolean hasA = container.getFluidAmount() > 0 && !fluidA.isEmpty();
        boolean hasB = mixer.getInputBFluidAmount() > 0 && !fluidB.isEmpty();
        boolean hasOut = mixer.getOutputFluidAmount() > 0 && !fluidOut.isEmpty();
        int[] colA = MachineGuiStyle.resolveFluidColors(fluidA);
        int[] colB = MachineGuiStyle.resolveFluidColors(fluidB);
        int[] colOut = hasOut ? MachineGuiStyle.resolveFluidColors(fluidOut)
                : new int[]{MachineGuiStyle.lerpColor(colA[0], colB[0], 0.5F),
                MachineGuiStyle.lerpColor(colA[1], colB[1], 0.5F)};

        MachineFluidBarRenderer.renderBar(graphics, fluidA, container.getFluidAmount(), capacity,
                left + TANK_A_X, top + TANKS_Y);
        MachineFluidBarRenderer.renderBar(graphics, fluidB, mixer.getInputBFluidAmount(), capacity,
                left + TANK_B_X, top + TANKS_Y);

        int fx = left + FLASK_X;
        int fy = top + FLASK_Y;
        MachineGuiStyle.drawPipeH(graphics, left + TANK_A_X + 18, fx + 1, fy + 14, colA, hasA, active, animMs, true);
        MachineGuiStyle.drawPipeH(graphics, fx + 32, left + TANK_B_X, fy + 14, colB, hasB, active, animMs, false);

        // flask: both inputs swirl, the product colour spreads from the centre with progress
        MachineGuiStyle.drawStage(graphics, fx, fy, 0, 64, 33, 33);
        if (active || hasA && hasB) {
            float phase = active ? (animMs % 6283L) / 1000.0F : 0.4F;
            MachineGuiStyle.drawSwirl(graphics, fx + 16, fy + 16, VESSEL_R, colA, colB, colOut, frac, phase, false);
        }
        MachineGuiStyle.drawStage(graphics, fx, fy, 40, 64, 33, 33);
        MachineGuiStyle.drawStage(graphics, left + 80, top + 15, 80, 64, 14, 4);

        // product trough, filling left to right
        int ox0 = left + OUT_X0;
        int oy0 = top + OUT_Y0;
        MachineGuiStyle.drawStage(graphics, ox0, oy0, 0, 104, 78, 16);
        if (hasOut) {
            int fillW = Math.clamp((long) 70 * mixer.getOutputFluidAmount() / capacity, 1, 70);
            MachineFluidBarRenderer.renderFluid(graphics, fluidOut, ox0 + 4, oy0 + 12, fillW, 8);
        }
        for (int k = 1; k < 4; k++) {
            int xx = ox0 + 4 + 70 * k / 4;
            graphics.fill(xx, oy0 + 9, xx + 1, oy0 + 12, 0xFF2E3038);
        }

        if (active) {
            MachineGuiStyle.drawScaledTextRight(graphics, font, (int) (frac * 100) + "%",
                    left + OUT_X1, fy + 22, 0.75F, MachineGuiStyle.COL_TEXT);
        }
    }

    @Override
    protected void renderTooltip(GuiGraphics graphics, int mouseX, int mouseY) {
        super.renderTooltip(graphics, mouseX, mouseY);
        FluidMixerContainer mixer = getMenu();
        int maxMb = mixer.getFluidCapacity();
        int left = getGuiLeft();
        int top = getGuiTop();

        if (MiscTools.inBounds(left + TANK_A_X, top + TANKS_Y, 18, 72, mouseX, mouseY)) {
            tankTooltip(graphics, "input_a", ChatFormatting.GOLD, container.getFluidStack(),
                    container.getFluidAmount(), maxMb, mouseX, mouseY);
            return;
        }
        if (MiscTools.inBounds(left + TANK_B_X, top + TANKS_Y, 18, 72, mouseX, mouseY)) {
            tankTooltip(graphics, "input_b", ChatFormatting.AQUA, mixer.getInputBFluidStack(),
                    mixer.getInputBFluidAmount(), maxMb, mouseX, mouseY);
            return;
        }
        if (MiscTools.inBounds(left + OUT_X0, top + OUT_Y0, OUT_X1 - OUT_X0, OUT_Y1 - OUT_Y0, mouseX, mouseY)) {
            tankTooltip(graphics, "output", ChatFormatting.GREEN, mixer.getOutputFluidStack(),
                    mixer.getOutputFluidAmount(), maxMb, mouseX, mouseY);
            return;
        }
        if (hoveredSlot != null && !hoveredSlot.hasItem() && hoveredSlot.index == 0) {
            graphics.renderTooltip(font, Component.translatable("jdte.slot.fluid_mixer_catalyst")
                    .withStyle(ChatFormatting.GRAY), mouseX, mouseY);
            return;
        }
    }

    private void tankTooltip(GuiGraphics graphics, String key, ChatFormatting color, FluidStack fluid, int amount,
                             int maxMb, int mouseX, int mouseY) {
        graphics.renderTooltip(font, Language.getInstance().getVisualOrder(Arrays.asList(
                Component.translatable("jdte.screen.fluid_mixer." + key).withStyle(color),
                Component.translatable("justdirethings.screen.fluid", fluid.getHoverName(),
                        MagicHelpers.withSuffix(amount), MagicHelpers.withSuffix(maxMb))
        )), mouseX, mouseY);
    }
}
