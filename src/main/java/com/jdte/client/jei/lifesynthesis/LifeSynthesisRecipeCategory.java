package com.jdte.client.jei.lifesynthesis;

import com.jdte.client.jei.JeiIdHelper;
import com.jdte.client.screens.util.MachineFluidBarRenderer;
import com.jdte.client.screens.util.MachineGuiStyle;
import com.jdte.setup.JDTEItems;
import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import mezz.jei.api.gui.builder.ITooltipBuilder;
import mezz.jei.api.gui.drawable.IDrawable;
import mezz.jei.api.gui.ingredient.IRecipeSlotsView;
import mezz.jei.api.helpers.IGuiHelper;
import mezz.jei.api.recipe.IFocusGroup;
import mezz.jei.api.recipe.RecipeIngredientRole;
import mezz.jei.api.recipe.RecipeType;
import mezz.jei.api.recipe.category.IRecipeCategory;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/**
 * Life Synthesis Vat recipe page drawn like the vat screen: culture media, nutrient tank, the glass vat where
 * the nutrient bath turns into rising life fluid, and the life fluid output tank.
 */
public class LifeSynthesisRecipeCategory implements IRecipeCategory<LifeSynthesisJeiRecipe> {
    public static final ResourceLocation UID = JeiIdHelper.displayId("life_synthesis");
    public static final RecipeType<LifeSynthesisJeiRecipe> RECIPE_TYPE = new RecipeType<>(UID, LifeSynthesisJeiRecipe.class);
    private static final ResourceLocation BACKGROUND = ResourceLocation.fromNamespaceAndPath("justdirethings", "background");
    private static final ResourceLocation FLUID_BAR = ResourceLocation.fromNamespaceAndPath("jdte", "textures/gui/fluid_bar.png");

    private static final int WIDTH = 156;
    private static final int HEIGHT = 100;
    private static final int BAND_Y = 16;
    private static final int INPUT_X = 6;
    private static final int INPUT_COLUMNS = 3;
    private static final int NUTRIENT_X = 64;
    private static final int VAT_X0 = 90;
    private static final int VAT_X1 = 124;
    private static final int VAT_Y1 = BAND_Y + 72;
    private static final int LIFE_X = 132;

    private final IDrawable icon;
    private final IDrawable fluidBackground;
    private final IDrawable fluidOverlay;

    public LifeSynthesisRecipeCategory(IGuiHelper helper) {
        icon = helper.createDrawableItemStack(new ItemStack(JDTEItems.LIFE_SYNTHESIS_VAT.get()));
        fluidBackground = helper.drawableBuilder(FLUID_BAR, 0, 0, 18, 72).setTextureSize(36, 72).build();
        fluidOverlay = helper.drawableBuilder(FLUID_BAR, 18, 0, 18, 72).setTextureSize(36, 72).build();
    }

    @Override public RecipeType<LifeSynthesisJeiRecipe> getRecipeType() { return RECIPE_TYPE; }
    @Override public Component getTitle() { return Component.translatable("block.jdte.life_synthesis_vat"); }
    @Override public IDrawable getIcon() { return icon; }
    @Override public int getWidth() { return WIDTH; }
    @Override public int getHeight() { return HEIGHT; }
    @Override public ResourceLocation getRegistryName(LifeSynthesisJeiRecipe recipe) { return recipe.id(); }

    @Override
    public void setRecipe(IRecipeLayoutBuilder builder, LifeSynthesisJeiRecipe recipe, IFocusGroup focuses) {
        int count = Math.min(recipe.inputs().size(), INPUT_COLUMNS * 4);
        for (int input = 0; input < count; input++) {
            var recipeInput = recipe.inputs().get(input);
            builder.addSlot(RecipeIngredientRole.INPUT, INPUT_X + 1 + (input % INPUT_COLUMNS) * 18,
                            BAND_Y + 1 + (input / INPUT_COLUMNS) * 18)
                    .setStandardSlotBackground()
                    .addItemStacks(recipeInput.stacks())
                    .addRichTooltipCallback((view, tooltip) -> {
                        if (recipeInput.count() > 1) tooltip.add(Component.translatable(
                                "jei.jdte.life_synthesis.count", recipeInput.count()).withStyle(ChatFormatting.GRAY));
                    });
        }
        if (!recipe.nutrient().isEmpty()) {
            builder.addSlot(RecipeIngredientRole.INPUT, NUTRIENT_X + 1, BAND_Y + 1)
                    .setBackground(fluidBackground, -1, -1).setOverlay(fluidOverlay, -1, -1)
                    .setFluidRenderer(Math.max(1, recipe.nutrient().getAmount()), false, 16, 70)
                    .addFluidStack(recipe.nutrient().getFluid(), recipe.nutrient().getAmount());
        }
        if (!recipe.output().isEmpty()) {
            builder.addSlot(RecipeIngredientRole.OUTPUT, LIFE_X + 1, BAND_Y + 1)
                    .setBackground(fluidBackground, -1, -1).setOverlay(fluidOverlay, -1, -1)
                    .setFluidRenderer(Math.max(1, recipe.output().getAmount()), false, 16, 70)
                    .addFluidStack(recipe.output().getFluid(), recipe.output().getAmount())
                    .addRichTooltipCallback((view, tooltip) -> tooltip.add(
                            Component.translatable("jei.jdte.life_synthesis.tier." + recipe.tier())
                                    .withStyle(ChatFormatting.DARK_PURPLE)));
        }
    }

