package com.jdte.client.screens;

import com.direwolf20.justdirethings.client.screens.basescreens.BaseMachineScreen;
import com.direwolf20.justdirethings.client.screens.standardbuttons.ToggleButtonFactory;
import com.direwolf20.justdirethings.client.screens.widgets.GrayscaleButton;
import com.direwolf20.justdirethings.client.screens.widgets.NumberButton;
import com.direwolf20.justdirethings.client.screens.widgets.ToggleButton;
import com.direwolf20.justdirethings.common.containers.basecontainers.BaseMachineContainer;
import com.direwolf20.justdirethings.util.MiscHelpers;
import com.direwolf20.justdirethings.util.MiscTools;
import com.jdte.JDTE;
import com.jdte.client.screens.util.GreenhouseSlotCountRenderer;
import com.jdte.client.screens.util.MachineGuiStyle;
import com.jdte.common.containers.GreenhouseMenu;
import com.jdte.common.greenhouse.GreenhouseSlotStatus;
import com.jdte.common.network.data.GreenhouseCollectPayload;
import com.jdte.common.network.data.TimeAcceleratorPayload;
import com.jdte.common.upgrades.UpgradeSlot;
import com.jdte.common.utils.GuiUpgradeLayoutConfig;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.ChatFormatting;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.texture.MissingTextureAtlasSprite;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.neoforged.neoforge.client.extensions.common.IClientFluidTypeExtensions;
import net.neoforged.neoforge.client.model.data.ModelData;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.ArrayList;
import java.util.List;

/**
 * Shared v3 screen for both Greenhouse (4 wide planters) and Large Greenhouse (12 grouped planters).
 * Uses the plain JDT gray panel with vanilla brewing-stand-style engraved pipes, planter windows,
 * per-slot gauges, golden harvest chevrons, and a fixed 16x4 (64-slot) harvest grid.
 */
public abstract class GreenhouseScreenBase<T extends BaseMachineContainer & GreenhouseMenu> extends BaseMachineScreen<T> {
    private static final ResourceLocation WIDGETS = JDTE.id("textures/gui/greenhouse_widgets.png");
    private static final int WIDGETS_W = 128;
    private static final int WIDGETS_H = 32;
    private static final ResourceLocation SLOT_SPRITE = ResourceLocation.withDefaultNamespace("container/slot");
    private static final ResourceLocation PULL_ITEMS_ICON =
            ResourceLocation.fromNamespaceAndPath("justdirethings", "textures/gui/buttons/pullitems.png");
    private static final ResourceLocation FARMLAND_MOIST =
            ResourceLocation.withDefaultNamespace("block/farmland_moist");
    private static final ResourceLocation FARMLAND_DRY =
            ResourceLocation.withDefaultNamespace("block/farmland");

    // Vanilla GUI engraved bevel palette (matches brewing stand / furnace / slot bevels).
    private static final int COL_DARK = 0xFF8B8B8B;
    private static final int COL_SHADOW = 0xFF373737;
    private static final int COL_WHITE = 0xFFFFFFFF;
    private static final int COL_LOCKED_BG = 0xFFBABABA;
    private static final int COL_LOCKED_SH = 0xFFA0A0A0;
    private static final int COL_LOCKED_HI = 0xFFE2E2E2;

    // Animated fill colors.
    private static final int COL_WATER = 0xFF3468D6;
    private static final int COL_WATER_HI = 0xFF78AAFA;
    private static final int COL_GOLD = 0xFFF0B028;
    private static final int COL_GOLD_HI = 0xFFFFE882;
    private static final int COL_GREEN = 0xFF68C848;
    private static final int COL_GREEN_SH = 0xFF38822C;
    private static final int COL_RED = 0xFFD64234;
    private static final int COL_RED_SH = 0xFF962820;
    private static final int COL_AMBER = 0xFFE89424;
    private static final int COL_AMBER_SH = 0xFF9E5A10;
    private static final int COL_IDLE = 0xFF707870;
    private static final int COL_IDLE_SH = 0xFF525852;

    protected final T greenhouseContainer;
    private NumberButton multiplierButton;
    private GrayscaleButton collectButton;
    private boolean collectButtonActive;

    protected GreenhouseScreenBase(T container, Inventory inventory, Component title) {
        super(container, inventory, title);
        this.greenhouseContainer = container;
    }

    protected abstract Component getSeedTooltip();
    protected abstract Component getOutputTooltip();
    protected abstract Component getMultiplierTooltip();

