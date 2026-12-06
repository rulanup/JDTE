package com.jdte.client.screens;

import com.jdte.common.containers.LargeGreenhouseContainer;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;

public class LargeGreenhouseScreen extends GreenhouseScreenBase<LargeGreenhouseContainer> {
    private static final Component SEED_TOOLTIP = Component.translatable("jdte.slot.large_greenhouse_seed");
    private static final Component OUTPUT_TOOLTIP = Component.translatable("jdte.slot.large_greenhouse_output");
    private static final Component MULTIPLIER_TOOLTIP = Component.translatable("jdte.screen.large_greenhouse.multiplier");

    public LargeGreenhouseScreen(LargeGreenhouseContainer container, Inventory inventory, Component title) {
        super(container, inventory, title);
    }

    @Override protected Component getSeedTooltip() { return SEED_TOOLTIP; }
    @Override protected Component getOutputTooltip() { return OUTPUT_TOOLTIP; }
    @Override protected Component getMultiplierTooltip() { return MULTIPLIER_TOOLTIP; }
}