    @Override
    public void draw(LifeSynthesisJeiRecipe recipe, IRecipeSlotsView slots, GuiGraphics graphics, double mouseX, double mouseY) {
        Font font = Minecraft.getInstance().font;
        graphics.blitSprite(BACKGROUND, 0, 0, WIDTH, HEIGHT);
        graphics.drawString(font, Component.translatable("jei.jdte.life_synthesis.tier." + recipe.tier()),
                6, 5, 0xFF30271D, false);

        long animMs = System.currentTimeMillis();
        float frac = (animMs % 3000L) / 3000.0F;
        MachineGuiStyle.drawTriangle(graphics, VAT_X0 - 6, BAND_Y + 32, true);
        MachineGuiStyle.drawTriangle(graphics, VAT_X1 + 2, BAND_Y + 32, true);

        MachineGuiStyle.drawRecess(graphics, VAT_X0, BAND_Y, VAT_X1, VAT_Y1);
        graphics.fill(VAT_X0 + 1, BAND_Y + 1, VAT_X1 - 1, VAT_Y1 - 1, MachineGuiStyle.COL_GLASS);
        int surf = BAND_Y + 20;
        int innerW = VAT_X1 - VAT_X0 - 2;
        int bathH = VAT_Y1 - 1 - surf;
        if (!recipe.nutrient().isEmpty()) {
            MachineFluidBarRenderer.renderFluid(graphics, recipe.nutrient(), VAT_X0 + 1, VAT_Y1 - 1, innerW, bathH);
        }
        int lifeH = (int) (bathH * frac);
        if (lifeH > 0 && !recipe.output().isEmpty()) {
            MachineFluidBarRenderer.renderFluid(graphics, recipe.output(), VAT_X0 + 1, VAT_Y1 - 1, innerW, lifeH);
            graphics.fill(VAT_X0 + 1, VAT_Y1 - 1 - lifeH, VAT_X1 - 1, VAT_Y1 - lifeH, MachineGuiStyle.COL_CRIMSON_HI);
            MachineGuiStyle.drawBubbles(graphics, VAT_X0 + 1, VAT_Y1 - 1 - lifeH, VAT_X1 - 1, VAT_Y1 - 1, animMs, 5);
        }
        graphics.fill(VAT_X0 + 1, surf, VAT_X1 - 1, surf + 1, 0xFFA6E0D2);
        graphics.fill(VAT_X0 + 2, BAND_Y + 3, VAT_X0 + 3, VAT_Y1 - 4, 0x66FFFFFF);
        graphics.renderFakeItem(tierIcon(recipe.tier()), (VAT_X0 + VAT_X1) / 2 - 8, BAND_Y + 2);

        String stats = Component.translatable("jdte.screen.life_synthesis_vat.recipe_stats",
                recipe.energy(), recipe.processTicks()).getString();
        MachineGuiStyle.drawScaledTextLeft(graphics, font, stats, INPUT_X, HEIGHT - 10, 0.75F, 0xFF545454);
    }

    private static ItemStack tierIcon(String tier) {
        return new ItemStack(switch (tier) {
            case "protein" -> Items.BEEF;
            case "enriched" -> Items.GOLDEN_APPLE;
            default -> Items.WHEAT;
        });
    }

    @Override
    public void getTooltip(ITooltipBuilder tooltip, LifeSynthesisJeiRecipe recipe, IRecipeSlotsView slots,
                           double mouseX, double mouseY) {
        if (mouseX < VAT_X0 || mouseX >= VAT_X1 || mouseY < BAND_Y || mouseY >= VAT_Y1) return;
        double seconds = recipe.processTicks() / 20.0D;
        String formatted = seconds == Math.rint(seconds) ? Integer.toString((int) seconds) : String.format("%.1f", seconds);
        tooltip.add(Component.translatable("jei.jdte.bio_factory.process_time", recipe.processTicks(), formatted));
        tooltip.add(Component.literal(recipe.energy() + " FE").withStyle(ChatFormatting.GRAY));
    }
}
