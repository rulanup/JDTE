package com.jdte.client.jei.greenhouse;

import com.jdte.client.jei.JeiIdHelper;
import com.jdte.client.jei.OutputScrollGrid;
import com.jdte.client.screens.util.MachineGuiStyle;
import com.jdte.setup.JDTEBlocks;
import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.logging.LogUtils;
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
import net.minecraft.world.level.material.Fluid;
import org.slf4j.Logger;

import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Greenhouse recipe page, laid out like the machine: the time fluid tank, a glass planter where the crop
 * grows out of the soil above the seed slot, the harvest chevrons and a scrollable store of the crop drops.
 */
public class GreenhouseRecipeCategory implements IRecipeCategory<GreenhouseJeiRecipe> {
    private static final Logger LOGGER = LogUtils.getLogger();
    private static final Set<ResourceLocation> MISSING_FLUID_WARNINGS = ConcurrentHashMap.newKeySet();
    public static final ResourceLocation UID = JeiIdHelper.displayId("greenhouse");
    public static final RecipeType<GreenhouseJeiRecipe> RECIPE_TYPE = new RecipeType<>(UID, GreenhouseJeiRecipe.class);
    private static final ResourceLocation BACKGROUND = ResourceLocation.fromNamespaceAndPath("justdirethings", "background");
    private static final ResourceLocation FLUID_BAR = ResourceLocation.fromNamespaceAndPath("jdte", "textures/gui/fluid_bar.png");

    private static final int WIDTH = 196;
    private static final int HEIGHT = 100;
    private static final int BAND_Y = 16;
    private static final int FLUID_X = 6;
    private static final int POT_X0 = 28;
    private static final int POT_X1 = 72;
    private static final int POT_Y1 = BAND_Y + 52;
    private static final int SEED_X = (POT_X0 + POT_X1) / 2 - 9;
    private static final int SEED_Y = BAND_Y + 54;
    private static final int CHEVRON_X = 78;
    private static final int OUTPUT_X = 104;

    private final IDrawable icon;
    private final IDrawable fluidBackground;
    private final IDrawable fluidOverlay;
    private final OutputScrollGrid outputs;

    public GreenhouseRecipeCategory(IGuiHelper helper) {
        icon = helper.createDrawableItemStack(new ItemStack(JDTEBlocks.GREENHOUSE.get()));
        fluidBackground = helper.drawableBuilder(FLUID_BAR, 0, 0, 18, 72).setTextureSize(36, 72).build();
        fluidOverlay = helper.drawableBuilder(FLUID_BAR, 18, 0, 18, 72).setTextureSize(36, 72).build();
        outputs = new OutputScrollGrid(OUTPUT_X, BAND_Y, 4, 4);
    }

    @Override public RecipeType<GreenhouseJeiRecipe> getRecipeType() { return RECIPE_TYPE; }
    @Override public Component getTitle() { return Component.translatable("block.jdte.greenhouse"); }
    @Override public IDrawable getIcon() { return icon; }
    @Override public int getWidth() { return WIDTH; }
    @Override public int getHeight() { return HEIGHT; }
    @Override public ResourceLocation getRegistryName(GreenhouseJeiRecipe recipe) { return recipe.id(); }

    @Override
    public void createRecipeExtras(IRecipeExtrasBuilder builder, GreenhouseJeiRecipe recipe, IFocusGroup focuses) {
        outputs.addWidget(builder);
    }