    @Override
    public void setTopSection() {
        var layout = GuiUpgradeLayoutConfig.getInstance();
        extraWidth = layout.getGreenhouseV3ExtraWidth();
        extraHeight = layout.getGreenhouseV3ExtraHeight();
        this.topPos = MachineGuiStyle.centeredTopPos(this.height, extraHeight);
    }

    @Override
    public void renderInventorySection(GuiGraphics graphics, int relX, int relY) {
        super.renderInventorySection(graphics, getGuiLeft(), getGuiTop());
    }

    @Override
    public int getEnergyBarOffset() {
        return GuiUpgradeLayoutConfig.getInstance().getGreenhouseV3EnergyBarOffset();
    }

    @Override
    public int getFluidBarOffset() {
        return GuiUpgradeLayoutConfig.getInstance().getGreenhouseV3FluidBarOffset();
    }

    @Override
    public void init() {
        super.init();
        var layout = GuiUpgradeLayoutConfig.getInstance();
        collectButtonActive = greenhouseContainer.countOccupiedOutputSlots() > 0;
        collectButton = new GrayscaleButton(
                getGuiLeft() + layout.getGreenhouseV3SideButtonX(),
                getGuiTop() + layout.getGreenhouseV3CollectY(),
                16, 16,
                PULL_ITEMS_ICON,
                Component.translatable("jdte.screen.greenhouse.collect_outputs"),
                collectButtonActive,
                button -> {
                    if (greenhouseContainer.countOccupiedOutputSlots() > 0) {
                        PacketDistributor.sendToServer(new GreenhouseCollectPayload());
                    }
                });
        addRenderableWidget(collectButton);
    }

    @Override
    public void addRedstoneButtons() {
        var layout = GuiUpgradeLayoutConfig.getInstance();
        addRenderableWidget(ToggleButtonFactory.REDSTONEBUTTON(
                getGuiLeft() + layout.getGreenhouseV3SideButtonX(),
                getGuiTop() + layout.getGreenhouseV3RedstoneY(),
                redstoneMode.ordinal(),
                button -> {
                    redstoneMode = MiscHelpers.RedstoneMode.values()[((ToggleButton) button).getTexturePosition()];
                    saveSettings();
                }));
    }

    @Override
    public void addTickSpeedButton() {
        var layout = GuiUpgradeLayoutConfig.getInstance();
        multiplierButton = new NumberButton(
                getGuiLeft() + layout.getGreenhouseV3SpeedX(),
                getGuiTop() + layout.getGreenhouseV3SpeedY(),
                layout.getGreenhouseV3SpeedWidth(), 12,
                greenhouseContainer.getMultiplier(), 1, greenhouseContainer.getMaxMultiplier(),
                getMultiplierTooltip(),
                button -> {
                    int multiplier = ((NumberButton) button).getValue();
                    PacketDistributor.sendToServer(new TimeAcceleratorPayload(multiplier));
                });
        addRenderableWidget(multiplierButton);
    }

    @Override
    protected void containerTick() {
        super.containerTick();
        if (multiplierButton != null) {
            multiplierButton.max = greenhouseContainer.getMaxMultiplier();
            multiplierButton.setValue(Math.min(greenhouseContainer.getMultiplier(), multiplierButton.max));
        }
        boolean hasOutputs = greenhouseContainer.countOccupiedOutputSlots() > 0;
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
        // Seed and harvest slots are drawn in renderBg with custom active/locked visuals.
    }

    @Override
    protected void renderSlotContents(GuiGraphics graphics, ItemStack stack, Slot slot, String countLabel) {
        if (greenhouseContainer.isOutputSlot(slot) && stack.getCount() > 1) {
            GreenhouseSlotCountRenderer.render(graphics, font, stack, slot, imageWidth, countLabel);
            return;
        }
        super.renderSlotContents(graphics, stack, slot, countLabel);
    }

    @Override
    protected void renderBg(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        super.renderBg(graphics, partialTick, mouseX, mouseY);
        var layout = GuiUpgradeLayoutConfig.getInstance();
        long animMs = Util.getMillis();

        renderIrrigationPipe(graphics, layout, animMs);
        renderPlanters(graphics, layout, animMs);
        renderHarvestChevrons(graphics, layout);
        renderHarvestGrid(graphics, layout);
        renderOccupiedCount(graphics, layout);
    }

    // ------------------------------------------------------------------ layout helpers

    private int inputCount() {
        return greenhouseContainer.getInputSlotCount();
    }

    private boolean isWideLayout() {
        return !greenhouseContainer.isLargeGreenhouse();
    }

