package com.jdte.client.jei.bioextractor;

import com.jdte.JDTE;
import com.jdte.client.jei.JeiIdHelper;
import com.jdte.client.screens.util.MachineGuiStyle;
import com.jdte.common.recipes.BioFactoryOutput;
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
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.fluids.FluidStack;

import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

/**
 * Bio extractor recipes: the live animal in its pasture on the left, the harvest chevrons, then everything one
 * harvest yields (items with their chance, plus the fluid tank when the animal gives a fluid).
 */
public class BioExtractorRecipeCategory implements IRecipeCategory<BioExtractorJeiRecipe> {
    public static final ResourceLocation UID = JeiIdHelper.displayId("bio_extractor");
    public static final RecipeType<BioExtractorJeiRecipe> RECIPE_TYPE = new RecipeType<>(UID, BioExtractorJeiRecipe.class);

    private static final ResourceLocation JDT_BACKGROUND = ResourceLocation.fromNamespaceAndPath("justdirethings", "background");
    private static final ResourceLocation JDTE_FLUID_BAR = ResourceLocation.fromNamespaceAndPath(JDTE.MODID, "textures/gui/fluid_bar.png");

    private static final int WIDTH = 168;
    private static final int HEIGHT = 82;
    private static final int PEN_X0 = 6;
    private static final int PEN_Y0 = 6;
    private static final int PEN_X1 = 68;
    private static final int PEN_Y1 = 60;
    private static final int CHEVRON_X = 73;
    private static final int ITEM_X = 102;
    private static final int ITEM_Y = 6;
    private static final int ITEM_COLUMNS = 2;
    private static final int MAX_ITEMS = 6;
    private static final int FLUID_TANK_X = 144;
    private static final int FLUID_TANK_Y = 7;

    private final IDrawable icon;
    private final IDrawable fluidBarBackground;
    private final IDrawable fluidBarOverlay;
    private final Map<ResourceLocation, Entity> entities = new HashMap<>();

    public BioExtractorRecipeCategory(IGuiHelper guiHelper) {
        this.icon = guiHelper.createDrawableItemStack(new ItemStack(JDTEBlocks.ADVANCED_BIO_EXTRACTOR.get()));
        this.fluidBarBackground = guiHelper.drawableBuilder(JDTE_FLUID_BAR, 0, 0, 18, 52).setTextureSize(36, 72).build();
        this.fluidBarOverlay = guiHelper.drawableBuilder(JDTE_FLUID_BAR, 18, 0, 18, 52).setTextureSize(36, 72).build();
    }

    @Override
    public RecipeType<BioExtractorJeiRecipe> getRecipeType() {
        return RECIPE_TYPE;
    }

