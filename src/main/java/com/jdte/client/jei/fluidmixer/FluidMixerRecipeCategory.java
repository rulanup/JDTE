package com.jdte.client.jei.fluidmixer;

import com.jdte.JDTE;
import com.jdte.client.jei.JeiIdHelper;
import com.jdte.client.screens.util.MachineGuiStyle;
import com.jdte.setup.JDTEBlocks;
import com.mojang.blaze3d.systems.RenderSystem;
import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import mezz.jei.api.gui.drawable.IDrawable;
import mezz.jei.api.gui.ingredient.IRecipeSlotsView;
import mezz.jei.api.helpers.IGuiHelper;
import mezz.jei.api.recipe.IFocusGroup;
import mezz.jei.api.recipe.RecipeIngredientRole;
import mezz.jei.api.recipe.RecipeType;
import mezz.jei.api.recipe.category.IRecipeCategory;
import net.minecraft.ChatFormatting;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.fluids.FluidStack;

import java.util.Locale;

/**
 * Fluid mixer recipes, drawn like the machine screen: input tanks on the left, the glass mixing flask with the
 * catalyst funnel in the middle (inputs swirl and turn product-coloured), the product tank on the right.
 */
public class FluidMixerRecipeCategory implements IRecipeCategory<FluidMixerJeiRecipe> {
    public static final ResourceLocation UID = JeiIdHelper.displayId("fluid_mixer");
    public static final RecipeType<FluidMixerJeiRecipe> RECIPE_TYPE = new RecipeType<>(UID, FluidMixerJeiRecipe.class);

    private static final ResourceLocation JDT_BACKGROUND = ResourceLocation.fromNamespaceAndPath("justdirethings", "background");
    private static final ResourceLocation JDTE_FLUID_BAR = ResourceLocation.fromNamespaceAndPath(JDTE.MODID, "textures/gui/fluid_bar.png");

    private static final int WIDTH = 150;
    private static final int HEIGHT = 84;
    private static final int TANK_Y = 6;
    private static final int TANK_A_X = 6;
    private static final int TANK_B_X = 26;
    private static final int FLASK_X = 62;
    private static final int FLASK_Y = 24;
    private static final int CATALYST_X = 70;
    private static final int CATALYST_Y = 2;
    private static final int OUTPUT_TANK_X = 126;

    private final IDrawable icon;
    private final IDrawable fluidBarBackground;
    private final IDrawable fluidBarOverlay;

    public FluidMixerRecipeCategory(IGuiHelper guiHelper) {
        this.icon = guiHelper.createDrawableItemStack(new ItemStack(JDTEBlocks.ADVANCED_FLUID_MIXER.get()));
        this.fluidBarBackground = guiHelper.drawableBuilder(JDTE_FLUID_BAR, 0, 0, 18, 72).setTextureSize(36, 72).build();
        this.fluidBarOverlay = guiHelper.drawableBuilder(JDTE_FLUID_BAR, 18, 0, 18, 72).setTextureSize(36, 72).build();
    }

    @Override
    public RecipeType<FluidMixerJeiRecipe> getRecipeType() {
        return RECIPE_TYPE;
    }