    @Override
    public void setRecipe(IRecipeLayoutBuilder builder, GreenhouseJeiRecipe recipe, IFocusGroup focuses) {
        builder.addSlot(RecipeIngredientRole.CATALYST, SEED_X + 1, SEED_Y + 1)
                .setStandardSlotBackground()
                .addItemStack(recipe.seed())
                .addRichTooltipCallback((view, tooltip) -> tooltip.add(
                        Component.translatable("jei.jdte.not_consumed").withStyle(ChatFormatting.GRAY)));
        Fluid requiredFluid = BuiltInRegistries.FLUID.getOptional(recipe.fluid()).orElse(null);
        if (requiredFluid == null) {
            if (MISSING_FLUID_WARNINGS.add(recipe.id())) {
                LOGGER.warn("Skipping missing greenhouse JEI fluid {} for recipe {}", recipe.fluid(), recipe.id());
            }
        } else {
            builder.addSlot(RecipeIngredientRole.INPUT, FLUID_X + 1, BAND_Y + 1)
                    .setBackground(fluidBackground, -1, -1).setOverlay(fluidOverlay, -1, -1)
                    .setFluidRenderer(Math.max(1, recipe.timeFluid()), false, 16, 70)
                    .addFluidStack(requiredFluid, Math.max(1, recipe.timeFluid()));
        }
        outputs.addOutputs(builder, recipe.outputs(), (index, tooltip) -> { });
    }

    @Override
    public void draw(GreenhouseJeiRecipe recipe, IRecipeSlotsView slots, GuiGraphics graphics, double mouseX, double mouseY) {
        Font font = Minecraft.getInstance().font;
        graphics.blitSprite(BACKGROUND, 0, 0, WIDTH, HEIGHT);
        var title = font.split(recipe.seed().getHoverName(), WIDTH - 12);
        if (!title.isEmpty()) graphics.drawString(font, title.getFirst(), 6, 5, 0xFF30271D, false);

        // glass planter: sky, soil, and the crop growing out of it over one cycle
        float frac = (System.currentTimeMillis() % 3000L) / 3000.0F;
        MachineGuiStyle.drawRecess(graphics, POT_X0, BAND_Y, POT_X1, POT_Y1);
        graphics.fill(POT_X0 + 1, BAND_Y + 1, POT_X1 - 1, POT_Y1 - 1, 0xFFB6D6E4);
        graphics.fill(POT_X0 + 2, BAND_Y + 3, POT_X0 + 3, POT_Y1 - 12, 0x66FFFFFF);
        MachineGuiStyle.fillSprite(graphics, MachineGuiStyle.blockSprite("dirt"), POT_X0 + 1, POT_Y1 - 9,
                POT_X1 - 1, POT_Y1 - 1, POT_X0, POT_Y1 - 9, 0xFFFFFF);
        ItemStack crop = recipe.outputs().isEmpty() ? recipe.seed() : recipe.outputs().getFirst();
        float scale = 0.4F + 1.1F * frac;
        graphics.pose().pushPose();
        graphics.pose().translate((POT_X0 + POT_X1) / 2.0F, POT_Y1 - 9.0F, 0.0F);
        graphics.pose().scale(scale, scale, 1.0F);
        graphics.renderFakeItem(crop, -8, -16);
        graphics.pose().popPose();

        MachineGuiStyle.drawChevronsRight(graphics, CHEVRON_X, CHEVRON_X + 24, BAND_Y + 32, frac);
        outputs.draw(graphics, recipe.id(), recipe.outputs(), mouseX, mouseY);
        MachineGuiStyle.drawScaledTextLeft(graphics, font, recipe.energy() + " FE", CHEVRON_X, HEIGHT - 10,
                0.75F, 0xFF545454);
    }

    @Override
    public void getTooltip(ITooltipBuilder tooltip, GreenhouseJeiRecipe recipe, IRecipeSlotsView slots,
                           double mouseX, double mouseY) {
        outputs.getTooltip(tooltip, recipe.id(), recipe.outputs(), mouseX, mouseY, (index, builder) -> { });
    }

    // EMI's JEI bridge still dispatches clicks through this entry point.
    @SuppressWarnings("removal")
    @Override
    public boolean handleInput(GreenhouseJeiRecipe recipe, double mouseX, double mouseY, InputConstants.Key input) {
        return outputs.handleInput(recipe.id(), recipe.outputs(), mouseX, mouseY, input);
    }
}
