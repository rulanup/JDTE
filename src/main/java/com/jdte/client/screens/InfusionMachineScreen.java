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
        implements CompactTopSection, com.jdte.client.screens.util.GuiTankLayout {
    @Override
    public int[][] getGuiTankAreas() {
        return new int[][]{com.jdte.client.screens.util.GuiTankLayout.bar(FLUID_X, BAR_Y)};
    }

    private static final int BAR_Y = -3;
    private static final int FLUID_X = 26;

    /** Infusion vat sprite (36x58); the glass interior is x+3..x+33, y+9..y+49. */
    private static final int VAT_X = 56;
    private static final int VAT_Y = 4;
    private static final int VAT_INNER_H = 40;

    /** Transfer tube between vat and result = progress bar and JEI recipe click area. */
    public static final int TUBE_X = 92;
    public static final int TUBE_Y = 29;
    public static final int TUBE_W = 26;
    public static final int TUBE_H = 8;

    private static final int RESULT_X0 = 118;
    private static final int RESULT_Y0 = 20;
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
        int capacity = baseMachineBE instanceof InfusionMachineBE infusion
                ? infusion.getMaxMB() : InfusionMachineBE.BASE_FLUID_CAPACITY;

        MachineFluidBarRenderer.renderBar(graphics, fluid, container.getFluidAmount(), Math.max(1, capacity),
                left + FLUID_X, top + BAR_Y);

        // supply line: tank -> over -> down into the vat inlet
        int vx = left + VAT_X;
        int vy = top + VAT_Y;
        MachineGuiStyle.drawPipeH(graphics, left + FLUID_X + 18, vx + 20, top - 2, colors, hasFluid, active, animMs, true);
        MachineGuiStyle.drawPipeV(graphics, vx + 16, top + 1, vy + 1, colors, hasFluid, active, animMs, true);

        // vat: the fluid level is the progress
        MachineGuiStyle.drawStage(graphics, vx, vy, 0, 0, 36, 58);
        int fillH = active && hasFluid ? Math.max(2, (int) (VAT_INNER_H * frac)) : 0;
        int floor = vy + 49;
        if (fillH > 0) {
            MachineFluidBarRenderer.renderFluid(graphics, fluid, vx + 3, floor, 30, fillH);
            graphics.fill(vx + 3, floor - fillH, vx + 33, floor - fillH + 1, colors[1]);
            MachineGuiStyle.drawBubbles(graphics, vx + 3, floor - fillH, vx + 33, floor, animMs, 4);
        }
        Slot input = container.slots.get(InfusionMachineBE.INPUT_SLOT);
        graphics.blitSprite(MachineGuiStyle.SLOT_SPRITE, left + input.x - 1, top + input.y - 1, 18, 18);
        MachineGuiStyle.drawStage(graphics, vx, vy, 40, 0, 36, 58);

        // transfer tube fills towards the result
        int tx = left + TUBE_X;
        int ty = top + TUBE_Y;
        MachineGuiStyle.drawStage(graphics, tx, ty, 80, 0, TUBE_W, TUBE_H);
        int tubeFill = active ? (int) (20 * frac) : 0;
        if (tubeFill > 0) {
            graphics.fill(tx + 3, ty + 2, tx + 3 + tubeFill, ty + 6, colors[0]);
            graphics.fill(tx + 3, ty + 2, tx + 3 + tubeFill, ty + 3, colors[1]);
        }
        if (active) {
            MachineGuiStyle.drawScaledTextCentered(graphics, font, (int) (frac * 100) + "%",
                    tx + TUBE_W / 2, ty + 11, 0.75F, MachineGuiStyle.COL_TEXT);
        }

        MachineGuiStyle.drawRecess(graphics, left + RESULT_X0, top + RESULT_Y0, left + RESULT_X0 + 26, top + RESULT_Y0 + 26);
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
    }
}
