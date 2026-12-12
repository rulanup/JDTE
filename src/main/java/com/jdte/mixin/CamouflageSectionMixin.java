package com.jdte.mixin;

import com.jdte.client.renderers.CamouflageModel;
import com.jdte.common.blocks.CamouflageData;
import com.jdte.setup.JDTEAttachments;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;
import com.llamalad7.mixinextras.sugar.Share;
import com.llamalad7.mixinextras.sugar.ref.LocalBooleanRef;
import com.llamalad7.mixinextras.sugar.ref.LocalRef;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.chunk.RenderChunkRegion;
import net.minecraft.client.renderer.chunk.SectionCompiler;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(SectionCompiler.class)
public abstract class CamouflageSectionMixin {
    @ModifyExpressionValue(method = "compile(Lnet/minecraft/core/SectionPos;Lnet/minecraft/client/renderer/chunk/RenderChunkRegion;"
            + "Lcom/mojang/blaze3d/vertex/VertexSorting;Lnet/minecraft/client/renderer/SectionBufferBuilderPack;"
            + "Ljava/util/List;)Lnet/minecraft/client/renderer/chunk/SectionCompiler$Results;",
            require = 1, at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/renderer/block/BlockRenderDispatcher;getBlockModel(Lnet/minecraft/world/level/block/state/BlockState;)Lnet/minecraft/client/resources/model/BakedModel;"))
    private BakedModel jdte$paintedModel(BakedModel model, @Local(argsOnly = true) RenderChunkRegion region,
            @Local(ordinal = 2) BlockPos pos, @Local BlockState state,
            @Share("checked") LocalBooleanRef checked,
            @Share("paint") LocalRef<CamouflageData> paint) {
        if (!checked.get()) {
            checked.set(true);
            var level = Minecraft.getInstance().level;
            var chunk = level == null ? null : level.getChunkSource().getChunkNow(pos.getX() >> 4, pos.getZ() >> 4);
            if (chunk != null && chunk.hasData(JDTEAttachments.CAMOUFLAGE)) paint.set(chunk.getData(JDTEAttachments.CAMOUFLAGE));
        }
        return paint.get() == null ? model : CamouflageModel.wrap(model, state, pos, region, paint.get().material(pos));
    }
}
