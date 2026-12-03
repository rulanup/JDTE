package com.jdte.client.screens;

import com.direwolf20.justdirethings.client.screens.basescreens.BaseMachineScreen;
import com.direwolf20.justdirethings.client.screens.standardbuttons.ToggleButtonFactory;
import com.direwolf20.justdirethings.client.screens.widgets.GrayscaleButton;
import com.direwolf20.justdirethings.client.screens.widgets.NumberButton;
import com.direwolf20.justdirethings.client.screens.widgets.ToggleButton;
import com.direwolf20.justdirethings.common.network.data.TickSpeedPayload;
import com.direwolf20.justdirethings.setup.Registration;
import com.direwolf20.justdirethings.util.MiscHelpers;
import com.direwolf20.justdirethings.util.MiscTools;
import com.jdte.client.screens.util.GreenhouseSlotCountRenderer;
import com.jdte.client.screens.util.MachineFluidBarRenderer;
import com.jdte.client.screens.util.MachineGuiStyle;
import com.jdte.common.blockentities.LootFabricatorBE;
import com.jdte.common.containers.LootFabricatorContainer;
import com.jdte.common.network.data.GreenhouseCollectPayload;
import com.jdte.common.upgrades.UpgradeSlot;
import com.jdte.setup.JDTEFluids;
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
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.List;

/**
 * Loot Fabricator GUI (v5 grid): four spawner cages over their egg slots, one loot belt that lights as the
 * cycle runs, and the fixed 16x4 store under it.
 */
public class LootFabricatorScreen extends BaseMachineScreen<LootFabricatorContainer> implements com.jdte.client.screens.util.GuiTankLayout {
    @Override
    public int[][] getGuiTankAreas() {
        return new int[][]{com.jdte.client.screens.util.GuiTankLayout.bar(LIFE_X, BAND_Y), com.jdte.client.screens.util.GuiTankLayout.bar(TIME_X, BAND_Y)};
    }

    private static final int BAND_Y = -90;
    private static final int LIFE_X = -36;
    private static final int TIME_X = -16;

    private static final int CAGE_Y = -90;
    private static final int CAGE_H = 50;

    /** Loot belt = JEI recipe click area. */
    public static final int CHEVRON_X = -56;
    public static final int CHEVRON_Y = -15;
    public static final int CHEVRON_W = 290;

    private static final int SIDE_BTN_X = 214;
    private static final int SPEED_X = 211;

    private final LootFabricatorContainer lootContainer;
    private GrayscaleButton collectButton;
    private boolean collectButtonActive;
    private final ItemStack[] cachedEggs = {ItemStack.EMPTY, ItemStack.EMPTY, ItemStack.EMPTY, ItemStack.EMPTY};
    private final Entity[] cachedEntities = new Entity[LootFabricatorBE.INPUT_SLOTS];

    public LootFabricatorScreen(LootFabricatorContainer container, Inventory inventory, Component title) {
        super(container, inventory, title);
        this.lootContainer = container;
    }

    @Override
    public void setTopSection() {
        extraWidth = 124;
        extraHeight = 69;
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
        collectButtonActive = lootContainer.countOccupiedOutputSlots() > 0;
        collectButton = new GrayscaleButton(
                getGuiLeft() + SIDE_BTN_X, getGuiTop() + BAND_Y + 36, 16, 16,
                MachineGuiStyle.PULL_ITEMS_ICON,
                Component.translatable("jdte.screen.greenhouse.collect_outputs"),
                collectButtonActive,
                button -> {
                    if (lootContainer.countOccupiedOutputSlots() > 0) {
                        PacketDistributor.sendToServer(new GreenhouseCollectPayload());
                    }
                });
        addRenderableWidget(collectButton);
    }

