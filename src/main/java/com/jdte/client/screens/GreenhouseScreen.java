package com.jdte.client.screens;

import com.jdte.common.containers.GreenhouseContainer;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;

public class GreenhouseScreen extends GreenhouseScreenBase<GreenhouseContainer> {
    private static final Component SEED_TOOLTIP = Component.translatable("jdte.slot.greenhouse_seed");
    private static final Component OUTPUT_TOOLTIP = Component.translatable("jdte.slot.greenhouse_output");
    private static final Component MULTIPLIER_TOOLTIP = Component.translatable("jdte.screen.greenhouse.multiplier");

    public GreenhouseScreen(GreenhouseContainer container, Inventory inventory, Component title) {
        super(container, inventory, title);
    }

    @Override protected Component getSeedTooltip() { return SEED_TOOLTIP; }
    @Override protected Component getOutputTooltip() { return OUTPUT_TOOLTIP; }
    @Override protected Component getMultiplierTooltip() { return MULTIPLIER_TOOLTIP; }
}