    private int planterX(GuiUpgradeLayoutConfig layout, int index) {
        int start = getGuiLeft() + layout.getGreenhouseV3DeckStartX();
        if (isWideLayout()) {
            return start + index * layout.getGreenhouseV3NormalWindowStride();
        }
        int w = layout.getGreenhouseV3LargeWindowWidth();
        int gap = layout.getGreenhouseV3LargeGroupGap();
        return start + index * w + (index / 4) * gap;
    }

    private int planterWidth(GuiUpgradeLayoutConfig layout) {
        return isWideLayout() ? layout.getGreenhouseV3NormalWindowWidth() : layout.getGreenhouseV3LargeWindowWidth();
    }

    private int pipeEndX(GuiUpgradeLayoutConfig layout) {
        int last = inputCount() - 1;
        int lastX = planterX(layout, last);
        int w = planterWidth(layout);
        return lastX + w / 2 + 3;
    }

    // ------------------------------------------------------------------ irrigation pipe

    private void renderIrrigationPipe(GuiGraphics graphics, GuiUpgradeLayoutConfig layout, long animMs) {
        int x0 = getGuiLeft() + layout.getGreenhouseV3PipeStartX();
        int x1 = pipeEndX(layout);
        int y = getGuiTop() + layout.getGreenhouseV3PipeY();

        // Engraved 4px horizontal channel (brewing-stand style).
        graphics.fill(x0, y, x1, y + 1, COL_SHADOW);
        graphics.fill(x0, y + 1, x1, y + 3, COL_DARK);
        graphics.fill(x0, y + 3, x1, y + 4, COL_WHITE);

        int fluidAmount = greenhouseContainer.getFluidAmount();
        if (fluidAmount <= 0) return;

        int[] colors = resolveFluidPipeColors(greenhouseContainer.getFluidStack());
        boolean anyFlowing = anySlotGrowing();
        graphics.fill(x0, y + 1, x1, y + 3, colors[0]);
        if (anyFlowing) {
            int phase = (int) ((animMs / 110L) % 6L);
            for (int px = x0 + phase; px < x1 - 1; px += 6) {
                graphics.fill(px, y + 1, Math.min(x1, px + 2), y + 2, colors[1]);
            }
        }
    }

    private boolean anySlotGrowing() {
        for (int i = 0; i < inputCount(); i++) {
            if (GreenhouseSlotStatus.state(greenhouseContainer.getSlotStatus(i)) == GreenhouseSlotStatus.GROWING) {
                return true;
            }
        }
        return false;
    }

    private int[] resolveFluidPipeColors(FluidStack fluidStack) {
        if (fluidStack == null || fluidStack.isEmpty()) {
            return new int[]{COL_WATER, COL_WATER_HI};
        }
        int tint = IClientFluidTypeExtensions.of(fluidStack.getFluid()).getTintColor(fluidStack);
        int rgb = tint & 0xFFFFFF;
        if (rgb == 0xFFFFFF || rgb == 0) {
            // Untinted texture fluids (such as JDT Time Fluid): use luminous aqua-cyan so the pipe stands out cleanly.
            ResourceLocation id = BuiltInRegistries.FLUID.getKey(fluidStack.getFluid());
            if (id != null && id.getPath().contains("time")) {
                return new int[]{0xFF288CC4, 0xFF7BE2FF};
            }
            return new int[]{COL_WATER, COL_WATER_HI};
        }
        int r = rgb >> 16 & 0xFF;
        int g = rgb >> 8 & 0xFF;
        int b = rgb & 0xFF;
        int base = 0xFF000000 | (r * 210 / 255) << 16 | (g * 210 / 255) << 8 | (b * 210 / 255);
        int hi = 0xFF000000
                | Math.min(255, r + (255 - r) / 2) << 16
                | Math.min(255, g + (255 - g) / 2) << 8
                | Math.min(255, b + (255 - b) / 2);
        return new int[]{base, hi};
    }

    // ------------------------------------------------------------------ planters & gauges

