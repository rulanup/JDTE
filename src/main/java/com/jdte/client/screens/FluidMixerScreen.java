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
        implements CompactTopSection {
    public static final int TANK_A_X = 28;
    public static final int TANK_B_X = 128;
    public static final int TANKS_Y = -3;

    private static final int VESSEL_CX = 87;
    private static final int VESSEL_CY = 35;
    private static final int VESSEL_R = 13;

    /** Mixing vessel = JEI recipe click area. */
    public static final int ARROW_X = VESSEL_CX - VESSEL_R - 1;
    public static final int ARROW_Y = VESSEL_CY - VESSEL_R - 1;
    public static final int ARROW_WIDTH = VESSEL_R * 2 + 3;
    public static final int ARROW_HEIGHT = VESSEL_R * 2 + 3;

    private static final int OUT_X0 = 50;
    private static final int OUT_Y0 = 51;
    private static final int OUT_X1 = 124;
    private static final int OUT_Y1 = 67;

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

        int cx = left + VESSEL_CX;
        int cy = top + VESSEL_CY;
        boolean hasCatalyst = !container.slots.getFirst().getItem().isEmpty();
        int[] gold = {MachineGuiStyle.COL_GOLD, MachineGuiStyle.COL_GOLD_HI};
        MachineGuiStyle.drawPipeV(graphics, cx - 2, top + 16, cy - VESSEL_R, gold, hasCatalyst, active, animMs, true);
        MachineGuiStyle.drawPipeH(graphics, left + TANK_A_X + 18, cx - VESSEL_R, cy - 2, colA, hasA, active, animMs, true);
        MachineGuiStyle.drawPipeH(graphics, cx + VESSEL_R + 1, left + TANK_B_X, cy - 2, colB, hasB, active, animMs, false);
        MachineGuiStyle.drawPipeV(graphics, cx - 2, cy + VESSEL_R + 1, top + OUT_Y0, colOut,
                active || hasOut, active, animMs, true);

        float phase = active ? (animMs % 6283L) / 1000.0F : 0.4F;
        MachineGuiStyle.drawSwirlVessel(graphics, cx, cy, VESSEL_R,
                hasA ? colA : null, hasB ? colB : null, colOut, frac, phase);

        // wide product tank, filling left to right
        int ox0 = left + OUT_X0;
        int oy0 = top + OUT_Y0;
        int ox1 = left + OUT_X1;
        int oy1 = top + OUT_Y1;
        MachineGuiStyle.drawHTankFrame(graphics, ox0, oy0, ox1, oy1);
        if (hasOut) {
            int innerW = OUT_X1 - OUT_X0 - 2;
            int fillW = Math.clamp((long) innerW * mixer.getOutputFluidAmount() / capacity, 1, innerW);
            MachineFluidBarRenderer.renderFluid(graphics, fluidOut, ox0 + 1, oy1 - 1, fillW, OUT_Y1 - OUT_Y0 - 2);
        }
        MachineGuiStyle.drawHTankTicks(graphics, ox0, oy0, ox1, oy1);

        MachineGuiStyle.drawScaledTextRight(graphics, font, active ? (int) (frac * 100) + "%" : "--",
                ox1, cy + 6, 0.75F, MachineGuiStyle.COL_TEXT);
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
        if (MiscTools.inBounds(left + ARROW_X, top + ARROW_Y, ARROW_WIDTH, ARROW_HEIGHT, mouseX, mouseY)) {
            int percent = mixer.getProgress() * 100 / Math.max(1, mixer.getProgressMax());
            graphics.renderTooltip(font, Component.translatable("jdte.screen.fluid_mixer.progress", percent)
                    .withStyle(ChatFormatting.AQUA), mouseX, mouseY);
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
