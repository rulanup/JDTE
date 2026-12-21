package com.jdte.client.jei.lootfabricator;

import com.direwolf20.justdirethings.setup.Registration;
import com.jdte.JDTE;
import com.jdte.client.jei.JeiIdHelper;
import com.jdte.client.jei.OutputScrollGrid;
import com.jdte.client.screens.util.MachineGuiStyle;
import com.jdte.common.blockentities.LootFabricatorBE;
import com.jdte.setup.JDTEBlocks;
import com.jdte.setup.JDTEFluids;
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
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.SpawnEggItem;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.fluids.FluidStack;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Loot Fabricator recipe page, laid out like the machine screen: the spawner cage with the mob above its egg
 * slot, the life and time fluid tanks, and the loot the mob can drop in a scrollable store.
 */
public class LootFabricatorRecipeCategory implements IRecipeCategory<LootFabricatorJeiRecipe> {
    public static final ResourceLocation UID = JeiIdHelper.displayId("loot_fabricator");
    public static final RecipeType<LootFabricatorJeiRecipe> RECIPE_TYPE = new RecipeType<>(UID, LootFabricatorJeiRecipe.class);
    private static final ResourceLocation JDT_BACKGROUND = ResourceLocation.fromNamespaceAndPath("justdirethings", "background");
    private static final ResourceLocation FLUID_BAR = ResourceLocation.fromNamespaceAndPath(JDTE.MODID, "textures/gui/fluid_bar.png");

    private static final int WIDTH = 202;
    private static final int HEIGHT = 102;
    private static final int BAND_Y = 16;
    private static final int CAGE_X = 6;
    private static final int CAGE_W = 40;
    private static final int CAGE_H = 52;
    private static final int EGG_X = CAGE_X + (CAGE_W - 18) / 2;
    private static final int EGG_Y = BAND_Y + 54;
    private static final int FLUID_LIFE_X = 50;
    private static final int FLUID_TIME_X = 70;
    private static final int CHEVRON_X = 91;
    private static final int OUTPUT_X = 110;

    private final IDrawable icon;
    private final IDrawable fluidBackground;
    private final IDrawable fluidOverlay;
    private final OutputScrollGrid outputs;
    private final Map<Item, Entity> mobs = new HashMap<>();
    private Level mobLevel;

    public LootFabricatorRecipeCategory(IGuiHelper guiHelper) {
        icon = guiHelper.createDrawableItemStack(new ItemStack(JDTEBlocks.LOOT_FABRICATOR.get()));
        fluidBackground = guiHelper.drawableBuilder(FLUID_BAR, 0, 0, 18, 72).setTextureSize(36, 72).build();
        fluidOverlay = guiHelper.drawableBuilder(FLUID_BAR, 18, 0, 18, 72).setTextureSize(36, 72).build();
        outputs = new OutputScrollGrid(OUTPUT_X, BAND_Y, 4, 4);
    }

    @Override public RecipeType<LootFabricatorJeiRecipe> getRecipeType() { return RECIPE_TYPE; }
    @Override public Component getTitle() { return Component.translatable("block.jdte.loot_fabricator"); }
    @Override public IDrawable getIcon() { return icon; }
    @Override public int getWidth() { return WIDTH; }
    @Override public int getHeight() { return HEIGHT; }
    @Override public ResourceLocation getRegistryName(LootFabricatorJeiRecipe recipe) { return recipe.id(); }

    @Override
    public void createRecipeExtras(IRecipeExtrasBuilder builder, LootFabricatorJeiRecipe recipe, IFocusGroup focuses) {
        outputs.addWidget(builder);
    }

    @Override
    public void setRecipe(IRecipeLayoutBuilder builder, LootFabricatorJeiRecipe recipe, IFocusGroup focuses) {
        int lifeFluidCost = LootFabricatorBE.getLifeFluidCost(recipe.spawnEgg());
        int baseTimeFluidCostUnits = LootFabricatorBE.getBaseTimeFluidCostUnits(recipe.spawnEgg());
        int maxTimeFluidCostUnits = LootFabricatorBE.getMaxTimeFluidCostUnits(recipe.spawnEgg());
        int maxTimeFluidDisplayAmount = LootFabricatorBE.getTimeFluidDisplayAmount(maxTimeFluidCostUnits);
        builder.addSlot(RecipeIngredientRole.CATALYST, EGG_X + 1, EGG_Y + 1)
                .setStandardSlotBackground()
                .addItemStack(recipe.spawnEgg())
                .addRichTooltipCallback((view, tooltip) -> tooltip.add(
                        Component.translatable("jei.jdte.not_consumed").withStyle(ChatFormatting.GRAY)));
        builder.addSlot(RecipeIngredientRole.INPUT, FLUID_LIFE_X + 1, BAND_Y + 1)
                .setBackground(fluidBackground, -1, -1).setOverlay(fluidOverlay, -1, -1)
                .setFluidRenderer(lifeFluidCost, false, 16, 70)
                .addFluidStack(JDTEFluids.LIFE_FLUID_SOURCE.get(), lifeFluidCost);
        builder.addSlot(RecipeIngredientRole.INPUT, FLUID_TIME_X + 1, BAND_Y + 1)
                .setBackground(fluidBackground, -1, -1).setOverlay(fluidOverlay, -1, -1)
                .setFluidRenderer(maxTimeFluidDisplayAmount, false, 16, 70)
                .addFluidStack(Registration.TIME_FLUID_SOURCE.get(), maxTimeFluidDisplayAmount)
                .addRichTooltipCallback((view, tooltip) -> {
                    tooltip.clear();
                    tooltip.add(new FluidStack(Registration.TIME_FLUID_SOURCE.get(), 1).getHoverName());
                    tooltip.add(Component.translatable("jei.jdte.loot_fabricator.time_fluid_range",
                            LootFabricatorBE.formatTimeFluidCost(baseTimeFluidCostUnits),
                            LootFabricatorBE.formatTimeFluidCost(maxTimeFluidCostUnits)).withStyle(ChatFormatting.GRAY));
                });
        outputs.addOutputs(builder, stacks(recipe),
                (index, tooltip) -> addDropTooltip(tooltip, recipe.possibleDrops().get(index)));
    }