    private void renderPlanters(GuiGraphics graphics, GuiUpgradeLayoutConfig layout, long animMs) {
        int count = inputCount();
        int winW = planterWidth(layout);
        int winH = layout.getGreenhouseV3WindowHeight();
        int winTop = getGuiTop() + layout.getGreenhouseV3WindowTopY();
        int gaugeY = getGuiTop() + layout.getGreenhouseV3GaugeY();
        boolean wide = isWideLayout();
        int[] fluidColors = resolveFluidPipeColors(greenhouseContainer.getFluidStack());

        TextureAtlasSprite moistSoil = getBlockSprite(FARMLAND_MOIST);
        TextureAtlasSprite drySoil = getBlockSprite(FARMLAND_DRY);

        for (int i = 0; i < count; i++) {
            int x = planterX(layout, i);
            Slot seedSlot = container.slots.get(i);
            ItemStack seed = seedSlot.getItem();
            int encoded = greenhouseContainer.getSlotStatus(i);
            int state = seed.isEmpty() ? GreenhouseSlotStatus.EMPTY : GreenhouseSlotStatus.state(encoded);
            int progressInt = seed.isEmpty() ? 0 : GreenhouseSlotStatus.progress(encoded);
            float progress = progressInt / (float) GreenhouseSlotStatus.MAX_PROGRESS;
            boolean ripe = !seed.isEmpty() && GreenhouseSlotStatus.isRipe(encoded);
            boolean wet = state == GreenhouseSlotStatus.GROWING;
            boolean dry = state == GreenhouseSlotStatus.NO_FLUID;

            // 1. Recessed planter window
            drawRecess(graphics, x, winTop, x + winW, winTop + winH);

            // 2. Farmland strip at bottom of window (3px high: top+26..top+29)
            TextureAtlasSprite soil = dry ? drySoil : moistSoil;
            drawSoilStrip(graphics, x + 1, winTop + 26, winW - 2, 3, soil, 3);

            // 3. Crop sprites growing inside the window
            if (!seed.isEmpty()) {
                ResourceLocation displayBlockId = greenhouseContainer.getDisplayBlockId(i);
                int plants = wide ? 3 : 1;
                for (int k = 0; k < plants; k++) {
                    float plantProgress = wide && !ripe
                            ? Math.clamp(progress - k * 0.06F, 0.0F, 1.0F)
                            : progress;
                    renderCropInWindow(graphics, displayBlockId, seed,
                            x + 1 + k * 16, winTop + 10, plantProgress, dry);
                }
                // Soil lip over crop roots (1px at top+28)
                drawSoilStrip(graphics, x + 1, winTop + 28, winW - 2, 1, soil, 5);
            }

            // 4. Irrigation nozzle above window center (matches fluid color) + falling drops when active
            int cx = x + winW / 2;
            MachineGuiStyle.drawNozzle(graphics, cx - 2, winTop - 3, wet, fluidColors);
            if (wet) {
                renderWaterDrops(graphics, cx - 1, winTop, i, animMs, fluidColors);
            }

            // 5. Golden sparkles when ripe, or status warning badge in top-right corner
            if (ripe) {
                renderRipeSparkles(graphics, x, winTop, winW, i, animMs);
            } else if (state == GreenhouseSlotStatus.NO_FLUID) {
                graphics.blit(WIDGETS, x + winW - 7, winTop + 2, 16, 0, 5, 5, WIDGETS_W, WIDGETS_H);
            } else if (state == GreenhouseSlotStatus.NO_ENERGY) {
                graphics.blit(WIDGETS, x + winW - 7, winTop + 2, 24, 0, 5, 5, WIDGETS_W, WIDGETS_H);
            } else if (state == GreenhouseSlotStatus.OUTPUT_FULL) {
                graphics.blit(WIDGETS, x + winW - 7, winTop + 2, 32, 0, 5, 5, WIDGETS_W, WIDGETS_H);
            }

            // 6. Seed slot background & ghost seed hint when empty
            int sx = getGuiLeft() + seedSlot.x;
            int sy = getGuiTop() + seedSlot.y;
            graphics.blitSprite(SLOT_SPRITE, sx - 1, sy - 1, 18, 18);
            if (seed.isEmpty()) {
                RenderSystem.enableBlend();
                graphics.blit(WIDGETS, sx, sy, 64, 0, 16, 16, WIDGETS_W, WIDGETS_H);
                RenderSystem.disableBlend();
            } else if (wide) {
                // Normal greenhouse wide layout: progress/state label on left, stack multiplier on right
                String statusLabel = switch (state) {
                    case GreenhouseSlotStatus.NO_FLUID, GreenhouseSlotStatus.NO_ENERGY,
                         GreenhouseSlotStatus.OUTPUT_FULL -> "!";
                    case GreenhouseSlotStatus.IDLE -> "--";
                    default -> ripe ? "OK" : (progressInt / 10) + "%";
                };
                int labelColor = switch (state) {
                    case GreenhouseSlotStatus.NO_FLUID, GreenhouseSlotStatus.NO_ENERGY -> 0xBE3228;
                    case GreenhouseSlotStatus.OUTPUT_FULL -> 0xB86A10;
                    case GreenhouseSlotStatus.IDLE -> 0x6E6E6E;
                    default -> ripe ? 0x966000 : 0x484848;
                };
                drawScaledTextRight(graphics, statusLabel, sx - 3, sy + 5, 0.75F, labelColor);
                drawScaledTextLeft(graphics, "x" + seed.getCount(), sx + 19, sy + 5, 0.75F, 0x484848);
            }

            // 7. Per-slot engraved progress gauge below the seed slot
            int g0 = wide ? x : x + 1;
            int g1 = wide ? x + winW : x + winW - 1;
            drawGauge(graphics, g0, g1, gaugeY, seed.isEmpty() ? 0.0F : progress, state, ripe);
        }
    }

