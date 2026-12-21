package com.jdte.client.jei.biofactory;

import com.direwolf20.justdirethings.setup.Registration;
import com.jdte.client.jei.JeiIdHelper;
import com.jdte.client.jei.OutputScrollGrid;
import com.jdte.client.screens.util.MachineGuiStyle;
import com.jdte.setup.JDTEFluids;
import com.jdte.setup.JDTEItems;
import com.mojang.blaze3d.platform.InputConstants;
import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import mezz.jei.api.gui.builder.ITooltipBuilder;
import mezz.jei.api.gui.drawable.IDrawable;
import mezz.jei.api.gui.ingredient.IRecipeSlotsView;
import mezz.jei.api.helpers.IGuiHelper;
import mezz.jei.api.gui.widgets.IRecipeExtrasBuilder;
import mezz.jei.api.recipe.IFocusGroup;
import mezz.jei.api.recipe.RecipeIngredientRole;
import mezz.jei.api.recipe.RecipeType;
import mezz.jei.api.recipe.category.IRecipeCategory;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;

import java.util.List;

/**
 * Bio Factory recipe page in the machine's own order: process fluid, specimen and feed column, the heart
 * gauge filling over the cycle, the product store (scrollable), then product, life and time fluid tanks.
 */
public class BioFactoryRecipeCategory implements IRecipeCategory<BioFactoryJeiRecipe> {
    public static final ResourceLocation UID = JeiIdHelper.displayId("bio_factory");
    public static final RecipeType<BioFactoryJeiRecipe> RECIPE_TYPE = new RecipeType<>(UID, BioFactoryJeiRecipe.class);
    private static final ResourceLocation BACKGROUND = ResourceLocation.fromNamespaceAndPath("justdirethings", "background");
    private static final ResourceLocation FLUID_BAR = ResourceLocation.fromNamespaceAndPath("jdte", "textures/gui/fluid_bar.png");

    private static final int WIDTH = 196;
    private static final int HEIGHT = 100;
    private static final int BAND_Y = 16;
    private static final int PROCESS_FLUID_X = 6;
    private static final int SLOT_X = 28;
    private static final int HEART_X = 50;
    private static final int HEART_Y = BAND_Y + 32;
    private static final int HEART_COUNT = 3;
    private static final int OUTPUT_X = 78;
    private static final int PRODUCT_FLUID_X = 132;
    private static final int LIFE_FLUID_X = 152;
    private static final int TIME_FLUID_X = 172;

    private final IDrawable icon;
    private final IDrawable fluidBackground;
    private final IDrawable fluidOverlay;
    private final OutputScrollGrid outputs;

    public BioFactoryRecipeCategory(IGuiHelper helper) {
        icon = helper.createDrawableItemStack(new ItemStack(JDTEItems.BIO_FACTORY.get()));
        fluidBackground = helper.drawableBuilder(FLUID_BAR, 0, 0, 18, 72).setTextureSize(36, 72).build();
        fluidOverlay = helper.drawableBuilder(FLUID_BAR, 18, 0, 18, 72).setTextureSize(36, 72).build();
        outputs = new OutputScrollGrid(OUTPUT_X, BAND_Y, 2, 4);
    }

    @Override public RecipeType<BioFactoryJeiRecipe> getRecipeType() { return RECIPE_TYPE; }
    @Override public Component getTitle() { return Component.translatable("block.jdte.bio_factory"); }
    @Override public IDrawable getIcon() { return icon; }
    @Override public int getWidth() { return WIDTH; }
    @Override public int getHeight() { return HEIGHT; }
    @Override public ResourceLocation getRegistryName(BioFactoryJeiRecipe recipe) { return recipe.id(); }

    @Override
    public void createRecipeExtras(IRecipeExtrasBuilder builder, BioFactoryJeiRecipe recipe, IFocusGroup focuses) {
        outputs.addWidget(builder);
    }

    @Override
    public void setRecipe(IRecipeLayoutBuilder builder, BioFactoryJeiRecipe recipe, IFocusGroup focuses) {
        builder.addSlot(RecipeIngredientRole.CATALYST, SLOT_X + 1, BAND_Y + 1)
                .setStandardSlotBackground()
                .addItemStacks(recipe.specimens())
                .addRichTooltipCallback((view, tooltip) -> tooltip.add(
                        Component.translatable("jei.jdte.not_consumed").withStyle(ChatFormatting.GRAY)));
        for (int input = 0; input < 3; input++) {
            var slot = builder.addSlot(input < recipe.inputs().size() && recipe.inputs().get(input).count() == 0
                            ? RecipeIngredientRole.CATALYST : RecipeIngredientRole.INPUT,
                    SLOT_X + 1, BAND_Y + 19 + input * 18).setStandardSlotBackground();
            if (input >= recipe.inputs().size()) continue;
            var recipeInput = recipe.inputs().get(input);
            slot.addItemStacks(recipeInput.stacks());
            if (recipeInput.count() == 0) {
                slot.addRichTooltipCallback((view, tooltip) -> tooltip.add(
                        Component.translatable("jei.jdte.not_consumed").withStyle(ChatFormatting.GRAY)));
            }
        }
        outputs.addOutputs(builder, outputStacks(recipe), (index, tooltip) -> addChance(tooltip, recipe, index));
        fluid(builder, RecipeIngredientRole.INPUT, LIFE_FLUID_X, JDTEFluids.LIFE_FLUID_SOURCE.get(), recipe.lifeFluidAmount(), false);
        fluid(builder, RecipeIngredientRole.INPUT, TIME_FLUID_X, Registration.TIME_FLUID_SOURCE.get(), recipe.timeFluidAmount(), false);
        recipe.processFluid().ifPresent(id -> fluid(builder,
                recipe.processFluidConsumed() ? RecipeIngredientRole.INPUT : RecipeIngredientRole.CATALYST,
                PROCESS_FLUID_X, BuiltInRegistries.FLUID.get(id), recipe.processFluidAmount(), !recipe.processFluidConsumed()));
        recipe.outputFluid().ifPresent(id -> fluid(builder, RecipeIngredientRole.OUTPUT, PRODUCT_FLUID_X,
                BuiltInRegistries.FLUID.get(id), recipe.outputFluidAmount(), false));
    }

