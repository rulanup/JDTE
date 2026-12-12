package com.jdte.mixin;

import com.direwolf20.justdirethings.common.blockentities.GeneratorFluidT1BE;
import com.jdte.common.items.GeneratorUpgradeHelper;
import com.jdte.common.upgrades.UpgradeHelper;
import com.jdte.setup.JDTEConfig;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(GeneratorFluidT1BE.class)
public abstract class GeneratorFluidUpgradeMixin {
    @Inject(method = "doGenerate", at = @At("HEAD"), cancellable = true)
    private void jdte$generatorUpgradeFluid(CallbackInfo ci) {
        GeneratorFluidT1BE generator = (GeneratorFluidT1BE) (Object) this;
        if (!UpgradeHelper.hasGeneratorUpgrade(generator)) {
            return;
        }
        if (!generator.isActiveRedstone() || generator.getFluidStack().isEmpty()) {
            ci.cancel();
            return;
        }
        int generated = GeneratorUpgradeHelper.upgradedOutput(generator.getFePerFuelTick());
        if (generated == 0 || generator.insertEnergy(generated, true) != generated) {
            ci.cancel();
            return;
        }
        int fuelCost = JDTEConfig.COMMON.generatorUpgradeFluidCost.get();
        if (generator.getFluidStack().getAmount() < fuelCost) {
            ci.cancel();
            return;
        }
        generator.getFluidTank().drain(fuelCost, IFluidHandler.FluidAction.EXECUTE);
        generator.insertEnergy(generated, false);
        generator.setChanged();
        ci.cancel();
    }

    @Inject(method = "getFEOutputPerTick", at = @At("RETURN"), cancellable = true)
    private void jdte$generatorUpgradeOutput(CallbackInfoReturnable<Integer> cir) {
        if (UpgradeHelper.hasGeneratorUpgrade((GeneratorFluidT1BE) (Object) this)) {
            cir.setReturnValue(GeneratorUpgradeHelper.upgradedOutput(cir.getReturnValue()));
        }
    }
}
