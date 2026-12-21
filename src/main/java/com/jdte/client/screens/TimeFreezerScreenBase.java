package com.jdte.client.screens;

import com.direwolf20.justdirethings.client.screens.basescreens.BaseMachineScreen;
import com.direwolf20.justdirethings.client.screens.widgets.GrayscaleButton;
import com.direwolf20.justdirethings.common.containers.basecontainers.BaseMachineContainer;
import com.jdte.JDTE;
import com.jdte.common.blockentities.TimeFreezerBE;
import com.jdte.common.network.data.TimeFreezerPayload;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;
import net.neoforged.neoforge.network.PacketDistributor;

public abstract class TimeFreezerScreenBase<T extends BaseMachineContainer> extends BaseMachineScreen<T> {
    private static final ResourceLocation BUTTON_BG =
            ResourceLocation.fromNamespaceAndPath("justdirethings", "textures/gui/buttons/blankbutton.png");
    private static final ResourceLocation TIME_ICON = JDTE.id("textures/gui/time_freeze.png");
    private static final ResourceLocation WEATHER_ICON = JDTE.id("textures/gui/weather_freeze.png");

    private boolean timeFreezeEnabled = true;
    private boolean weatherFreezeEnabled = true;
    private GrayscaleButton timeButton;
    private GrayscaleButton weatherButton;

    public GrayscaleButton weatherButton() { return weatherButton; }

    protected TimeFreezerScreenBase(T container, Inventory inv, Component name) {
        super(container, inv, name);
        if (baseMachineBE instanceof TimeFreezerBE freezer) {
            timeFreezeEnabled = freezer.isTimeFreezeEnabled();
            weatherFreezeEnabled = freezer.isWeatherFreezeEnabled();
        }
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
        int centerX = leftPos + 88;
        int buttonY = topSectionTop + 40;
        timeButton = addRenderableWidget(framedToggle(centerX - 24, buttonY, TIME_ICON,
                Component.translatable("jdte.screen.time_freezer.time.enabled"),
                Component.translatable("jdte.screen.time_freezer.time.disabled"),
                timeFreezeEnabled, () -> {
                    timeFreezeEnabled = !timeFreezeEnabled;
                    timeButton.toggleActive();
                    sendSettings();
                }));
        weatherButton = addRenderableWidget(framedToggle(centerX + 8, buttonY, WEATHER_ICON,
                Component.translatable("jdte.screen.time_freezer.weather.enabled"),
                Component.translatable("jdte.screen.time_freezer.weather.disabled"),
                weatherFreezeEnabled, () -> {
                    weatherFreezeEnabled = !weatherFreezeEnabled;
                    weatherButton.toggleActive();
                    sendSettings();
                }));
    }

    @Override
    protected void renderBg(GuiGraphics graphics, float partialTicks, int mouseX, int mouseY) {
        super.renderBg(graphics, partialTicks, mouseX, mouseY);
        int centerX = leftPos + 88;
        int ledY = topSectionTop + 58;
        drawLed(graphics, centerX - 18, ledY, timeFreezeEnabled);
        drawLed(graphics, centerX + 14, ledY, weatherFreezeEnabled);
    }

    private static void drawLed(GuiGraphics graphics, int x, int y, boolean on) {
        graphics.fill(x - 1, y - 1, x + 5, y + 3, 0xFF373737);
        graphics.fill(x, y, x + 4, y + 2, on ? 0xFF38D4FF : 0xFF5A5E66);
        if (on) {
            graphics.fill(x, y, x + 2, y + 1, 0xFFB8F8FF);
        }
    }

    private void sendSettings() {
        PacketDistributor.sendToServer(new TimeFreezerPayload(timeFreezeEnabled, weatherFreezeEnabled));
    }

    /** 时间定格器不依赖 JDT 的 tick 速度设置，隐藏无关按钮。 */
    @Override
    public void addTickSpeedButton() {
    }

    @Override
    public void setTopSection() {
        extraWidth = 60;
        extraHeight = 0;
    }

    @Override
    public int getFluidBarOffset() {
        return 204;
    }
}
