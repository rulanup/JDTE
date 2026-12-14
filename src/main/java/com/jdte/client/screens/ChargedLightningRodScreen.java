package com.jdte.client.screens;

import com.direwolf20.justdirethings.client.screens.basescreens.BaseMachineScreen;
import com.direwolf20.justdirethings.client.screens.widgets.GrayscaleButton;
import com.direwolf20.justdirethings.util.MiscTools;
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
 * Charged Lightning Rod GUI: a storm-sky window above the rod (clouds, rain, and bolts striking the rod while
 * the machine can work), the strike stats beside it, and icon toggles for lightning rendering and sound next
 * to JDT's redstone button.
 */
public class ChargedLightningRodScreen extends BaseMachineScreen<ChargedLightningRodContainer> {
    private static final ResourceLocation RENDER_ICON = ResourceLocation.withDefaultNamespace("textures/item/ender_eye.png");
    private static final ResourceLocation SOUND_ICON = ResourceLocation.withDefaultNamespace("textures/item/goat_horn.png");

    private static final int SKY_X0 = 24;
    private static final int SKY_X1 = 128;
    private static final int SKY_Y0 = -21;
    private static final int SKY_Y1 = 33;
    private static final int INFO_X = 134;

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

    @Override
    public void init() {
        super.init();
        render = menu.isRenderEnabled();
        sound = menu.isSoundEnabled();
        int y = topSectionTop + 62;
        renderButton = addRenderableWidget(new GrayscaleButton(getGuiLeft() + 152, y, 16, 16, RENDER_ICON,
                Component.translatable("jdte.screen.charged_lightning_rod.render_on"),
                Component.translatable("jdte.screen.charged_lightning_rod.render_off"), render, button -> {
                    render = !render;
                    renderButton.toggleActive();
                    sendButton(0);
                }));
        soundButton = addRenderableWidget(new GrayscaleButton(getGuiLeft() + 170, y, 16, 16, SOUND_ICON,
                Component.translatable("jdte.screen.charged_lightning_rod.sound_on"),
                Component.translatable("jdte.screen.charged_lightning_rod.sound_off"), sound, button -> {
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
        int top = getGuiTop();
        int x0 = left + SKY_X0, x1 = left + SKY_X1, y0 = top + SKY_Y0, y1 = top + SKY_Y1;
        long ms = System.currentTimeMillis();
        boolean storm = menu.isWeatherAllowed();
        boolean working = working();
        ChargedLightningRodMode mode = menu.getMode();
        long period = mode == ChargedLightningRodMode.NORMAL ? 2400L : mode == ChargedLightningRodMode.OVERCLOCK ? 900L : 450L;
        long phase = ms % period;
        boolean flash = working && phase < 140L;

        // storm sky
        MachineGuiStyle.drawRecess(graphics, x0, y0, x1, y1);
        int skyTop = storm ? 0xFF1C2232 : 0xFF5E7FA8;
        int skyBot = storm ? 0xFF3A4258 : 0xFFA8C4E0;
        for (int y = y0 + 1; y < y1 - 1; y++) {
            float t = (y - y0) / (float) (y1 - y0);
            graphics.fill(x0 + 1, y, x1 - 1, y + 1, MachineGuiStyle.lerpColor(skyTop, skyBot, t));
        }
        if (flash) graphics.fill(x0 + 1, y0 + 1, x1 - 1, y1 - 1, 0x55E8F4FF);

        // drifting clouds
        MachineGuiStyle.enableScissor(graphics, x0 + 1, y0 + 1, x1 - 1, y1 - 1);
        int cloud = storm ? 0xFF4A5066 : 0xFFEAF0F6;
        int drift = (int) ((ms / 120L) % (x1 - x0 + 40));
        for (int k = 0; k < 3; k++) {
            int cx = x0 - 20 + (drift + k * 38) % (x1 - x0 + 40);
            int cy = y0 + 3 + k % 2 * 4;
            graphics.fill(cx, cy + 2, cx + 22, cy + 6, cloud);
            graphics.fill(cx + 4, cy, cx + 16, cy + 3, cloud);
        }
        if (storm) {
            for (int k = 0; k < 14; k++) {
                int rx = x0 + 3 + (k * 23) % (x1 - x0 - 6);
                int ry = y0 + 10 + (int) ((ms / 40L + k * 11L) % (y1 - y0 - 12));
                graphics.fill(rx, ry, rx + 1, ry + 3, 0x9098B4D8);
            }
        }
        graphics.disableScissor();

        // ground, the machine block and the vanilla rod on top
        int cx = (x0 + x1) / 2;
        MachineGuiStyle.fillSprite(graphics, MachineGuiStyle.blockSprite("grass_block_top"), x0 + 1, y1 - 5, x1 - 1,
                y1 - 1, x0, y1 - 5, 0x6AA84F);
        graphics.renderFakeItem(new ItemStack(baseMachineBE.getBlockState().getBlock()), cx - 8, y1 - 21);
        graphics.renderFakeItem(new ItemStack(Items.LIGHTNING_ROD), cx - 8, y1 - 35);

        // bolt from the clouds to the rod tip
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

        // strike stats
        int ix = left + INFO_X;
        MachineGuiStyle.drawScaledTextLeft(graphics, font, Component.translatable(
                "jdte.screen.charged_lightning_rod.cost", mode.energyPerStrike).getString(), ix, top - 19, 0.75F, 0xFF404040);
        MachineGuiStyle.drawScaledTextLeft(graphics, font, Component.translatable(mode == ChargedLightningRodMode.NORMAL
                        ? "jdte.screen.charged_lightning_rod.normal_rate" : "jdte.screen.charged_lightning_rod.boosted_rate",
                mode == ChargedLightningRodMode.NORMAL ? mode.intervalTicks / 20 : mode.strikesPerCycle).getString(),
                ix, top - 10, 0.75F, 0xFF404040);
        int lamp = storm ? MachineGuiStyle.COL_GREEN : MachineGuiStyle.COL_RED;
        graphics.fill(ix, top + 1, ix + 5, top + 6, MachineGuiStyle.COL_SHADOW);
        graphics.fill(ix + 1, top + 2, ix + 4, top + 5, lamp);
        var status = font.split(Component.translatable(storm
                ? "jdte.screen.charged_lightning_rod.weather_ready"
                : "jdte.screen.charged_lightning_rod.waiting_storm"), 88);
        for (int i = 0; i < Math.min(3, status.size()); i++) {
            graphics.pose().pushPose();
            graphics.pose().translate(ix + 8, top + 1 + i * 8, 0.0F);
            graphics.pose().scale(0.75F, 0.75F, 1.0F);
            graphics.drawString(font, status.get(i), 0, 0, storm ? 0xFF306030 : 0xFF993333, false);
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
        if (MiscTools.inBounds(getGuiLeft() + SKY_X0, getGuiTop() + SKY_Y0, SKY_X1 - SKY_X0, SKY_Y1 - SKY_Y0,
                mouseX, mouseY)) {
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