    private void drawRecess(GuiGraphics graphics, int x0, int y0, int x1, int y1) {
        graphics.fill(x0, y0, x1, y1, COL_DARK);
        graphics.fill(x0, y0, x1 - 1, y0 + 1, COL_SHADOW);
        graphics.fill(x0, y0, x0 + 1, y1 - 1, COL_SHADOW);
        graphics.fill(x0 + 1, y1 - 1, x1, y1, COL_WHITE);
        graphics.fill(x1 - 1, y0 + 1, x1, y1, COL_WHITE);
    }

    private void drawSoilStrip(GuiGraphics graphics, int x, int y, int width, int height,
                               TextureAtlasSprite sprite, int spriteRowOffset) {
        if (sprite == null || width <= 0 || height <= 0) return;
        graphics.enableScissor(x, y, x + width, y + height);
        for (int dx = 0; dx < width; dx += 16) {
            graphics.blit(x + dx, y - spriteRowOffset, 0, 16, 16, sprite);
        }
        graphics.disableScissor();
    }

    private void renderCropInWindow(GuiGraphics graphics, ResourceLocation blockId, ItemStack seed,
                                    int x, int y, float progress, boolean dry) {
        BlockState cropState = resolveCropBlockState(blockId, progress);
        if (cropState != null && renderCropBlockSprites(graphics, cropState, x, y, dry)) {
            return;
        }
        // Fallback for non-block recipes: draw the seed item neatly inside the window.
        graphics.renderItem(seed, x, y);
    }

    private BlockState resolveCropBlockState(ResourceLocation blockId, float progress) {
        if (blockId == null || !BuiltInRegistries.BLOCK.containsKey(blockId)) return null;
        Block block = BuiltInRegistries.BLOCK.get(blockId);
        if (block instanceof CropBlock crop) {
            int maxAge = crop.getMaxAge();
            int age = Math.clamp((int) (progress * maxAge + 1e-4F), 0, maxAge);
            return crop.getStateForAge(age);
        }
        BlockState state = block.defaultBlockState();
        for (var prop : state.getProperties()) {
            if (prop instanceof IntegerProperty intProp && "age".equals(prop.getName())) {
                int maxAge = intProp.getPossibleValues().stream().mapToInt(Integer::intValue).max().orElse(0);
                int age = Math.clamp((int) (progress * maxAge + 1e-4F), 0, maxAge);
                return state.setValue(intProp, age);
            }
        }
        return state;
    }

    private boolean renderCropBlockSprites(GuiGraphics graphics, BlockState state, int x, int y, boolean dry) {
        Minecraft mc = Minecraft.getInstance();
        BakedModel model = mc.getBlockRenderer().getBlockModel(state);
        RandomSource random = RandomSource.create(42L);
        List<BakedQuad> quads = model.getQuads(state, null, random, ModelData.EMPTY, null);
        if (quads.isEmpty()) {
            quads = model.getQuads(state, Direction.NORTH, random, ModelData.EMPTY, null);
        }
        if (quads.isEmpty()) {
            quads = model.getQuads(state, Direction.UP, random, ModelData.EMPTY, null);
        }

        List<BakedQuad> uniqueLayers = new ArrayList<>(2);
        for (BakedQuad quad : quads) {
            TextureAtlasSprite sprite = quad.getSprite();
            if (sprite == null || MissingTextureAtlasSprite.getLocation().equals(sprite.contents().name())) {
                continue;
            }
            boolean duplicate = false;
            for (BakedQuad existing : uniqueLayers) {
                if (existing.getSprite().contents().name().equals(sprite.contents().name())
                        && existing.getTintIndex() == quad.getTintIndex()) {
                    duplicate = true;
                    break;
                }
            }
            if (!duplicate) uniqueLayers.add(quad);
        }

        if (uniqueLayers.isEmpty()) {
            TextureAtlasSprite particle = model.getParticleIcon(ModelData.EMPTY);
            if (particle == null || MissingTextureAtlasSprite.getLocation().equals(particle.contents().name())) {
                return false;
            }
            applyTint(1.0F, 1.0F, 1.0F, dry);
            RenderSystem.enableBlend();
            graphics.blit(x, y, 0, 16, 16, particle);
            RenderSystem.disableBlend();
            RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
            return true;
        }

        RenderSystem.enableBlend();
        for (BakedQuad quad : uniqueLayers) {
            float r = 1.0F, g = 1.0F, b = 1.0F;
            if (quad.isTinted()) {
                int color = mc.getBlockColors().getColor(state, null, null, quad.getTintIndex());
                if (color != -1) {
                    r = (color >> 16 & 0xFF) / 255.0F;
                    g = (color >> 8 & 0xFF) / 255.0F;
                    b = (color & 0xFF) / 255.0F;
                }
            }
            applyTint(r, g, b, dry);
            graphics.blit(x, y, 0, 16, 16, quad.getSprite());
        }
        RenderSystem.disableBlend();
        RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
        return true;
    }

