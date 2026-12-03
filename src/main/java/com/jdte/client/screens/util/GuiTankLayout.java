package com.jdte.client.screens.util;

/**
 * Implemented by machine screens that draw their own fluid tanks. Each entry is {@code {x, y, width, height}}
 * relative to guiLeft / guiTop, in {@link com.jdte.common.utils.MachineGuiTanks#tanks} order, so the tanks can
 * be clicked with a bucket or other fluid container.
 */
public interface GuiTankLayout {
    int[][] getGuiTankAreas();

    static int[] bar(int x, int y) {
        return new int[]{x, y, 18, 72};
    }
}
