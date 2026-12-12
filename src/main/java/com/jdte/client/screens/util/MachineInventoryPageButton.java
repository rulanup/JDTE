package com.jdte.client.screens.util;

import com.jdte.common.containers.PagedMachineContainer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.Button;
import net.minecraft.network.chat.Component;

public final class MachineInventoryPageButton extends Button {
    private final PagedMachineContainer menu;

    public MachineInventoryPageButton(PagedMachineContainer menu, int x, int y) {
        super(x, y, 38, 12, Component.empty(), button ->
                Minecraft.getInstance().gameMode.handleInventoryButtonClick(menu.containerId, PagedMachineContainer.NEXT_PAGE),
                DEFAULT_NARRATION);
        this.menu = menu;
    }

    @Override
    public Component getMessage() {
        return Component.literal((menu.currentPage() + 1) + "/" + menu.pageCount() + " ›");
    }
}