    @Override
    public void addTickSpeedButton() {
        addRenderableWidget(new NumberButton(
                getGuiLeft() + SPEED_X, getGuiTop() + BAND_Y + 20, 24, 12,
                tickSpeed, 1, LootFabricatorBE.MAX_TICK_SPEED,
                Component.translatable("justdirethings.screen.tickspeed"),
                button -> {
                    tickSpeed = ((NumberButton) button).getValue();
                    PacketDistributor.sendToServer(new TickSpeedPayload(tickSpeed));
                }));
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
    protected void containerTick() {
        super.containerTick();
        boolean hasOutputs = lootContainer.countOccupiedOutputSlots() > 0;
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
        if (lootContainer.isOutputSlot(slot) && stack.getCount() > 1) {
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

        int progress = lootContainer.getProgress();
        float frac = Math.clamp(progress / (float) Math.max(1, lootContainer.getProgressMax()), 0.0F, 1.0F);
        boolean active = progress > 0;

        int lifeAmt = lootContainer.getLifeFluidAmount();
        int timeAmt = lootContainer.getTimeFluidAmount();
        int cap = Math.max(1, lootContainer.getFluidCapacity());
        MachineFluidBarRenderer.renderBar(graphics, new FluidStack(JDTEFluids.LIFE_FLUID_SOURCE.get(), Math.max(1, lifeAmt)),
                lifeAmt, cap, left + LIFE_X, top + BAND_Y);
        MachineFluidBarRenderer.renderBar(graphics, new FluidStack(Registration.TIME_FLUID_SOURCE.get(), Math.max(1, timeAmt)),
                timeAmt, cap, left + TIME_X, top + BAND_Y);

        // four spawner cages, each over its egg slot
        for (int i = 0; i < LootFabricatorBE.INPUT_SLOTS; i++) {
            int wx = left + LootFabricatorContainer.DECK_START_X + i * LootFabricatorContainer.WINDOW_STRIDE;
            int wy = top + CAGE_Y;
            int ww = LootFabricatorContainer.WINDOW_WIDTH;
            Slot eggSlot = container.slots.get(i);
            ItemStack egg = eggSlot.getItem();
            boolean hasEgg = !egg.isEmpty();

            MachineGuiStyle.drawCageBack(graphics, wx, wy, ww, CAGE_H, hasEgg && lifeAmt > 0);
            if (hasEgg) {
                Entity entity = resolveMobEntity(i, egg);
                if (entity != null) {
                    MachineGuiStyle.renderEntityInBox(graphics, wx + 2, wy + 2, wx + ww - 2, wy + CAGE_H - 2, entity,
                            ((animMs * 0.05F) + i * 75.0F) % 360.0F);
                } else {
                    graphics.renderFakeItem(egg, wx + (ww - 16) / 2, wy + (CAGE_H - 16) / 2);
                }
            }
            MachineGuiStyle.drawCageFrame(graphics, wx, wy, ww, CAGE_H);

            // egg slot + ghost egg
            graphics.blitSprite(MachineGuiStyle.SLOT_SPRITE, left + eggSlot.x - 1, top + eggSlot.y - 1, 18, 18);
            if (!hasEgg) {
                MachineGuiStyle.drawGhostItem(graphics, new ItemStack(Items.ZOMBIE_SPAWN_EGG),
                        left + eggSlot.x, top + eggSlot.y, 0.28F);
            }
        }

        // loot belt
        MachineGuiStyle.drawChevrons(graphics, left + CHEVRON_X, top + CHEVRON_Y, CHEVRON_W, frac);

        // fixed 16x4 store
        int activeSlots = lootContainer.getActiveOutputSlots();
        MachineGuiStyle.drawStore(graphics, font, left + LootFabricatorContainer.OUTPUT_START_X,
                top + LootFabricatorContainer.OUTPUT_START_Y, LootFabricatorContainer.OUTPUT_COLUMNS,
                LootFabricatorContainer.OUTPUT_ROWS, activeSlots, 16);
        int used = lootContainer.countOccupiedOutputSlots();
        MachineGuiStyle.drawScaledTextCentered(graphics, font, used + "/" + activeSlots,
                left + SIDE_BTN_X + 8, top + BAND_Y + 56, 0.5F, 0x606060);
    }

    private Entity resolveMobEntity(int slot, ItemStack eggStack) {
        if (minecraft == null || minecraft.level == null) return null;
        if (!ItemStack.isSameItemSameComponents(eggStack, cachedEggs[slot])) {
            cachedEggs[slot] = eggStack.copy();
            cachedEntities[slot] = null;
            if (eggStack.getItem() instanceof SpawnEggItem egg) {
                try {
                    cachedEntities[slot] = egg.getType(eggStack).create(minecraft.level);
                } catch (RuntimeException ignored) {
                    cachedEntities[slot] = null;
                }
            }
        }
        return cachedEntities[slot];
    }

    @Override
    protected void renderTooltip(GuiGraphics graphics, int mouseX, int mouseY) {
        super.renderTooltip(graphics, mouseX, mouseY);
        int left = getGuiLeft();
        int top = getGuiTop();
        if (MiscTools.inBounds(left + LIFE_X, top + BAND_Y, 18, 72, mouseX, mouseY)) {
            graphics.renderTooltip(font, Component.translatable("jdte.screen.loot_fabricator.life_fluid",
                    lootContainer.getLifeFluidAmount(), lootContainer.getFluidCapacity()), mouseX, mouseY);
            return;
        }
        if (MiscTools.inBounds(left + TIME_X, top + BAND_Y, 18, 72, mouseX, mouseY)) {
            graphics.renderTooltip(font, Component.translatable("jdte.screen.loot_fabricator.time_fluid",
                    lootContainer.getTimeFluidAmount(), lootContainer.getFluidCapacity()), mouseX, mouseY);
            return;
        }
        int gx = left + LootFabricatorContainer.OUTPUT_START_X;
        int gy = top + LootFabricatorContainer.OUTPUT_START_Y;
        if (MachineGuiStyle.isLockedStoreSlot(gx, gy, LootFabricatorContainer.OUTPUT_COLUMNS,
                LootFabricatorContainer.OUTPUT_ROWS, lootContainer.getActiveOutputSlots(), mouseX, mouseY)) {
            graphics.renderComponentTooltip(font, List.of(
                    Component.translatable("jdte.screen.greenhouse.locked_row.title").withStyle(ChatFormatting.YELLOW),
                    Component.translatable("jdte.screen.greenhouse.locked_row.desc").withStyle(ChatFormatting.GRAY)
            ), mouseX, mouseY);
        }
    }
}
