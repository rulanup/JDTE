package com.jdte.client.screens;

import com.direwolf20.justdirethings.client.screens.basescreens.BaseMachineScreen;
import com.direwolf20.justdirethings.client.screens.standardbuttons.ToggleButtonFactory;
import com.direwolf20.justdirethings.client.screens.widgets.GrayscaleButton;
import com.direwolf20.justdirethings.client.screens.widgets.NumberButton;
import com.direwolf20.justdirethings.client.screens.widgets.ToggleButton;
import com.direwolf20.justdirethings.util.MiscHelpers;
import com.direwolf20.justdirethings.util.MiscTools;
import com.jdte.client.screens.util.GreenhouseSlotCountRenderer;
import com.jdte.client.screens.util.MachineFluidBarRenderer;
import com.jdte.client.screens.util.MachineGuiStyle;
import com.jdte.common.blockentities.BioFactoryBE;
import com.jdte.common.containers.BioFactoryContainer;
import com.jdte.common.integrations.ProductiveBeesBioFactoryIntegration;
import com.jdte.common.network.data.GreenhouseCollectPayload;
import com.jdte.common.network.data.TimeAcceleratorPayload;
import com.jdte.common.upgrades.UpgradeSlot;
import net.minecraft.ChatFormatting;
import net.minecraft.Util;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.SpawnEggItem;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.List;
import java.util.Locale;

/**
 * Bio Factory GUI (v5 grid): feed tank block on the left, specimen + feed column, the pen with the live animal,
 * product tank and the right-hand button column; breeding hearts under the pen show the cycle, the fixed
 * 16x2 store sits below the bar band with locked tiers ghosted.
 */
public class BioFactoryScreen extends BaseMachineScreen<BioFactoryContainer> {
    private static final int BAND_Y = -44;
    private static final int LIFE_X = -36;
    private static final int TIME_X = -16;
    private static final int CULTURE_X = 4;
    private static final int PRODUCT_X = 192;

    private static final int PEN_X0 = 48;
    private static final int PEN_Y0 = -44;
    private static final int PEN_X1 = 188;
    private static final int PEN_Y1 = 14;

    /** Breeding hearts row = JEI recipe click area. */
    public static final int CHEVRON_X = 78;
    public static final int CHEVRON_Y = 18;
    public static final int CHEVRON_W = 80;

    private static final int SIDE_BTN_X = 214;
    private static final int SPEED_X = 213;

    private static final Component SPECIMEN = Component.translatable("jdte.slot.bio_factory_specimen");
    private static final Component FOOD = Component.translatable("jdte.slot.bio_factory_food");
    private static final Component OUTPUT = Component.translatable("jdte.slot.bio_factory_output");

    private final BioFactoryContainer factoryContainer;
    private NumberButton multiplierButton;
    private GrayscaleButton collectButton;
    private boolean collectButtonActive;
    private ItemStack cachedSpecimen = ItemStack.EMPTY;
    private Entity cachedEntity;

    public BioFactoryScreen(BioFactoryContainer container, Inventory inventory, Component title) {
        super(container, inventory, title);
        factoryContainer = container;
    }

