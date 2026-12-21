package com.jdte.client.screens;

import com.direwolf20.justdirethings.client.screens.basescreens.BaseMachineScreen;
import com.direwolf20.justdirethings.client.screens.widgets.GrayscaleButton;
import com.direwolf20.justdirethings.util.MiscTools;
import com.jdte.JDTE;
import com.jdte.client.screens.util.MachineGuiStyle;
import com.jdte.common.blockentities.ChargedLightningRodMode;
import com.jdte.common.containers.ChargedLightningRodContainer;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/**
 * Charged Lightning Rod GUI in native JDT BaseMachineScreen layout.
 * Note: with extraWidth = 60, topSection spans [guiLeft - 30, guiLeft + 206] and the energy bar sits at
 * [guiLeft - 25, guiLeft - 7], leaving [guiLeft - 1, guiLeft + 200] for content.
 */
public class ChargedLightningRodScreen extends BaseMachineScreen<ChargedLightningRodContainer> {
    private static final ResourceLocation BUTTON_BG =
            ResourceLocation.fromNamespaceAndPath("justdirethings", "textures/gui/buttons/blankbutton.png");
    private static final ResourceLocation RENDER_ICON = JDTE.id("textures/gui/rod_render.png");
    private static final ResourceLocation SOUND_ICON = JDTE.id("textures/gui/rod_sound.png");

    private static final int SKY_X0 = -1;
    private static final int SKY_X1 = 103;
    private static final int SKY_Y_OFFSET = 6;
    private static final int SKY_H = 66;
    private static final int INFO_X = 110;
    private static final int INFO_MAX_W = 88;

    private GrayscaleButton renderButton;
    private GrayscaleButton soundButton;

    public GrayscaleButton soundButton() { return soundButton; }
    private boolean render;
    private boolean sound;

    public ChargedLightningRodScreen(ChargedLightningRodContainer container, Inventory inventory, Component title) {
        super(container, inventory, title);
    }

    @Override
    public void setTopSection() {
        extraWidth = 60;
        extraHeight = 0;
    }

    @Override
    public void addTickSpeedButton() {
    }

    private GrayscaleButton framedToggle(int x, int y, ResourceLocation icon, Component onTip, Component offTip,
                                         boolean initial, Runnable onPress) {
        return new GrayscaleButton(x, y, 16, 16, icon, onTip, offTip, initial, b -> onPress.run()) {
            @Override
            public void renderWidget(GuiGraphics graphics, int mouseX, int mouseY, float partialTicks) {
                graphics.blit(BUTTON_BG, getX(), getY(), 0, 0, 16, 16, 16, 16);
                graphics.pose().pushPose();
                graphics.pose().translate(getX() + 2, getY() + 2, 0.0F);
                graphics.pose().scale(0.75F, 0.75F, 1.0F);
                if (!getButtonActive()) {
                    graphics.setColor(0.42F, 0.42F, 0.42F, 1.0F);
                }
                graphics.blit(icon, 0, 0, 0, 0, 16, 16, 16, 16);
                graphics.setColor(1.0F, 1.0F, 1.0F, 1.0F);
                graphics.pose().popPose();
                if (isHoveredOrFocused()) {
                    graphics.fill(getX() + 1, getY() + 1, getX() + 15, getY() + 15, 0x40FFFFFF);
                }
            }
        };
    }

    @Override
    public void init() {
        super.init();
        render = menu.isRenderEnabled();
        sound = menu.isSoundEnabled();
        int y = topSectionTop + SKY_Y_OFFSET + SKY_H - 16;
        renderButton = addRenderableWidget(framedToggle(getGuiLeft() + INFO_X, y, RENDER_ICON,
                Component.translatable("jdte.screen.charged_lightning_rod.render_on"),
                Component.translatable("jdte.screen.charged_lightning_rod.render_off"), render, () -> {
                    render = !render;
                    renderButton.toggleActive();
                    sendButton(0);
                }));
        soundButton = addRenderableWidget(framedToggle(getGuiLeft() + INFO_X + 20, y, SOUND_ICON,
                Component.translatable("jdte.screen.charged_lightning_rod.sound_on"),
                Component.translatable("jdte.screen.charged_lightning_rod.sound_off"), sound, () -> {
                    sound = !sound;
                    soundButton.toggleActive();
                    sendButton(1);
                }));
    }

