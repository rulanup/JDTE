package com.jdte.client.screens;

import com.direwolf20.justdirethings.client.screens.basescreens.BaseMachineScreen;
import com.direwolf20.justdirethings.client.screens.standardbuttons.ToggleButtonFactory;
import com.direwolf20.justdirethings.client.screens.widgets.NumberButton;
import com.direwolf20.justdirethings.client.screens.widgets.ToggleButton;
import com.direwolf20.justdirethings.util.MiscHelpers;
import com.direwolf20.justdirethings.util.MiscTools;
import com.jdte.client.screens.util.CompactTopSection;
import com.jdte.client.screens.util.MachineFluidBarRenderer;
import com.jdte.client.screens.util.MachineGuiStyle;
import com.jdte.common.blockentities.LifeSynthesisVatBE;
import com.jdte.common.containers.LifeSynthesisContainer;
import com.jdte.common.network.data.TimeAcceleratorPayload;
import com.jdte.common.recipes.LifeSynthesisRecipe;
import com.jdte.common.upgrades.UpgradeSlot;
import com.jdte.setup.JDTEFluids;
import com.jdte.setup.JDTERecipes;
import net.minecraft.Util;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.locale.Language;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FormattedText;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.ArrayList;
import java.util.List;

/**
 * Life Synthesis Vat GUI (v5 grid): feed tray -> nutrient vat where the batch grows -> Life Fluid tank.
 * The vat keeps a nutrient bath and the Life Fluid rises from the bottom as the batch matures; the running
 * recipe tier is lit under the vat.
 */
public class LifeSynthesisScreen extends BaseMachineScreen<LifeSynthesisContainer> implements CompactTopSection, com.jdte.client.screens.util.GuiTankLayout {
    @Override
    public int[][] getGuiTankAreas() {
        return new int[][]{com.jdte.client.screens.util.GuiTankLayout.bar(NUTRIENT_X, BAR_Y), com.jdte.client.screens.util.GuiTankLayout.bar(TIME_X, BAR_Y), com.jdte.client.screens.util.GuiTankLayout.bar(LIFE_X, BAR_Y)};
    }

    private static final int BAR_Y = -3;
    private static final int NUTRIENT_X = -4;
    private static final int TIME_X = 16;
    private static final int LIFE_X = 160;

    public static final int CHAMBER_X = 102;
    public static final int CHAMBER_Y = -3;
    public static final int CHAMBER_W = 50;
    public static final int CHAMBER_H = 52;

    /** Tier lamp row = JEI recipe click area. */
    public static final int TIER_X = CHAMBER_X;
    public static final int TIER_Y = 52;
    public static final int TIER_W = 51;
    public static final int TIER_H = 17;
    private static final int REDSTONE_X = 182;
    private static final int SPEED_X = 181;
    private static final String[] TANK_KEYS = {"nutrient", "time", "life"};
    private static final int[] TANK_X = {NUTRIENT_X, TIME_X, LIFE_X};
    private static final Component INPUT_TOOLTIP = Component.translatable("jdte.slot.life_synthesis_vat_input");

    private final LifeSynthesisContainer vatContainer;
    private NumberButton multiplierButton;

    public LifeSynthesisScreen(LifeSynthesisContainer container, Inventory inventory, Component title) {
        super(container, inventory, title);
        vatContainer = container;
    }

    @Override
    public void setTopSection() {
        extraWidth = 60;
        extraHeight = -18;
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
        return 4096;
    }

    @Override
    protected void drawMachineSlot(GuiGraphics graphics, Slot slot) {
        if (slot instanceof UpgradeSlot) {
            super.drawMachineSlot(graphics, slot);
            return;
        }
        graphics.blitSprite(MachineGuiStyle.SLOT_SPRITE,
                getGuiLeft() + slot.x - 1, getGuiTop() + slot.y - 1, 18, 18);
    }

