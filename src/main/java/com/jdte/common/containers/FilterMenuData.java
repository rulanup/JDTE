package com.jdte.common.containers;

import com.direwolf20.justdirethings.common.blockentities.basebe.BaseMachineBE;
import com.direwolf20.justdirethings.common.containers.handlers.FilterBasicHandler;
import com.jdte.common.upgrades.FilterSlotLayout;
import com.jdte.common.upgrades.UpgradeHelper;
import net.minecraft.world.inventory.ContainerData;

/** The server supplies the active count even when the client uses a different common config. */
public final class FilterMenuData implements ContainerData {
    private final BaseMachineBE machine;
    private final FilterBasicHandler handler;
    private final int baseSlots;
    private int receivedSlots = -1;

    public FilterMenuData(BaseMachineBE machine, FilterBasicHandler handler) {
        this.machine = machine;
        this.handler = handler;
        baseSlots = UpgradeHelper.getBaseFilterSlots(handler);
    }

    @Override
    public int get(int index) {
        int active = receivedSlots >= 0 ? receivedSlots : UpgradeHelper.getActiveFilterSlots(machine, baseSlots);
        if (active > handler.getSlots()) ((FilterSlotLayout) handler).jdte$resizeFilterSlots(active);
        return active;
    }

    @Override
    public void set(int index, int value) {
        receivedSlots = value;
        if (value > handler.getSlots()) ((FilterSlotLayout) handler).jdte$resizeFilterSlots(value);
    }

    @Override public int getCount() { return 1; }
}
