package com.jdte.client.jei.mineralextractor;

import com.jdte.JDTE;
import com.jdte.client.jei.JeiIdHelper;
import com.jdte.client.jei.OutputScrollGrid;
import com.jdte.setup.JDTEBlocks;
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
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.neoforge.fluids.FluidStack;

import java.util.List;
import java.util.Locale;

public class MineralExtractorRecipeCategory implements IRecipeCategory<MineralExtractorJeiRecipe> {
    public static final ResourceLocation UID = JeiIdHelper.displayId("mineral_extractor");
    public static final RecipeType<MineralExtractorJeiRecipe> RECIPE_TYPE = new RecipeType<>(UID, MineralExtractorJeiRecipe.class);

    private static final ResourceLocation SLOT = ResourceLocation.withDefaultNamespace("container/slot");
    private static final ResourceLocation JDT_BACKGROUND = ResourceLocation.fromNamespaceAndPath("justdirethings", "background");
    private static final ResourceLocation FLUID_BAR = ResourceLocation.fromNamespaceAndPath(JDTE.MODID, "textures/gui/fluid_bar.png");

    private static final int WIDTH = 200;
    private static final int HEIGHT = 102;
    private static final int BAND_Y = 16;
    private static final int FLUID_FORTUNE_X = 6;
    private static final int FLUID_ACCELERATION_X = 26;
    private static final int FLUID_Y = BAND_Y;
    private static final int INPUT_X = 48;
    private static final int INPUT_Y = BAND_Y;
    private static final int STRATA_X0 = 70;
    private static final int STRATA_X1 = 104;
    private static final int OUTPUT_START_X = 108;
    private static final int OUTPUT_START_Y = BAND_Y;

    private final IDrawable icon;
    private final IDrawable fluidBackground;
    private final IDrawable fluidOverlay;
    private final OutputScrollGrid outputs;

    public MineralExtractorRecipeCategory(IGuiHelper guiHelper) {
        icon = guiHelper.createDrawableItemStack(new ItemStack(JDTEBlocks.MINERAL_EXTRACTOR.get()));
        fluidBackground = guiHelper.drawableBuilder(FLUID_BAR, 0, 0, 18, 72).setTextureSize(36, 72).build();
        fluidOverlay = guiHelper.drawableBuilder(FLUID_BAR, 18, 0, 18, 72).setTextureSize(36, 72).build();
        outputs = new OutputScrollGrid(OUTPUT_START_X, OUTPUT_START_Y, 4, 4);
    }

    @Override
    public RecipeType<MineralExtractorJeiRecipe> getRecipeType() {
        return RECIPE_TYPE;
    }

    @Override
    public Component getTitle() {
        return Component.translatable("block.jdte.mineral_extractor");
    }

    @Override
    public IDrawable getIcon() {
        return icon;
    }

    @Override
    public int getWidth() {
        return WIDTH;
    }

    @Override
    public int getHeight() {
        return HEIGHT;
    }

    @Override
    public ResourceLocation getRegistryName(MineralExtractorJeiRecipe recipe) {
        return recipe.id();
    }

    @Override
    public void createRecipeExtras(IRecipeExtrasBuilder builder, MineralExtractorJeiRecipe recipe, IFocusGroup focuses) {
        outputs.addWidget(builder);
    }

    @Override
    public void setRecipe(IRecipeLayoutBuilder builder, MineralExtractorJeiRecipe recipe, IFocusGroup focuses) {
        builder.addSlot(RecipeIngredientRole.CATALYST, INPUT_X + 1, INPUT_Y + 1)
                .addItemStacks(List.of(recipe.surveyStack(), new ItemStack(JDTEItems.MINERAL_SURVEY.get())))
                .addRichTooltipCallback((view, tooltip) -> tooltip.add(
                        Component.translatable("jei.jdte.not_consumed").withStyle(ChatFormatting.GRAY)));

        Fluid fortune = BuiltInRegistries.FLUID.getOptional(recipe.fortuneFluid()).orElse(Fluids.EMPTY);
        if (fortune != Fluids.EMPTY) {
            builder.addSlot(RecipeIngredientRole.INPUT, FLUID_FORTUNE_X + 1, FLUID_Y + 1)
                    .setBackground(fluidBackground, -1, -1)
                    .setOverlay(fluidOverlay, -1, -1)
                    .setFluidRenderer(Math.max(1, recipe.experienceFluidCost()), false, 16, 70)
                    .addFluidStack(fortune, Math.max(1, recipe.experienceFluidCost()))
                    .addRichTooltipCallback((view, tooltip) -> {
                        tooltip.clear();
                        tooltip.add(new FluidStack(fortune, 1).getHoverName());
                        tooltip.add(Component.translatable("jdte.screen.mineral_extractor.experience_fluid",
                                recipe.experienceFluidCost(), recipe.experienceFluidCost(), recipe.fortuneBonusPercent())
                                .withStyle(ChatFormatting.GRAY));
                        tooltip.add(Component.translatable("jdte.screen.mineral_extractor.fortune_optional")
                                .withStyle(ChatFormatting.GRAY));
                        tooltip.add(Component.translatable("jdte.screen.mineral_extractor.base_power_only")
                                .withStyle(ChatFormatting.DARK_GRAY));
                    });
        }

        Fluid acceleration = BuiltInRegistries.FLUID.getOptional(recipe.accelerationFluid()).orElse(Fluids.EMPTY);
        if (acceleration != Fluids.EMPTY) {
            builder.addSlot(RecipeIngredientRole.INPUT, FLUID_ACCELERATION_X + 1, FLUID_Y + 1)
                    .setBackground(fluidBackground, -1, -1)
                    .setOverlay(fluidOverlay, -1, -1)
                    .setFluidRenderer(Math.max(1, recipe.timeFluidCost()), false, 16, 70)
                    .addFluidStack(acceleration, Math.max(1, recipe.timeFluidCost()))
                    .addRichTooltipCallback((view, tooltip) -> {
                        tooltip.clear();
                        tooltip.add(new FluidStack(acceleration, 1).getHoverName());
                        tooltip.add(Component.translatable("jdte.screen.mineral_extractor.time_fluid",
                                recipe.timeFluidCost(), recipe.timeFluidCost())
                                .withStyle(ChatFormatting.GRAY));
                        tooltip.add(Component.translatable("jdte.screen.mineral_extractor.acceleration_optional")
                                .withStyle(ChatFormatting.GRAY));
                        tooltip.add(Component.translatable("jdte.screen.mineral_extractor.base_power_only")
                                .withStyle(ChatFormatting.DARK_GRAY));
                    });
        }

        outputs.addOutputs(builder, stacks(recipe),
                (index, tooltip) -> addMineralTooltip(tooltip, recipe.minerals().get(index)));
    }

