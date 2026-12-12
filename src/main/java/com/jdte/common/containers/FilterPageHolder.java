package com.jdte.common.containers;

public interface FilterPageHolder {
    default int jdte$getActiveFilterSlots() { return 0; }

    default int jdte$getLastFilterPage() {
        return Math.max(0, (jdte$getActiveFilterSlots() - 1) / com.jdte.common.upgrades.FilterSlotLayout.PAGE_SIZE);
    }

    int jdte$getFilterPage();
    void jdte$setFilterPage(int page);
}