    private void sendButton(int id) {
        if (minecraft != null && minecraft.gameMode != null) {
            minecraft.gameMode.handleInventoryButtonClick(menu.containerId, id);
        }
    }

    @Override
    protected void containerTick() {
        super.containerTick();
        if (renderButton != null && menu.isRenderEnabled() != render) {
            render = menu.isRenderEnabled();
            renderButton.toggleActive();
        }
        if (soundButton != null && menu.isSoundEnabled() != sound) {
            sound = menu.isSoundEnabled();
            soundButton.toggleActive();
        }
    }

    private boolean working() {
        return menu.isWeatherAllowed() && menu.getEnergy() >= menu.getMode().energyPerStrike;
    }

    @Override
    protected void renderBg(GuiGraphics graphics, float partialTicks, int mouseX, int mouseY) {
        super.renderBg(graphics, partialTicks, mouseX, mouseY);
        int left = getGuiLeft();
        int x0 = left + SKY_X0;
        int x1 = left + SKY_X1;
        int y0 = topSectionTop + SKY_Y_OFFSET;
        int y1 = y0 + SKY_H;
        long ms = System.currentTimeMillis();
        boolean storm = menu.isWeatherAllowed();
        boolean working = working();
        ChargedLightningRodMode mode = menu.getMode();
        long period = mode == ChargedLightningRodMode.NORMAL ? 2400L : mode == ChargedLightningRodMode.OVERCLOCK ? 900L : 450L;
        long phase = ms % period;
        boolean flash = working && phase < 140L;

        // Compact recessed storm preview
        MachineGuiStyle.drawRecess(graphics, x0, y0, x1, y1);
        int skyTop = storm ? 0xFF1C2336 : 0xFF5D81AD;
        int skyBot = storm ? 0xFF39455D : 0xFFA6C6E4;
        for (int y = y0 + 1; y < y1 - 1; y++) {
            float t = (y - y0) / (float) (y1 - y0);
            graphics.fill(x0 + 1, y, x1 - 1, y + 1, MachineGuiStyle.lerpColor(skyTop, skyBot, t));
        }
        if (flash) graphics.fill(x0 + 1, y0 + 1, x1 - 1, y1 - 1, 0x55E8F6FF);

        MachineGuiStyle.enableScissor(graphics, x0 + 1, y0 + 1, x1 - 1, y1 - 1);
        int cloud = storm ? 0xFF454E63 : 0xFFEEF3F8;
        int drift = (int) ((ms / 120L) % (x1 - x0 + 44));
        for (int k = 0; k < 3; k++) {
            int cx = x0 - 22 + (drift + k * 40) % (x1 - x0 + 44);
            int cy = y0 + 4 + (k % 2) * 5;
            graphics.fill(cx, cy + 2, cx + 22, cy + 6, cloud);
            graphics.fill(cx + 4, cy, cx + 16, cy + 3, storm ? 0xFF59637A : 0xFFFFFFFF);
        }
        if (storm) {
            for (int k = 0; k < 14; k++) {
                int rx = x0 + 3 + (k * 23) % (x1 - x0 - 6);
                int ry = y0 + 10 + (int) ((ms / 40L + k * 11L) % (y1 - y0 - 13));
                graphics.fill(rx, ry, rx + 1, ry + 3, 0x909AC2EC);
            }
        }
        graphics.disableScissor();

        int cx = (x0 + x1) / 2;
        MachineGuiStyle.fillSprite(graphics, MachineGuiStyle.blockSprite("grass_block_top"), x0 + 1, y1 - 5, x1 - 1,
                y1 - 1, x0, y1 - 5, storm ? 0x568A46 : 0x70B254);
        graphics.renderFakeItem(new ItemStack(baseMachineBE.getBlockState().getBlock()), cx - 8, y1 - 21);
        graphics.renderFakeItem(new ItemStack(Items.LIGHTNING_ROD), cx - 8, y1 - 35);

        if (working && phase < 260L) {
            graphics.pose().pushPose();
            graphics.pose().translate(0.0F, 0.0F, 200.0F);
            int seed = (int) (ms / period);
            int px = cx + Mth.floor(Mth.sin(seed * 1.7F) * 18.0F);
            int py = y0 + 8;
            int tipY = y1 - 33;
            int steps = 5;
            for (int s = 1; s <= steps; s++) {
                int nx = s == steps ? cx : cx + Mth.floor(Mth.sin(seed * 3.1F + s * 2.3F) * 10.0F * (steps - s) / steps)
                        + (px - cx) * (steps - s) / steps;
                int ny = py + (tipY - py) * s / steps;
                drawSegment(graphics, px, py + (tipY - py) * (s - 1) / steps, nx, ny);
                px = nx;
            }
            graphics.pose().popPose();
        }

        // Plain native JDT text directly on the panel (no extra card frame or divider rules)
        int ix = left + INFO_X;
        MachineGuiStyle.drawScaledTextLeft(graphics, font, Component.translatable(
                "jdte.screen.charged_lightning_rod.cost", mode.energyPerStrike).getString(),
                ix, y0 + 2, 0.75F, 0xFF404040);
        MachineGuiStyle.drawScaledTextLeft(graphics, font, Component.translatable(mode == ChargedLightningRodMode.NORMAL
                        ? "jdte.screen.charged_lightning_rod.normal_rate" : "jdte.screen.charged_lightning_rod.boosted_rate",
                mode == ChargedLightningRodMode.NORMAL ? mode.intervalTicks / 20 : mode.strikesPerCycle).getString(),
                ix, y0 + 13, 0.75F, 0xFF404040);
        var status = font.split(Component.translatable(storm
                ? "jdte.screen.charged_lightning_rod.weather_ready"
                : "jdte.screen.charged_lightning_rod.waiting_storm"), (int) (INFO_MAX_W / 0.75F));
        for (int i = 0; i < Math.min(2, status.size()); i++) {
            graphics.pose().pushPose();
            graphics.pose().translate(ix, y0 + 27 + i * 9, 0.0F);
            graphics.pose().scale(0.75F, 0.75F, 1.0F);
            graphics.drawString(font, status.get(i), 0, 0, storm ? 0xFF306030 : 0xFF8C2A2A, false);
            graphics.pose().popPose();
        }
    }