    @Override
    public void draw(LootFabricatorJeiRecipe recipe, IRecipeSlotsView slots, GuiGraphics graphics, double mouseX, double mouseY) {
        Font font = Minecraft.getInstance().font;
        graphics.blitSprite(JDT_BACKGROUND, 0, 0, WIDTH, HEIGHT);

        Entity mob = resolveMob(recipe.spawnEgg());
        Component name = mob != null ? mob.getType().getDescription() : recipe.spawnEgg().getHoverName();
        var titleLines = font.split(name, WIDTH - 12);
        if (!titleLines.isEmpty()) {
            graphics.drawString(font, titleLines.getFirst(), 6, 5, 0xFF30271D, false);
        }

        // spawner cage with the mob the egg stands for, over the egg slot
        MachineGuiStyle.drawCageBack(graphics, CAGE_X, BAND_Y, CAGE_W, CAGE_H, true);
        if (mob != null) {
            float yaw = (System.currentTimeMillis() % 7200L) / 20.0F;
            MachineGuiStyle.renderEntityInBox(graphics, CAGE_X + 2, BAND_Y + 2, CAGE_X + CAGE_W - 2,
                    BAND_Y + CAGE_H - 2, mob, yaw);
        } else {
            graphics.renderFakeItem(recipe.spawnEgg(), CAGE_X + (CAGE_W - 16) / 2, BAND_Y + (CAGE_H - 16) / 2);
        }
        MachineGuiStyle.drawCageFrame(graphics, CAGE_X, BAND_Y, CAGE_W, CAGE_H);

        float frac = ((System.currentTimeMillis() % 1500L) + 500L) / 1500.0F;
        MachineGuiStyle.drawChevronsRight(graphics, CHEVRON_X, CHEVRON_X + 16, BAND_Y + 32, frac);

        outputs.draw(graphics, recipe.id(), stacks(recipe), mouseX, mouseY);

        MachineGuiStyle.drawScaledTextLeft(graphics, font,
                Component.translatable("jei.jdte.loot_fabricator.energy", LootFabricatorBE.ENERGY_COST).getString(),
                FLUID_LIFE_X, HEIGHT - 10, 0.75F, 0xFF545454);
    }

    @Override
    public void getTooltip(ITooltipBuilder tooltip, LootFabricatorJeiRecipe recipe, IRecipeSlotsView slots,
                           double mouseX, double mouseY) {
        outputs.getTooltip(tooltip, recipe.id(), stacks(recipe), mouseX, mouseY,
                (index, builder) -> addDropTooltip(builder, recipe.possibleDrops().get(index)));
    }

    // EMI's JEI bridge still dispatches clicks through this entry point.
    @SuppressWarnings("removal")
    @Override
    public boolean handleInput(LootFabricatorJeiRecipe recipe, double mouseX, double mouseY, InputConstants.Key input) {
        return outputs.handleInput(recipe.id(), stacks(recipe), mouseX, mouseY, input);
    }

    private static List<ItemStack> stacks(LootFabricatorJeiRecipe recipe) {
        return recipe.possibleDrops().stream().map(LootFabricatorJeiRecipe.DisplayDrop::stack).toList();
    }

    private Entity resolveMob(ItemStack eggStack) {
        Level level = Minecraft.getInstance().level;
        if (level == null || !(eggStack.getItem() instanceof SpawnEggItem egg)) return null;
        if (level != mobLevel) {
            mobs.clear();
            mobLevel = level;
        }
        return mobs.computeIfAbsent(eggStack.getItem(), item -> {
            try {
                return egg.getType(eggStack).create(level);
            } catch (RuntimeException ignored) {
                return null;
            }
        });
    }

    private static void addDropTooltip(ITooltipBuilder tooltip, LootFabricatorJeiRecipe.DisplayDrop drop) {
        if (drop.minCount() != drop.maxCount()) {
            tooltip.add(Component.translatable("jei.jdte.loot_fabricator.count_range", drop.minCount(), drop.maxCount())
                    .withStyle(ChatFormatting.GRAY));
        } else if (drop.maxCount() > 1) {
            tooltip.add(Component.translatable("jei.jdte.loot_fabricator.count", drop.maxCount())
                    .withStyle(ChatFormatting.GRAY));
        }
        if (!drop.chanceLabel().isEmpty()) {
            var chance = drop.chanceLabel().equals("conditional")
                    ? Component.translatable("jei.jdte.loot_fabricator.conditional_chance")
                    : Component.translatable("jei.jdte.loot_fabricator.chance", drop.chanceLabel());
            tooltip.add(chance.withStyle(ChatFormatting.GRAY));
        }
    }
}
