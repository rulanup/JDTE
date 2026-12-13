package com.jdte.mixin;

import com.jdte.client.renderers.CamouflageModel;
import com.jdte.client.renderers.CamouflageSection;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;
import com.llamalad7.mixinextras.sugar.Share;
import com.llamalad7.mixinextras.sugar.ref.LocalRef;
import net.minecraft.client.renderer.chunk.RenderChunkRegion;
import net.minecraft.client.renderer.chunk.SectionCompiler;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.SectionPos;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.client.model.data.ModelData;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(SectionCompiler.class)
public abstract class CamouflageSectionMixin {
    @Unique
    private static final String jdte$COMPILE = "compile(Lnet/minecraft/core/SectionPos;Lnet/minecraft/client/renderer/chunk/RenderChunkRegion;"
            + "Lcom/mojang/blaze3d/vertex/VertexSorting;Lnet/minecraft/client/renderer/SectionBufferBuilderPack;"
            + "Ljava/util/List;)Lnet/minecraft/client/renderer/chunk/SectionCompiler$Results;";

    @ModifyExpressionValue(method = jdte$COMPILE, require = 1, at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/level/block/state/BlockState;getFluidState()Lnet/minecraft/world/level/material/FluidState;"))
    private net.minecraft.world.level.material.FluidState jdte$gate(net.minecraft.world.level.material.FluidState original,
            @Local(argsOnly = true) RenderChunkRegion region, @Local(ordinal = 2) BlockPos pos, @Local BlockState state) {
        return state.getBlock() instanceof com.jdte.common.blocks.TideGateBlock ? region.getFluidState(pos) : original;
    }

    @Inject(method = jdte$COMPILE, at = @At("HEAD"), require = 1)
    private void jdte$collectPaint(CallbackInfoReturnable<SectionCompiler.Results> ci,
            @Local(argsOnly = true) SectionPos section, @Share("paint") LocalRef<CamouflageSection> paint) {
        paint.set(CamouflageSection.collect(section));
    }

    @ModifyExpressionValue(method = jdte$COMPILE, require = 1, at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/renderer/block/BlockRenderDispatcher;getBlockModel(Lnet/minecraft/world/level/block/state/BlockState;)Lnet/minecraft/client/resources/model/BakedModel;"))
    private BakedModel jdte$paintedModel(BakedModel model, @Local(argsOnly = true) RenderChunkRegion region,
            @Local(ordinal = 2) BlockPos pos, @Local BlockState state,
            @Share("paint") LocalRef<CamouflageSection> paint) {
        return paint.get() == null ? model : CamouflageModel.wrap(model, state, pos, region, paint.get().material(pos));
    }

    @ModifyExpressionValue(method = jdte$COMPILE, require = 1, at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/resources/model/BakedModel;getModelData(Lnet/minecraft/world/level/BlockAndTintGetter;"
                    + "Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/block/state/BlockState;"
                    + "Lnet/neoforged/neoforge/client/model/data/ModelData;)Lnet/neoforged/neoforge/client/model/data/ModelData;"))
    private ModelData jdte$exposeFaces(ModelData data, @Local(ordinal = 2) BlockPos pos,
            @Share("paint") LocalRef<CamouflageSection> paint) {
        return paint.get() == null ? data : paint.get().withVisibility(pos, data);
    }
}
