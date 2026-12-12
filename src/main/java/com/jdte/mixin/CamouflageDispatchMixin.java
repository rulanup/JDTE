package com.jdte.mixin;

import com.jdte.client.renderers.CamouflageModel;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.client.renderer.block.BlockRenderDispatcher;
import net.minecraft.client.resources.model.BakedModel;
import net.neoforged.neoforge.client.model.data.ModelData;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(BlockRenderDispatcher.class)
public abstract class CamouflageDispatchMixin {
    @ModifyExpressionValue(method = "renderBatched", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/renderer/block/BlockRenderDispatcher;getBlockModel(Lnet/minecraft/world/level/block/state/BlockState;)Lnet/minecraft/client/resources/model/BakedModel;"))
    private BakedModel jdte$renderSkin(BakedModel original, @Local(argsOnly = true) ModelData data) {
        var skin = data.get(CamouflageModel.MODEL);
        return skin == null ? original : skin;
    }
}
