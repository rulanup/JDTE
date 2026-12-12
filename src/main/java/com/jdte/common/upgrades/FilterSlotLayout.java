package com.jdte.common.upgrades;

public interface FilterSlotLayout {
    int PAGE_SIZE = 9;

    int jdte$baseFilterSlots();
    void jdte$resizeFilterSlots(int size);
}