    private void applyTint(float r, float g, float b, boolean dry) {
        if (dry) {
            RenderSystem.setShaderColor(Math.min(1.0F, r * 0.92F + 0.14F), g * 0.78F, b * 0.45F, 1.0F);
        } else {
            RenderSystem.setShaderColor(r, g, b, 1.0F);
        }
    }

    private void renderWaterDrops(GuiGraphics graphics, int x, int winTop, int slotIndex, long animMs, int[] colors) {
        int cycle = 18;
        int phase = (int) (((animMs / 85L) + slotIndex * 5L) % cycle);
        if (phase < 16) {
            drawDrop(graphics, x, winTop + 1 + phase, colors);
        }
        if (isWideLayout()) {
            int phase2 = (phase + 9) % cycle;
            if (phase2 < 16) {
                drawDrop(graphics, x, winTop + 1 + phase2, colors);
            }
        }
    }

    private void drawDrop(GuiGraphics graphics, int x, int y, int[] colors) {
        graphics.fill(x, y, x + 1, y + 1, colors[1]);
        graphics.fill(x, y + 1, x + 2, y + 2, colors[0]);
    }

    private void renderRipeSparkles(GuiGraphics graphics, int x, int winTop, int winW, int slotIndex, long animMs) {
        int tick = (int) ((animMs / 350L + slotIndex) % 3L);
        if (tick != 0) {
            graphics.blit(WIDGETS, x + winW - 5, winTop + 4, 40, 0, 3, 3, WIDGETS_W, WIDGETS_H);
        }
        if (tick != 1) {
            graphics.blit(WIDGETS, x + 3, winTop + 11, 40, 0, 3, 3, WIDGETS_W, WIDGETS_H);
        }
        if (isWideLayout() && tick != 2) {
            graphics.blit(WIDGETS, x + winW - 7, winTop + 15, 40, 0, 3, 3, WIDGETS_W, WIDGETS_H);
        }
    }

    private void drawGauge(GuiGraphics graphics, int x0, int x1, int y, float frac, int state, boolean ripe) {
        graphics.fill(x0, y, x1, y + 1, COL_SHADOW);
        graphics.fill(x0, y + 1, x1, y + 3, COL_DARK);
        graphics.fill(x0, y + 3, x1, y + 4, COL_WHITE);
        int end = x0 + (int) ((x1 - x0) * Math.clamp(frac, 0.0F, 1.0F));
        if (end <= x0) return;

        int topCol;
        int botCol;
        if (ripe) {
            topCol = COL_GOLD_HI;
            botCol = COL_GOLD;
        } else {
            switch (state) {
                case GreenhouseSlotStatus.NO_FLUID, GreenhouseSlotStatus.NO_ENERGY -> {
                    topCol = COL_RED;
                    botCol = COL_RED_SH;
                }
                case GreenhouseSlotStatus.OUTPUT_FULL -> {
                    topCol = COL_AMBER;
                    botCol = COL_AMBER_SH;
                }
                case GreenhouseSlotStatus.IDLE -> {
                    topCol = COL_IDLE;
                    botCol = COL_IDLE_SH;
                }
                default -> {
                    topCol = COL_GREEN;
                    botCol = COL_GREEN_SH;
                }
            }
        }
        graphics.fill(x0, y + 1, end, y + 2, topCol);
        graphics.fill(x0, y + 2, end, y + 3, botCol);
    }

    // ------------------------------------------------------------------ harvest chevrons

