package com.jdte.mixin;

import com.jdte.common.manager.GooLinkManager;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.core.Direction;
import net.neoforged.neoforge.capabilities.BlockCapabilityCache;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;

@Pseudo
@Mixin(targets = "mekanism.common.tile.component.TileComponentEjector", remap = false)
public abstract class MekanismGooEjectorMixin {
    // Only fill an empty neighbor lookup inside Mekanism's own item ejection pass.
    @WrapOperation(method = "outputItems", require = 0, at = @At(value = "INVOKE",
            target = "Lnet/neoforged/neoforge/capabilities/BlockCapabilityCache;getCapability()Ljava/lang/Object;"))
    private Object jdte$ejectToNetwork(BlockCapabilityCache<?, ?> cache, Operation<Object> original) {
        var neighbor = original.call(cache);
        if (neighbor != null || !(cache.context() instanceof Direction entry)) return neighbor;
        var source = cache.pos().relative(entry);
        var controller = GooLinkManager.controller(cache.level(), source);
        return controller == null ? null : controller.ejectionTarget(cache.level(), source, entry.getOpposite());
    }
}
