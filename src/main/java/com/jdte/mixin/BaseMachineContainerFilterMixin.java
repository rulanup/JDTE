package com.jdte.mixin;

import com.direwolf20.justdirethings.common.blockentities.basebe.BaseMachineBE;
import com.direwolf20.justdirethings.common.containers.basecontainers.BaseMachineContainer;
import com.direwolf20.justdirethings.common.containers.handlers.FilterBasicHandler;
import com.jdte.common.containers.DynamicFilterSlot;
import com.jdte.common.containers.FilterPageHolder;
import com.jdte.common.upgrades.UpgradeHelper;
import com.jdte.common.containers.FilterMenuData;
import com.jdte.common.upgrades.FilterSlotLayout;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(BaseMachineContainer.class)
public abstract class BaseMachineContainerFilterMixin implements FilterPageHolder {
    @Shadow public int FILTER_SLOTS;
    @Shadow public BaseMachineBE baseMachineBE;
    @Shadow public FilterBasicHandler filterHandler;

    @Unique
    public int jdte$filterPage = 0;

    @Unique private FilterMenuData jdte$filterData;

    @Override
    public int jdte$getActiveFilterSlots() {
        return jdte$filterData == null ? 0 : jdte$filterData.get(0);
    }

    @Override
    public int jdte$getFilterPage() {
        return jdte$filterPage;
    }

    @Override
    public void jdte$setFilterPage(int page) {
        jdte$filterPage = Math.clamp(page, 0, jdte$getLastFilterPage());
    }

    @Inject(method = "addFilterSlots()V", at = @At("HEAD"), cancellable = true)
    private void jdte$addExtraFilterSlots(CallbackInfo ci) {
        if (baseMachineBE == null || filterHandler == null) return;

        ci.cancel();

        int originalSlots = UpgradeHelper.getBaseFilterSlots(filterHandler);
        int totalSlots = UpgradeHelper.getMaxFilterSlots(originalSlots);
        int slotsPerPage = FilterSlotLayout.PAGE_SIZE;

        jdte$filterData = new FilterMenuData(baseMachineBE, filterHandler);
        ((AbstractContainerMenuInvoker) this).jdte$invokeAddDataSlots(jdte$filterData);
        ((FilterSlotLayout) filterHandler).jdte$resizeFilterSlots(totalSlots);
        UpgradeHelper.trimInactiveFilterSlots(baseMachineBE);
        FILTER_SLOTS = slotsPerPage;

        // Add a single row of paged filter slots at the JDT default position (8, 54)
        jdte$addDynamicFilterSlots(0, 8, 54, slotsPerPage, 18);
    }

    @Unique
    private void jdte$addDynamicFilterSlots(int startIndex, int x, int y, int amount, int dx) {
        for (int i = 0; i < amount; i++) {
            ((AbstractContainerMenuInvoker) this).jdte$invokeAddSlot(
                    new DynamicFilterSlot(filterHandler, i, x, y, (BaseMachineContainer) (Object) this));
            x += dx;
        }
    }
}