    private void fluid(IRecipeLayoutBuilder builder, RecipeIngredientRole role, int x,
                       net.minecraft.world.level.material.Fluid fluid, int amount, boolean notConsumed) {
        var slot = builder.addSlot(role, x + 1, BAND_Y + 1)
                .setBackground(fluidBackground, -1, -1).setOverlay(fluidOverlay, -1, -1)
                .setFluidRenderer(Math.max(1, amount), false, 16, 70)
                .addFluidStack(fluid, Math.max(1, amount));
        if (notConsumed) {
            slot.addRichTooltipCallback((view, tooltip) -> tooltip.add(
                    Component.translatable("jei.jdte.not_consumed").withStyle(ChatFormatting.GRAY)));
        }
    }

    private static List<ItemStack> outputStacks(BioFactoryJeiRecipe recipe) {
        return recipe.outputs().stream()
                .map(output -> output.stacks().isEmpty() ? ItemStack.EMPTY : output.stacks().getFirst())
                .toList();
    }

    private static void addChance(ITooltipBuilder tooltip, BioFactoryJeiRecipe recipe, int index) {
        var output = recipe.outputs().get(index);
        if (output.chance() < 1.0F) {
            tooltip.add(Component.translatable("jei.jdte.bio_factory.chance",
                    String.format("%.1f%%", output.chance() * 100.0F)).withStyle(ChatFormatting.GRAY));
        }
    }

    @Override
    public void draw(BioFactoryJeiRecipe recipe, IRecipeSlotsView slots, GuiGraphics graphics, double mouseX, double mouseY) {
        Font font = Minecraft.getInstance().font;
        graphics.blitSprite(BACKGROUND, 0, 0, WIDTH, HEIGHT);
        if (!recipe.specimens().isEmpty()) {
            var title = font.split(recipe.specimens().getFirst().getHoverName(), WIDTH - 12);
            if (!title.isEmpty()) graphics.drawString(font, title.getFirst(), 6, 5, 0xFF30271D, false);
        }
        if (recipe.processFluid().isEmpty()) drawEmptyTank(graphics, PROCESS_FLUID_X);
        if (recipe.outputFluid().isEmpty()) drawEmptyTank(graphics, PRODUCT_FLUID_X);

        float frac = (System.currentTimeMillis() % 2400L) / 2400.0F;
        MachineGuiStyle.drawHearts(graphics, HEART_X, HEART_Y, HEART_COUNT, frac);
        MachineGuiStyle.drawChevronsRight(graphics, HEART_X + 2, HEART_X + 26, HEART_Y + 12, frac);

        outputs.draw(graphics, recipe.id(), outputStacks(recipe), mouseX, mouseY);

        MachineGuiStyle.drawScaledTextLeft(graphics, font, processTime(recipe).getString(), HEART_X, HEIGHT - 10,
                0.75F, 0xFF545454);
        MachineGuiStyle.drawScaledTextRight(graphics, font, recipe.energy() + " FE", WIDTH - 6, HEIGHT - 10,
                0.75F, 0xFF545454);
    }

    private static Component processTime(BioFactoryJeiRecipe recipe) {
        double seconds = recipe.processTicks() / 20.0D;
        String formatted = seconds == Math.rint(seconds) ? Integer.toString((int) seconds) : String.format("%.1f", seconds);
        return Component.translatable("jei.jdte.bio_factory.process_time", recipe.processTicks(), formatted);
    }

    @Override
    public void getTooltip(ITooltipBuilder tooltip, BioFactoryJeiRecipe recipe, IRecipeSlotsView slots,
                           double mouseX, double mouseY) {
        if (mouseX >= HEART_X && mouseX < HEART_X + HEART_COUNT * 8 + 1 && mouseY >= HEART_Y && mouseY < HEART_Y + 20) {
            tooltip.add(processTime(recipe));
            return;
        }
        outputs.getTooltip(tooltip, recipe.id(), outputStacks(recipe), mouseX, mouseY,
                (index, builder) -> addChance(builder, recipe, index));
    }

    // EMI's JEI bridge still dispatches clicks through this entry point.
    @SuppressWarnings("removal")
    @Override
    public boolean handleInput(BioFactoryJeiRecipe recipe, double mouseX, double mouseY, InputConstants.Key input) {
        return outputs.handleInput(recipe.id(), outputStacks(recipe), mouseX, mouseY, input);
    }

    private void drawEmptyTank(GuiGraphics graphics, int x) {
        graphics.blit(FLUID_BAR, x, BAND_Y, 0, 0, 18, 72, 36, 72);
        graphics.blit(FLUID_BAR, x, BAND_Y, 18, 0, 18, 72, 36, 72);
    }
}
