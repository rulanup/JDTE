package com.jdte.mixin;

import com.jdte.common.integrations.SophisticatedGooIntegration;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;

@Pseudo
@Mixin(targets = "net.p3pp3rf1y.sophisticatedcore.inventory.InventoryHandler", remap = false)
public abstract class SophisticatedGooExtractionMixin {
    @WrapOperation(method = "extractItemInternal(IIZ)Lnet/minecraft/world/item/ItemStack;", require = 0,
            at = @At(value = "INVOKE", target = "Lnet/minecraft/world/item/ItemStack;getMaxStackSize()I"))
    private int jdte$allowGooBatch(ItemStack stack, Operation<Integer> original) {
        return SophisticatedGooIntegration.extractionLimit(stack, original.call(stack));
    }
}