    @Override
    protected void renderBg(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        super.renderBg(graphics, partialTick, mouseX, mouseY);
        LifeSynthesisVatBE vat = vatContainer.getVat();
        int left = getGuiLeft();
        int top = getGuiTop();
        int progress = vatContainer.getProgress();
        float frac = Math.clamp(progress / (float) Math.max(1, vatContainer.getProgressMax()), 0.0F, 1.0F);
        boolean active = progress > 0;
        long animMs = Util.getMillis();
        int capacity = Math.max(1, vatContainer.getFluidCapacity());

        FluidStack nutrient = vat.getNutrientTank().getFluid();
        FluidStack time = vat.getTimeFluidTank().getFluid();
        FluidStack life = vat.getLifeFluidTank().getFluid();
        boolean hasNutrient = vatContainer.getNutrientFluid() > 0 && !nutrient.isEmpty();
        boolean hasTime = vatContainer.getTimeFluid() > 0 && !time.isEmpty();

        MachineFluidBarRenderer.renderBar(graphics, nutrient, vatContainer.getNutrientFluid(), capacity, left + NUTRIENT_X, top + BAR_Y);
        MachineFluidBarRenderer.renderBar(graphics, time, vatContainer.getTimeFluid(), capacity, left + TIME_X, top + BAR_Y);
        MachineFluidBarRenderer.renderBar(graphics, life, vatContainer.getLifeFluid(), capacity, left + LIFE_X, top + BAR_Y);

        int vx0 = left + CHAMBER_X;
        int vy0 = top + CHAMBER_Y;
        int vx1 = vx0 + CHAMBER_W;
        int vy1 = vy0 + CHAMBER_H;

        // feed -> vat -> life tank
        MachineGuiStyle.drawTriangle(graphics, vx0 - 6, top + 20, true);
        MachineGuiStyle.drawTriangle(graphics, vx1 + 2, top + 20, true);

        MachineGuiStyle.drawRecess(graphics, vx0, vy0, vx1, vy1);
        graphics.fill(vx0 + 1, vy0 + 1, vx1 - 1, vy1 - 1, MachineGuiStyle.COL_GLASS);

        int surf = vy0 + 8;
        int innerW = CHAMBER_W - 2;
        int bathH = vy1 - 1 - surf;
        if (hasNutrient && bathH > 0) {
            MachineFluidBarRenderer.renderFluid(graphics, nutrient, vx0 + 1, vy1 - 1, innerW, bathH);
        }
        int lifeH = active ? (int) (bathH * frac) : 0;
        FluidStack renderLife = life.isEmpty() ? new FluidStack(JDTEFluids.LIFE_FLUID_SOURCE.get(), 1000) : life;
        if (lifeH > 0) {
            MachineFluidBarRenderer.renderFluid(graphics, renderLife, vx0 + 1, vy1 - 1, innerW, lifeH);
            graphics.fill(vx0 + 1, vy1 - 1 - lifeH, vx1 - 1, vy1 - lifeH, MachineGuiStyle.COL_CRIMSON_HI);
            MachineGuiStyle.drawBubbles(graphics, vx0 + 1, vy1 - 1 - lifeH, vx1 - 1, vy1 - 1, animMs, 5);
        }
        graphics.fill(vx0 + 1, surf, vx1 - 1, surf + 1, 0xFFA6E0D2);
        graphics.fill(vx0 + 2, vy0 + 3, vx0 + 3, vy1 - 4, 0x66FFFFFF);
        MachineGuiStyle.drawScaledTextRight(graphics, font, active ? (int) (frac * 100) + "%" : "--",
                vx1 - 3, vy0 + 2, 0.5F, 0xFF6E6E6E);

        // tier lamps: plant / protein / enriched, the running recipe lit
        int tier = vatContainer.getTierCode();
        String[] icons = {"wheat", "beef", "golden_apple"};
        for (int k = 0; k < 3; k++) {
            int x = vx0 + k * 17;
            boolean on = tier == k + 1;
            if (on) {
                MachineGuiStyle.drawRecess(graphics, x - 1, top + TIER_Y - 1, x + 17, top + TIER_Y + 17);
            }
            ItemStack icon = new ItemStack(k == 0 ? Items.WHEAT : k == 1 ? Items.BEEF : Items.GOLDEN_APPLE);
            MachineGuiStyle.drawGhostItem(graphics, icon, x, top + TIER_Y, on ? 1.0F : 0.35F);
        }
    }

    @Override
    public void addRedstoneButtons() {
        addRenderableWidget(ToggleButtonFactory.REDSTONEBUTTON(
                getGuiLeft() + REDSTONE_X,
                getGuiTop() + BAR_Y,
                redstoneMode.ordinal(), button -> {
                    redstoneMode = MiscHelpers.RedstoneMode.values()[((ToggleButton) button).getTexturePosition()];
                    saveSettings();
                }));
    }

