package com.jdte.client.screens;

import com.direwolf20.justdirethings.client.screens.basescreens.BaseMachineScreen;
import com.direwolf20.justdirethings.client.screens.standardbuttons.ToggleButtonFactory;
import com.direwolf20.justdirethings.client.screens.widgets.NumberButton;
import com.direwolf20.justdirethings.client.screens.widgets.ToggleButton;
import com.direwolf20.justdirethings.common.network.data.TickSpeedPayload;
import com.direwolf20.justdirethings.setup.Config;
import com.direwolf20.justdirethings.util.MagicHelpers;
import com.direwolf20.justdirethings.util.MiscHelpers;
import com.direwolf20.justdirethings.util.MiscTools;
import com.jdte.client.screens.util.CompactTopSection;
import com.jdte.client.screens.util.MachineFluidBarRenderer;
import com.jdte.client.screens.util.MachineGuiStyle;
import com.jdte.common.blockentities.InfusionMachineBE;
import com.jdte.common.containers.InfusionMachineContainer;
import com.jdte.common.recipes.InfusionRecipe;
import com.jdte.common.upgrades.UpgradeSlot;
import com.jdte.setup.JDTERecipes;
import net.minecraft.ChatFormatting;
import net.minecraft.Util;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * Infusion Machine GUI (v5 grid): tank -> pipe -> glass basin holding the item. The basin fills as the item
 * infuses, chevrons light towards the result frame, and the result frame previews the expected item as a ghost.
 */