    @Override
    public Component getTitle() {
        return Component.translatable("block.jdte.advanced_fluid_mixer");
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
    public void setRecipe(IRecipeLayoutBuilder builder, FluidMixerJeiRecipe recipe, IFocusGroup focuses) {
        addTank(builder, RecipeIngredientRole.INPUT, TANK_A_X, recipe.fluidInputA());
        // single-fluid recipes do not show an empty tank B
        if (!recipe.fluidInputB().isEmpty()) {
            addTank(builder, RecipeIngredientRole.INPUT, TANK_B_X, recipe.fluidInputB());
        }
        if (!recipe.itemInputs().isEmpty()) {
            builder.addSlot(RecipeIngredientRole.INPUT, CATALYST_X + 1, CATALYST_Y + 1)
                    .addItemStacks(recipe.itemInputs())
                    .addRichTooltipCallback((view, tooltip) -> tooltip.add(
                            Component.translatable("jei.jdte.catalyst").withStyle(ChatFormatting.GRAY)));
        }
        addTank(builder, RecipeIngredientRole.OUTPUT, OUTPUT_TANK_X, recipe.output());
    }

    private void addTank(IRecipeLayoutBuilder builder, RecipeIngredientRole role, int x, FluidStack fluid) {
        builder.addSlot(role, x + 1, TANK_Y + 1)
                .setBackground(fluidBarBackground, -1, -1)
                .setOverlay(fluidBarOverlay, -1, -1)
                .setFluidRenderer(fluid.getAmount(), false, 16, 70)
                .addFluidStack(fluid.getFluid(), fluid.getAmount());
    }

    @Override
    public ResourceLocation getRegistryName(FluidMixerJeiRecipe recipe) {
        return recipe.id();
    }

    @Override
    public void draw(FluidMixerJeiRecipe recipe, IRecipeSlotsView recipeSlotsView, GuiGraphics graphics, double mouseX, double mouseY) {
        RenderSystem.setShaderColor(1f, 1f, 1f, 1f);
        graphics.blitSprite(JDT_BACKGROUND, 0, 0, WIDTH, HEIGHT);

        long animMs = Util.getMillis();
        float frac = (animMs % 4000L) / 4000.0F;
        boolean hasB = !recipe.fluidInputB().isEmpty();
        int[] colA = MachineGuiStyle.resolveFluidColors(recipe.fluidInputA());
        int[] colB = hasB ? MachineGuiStyle.resolveFluidColors(recipe.fluidInputB()) : colA;
        int[] colOut = MachineGuiStyle.resolveFluidColors(recipe.output());

        int feedStart = (hasB ? TANK_B_X : TANK_A_X) + 18;
        // one feed line per input, both entering the flask's left port
        MachineGuiStyle.drawPipeH(graphics, feedStart, FLASK_X + 1, FLASK_Y + (hasB ? 12 : 14), colA, true, true, animMs, true);
        if (hasB) {
            MachineGuiStyle.drawPipeH(graphics, feedStart, FLASK_X + 1, FLASK_Y + 17, colB, true, true, animMs, true);
        }
        MachineGuiStyle.drawPipeH(graphics, FLASK_X + 32, OUTPUT_TANK_X, FLASK_Y + 14, colOut, true, true, animMs, true);

        MachineGuiStyle.drawStage(graphics, FLASK_X, FLASK_Y, 0, 64, 33, 33);
        MachineGuiStyle.drawSwirl(graphics, FLASK_X + 16, FLASK_Y + 16, 14, colA, colB, colOut, frac,
                (animMs % 6283L) / 1000.0F, false);
        MachineGuiStyle.drawStage(graphics, FLASK_X, FLASK_Y, 40, 64, 33, 33);

        if (!recipe.itemInputs().isEmpty()) {
            graphics.blitSprite(MachineGuiStyle.SLOT_SPRITE, CATALYST_X, CATALYST_Y, 18, 18);
            MachineGuiStyle.drawStage(graphics, CATALYST_X + 2, CATALYST_Y + 18, 80, 64, 14, 4);
        }

        Font font = Minecraft.getInstance().font;
        int textX = FLASK_X + 16;
        if (recipe.energy() > 0) {
            MachineGuiStyle.drawScaledTextCentered(graphics, font, recipe.energy() + " FE", textX, 62, 0.75F, 0xFF545454);
        }
        if (recipe.processTicks() > 0) {
            String seconds = String.format(Locale.ROOT, "%.1f", recipe.processTicks() / 20.0F);
            MachineGuiStyle.drawScaledTextCentered(graphics, font,
                    Component.translatable("jei.jdte.fluid_mixer.time", seconds).getString(), textX, 71, 0.75F, 0xFF7A7A7A);
        }
    }
}