    @Override
    public Component getTitle() {
        return Component.translatable("block.jdte.advanced_bio_extractor");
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
    public void setRecipe(IRecipeLayoutBuilder builder, BioExtractorJeiRecipe recipe, IFocusGroup focuses) {
        // the spawn egg stands in for the animal so recipes can be looked up by it
        builder.addSlot(RecipeIngredientRole.CATALYST, PEN_X0 + 2, PEN_Y0 + 2)
                .addItemStack(recipe.entityIcon())
                .addRichTooltipCallback((view, tooltip) -> tooltip.add(
                        Component.translatable("jei.jdte.not_consumed").withStyle(ChatFormatting.GRAY)));

        int itemIndex = 0;
        for (BioFactoryOutput output : recipe.outputItems()) {
            if (itemIndex >= MAX_ITEMS) break;
            String chance = String.format(Locale.ROOT, "%.0f", output.chance() * 100.0F);
            builder.addSlot(RecipeIngredientRole.OUTPUT,
                            ITEM_X + (itemIndex % ITEM_COLUMNS) * 18 + 1, ITEM_Y + (itemIndex / ITEM_COLUMNS) * 18 + 1)
                    .addItemStack(output.stack())
                    .addRichTooltipCallback((view, tooltip) -> tooltip.add(
                            Component.translatable("jei.jdte.chance", chance).withStyle(ChatFormatting.GOLD)));
            itemIndex++;
        }

        if (recipe.outputFluid().isPresent()) {
            FluidStack fluid = recipe.outputFluid().get();
            builder.addSlot(RecipeIngredientRole.OUTPUT, FLUID_TANK_X + 1, FLUID_TANK_Y + 1)
                    .setBackground(fluidBarBackground, -1, -1)
                    .setOverlay(fluidBarOverlay, -1, -1)
                    .setFluidRenderer(fluid.getAmount(), false, 16, 50)
                    .addFluidStack(fluid.getFluid(), fluid.getAmount());
        }
    }

    @Override
    public ResourceLocation getRegistryName(BioExtractorJeiRecipe recipe) {
        return recipe.id();
    }

    @Override
    public void draw(BioExtractorJeiRecipe recipe, IRecipeSlotsView recipeSlotsView, GuiGraphics graphics, double mouseX, double mouseY) {
        RenderSystem.setShaderColor(1f, 1f, 1f, 1f);
        graphics.blitSprite(JDT_BACKGROUND, 0, 0, WIDTH, HEIGHT);
        long animMs = Util.getMillis();
        Font font = Minecraft.getInstance().font;

        MachineGuiStyle.drawPasture(graphics, PEN_X0, PEN_Y0, PEN_X1, PEN_Y1);
        Entity entity = resolveEntity(recipe.entityType());
        if (entity != null) {
            MachineGuiStyle.renderEntityInBox(graphics, PEN_X0 + 14, PEN_Y0 + 2, PEN_X1 - 2, PEN_Y1 - 5, entity,
                    (animMs * 0.045F) % 360.0F);
        }

        MachineGuiStyle.drawChevronsRight(graphics, CHEVRON_X, CHEVRON_X + 24, 29, (animMs % 2000L) / 2000.0F + 0.34F);

        int shown = Math.min(MAX_ITEMS, Math.max(ITEM_COLUMNS, recipe.outputItems().size()));
        int rows = (shown + ITEM_COLUMNS - 1) / ITEM_COLUMNS;
        for (int i = 0; i < rows * ITEM_COLUMNS; i++) {
            graphics.blitSprite(MachineGuiStyle.SLOT_SPRITE,
                    ITEM_X + (i % ITEM_COLUMNS) * 18, ITEM_Y + (i / ITEM_COLUMNS) * 18, 18, 18);
        }

        EntityType<?> type = BuiltInRegistries.ENTITY_TYPE.get(recipe.entityType());
        MachineGuiStyle.drawScaledTextLeft(graphics, font, type.getDescription().getString(), PEN_X0, 64, 0.75F, 0xFF404040);
        String damage = recipe.damage() > 0.0F
                ? Component.translatable("jei.jdte.bio_extractor.damage",
                        String.format(Locale.ROOT, "%.1f", recipe.damage())).getString()
                : Component.translatable("jei.jdte.bio_extractor.harmless").getString();
        MachineGuiStyle.drawScaledTextLeft(graphics, font, damage, PEN_X0, 72, 0.75F,
                recipe.damage() > 0.0F ? 0xFF9E2C20 : 0xFF2E7A2A);

        String cooldown = Component.translatable("jei.jdte.bio_extractor.cooldown",
                String.format(Locale.ROOT, "%.0f", recipe.cooldown() / 20.0F)).getString();
        MachineGuiStyle.drawScaledTextRight(graphics, font, cooldown, WIDTH - 6, 64, 0.75F, 0xFF545454);
        MachineGuiStyle.drawScaledTextRight(graphics, font,
                Component.translatable("jei.jdte.bio_extractor.energy", recipe.energy()).getString(),
                WIDTH - 6, 72, 0.75F, 0xFF7A7A7A);
    }

    private Entity resolveEntity(ResourceLocation id) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.level == null) return null;
        Entity cached = entities.get(id);
        if (cached != null && cached.level() == minecraft.level) return cached;
        Entity created = null;
        try {
            created = BuiltInRegistries.ENTITY_TYPE.get(id).create(minecraft.level);
        } catch (RuntimeException ignored) {
            // a modded entity that cannot be built client-side simply shows an empty pasture
        }
        if (created != null) entities.put(id, created);
        return created;
    }
}