    private static void drawSegment(GuiGraphics graphics, int ax, int ay, int bx, int by) {
        int steps = Math.max(Math.abs(bx - ax), Math.abs(by - ay));
        for (int i = 0; i <= steps; i++) {
            int x = ax + (bx - ax) * i / Math.max(1, steps);
            int y = ay + (by - ay) * i / Math.max(1, steps);
            graphics.fill(x - 1, y, x + 2, y + 1, 0xC07BE2FF);
            graphics.fill(x, y, x + 1, y + 1, 0xFFFFFFFF);
        }
    }

    @Override
    protected void renderTooltip(GuiGraphics graphics, int mouseX, int mouseY) {
        super.renderTooltip(graphics, mouseX, mouseY);
        int y0 = topSectionTop + SKY_Y_OFFSET;
        if (MiscTools.inBounds(getGuiLeft() + SKY_X0, y0, SKY_X1 - SKY_X0, SKY_H, mouseX, mouseY)) {
            graphics.renderTooltip(font, Component.translatable(menu.isWeatherAllowed()
                    ? "jdte.screen.charged_lightning_rod.weather_ready"
                    : "jdte.screen.charged_lightning_rod.waiting_storm"), mouseX, mouseY);
        }
    }

    @Override
    protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
        super.renderLabels(graphics, mouseX, mouseY);
    }
}