    private static List<ItemStack> stacks(MineralExtractorJeiRecipe recipe) {
        return recipe.minerals().stream().map(MineralExtractorJeiRecipe.DisplayMineral::stack).toList();
    }

    private static void addMineralTooltip(ITooltipBuilder tooltip, MineralExtractorJeiRecipe.DisplayMineral mineral) {
        tooltip.add(Component.translatable("jei.jdte.mineral_extractor.chance", mineral.chancePercent())
                .withStyle(ChatFormatting.GOLD));
        tooltip.add(Component.translatable("jdte.screen.mineral_survey.details",
                formatHeight(mineral.entry().minY()),
                formatHeight(mineral.entry().maxY()),
                mineral.entry().veinSize(),
                Component.translatable("jdte.mineral.confidence."
                        + mineral.entry().confidence().name().toLowerCase(Locale.ROOT)))
                .withStyle(ChatFormatting.GRAY));
    }

    @Override
    public void getTooltip(ITooltipBuilder tooltip, MineralExtractorJeiRecipe recipe, IRecipeSlotsView slots,
                           double mouseX, double mouseY) {
        outputs.getTooltip(tooltip, recipe.id(), stacks(recipe), mouseX, mouseY,
                (index, builder) -> addMineralTooltip(builder, recipe.minerals().get(index)));
    }

    // EMI's JEI bridge still dispatches clicks through this entry point.
    @SuppressWarnings("removal")
    @Override
    public boolean handleInput(MineralExtractorJeiRecipe recipe, double mouseX, double mouseY, InputConstants.Key input) {
        return outputs.handleInput(recipe.id(), stacks(recipe), mouseX, mouseY, input);
    }

    @Override
    public void draw(MineralExtractorJeiRecipe recipe, IRecipeSlotsView slots, GuiGraphics graphics, double mouseX, double mouseY) {
        graphics.blitSprite(JDT_BACKGROUND, 0, 0, WIDTH, HEIGHT);

        Component biomeName = Component.translatable(net.minecraft.Util.makeDescriptionId("biome", recipe.biomeId()));
        var titleLines = Minecraft.getInstance().font.split(biomeName, WIDTH - 12);
        if (!titleLines.isEmpty()) {
            graphics.drawString(Minecraft.getInstance().font, titleLines.getFirst(), 6, 5, 0xFF30271D, false);
        }

        graphics.blitSprite(SLOT, INPUT_X, INPUT_Y, 18, 18);
        outputs.draw(graphics, recipe.id(), stacks(recipe), mouseX, mouseY);

        // ground cross-section with the drill sinking over one cycle, like the machine screen
        float frac = (System.currentTimeMillis() % 3000L) / 3000.0F;
        com.jdte.client.screens.util.MachineGuiStyle.drawStrata(graphics, Minecraft.getInstance().font,
                STRATA_X0, BAND_Y, STRATA_X1, BAND_Y + 72, frac, null);

        com.jdte.client.screens.util.MachineGuiStyle.drawScaledTextLeft(graphics, Minecraft.getInstance().font,
                recipe.energyCost() + " FE", 6, HEIGHT - 10, 0.75F, 0xFF545454);
        if (recipe.fortuneBonusPercent() > 0) {
            com.jdte.client.screens.util.MachineGuiStyle.drawScaledTextRight(graphics, Minecraft.getInstance().font,
                    "+" + recipe.fortuneBonusPercent() + "%", OUTPUT_START_X + 72, HEIGHT - 10, 0.75F, 0xFF8A6A10);
        }
    }

    private static String formatHeight(int height) {
        return height == Integer.MIN_VALUE || height == Integer.MAX_VALUE ? "?" : Integer.toString(height);
    }
}
