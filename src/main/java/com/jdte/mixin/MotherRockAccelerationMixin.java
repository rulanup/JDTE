package com.jdte.mixin;

import com.direwolf20.justdirethings.util.MiscTools;
import com.jdte.common.acceleration.MotherRockAccelerationHelper;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import net.minecraft.world.level.block.entity.BlockEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

@Mixin(MiscTools.class)
public abstract class MotherRockAccelerationMixin {
    // Route both checks through JDT's own random-tick path, including its deny tag and rate.
    @ModifyVariable(method = "isValidTickAccelBlock", at = @At("HEAD"), argsOnly = true, require = 1)
    private static BlockEntity jdte$validateMotherRock(BlockEntity entity) {
        return MotherRockAccelerationHelper.growsByRandomTick(entity) ? null : entity;
    }

    @ModifyExpressionValue(method = "doExtraTicks", require = 1, at = @At(value = "INVOKE",
            target = "Lnet/minecraft/server/level/ServerLevel;getBlockEntity(Lnet/minecraft/core/BlockPos;)Lnet/minecraft/world/level/block/entity/BlockEntity;"))
    private static BlockEntity jdte$tickMotherRock(BlockEntity entity) {
        return MotherRockAccelerationHelper.growsByRandomTick(entity) ? null : entity;
    }
}
