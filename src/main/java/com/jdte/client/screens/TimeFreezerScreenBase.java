package com.jdte.client.screens;

import com.direwolf20.justdirethings.client.screens.basescreens.BaseMachineScreen;
import com.direwolf20.justdirethings.common.containers.basecontainers.BaseMachineContainer;
import com.jdte.common.blockentities.TimeFreezerBE;
import com.jdte.common.network.data.TimeFreezerPayload;
import net.minecraft.client.gui.components.Button;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.neoforged.neoforge.network.PacketDistributor;

public abstract class TimeFreezerScreenBase<T extends BaseMachineContainer> extends BaseMachineScreen<T> {
    private boolean timeFreezeEnabled = true;
    private boolean weatherFreezeEnabled = true;
    private Button timeButton;
    private Button weatherButton;

    public Button weatherButton() { return weatherButton; }

    protected TimeFreezerScreenBase(T container, Inventory inv, Component name) {
        super(container, inv, name);
        if (baseMachineBE instanceof TimeFreezerBE freezer) {
            timeFreezeEnabled = freezer.isTimeFreezeEnabled();
            weatherFreezeEnabled = freezer.isWeatherFreezeEnabled();
        }
    }

    @Override
    public void init() {
        super.init();
        int centerX = leftPos + 88;
        int buttonY = topSectionTop + 38;
        timeButton = addRenderableWidget(Button.builder(timeLabel(), button -> {
                    timeFreezeEnabled = !timeFreezeEnabled;
                    updateButtons();
                    sendSettings();
                })
                .bounds(centerX - 76, buttonY, 70, 20)
                .tooltip(net.minecraft.client.gui.components.Tooltip.create(
                        Component.translatable("jdte.screen.time_freezer.time.toggle")))
                .build());
        weatherButton = addRenderableWidget(Button.builder(weatherLabel(), button -> {
                    weatherFreezeEnabled = !weatherFreezeEnabled;
                    updateButtons();
                    sendSettings();
                })
                .bounds(centerX + 6, buttonY, 70, 20)
                .tooltip(net.minecraft.client.gui.components.Tooltip.create(
                        Component.translatable("jdte.screen.time_freezer.weather.toggle")))
                .build());
    }

    private void updateButtons() {
        timeButton.setMessage(timeLabel());
        weatherButton.setMessage(weatherLabel());
    }

    private Component timeLabel() {
        return Component.translatable(timeFreezeEnabled
                ? "jdte.screen.time_freezer.time.enabled" : "jdte.screen.time_freezer.time.disabled");
    }

    private Component weatherLabel() {
        return Component.translatable(weatherFreezeEnabled
                ? "jdte.screen.time_freezer.weather.enabled" : "jdte.screen.time_freezer.weather.disabled");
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