    @Override
    public void addTickSpeedButton() {
        multiplierButton = new NumberButton(
                getGuiLeft() + SPEED_X,
                getGuiTop() + BAR_Y + 20,
                22, 12, vatContainer.getMultiplier(), 1, vatContainer.getMaxMultiplier(),
                Component.translatable("jdte.screen.life_synthesis_vat.multiplier"), button ->
                PacketDistributor.sendToServer(new TimeAcceleratorPayload(((NumberButton) button).getValue())));
        addRenderableWidget(multiplierButton);
    }

    @Override
    protected void containerTick() {
        super.containerTick();
        if (multiplierButton != null) {
            multiplierButton.max = vatContainer.getMaxMultiplier();
            multiplierButton.setValue(Math.min(vatContainer.getMultiplier(), multiplierButton.max));
        }
    }

    @Override
    protected void renderTooltip(GuiGraphics graphics, int mouseX, int mouseY) {
        super.renderTooltip(graphics, mouseX, mouseY);
        if (hoveredSlot != null && !hoveredSlot.hasItem() && vatContainer.isInputSlot(hoveredSlot)) {
            graphics.renderTooltip(font, INPUT_TOOLTIP, mouseX, mouseY);
            return;
        }
        int left = getGuiLeft();
        int top = getGuiTop();
        if (MiscTools.inBounds(left + CHAMBER_X, top + CHAMBER_Y, CHAMBER_W, CHAMBER_H, mouseX, mouseY)) {
            LifeSynthesisRecipe recipe = currentRecipe();
            if (recipe != null) {
                List<FormattedText> lines = new ArrayList<>(recipeTooltip(recipe));
                graphics.renderTooltip(font, Language.getInstance().getVisualOrder(lines), mouseX, mouseY);
                return;
            }
        }
        for (int i = 0; i < TANK_X.length; i++) {
            if (MiscTools.inBounds(left + TANK_X[i], top + BAR_Y, 18, 72, mouseX, mouseY)) {
                graphics.renderTooltip(font, Component.translatable("jdte.screen.life_synthesis_vat." + TANK_KEYS[i],
                        tankAmount(i), vatContainer.getFluidCapacity()), mouseX, mouseY);
                return;
            }
        }
    }

    private LifeSynthesisRecipe currentRecipe() {
        int index = vatContainer.getRecipeIndex();
        if (index < 0 || minecraft == null || minecraft.level == null) return null;
        List<RecipeHolder<LifeSynthesisRecipe>> recipes = minecraft.level.getRecipeManager()
                .getAllRecipesFor(JDTERecipes.LIFE_SYNTHESIS_RECIPE_TYPE.get());
        if (index >= recipes.size()) return null;
        return recipes.get(index).value();
    }

    private List<Component> recipeTooltip(LifeSynthesisRecipe recipe) {
        List<Component> lines = new ArrayList<>();
        lines.add(Component.translatable("jdte.screen.life_synthesis_vat.recipe_tooltip"));
        StringBuilder summary = new StringBuilder();
        for (LifeSynthesisRecipe.InputSlot slot : recipe.inputs()) {
            ItemStack[] samples = slot.ingredient().getItems();
            if (samples.length > 0) {
                if (!summary.isEmpty()) summary.append(" + ");
                summary.append(samples[0].getHoverName().getString()).append(" ×").append(slot.count());
            }
        }
        FluidStack nutrient = recipe.nutrient();
        if (!nutrient.isEmpty()) {
            if (!summary.isEmpty()) summary.append(" + ");
            summary.append(nutrient.getHoverName().getString()).append(' ').append(nutrient.getAmount()).append("mB");
        }
        FluidStack output = recipe.output();
        summary.append(" → ").append(output.getHoverName().getString()).append(' ').append(output.getAmount()).append("mB");
        lines.add(Component.literal(summary.toString()));
        lines.add(Component.translatable("jdte.screen.life_synthesis_vat.recipe_stats",
                recipe.energy(), recipe.processTicks()));
        return lines;
    }

    private int tankAmount(int index) {
        return switch (index) {
            case 0 -> vatContainer.getNutrientFluid();
            case 1 -> vatContainer.getTimeFluid();
            default -> vatContainer.getLifeFluid();
        };
    }
}
