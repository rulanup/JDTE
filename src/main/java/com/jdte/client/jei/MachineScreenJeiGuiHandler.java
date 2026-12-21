package com.jdte.client.jei;

import com.direwolf20.justdirethings.client.screens.basescreens.BaseMachineScreen;
import com.jdte.JDTE;
import com.jdte.client.MachineScreenAreaProvider;
import com.jdte.client.jei.bioextractor.BioExtractorRecipeCategory;
import com.jdte.client.screens.AdvancedPotionBrewerScreen;
import com.jdte.client.screens.BioExtractorScreen;
import com.jdte.client.screens.GelGeneratorScreen;
import com.jdte.client.screens.GreenhouseScreenBase;
import com.jdte.client.screens.InfusionMachineScreen;
import com.jdte.client.screens.LootFabricatorScreen;
import com.jdte.client.screens.MineralExtractorScreen;
import com.jdte.client.jei.gelgenerator.GelGeneratorRecipeCategory;
import com.jdte.client.jei.greenhouse.GreenhouseRecipeCategory;
import com.jdte.common.content.JDTEContentControl;
import com.jdte.client.jei.infusion.InfusionRecipeCategory;
import com.jdte.client.jei.lootfabricator.LootFabricatorRecipeCategory;
import com.jdte.client.jei.mineralextractor.MineralExtractorRecipeCategory;
import com.jdte.client.jei.potionbrewer.PotionBrewerRecipeCategory;
import com.jdte.common.utils.GuiUpgradeLayoutConfig;
import mezz.jei.api.gui.handlers.IGuiClickableArea;
import mezz.jei.api.gui.handlers.IGuiContainerHandler;
import net.minecraft.client.renderer.Rect2i;
import net.minecraft.resources.ResourceLocation;

import java.util.Collection;
import java.util.Collections;
import java.util.List;

public final class MachineScreenJeiGuiHandler implements IGuiContainerHandler<BaseMachineScreen<?>> {
    private static final int PROGRESS_WIDTH = 24;
    private static final int PROGRESS_HEIGHT = 16;

    @Override
    public List<Rect2i> getGuiExtraAreas(BaseMachineScreen<?> screen) {
        if (screen instanceof MachineScreenAreaProvider provider) {
            return provider.jdte$getMachineScreenAreas();
        }
        return Collections.emptyList();
    }

    @Override
    public Collection<IGuiClickableArea> getGuiClickableAreas(BaseMachineScreen<?> screen, double guiMouseX, double guiMouseY) {
        if (screen instanceof BioExtractorScreen<?> extractor) {
            return List.of(IGuiClickableArea.createBasic(
                    BioExtractorScreen.PASTURE_X0, BioExtractorScreen.STAGE_Y,
                    extractor.previewWidth(), BioExtractorScreen.STAGE_H, BioExtractorRecipeCategory.RECIPE_TYPE));
        }
        if (screen instanceof InfusionMachineScreen<?>) {
            return List.of(IGuiClickableArea.createBasic(
                    InfusionMachineScreen.TUBE_X, InfusionMachineScreen.TUBE_Y,
                    InfusionMachineScreen.TUBE_W, InfusionMachineScreen.TUBE_H,
                    InfusionRecipeCategory.RECIPE_TYPE));
        }
        if (screen instanceof GelGeneratorScreen<?>) {
            GuiUpgradeLayoutConfig config = GuiUpgradeLayoutConfig.getInstance();
            return List.of(IGuiClickableArea.createBasic(
                    config.getGelGenProgressArrowX(), config.getGelGenProgressArrowY(),
                    PROGRESS_WIDTH, PROGRESS_HEIGHT,
                    GelGeneratorRecipeCategory.RECIPE_TYPE));
        }
        if (screen instanceof AdvancedPotionBrewerScreen) {
            GuiUpgradeLayoutConfig config = GuiUpgradeLayoutConfig.getInstance();
            return List.of(IGuiClickableArea.createBasic(
                    config.getPotionBrewerArrowX(), config.getPotionBrewerArrowBottomY() - 28,
                    9, 28,
                    PotionBrewerRecipeCategory.RECIPE_TYPE));
        }
        if (screen instanceof LootFabricatorScreen) {
            JDTEContentControl control = JDTEContentControl.current();
            if (!control.isDynamicRecipeGenerationEnabled(
                    JDTEContentControl.DynamicRecipeFamily.LOOT_FABRICATOR)
                    || !control.isBlockEnabled(JDTE.id("loot_fabricator"))) {
                return Collections.emptyList();
            }
            return List.of(IGuiClickableArea.createBasic(
                    LootFabricatorScreen.CHEVRON_X, LootFabricatorScreen.CHEVRON_Y,
                    LootFabricatorScreen.CHEVRON_W, 7,
                    LootFabricatorRecipeCategory.RECIPE_TYPE));
        }
        if (screen instanceof MineralExtractorScreen) {
            JDTEContentControl control = JDTEContentControl.current();
            if (!control.isBlockEnabled(JDTE.id("mineral_extractor"))
                    && !control.isBlockEnabled(JDTE.id("large_mineral_extractor"))) {
                return Collections.emptyList();
            }
            return List.of(IGuiClickableArea.createBasic(
                    MineralExtractorScreen.CHEVRON_X, MineralExtractorScreen.CHEVRON_Y,
                    MineralExtractorScreen.CHEVRON_W, MineralExtractorScreen.CHEVRON_H,
                    MineralExtractorRecipeCategory.RECIPE_TYPE));
        }
        if (screen instanceof GreenhouseScreenBase<?> greenhouseScreen) {
            JDTEContentControl control = JDTEContentControl.current();
            ResourceLocation id = greenhouseScreen.getMenu().isLargeGreenhouse()
                    ? JDTE.id("large_greenhouse") : JDTE.id("greenhouse");
            if (!control.isBlockEnabled(id)) {
                return Collections.emptyList();
            }
            GuiUpgradeLayoutConfig config = GuiUpgradeLayoutConfig.getInstance();
            return List.of(IGuiClickableArea.createBasic(
                    config.getGreenhouseV3DeckStartX(), config.getGreenhouseV3ChevronY(),
                    config.getGreenhouseV3ChevronWidth(), 7,
                    GreenhouseRecipeCategory.RECIPE_TYPE));
        }
        return Collections.emptyList();
    }
}
