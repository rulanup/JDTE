package com.jdte.mixin;

import com.jdte.client.renderers.CamouflageSection;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.client.renderer.block.ModelBlockRenderer;
import net.minecraft.core.Direction;
import net.neoforged.neoforge.client.model.data.ModelData;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(ModelBlockRenderer.class)
public abstract class CamouflageFaceMixin {
    @Unique
    private static final String jdte$TESSELATE_ARGS = "(Lnet/minecraft/world/level/BlockAndTintGetter;"
            + "Lnet/minecraft/client/resources/model/BakedModel;Lnet/minecraft/world/level/block/state/BlockState;"
            + "Lnet/minecraft/core/BlockPos;Lcom/mojang/blaze3d/vertex/PoseStack;Lcom/mojang/blaze3d/vertex/VertexConsumer;"
            + "ZLnet/minecraft/util/RandomSource;JILnet/neoforged/neoforge/client/model/data/ModelData;"
            + "Lnet/minecraft/client/renderer/RenderType;)V";

    @ModifyExpressionValue(method = {"tesselateWithAO" + jdte$TESSELATE_ARGS, "tesselateWithoutAO" + jdte$TESSELATE_ARGS},
            require = 2, at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/block/Block;shouldRenderFace("
                    + "Lnet/minecraft/world/level/block/state/BlockState;Lnet/minecraft/world/level/BlockGetter;"
                    + "Lnet/minecraft/core/BlockPos;Lnet/minecraft/core/Direction;Lnet/minecraft/core/BlockPos;)Z"))
    private boolean jdte$showThroughCoating(boolean visible, @Local Direction face, @Local(argsOnly = true) ModelData data) {
        return visible || data != ModelData.EMPTY && CamouflageSection.exposes(data, face);
    }
}