public abstract class InfusionMachineScreen<T extends InfusionMachineContainer> extends BaseMachineScreen<T>
        implements CompactTopSection {
    private static final int BAR_Y = -3;
    private static final int FLUID_X = 26;
    private static final int MID_Y = 38;

    public static final int CHAMBER_X = 52;
    public static final int CHAMBER_Y = MID_Y - 19;
    public static final int CHAMBER_W = 30;
    public static final int CHAMBER_H = 38;

    /** Progress chevrons = JEI recipe click area (the basin holds the input slot, so it cannot be one). */
    public static final int CHEVRON_X0 = 90;
    public static final int CHEVRON_X1 = 114;
    public static final int CHEVRON_Y = MID_Y - 4;
    private static final int RESULT_X0 = 121;
    private static final int BUTTON_X = 152;

    private ItemStack cachedInput = ItemStack.EMPTY;
    private FluidStack cachedFluid = FluidStack.EMPTY;
    private ItemStack cachedResult = ItemStack.EMPTY;

    protected InfusionMachineScreen(T container, Inventory inv, Component name) {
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
    public void addRedstoneButtons() {
        addRenderableWidget(ToggleButtonFactory.REDSTONEBUTTON(
                getGuiLeft() + BUTTON_X, getGuiTop() + BAR_Y, redstoneMode.ordinal(), button -> {
                    redstoneMode = MiscHelpers.RedstoneMode.values()[((ToggleButton) button).getTexturePosition()];
                    saveSettings();
                }));
    }

    @Override
    public void addTickSpeedButton() {
        addRenderableWidget(new NumberButton(
                getGuiLeft() + BUTTON_X - 3, getGuiTop() + BAR_Y + 20, 22, 12,
                tickSpeed, Config.MINIMUM_MACHINE_TICK_SPEED.get(), 1200,
                Component.translatable("justdirethings.screen.tickspeed"), button -> {
                    tickSpeed = ((NumberButton) button).getValue();
                    PacketDistributor.sendToServer(new TickSpeedPayload(tickSpeed));
                }));
    }

    @Override
    protected void drawMachineSlot(GuiGraphics graphics, Slot slot) {
        if (slot instanceof UpgradeSlot) {
            super.drawMachineSlot(graphics, slot);
        }
    }

    @Override
    protected void renderBg(GuiGraphics graphics, float partialTicks, int mouseX, int mouseY) {
        super.renderBg(graphics, partialTicks, mouseX, mouseY);
        InfusionMachineContainer menu = getMenu();
        int progress = menu.getProgress();
        float frac = Math.clamp(progress / (float) Math.max(1, menu.getProgressMax()), 0.0F, 1.0F);
        boolean active = progress > 0;
        long animMs = Util.getMillis();

        FluidStack fluid = container.getFluidStack();
        boolean hasFluid = container.getFluidAmount() > 0 && !fluid.isEmpty();
        int[] colors = MachineGuiStyle.resolveFluidColors(fluid);
        int left = getGuiLeft();
        int top = getGuiTop();
        int cy = top + MID_Y;
        int capacity = baseMachineBE instanceof InfusionMachineBE infusion
                ? infusion.getMaxMB() : InfusionMachineBE.BASE_FLUID_CAPACITY;

        MachineFluidBarRenderer.renderBar(graphics, fluid, container.getFluidAmount(), Math.max(1, capacity),
                left + FLUID_X, top + BAR_Y);

        // supply line: tank -> over -> down into the basin
        int bx0 = left + CHAMBER_X;
        int by0 = top + CHAMBER_Y;
        int bx1 = bx0 + CHAMBER_W;
        int by1 = by0 + CHAMBER_H;
        int pipeX = left + 65;
        MachineGuiStyle.drawPipeH(graphics, left + FLUID_X + 18, pipeX + 4, cy - 31, colors, hasFluid, active, animMs, true);
        MachineGuiStyle.drawPipeV(graphics, pipeX, cy - 28, by0, colors, hasFluid, active, animMs, true);

        // glass basin; the fluid level is the progress
        MachineGuiStyle.drawRecess(graphics, bx0, by0, bx1, by1);
        graphics.fill(bx0 + 1, by0 + 1, bx1 - 1, by1 - 1, MachineGuiStyle.COL_GLASS);
        int innerH = CHAMBER_H - 2;
        int fillH = active && hasFluid ? Math.max(2, (int) (innerH * frac)) : 0;
        if (fillH > 0) {
            MachineFluidBarRenderer.renderFluid(graphics, fluid, bx0 + 1, by1 - 1, CHAMBER_W - 2, fillH);
            graphics.fill(bx0 + 1, by1 - 1 - fillH, bx1 - 1, by1 - fillH, colors[1]);
            MachineGuiStyle.drawBubbles(graphics, bx0 + 1, by1 - 1 - fillH, bx1 - 1, by1 - 1, animMs, 4);
            int dropY = by0 + 2 + (int) ((animMs / 70L) % Math.max(4, innerH - fillH));
            if (dropY < by1 - 3 - fillH) {
                graphics.fill(pipeX + 1, dropY, pipeX + 3, dropY + 2, colors[0]);
                graphics.fill(pipeX + 1, dropY, pipeX + 2, dropY + 1, colors[1]);
            }
        }
        Slot input = container.slots.get(InfusionMachineBE.INPUT_SLOT);
        graphics.blitSprite(MachineGuiStyle.SLOT_SPRITE, left + input.x - 1, top + input.y - 1, 18, 18);

        // basin -> result
        MachineGuiStyle.drawChevronsRight(graphics, left + CHEVRON_X0, left + CHEVRON_X1, cy - 4, frac);
        MachineGuiStyle.drawScaledTextCentered(graphics, font, active ? (int) (frac * 100) + "%" : "--",
                left + (CHEVRON_X0 + CHEVRON_X1) / 2 - 1, cy + 8, 0.75F, MachineGuiStyle.COL_TEXT);

        MachineGuiStyle.drawRecess(graphics, left + RESULT_X0, cy - 13, left + RESULT_X0 + 26, cy + 13);
        Slot output = container.slots.get(InfusionMachineBE.OUTPUT_SLOT);
        if (!output.hasItem()) {
            MachineGuiStyle.drawGhostItem(graphics, expectedResult(input.getItem(), fluid),
                    left + output.x, top + output.y, 0.3F);
        }
    }

    private ItemStack expectedResult(ItemStack input, FluidStack fluid) {
        if (input.isEmpty() || fluid.isEmpty() || minecraft == null || minecraft.level == null) return ItemStack.EMPTY;
        if (!ItemStack.isSameItemSameComponents(input, cachedInput)
                || !FluidStack.isSameFluidSameComponents(fluid, cachedFluid)) {
            cachedInput = input.copy();
            cachedFluid = fluid.copy();
            cachedResult = ItemStack.EMPTY;
            for (RecipeHolder<InfusionRecipe> holder : minecraft.level.getRecipeManager()
                    .getAllRecipesFor(JDTERecipes.INFUSION_RECIPE_TYPE.get())) {
                if (holder.value().getIngredient().test(input)
                        && FluidStack.isSameFluidSameComponents(holder.value().getFluidInput(), fluid)) {
                    cachedResult = holder.value().getOutput().copy();
                    break;
                }
            }
        }
        return cachedResult;
    }

    @Override
    protected void renderTooltip(GuiGraphics graphics, int mouseX, int mouseY) {
        super.renderTooltip(graphics, mouseX, mouseY);
        int left = getGuiLeft();
        int top = getGuiTop();
        if (MiscTools.inBounds(left + FLUID_X, top + BAR_Y, 18, 72, mouseX, mouseY)) {
            FluidStack fluid = container.getFluidStack();
            int capacity = baseMachineBE instanceof InfusionMachineBE infusion
                    ? infusion.getMaxMB() : InfusionMachineBE.BASE_FLUID_CAPACITY;
            graphics.renderTooltip(font, Component.translatable("justdirethings.screen.fluid", fluid.getHoverName(),
                    MagicHelpers.withSuffix(container.getFluidAmount()), MagicHelpers.withSuffix(capacity)), mouseX, mouseY);
            return;
        }
        boolean overBasin = hoveredSlot == null
                && MiscTools.inBounds(left + CHAMBER_X, top + CHAMBER_Y, CHAMBER_W, CHAMBER_H, mouseX, mouseY);
        if (overBasin || MiscTools.inBounds(left + CHEVRON_X0, top + MID_Y - 4, CHEVRON_X1 - CHEVRON_X0, 7, mouseX, mouseY)) {
            int pct = getMenu().getProgress() * 100 / Math.max(1, getMenu().getProgressMax());
            graphics.renderTooltip(font,
                    Component.translatable("jdte.screen.infusion.progress", pct).withStyle(ChatFormatting.AQUA),
                    mouseX, mouseY);
        }
    }
}