    @Override
    public void setTopSection() {
        extraWidth = 124;
        extraHeight = 23;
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
    public void init() {
        super.init();
        collectButtonActive = factoryContainer.countOccupiedOutputSlots() > 0;
        collectButton = new GrayscaleButton(
                getGuiLeft() + SIDE_BTN_X, getGuiTop() + BAND_Y + 36, 16, 16,
                MachineGuiStyle.PULL_ITEMS_ICON,
                Component.translatable("jdte.screen.greenhouse.collect_outputs"),
                collectButtonActive,
                button -> {
                    if (factoryContainer.countOccupiedOutputSlots() > 0) {
                        PacketDistributor.sendToServer(new GreenhouseCollectPayload());
                    }
                });
        addRenderableWidget(collectButton);
    }

    @Override
    public void addRedstoneButtons() {
        addRenderableWidget(ToggleButtonFactory.REDSTONEBUTTON(
                getGuiLeft() + SIDE_BTN_X, getGuiTop() + BAND_Y, redstoneMode.ordinal(), button -> {
                    redstoneMode = MiscHelpers.RedstoneMode.values()[((ToggleButton) button).getTexturePosition()];
                    saveSettings();
                }));
    }

    @Override
    public void addTickSpeedButton() {
        multiplierButton = new NumberButton(
                getGuiLeft() + SPEED_X, getGuiTop() + BAND_Y + 20, 22, 12,
                factoryContainer.getMultiplier(), 1, factoryContainer.getMaxMultiplier(),
                Component.translatable("jdte.screen.bio_factory.multiplier"), button ->
                PacketDistributor.sendToServer(new TimeAcceleratorPayload(((NumberButton) button).getValue())));
        addRenderableWidget(multiplierButton);
    }

    @Override
    protected void containerTick() {
        super.containerTick();
        if (multiplierButton != null) {
            multiplierButton.max = factoryContainer.getMaxMultiplier();
            multiplierButton.setValue(Math.min(factoryContainer.getMultiplier(), multiplierButton.max));
        }
        boolean hasOutputs = factoryContainer.countOccupiedOutputSlots() > 0;
        if (collectButton != null && hasOutputs != collectButtonActive) {
            collectButtonActive = hasOutputs;
            collectButton.toggleActive();
        }
    }

    @Override
    protected void drawMachineSlot(GuiGraphics graphics, Slot slot) {
        if (slot instanceof UpgradeSlot) {
            super.drawMachineSlot(graphics, slot);
        }
    }

    @Override
    protected void renderSlotContents(GuiGraphics graphics, ItemStack stack, Slot slot, String countLabel) {
        if (factoryContainer.isOutputSlot(slot) && stack.getCount() > 1) {
            GreenhouseSlotCountRenderer.render(graphics, font, stack, slot, imageWidth, countLabel);
            return;
        }
        super.renderSlotContents(graphics, stack, slot, countLabel);
    }

    @Override
    protected void renderBg(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        super.renderBg(graphics, partialTick, mouseX, mouseY);
        int left = getGuiLeft();
        int top = getGuiTop();
        long animMs = Util.getMillis();

        BioFactoryBE factory = factoryContainer.getFactory();
        int capacity = Math.max(1, factoryContainer.getFluidCapacity());
        int progress = factoryContainer.getProgress();
        boolean rapid = factoryContainer.isRapidCycling();
        float frac = rapid ? 1.0F
                : Math.clamp(progress / (float) Math.max(1, factoryContainer.getProcessTicks()), 0.0F, 1.0F);
        boolean active = rapid || progress > 0;

        MachineFluidBarRenderer.renderBar(graphics, factory.getLifeFluidTank().getFluid(),
                factoryContainer.getLifeFluid(), capacity, left + LIFE_X, top + BAND_Y);
        MachineFluidBarRenderer.renderBar(graphics, factory.getTimeFluidTank().getFluid(),
                factoryContainer.getTimeFluid(), capacity, left + TIME_X, top + BAND_Y);
        MachineFluidBarRenderer.renderBar(graphics, factory.getProcessFluidTank().getFluid(),
                factoryContainer.getProcessFluid(), capacity, left + CULTURE_X, top + BAND_Y);
        MachineFluidBarRenderer.renderBar(graphics, factory.getProductFluidTank().getFluid(),
                factoryContainer.getProductFluid(), capacity, left + PRODUCT_X, top + BAND_Y);

        // specimen + feed column
        for (int i = 0; i < 1 + BioFactoryBE.INPUT_SLOTS; i++) {
            Slot s = container.slots.get(i);
            graphics.blitSprite(MachineGuiStyle.SLOT_SPRITE, left + s.x - 1, top + s.y - 1, 18, 18);
        }
        ItemStack specimen = container.slots.getFirst().getItem();
        if (specimen.isEmpty()) {
            Slot s = container.slots.getFirst();
            MachineGuiStyle.drawGhostItem(graphics, new ItemStack(Items.BEE_SPAWN_EGG), left + s.x, top + s.y, 0.28F);
        }
        for (int i = 1; i <= BioFactoryBE.INPUT_SLOTS; i++) {
            Slot s = container.slots.get(i);
            if (!s.hasItem()) {
                MachineGuiStyle.drawGhostItem(graphics, new ItemStack(Items.WHEAT), left + s.x, top + s.y, 0.22F);
            }
        }

        // pen with the live animal
        int px0 = left + PEN_X0;
        int py0 = top + PEN_Y0;
        int px1 = left + PEN_X1;
        int py1 = top + PEN_Y1;
        MachineGuiStyle.drawRecess(graphics, px0, py0, px1, py1);
        graphics.fill(px0 + 1, py0 + 1, px1 - 1, py1 - 1, 0xFF9EA4A8);
        var planks = MachineGuiStyle.blockSprite("oak_planks");
        var grass = MachineGuiStyle.blockSprite("grass_block_top");
        for (int ry : new int[]{py1 - 26, py1 - 17}) {
            MachineGuiStyle.fillSprite(graphics, planks, px0 + 1, ry, px1 - 1, ry + 3, px0, ry, 0xFFFFFF);
        }
        for (int fx = px0 + 6; fx < px1 - 6; fx += 18) {
            MachineGuiStyle.fillSprite(graphics, planks, fx, py1 - 30, fx + 4, py1 - 8, fx, py1 - 30, 0xFFFFFF);
        }
        MachineGuiStyle.fillSprite(graphics, grass, px0 + 1, py1 - 9, px1 - 1, py1 - 4, px0, py1 - 9, 0x7CBD6B);
        MachineGuiStyle.fillSprite(graphics, MachineGuiStyle.blockSprite("dirt"),
                px0 + 1, py1 - 4, px1 - 1, py1 - 1, px0, py1 - 4, 0xFFFFFF);
        MachineGuiStyle.fillSprite(graphics, MachineGuiStyle.blockSprite("hay_block_side"),
                px0 + 10, py1 - 24, px0 + 26, py1 - 8, px0 + 10, py1 - 24, 0xFFFFFF);

        if (!specimen.isEmpty()) {
            Entity entity = resolveDisplayEntity(specimen);
            if (entity != null) {
                MachineGuiStyle.renderEntityInBox(graphics, px0 + 26, py0 + 2, px1 - 6, py1 - 6, entity,
                        (animMs * 0.045F) % 360.0F);
            } else {
                graphics.renderFakeItem(specimen, (px0 + px1) / 2 - 8, (py0 + py1) / 2 - 8);
            }
        }

        // cycle hearts + productivity, one readout row under the pen
        MachineGuiStyle.drawHearts(graphics, left + CHEVRON_X, top + CHEVRON_Y, 10, frac);
        MachineGuiStyle.drawScaledTextLeft(graphics, font, active ? (int) (frac * 100) + "%" : "--",
                px0 + 1, py1 + 6, 0.75F, MachineGuiStyle.COL_TEXT);
        String multStr = String.format(Locale.ROOT, "x%.1f", factoryContainer.getProductivityMultiplier());
        MachineGuiStyle.drawScaledTextRight(graphics, font, multStr, px1 - 1, py1 + 6, 0.75F, MachineGuiStyle.COL_TEXT);

        // fixed 16x2 store, unlocked in blocks of 8
        int activeSlots = factoryContainer.getActiveOutputSlots();
        MachineGuiStyle.drawStore(graphics, font, left + BioFactoryContainer.OUTPUT_START_X,
                top + BioFactoryContainer.OUTPUT_START_Y, BioFactoryContainer.OUTPUT_COLUMNS,
                BioFactoryContainer.OUTPUT_ROWS, activeSlots, 8);
        int used = factoryContainer.countOccupiedOutputSlots();
        MachineGuiStyle.drawScaledTextCentered(graphics, font, used + "/" + activeSlots,
                left + SIDE_BTN_X + 8, top + BAND_Y + 56, 0.5F, 0x606060);
    }

    private Entity resolveDisplayEntity(ItemStack specimen) {
        if (minecraft == null || minecraft.level == null) return null;
        if (!ItemStack.isSameItemSameComponents(specimen, cachedSpecimen)) {
            cachedSpecimen = specimen.copy();
            cachedEntity = null;
            try {
                if (ModList.get().isLoaded("productivebees") && specimen.getItem() instanceof SpawnEggItem) {
                    cachedEntity = ProductiveBeesBioFactoryIntegration.createBee(specimen, minecraft.level);
                }
                if (cachedEntity == null && specimen.getItem() instanceof SpawnEggItem egg) {
                    cachedEntity = egg.getType(specimen).create(minecraft.level);
                }
                if (cachedEntity == null && ModList.get().isLoaded("productivebees")) {
                    cachedEntity = ProductiveBeesBioFactoryIntegration.createBee(specimen, minecraft.level);
                }
            } catch (RuntimeException ignored) {
                cachedEntity = null;
            }
        }
        return cachedEntity;
    }

    @Override
    protected void renderTooltip(GuiGraphics graphics, int mouseX, int mouseY) {
        super.renderTooltip(graphics, mouseX, mouseY);
        if (hoveredSlot != null && !hoveredSlot.hasItem()) {
            if (factoryContainer.isSpecimenSlot(hoveredSlot)) {
                graphics.renderTooltip(font, SPECIMEN, mouseX, mouseY);
                return;
            } else if (factoryContainer.isFoodSlot(hoveredSlot)) {
                graphics.renderTooltip(font, FOOD, mouseX, mouseY);
                return;
            } else if (factoryContainer.isOutputSlot(hoveredSlot)) {
                graphics.renderTooltip(font, OUTPUT, mouseX, mouseY);
                return;
            }
        }

        int left = getGuiLeft();
        int top = getGuiTop();
        int[] fluidXs = {LIFE_X, TIME_X, CULTURE_X, PRODUCT_X};
        String[] keys = {"life_fluid", "time_fluid", "process_fluid", "product_fluid"};
        int[] amounts = {factoryContainer.getLifeFluid(), factoryContainer.getTimeFluid(),
                factoryContainer.getProcessFluid(), factoryContainer.getProductFluid()};
        for (int i = 0; i < fluidXs.length; i++) {
            if (MiscTools.inBounds(left + fluidXs[i], top + BAND_Y, 18, 72, mouseX, mouseY)) {
                graphics.renderTooltip(font, Component.translatable("jdte.screen.bio_factory." + keys[i],
                        amounts[i], factoryContainer.getFluidCapacity()), mouseX, mouseY);
                return;
            }
        }

        int gx = left + BioFactoryContainer.OUTPUT_START_X;
        int gy = top + BioFactoryContainer.OUTPUT_START_Y;
        if (MachineGuiStyle.isLockedStoreSlot(gx, gy, BioFactoryContainer.OUTPUT_COLUMNS,
                BioFactoryContainer.OUTPUT_ROWS, factoryContainer.getActiveOutputSlots(), mouseX, mouseY)) {
            graphics.renderComponentTooltip(font, List.of(
                    Component.translatable("jdte.screen.bio_factory.locked_tier.title").withStyle(ChatFormatting.YELLOW),
                    Component.translatable("jdte.screen.greenhouse.locked_row.desc").withStyle(ChatFormatting.GRAY)
            ), mouseX, mouseY);
        }
    }
}
