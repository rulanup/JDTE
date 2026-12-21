package com.jdte.mixin;

import com.direwolf20.justdirethings.common.containers.handlers.FilterBasicHandler;
import com.jdte.common.upgrades.FilterSlotLayout;
import net.minecraft.core.NonNullList;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.items.ItemStackHandler;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(FilterBasicHandler.class)
public abstract class FilterBasicHandlerMixin extends ItemStackHandler implements FilterSlotLayout {
    @Unique private int jdte$nativeSlotCount;

    @Inject(method = "<init>(I)V", at = @At("RETURN"))
    private void jdte$rememberNativeSize(int size, CallbackInfo ci) {
        jdte$nativeSlotCount = size;
    }

    @Override
    public int jdte$baseFilterSlots() {
        return jdte$nativeSlotCount;
    }

    @Override
    public void jdte$resizeFilterSlots(int size) {
        if (size == stacks.size()) return;
        var resized = NonNullList.withSize(size, ItemStack.EMPTY);
        for (int i = 0; i < Math.min(size, stacks.size()); i++) {
            resized.set(i, stacks.get(i));
        }
        stacks = resized;
    }
}