    private void renderHarvestChevrons(GuiGraphics graphics, GuiUpgradeLayoutConfig layout) {
        int x0 = getGuiLeft() + layout.getGreenhouseV3DeckStartX();
        int width = layout.getGreenhouseV3ChevronWidth();
        int y = getGuiTop() + layout.getGreenhouseV3ChevronY();
        int count = width / 10;
        float frac = greenhouseContainer.getProgress() / (float) Math.max(1, greenhouseContainer.getProgressMax());
        int lit = Math.clamp((int) (count * frac + 1e-4F), 0, count);
        for (int k = 0; k < count; k++) {
            int cx = x0 + k * 10 + 1;
            int u = k < lit ? 8 : 0;
            graphics.blit(WIDGETS, cx, y, u, 0, 7, 6, WIDGETS_W, WIDGETS_H);
        }
    }

    // ------------------------------------------------------------------ 16x4 harvest grid

    private void renderHarvestGrid(GuiGraphics graphics, GuiUpgradeLayoutConfig layout) {
        int gx = getGuiLeft() + layout.getGreenhouseV3OutputStartX();
        int gy = getGuiTop() + layout.getGreenhouseV3OutputStartY();
        int spacing = layout.getGreenhouseV3OutputSpacing();
        int cols = layout.getGreenhouseV3OutputColumns();
        int rows = layout.getGreenhouseV3OutputRows();
        int activeSlots = greenhouseContainer.getActiveOutputSlots();

        for (int r = 0; r < rows; r++) {
            boolean rowLocked = r * cols >= activeSlots;
            for (int c = 0; c < cols; c++) {
                int idx = r * cols + c;
                int sx = gx + c * spacing;
                int sy = gy + r * spacing;
                if (idx < activeSlots) {
                    graphics.blitSprite(SLOT_SPRITE, sx - 1, sy - 1, 18, 18);
                } else {
                    // Faint engraved outline for locked capacity tier
                    graphics.fill(sx - 1, sy - 1, sx + 17, sy + 17, COL_LOCKED_BG);
                    graphics.fill(sx - 1, sy - 1, sx + 16, sy, COL_LOCKED_SH);
                    graphics.fill(sx - 1, sy - 1, sx, sy + 16, COL_LOCKED_SH);
                    graphics.fill(sx, sy + 16, sx + 17, sy + 17, COL_LOCKED_HI);
                    graphics.fill(sx + 16, sy, sx + 17, sy + 17, COL_LOCKED_HI);
                }
            }
            if (rowLocked) {
                int centerX = gx + spacing * (cols / 2) - 9;
                int rowY = gy + r * spacing;
                RenderSystem.enableBlend();
                graphics.blit(WIDGETS, centerX - 24, rowY, 80, 0, 16, 16, WIDGETS_W, WIDGETS_H);
                RenderSystem.disableBlend();
                drawScaledTextLeft(graphics, "+16", centerX - 4, rowY + 5, 0.75F, 0x787878);
            }
        }
    }

    private void renderOccupiedCount(GuiGraphics graphics, GuiUpgradeLayoutConfig layout) {
        int used = greenhouseContainer.countOccupiedOutputSlots();
        int total = greenhouseContainer.getActiveOutputSlots();
        String text = used + "/" + total;
        int cx = getGuiLeft() + layout.getGreenhouseV3SideButtonX() + 8;
        int y = getGuiTop() + layout.getGreenhouseV3CountTextY();
        drawScaledTextCentered(graphics, text, cx, y, 0.5F, 0x606060);
    }

    // ------------------------------------------------------------------ tooltips

    @Override
    protected void renderTooltip(GuiGraphics graphics, int mouseX, int mouseY) {
        super.renderTooltip(graphics, mouseX, mouseY);
        var layout = GuiUpgradeLayoutConfig.getInstance();

        // 1. Empty active slot tooltips
        if (hoveredSlot != null && !hoveredSlot.hasItem()) {
            if (greenhouseContainer.isPlantTemplateSlot(hoveredSlot)) {
                graphics.renderTooltip(font, getSeedTooltip(), mouseX, mouseY);
                return;
            } else if (greenhouseContainer.isOutputSlot(hoveredSlot)) {
                graphics.renderTooltip(font, getOutputTooltip(), mouseX, mouseY);
                return;
            }
        }

        // 2. Planter window hover tooltip (shows crop, stack count, growth %, and live status)
        int winW = planterWidth(layout);
        int winH = layout.getGreenhouseV3WindowHeight();
        int winTop = getGuiTop() + layout.getGreenhouseV3WindowTopY();
        for (int i = 0; i < inputCount(); i++) {
            int wx = planterX(layout, i);
            if (MiscTools.inBounds(wx, winTop, winW, winH, mouseX, mouseY)) {
                renderPlanterTooltip(graphics, i, mouseX, mouseY);
                return;
            }
        }

        // 3. Locked harvest row tooltip
        int gx = getGuiLeft() + layout.getGreenhouseV3OutputStartX();
        int gy = getGuiTop() + layout.getGreenhouseV3OutputStartY();
        int spacing = layout.getGreenhouseV3OutputSpacing();
        int cols = layout.getGreenhouseV3OutputColumns();
        int rows = layout.getGreenhouseV3OutputRows();
        int activeSlots = greenhouseContainer.getActiveOutputSlots();
        if (MiscTools.inBounds(gx - 1, gy - 1, cols * spacing, rows * spacing, mouseX, mouseY)) {
            int c = (mouseX - (gx - 1)) / spacing;
            int r = (mouseY - (gy - 1)) / spacing;
            int idx = r * cols + c;
            if (r >= 0 && r < rows && c >= 0 && c < cols && idx >= activeSlots) {
                List<Component> lines = List.of(
                        Component.translatable("jdte.screen.greenhouse.locked_row.title").withStyle(ChatFormatting.YELLOW),
                        Component.translatable("jdte.screen.greenhouse.locked_row.desc").withStyle(ChatFormatting.GRAY)
                );
                graphics.renderComponentTooltip(font, lines, mouseX, mouseY);
                return;
            }
        }
    }

