package com.jdte.mixin;

import com.jdte.client.renderers.CamouflageModel;
import com.jdte.common.manager.EntitySuppressorManager;
import com.llamalad7.mixinextras.sugar.Local;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderDispatcher;
import net.minecraft.world.level.block.entity.BlockEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(BlockEntityRenderDispatcher.class)
public abstract class BlockEntityRenderDispatcherMixin {
    @ModifyVariable(method = "setupAndRender", at = @At("HEAD"), argsOnly = true)
    private static MultiBufferSource jdte$coatAnimatedHost(MultiBufferSource source,
            @Local(argsOnly = true) BlockEntity entity) {
        return CamouflageModel.entitySurface(entity, source);
    }

    @Inject(
            method = "render(Lnet/minecraft/world/level/block/entity/BlockEntity;FLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;)V",
            at = @At("HEAD"), cancellable = true)
    private void jdte$suppressBlockEntityRender(BlockEntity blockEntity, float partialTick,
                                                PoseStack poseStack, MultiBufferSource bufferSource,
                                                CallbackInfo ci) {
        if (EntitySuppressorManager.shouldSuppressBlockEntityRender(blockEntity)) {
            ci.cancel();
        }
    }
}