    private void renderPlanterTooltip(GuiGraphics graphics, int slotIndex, int mouseX, int mouseY) {
        ItemStack seed = container.slots.get(slotIndex).getItem();
        if (seed.isEmpty()) {
            graphics.renderTooltip(font, getSeedTooltip(), mouseX, mouseY);
            return;
        }
        int encoded = greenhouseContainer.getSlotStatus(slotIndex);
        int state = GreenhouseSlotStatus.state(encoded);
        int percent = GreenhouseSlotStatus.progress(encoded) / 10;
        boolean ripe = GreenhouseSlotStatus.isRipe(encoded);

        List<Component> lines = new ArrayList<>(3);
        lines.add(seed.getHoverName().copy()
                .append(Component.literal(" ×" + seed.getCount()).withStyle(ChatFormatting.GRAY)));

        Component statusLine = switch (state) {
            case GreenhouseSlotStatus.NO_FLUID ->
                    Component.translatable("jdte.screen.greenhouse.status.no_fluid").withStyle(ChatFormatting.RED);
            case GreenhouseSlotStatus.NO_ENERGY ->
                    Component.translatable("jdte.screen.greenhouse.status.no_energy").withStyle(ChatFormatting.RED);
            case GreenhouseSlotStatus.OUTPUT_FULL ->
                    Component.translatable("jdte.screen.greenhouse.status.output_full").withStyle(ChatFormatting.GOLD);
            case GreenhouseSlotStatus.IDLE ->
                    Component.translatable("jdte.screen.greenhouse.status.idle").withStyle(ChatFormatting.GRAY);
            default -> ripe
                    ? Component.translatable("jdte.screen.greenhouse.status.ready").withStyle(ChatFormatting.GOLD)
                    : Component.translatable("jdte.screen.greenhouse.status.growing", percent).withStyle(ChatFormatting.GREEN);
        };
        lines.add(statusLine);
        graphics.renderComponentTooltip(font, lines, mouseX, mouseY);
    }

    // ------------------------------------------------------------------ text & atlas helpers

    private static TextureAtlasSprite getBlockSprite(ResourceLocation location) {
        return Minecraft.getInstance().getTextureAtlas(InventoryMenu.BLOCK_ATLAS).apply(location);
    }

    private void drawScaledTextLeft(GuiGraphics graphics, String text, int x, int y, float scale, int color) {
        graphics.pose().pushPose();
        graphics.pose().translate(x, y, 0.0F);
        graphics.pose().scale(scale, scale, 1.0F);
        graphics.drawString(font, text, 0, 0, color, false);
        graphics.pose().popPose();
    }

    private void drawScaledTextRight(GuiGraphics graphics, String text, int rightX, int y, float scale, int color) {
        graphics.pose().pushPose();
        graphics.pose().translate(rightX, y, 0.0F);
        graphics.pose().scale(scale, scale, 1.0F);
        graphics.drawString(font, text, -font.width(text), 0, color, false);
        graphics.pose().popPose();
    }

    private void drawScaledTextCentered(GuiGraphics graphics, String text, int centerX, int y, float scale, int color) {
        graphics.pose().pushPose();
        graphics.pose().translate(centerX, y, 0.0F);
        graphics.pose().scale(scale, scale, 1.0F);
        graphics.drawString(font, text, -font.width(text) / 2, 0, color, false);
        graphics.pose().popPose();
    }
}
