package com.jdte.client.renderers;

import com.jdte.common.blocks.CamouflageData;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import java.util.ArrayList;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.client.Minecraft;
import net.minecraft.client.color.block.BlockColors;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.Sheets;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.BlockAndTintGetter;
import net.minecraft.world.level.ColorResolver;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.lighting.LevelLightEngine;
import net.minecraft.world.level.material.FluidState;
import net.neoforged.neoforge.client.ChunkRenderTypeSet;
import net.neoforged.neoforge.client.model.BakedModelWrapper;
import net.neoforged.neoforge.client.model.IQuadTransformer;
import net.neoforged.neoforge.client.model.data.ModelData;
import net.neoforged.neoforge.client.model.data.ModelProperty;

/** Exists only while compiling a painted block into its chunk mesh. */
public final class CamouflageModel extends BakedModelWrapper<BakedModel> {
    public static final ModelProperty<CamouflageModel> MODEL = new ModelProperty<>();
    private final BakedModel skin;
    private final BlockState material;
    private final SkinView view;
    private final BlockPos pos;
    private final ModelData skinData;
    private final boolean cube;

    private CamouflageModel(BakedModel host, BlockState state, BlockState material, SkinView view, BlockPos pos) {
        super(host);
        this.material = material;
        this.view = view;
        this.pos = pos.immutable();
        skin = Minecraft.getInstance().getBlockRenderer().getBlockModel(material);
        skinData = sampleData(skin, view, pos, material);
        cube = state.isCollisionShapeFullBlock(view.delegate, pos) && material.isCollisionShapeFullBlock(view, pos)
                && state.isSolidRender(view.delegate, pos);
    }

    @Nullable
    private static BlockState material(BlockPos pos) {
        var level = Minecraft.getInstance().level;
        if (level == null) return null;
        var chunk = level.getChunkSource().getChunkNow(pos.getX() >> 4, pos.getZ() >> 4);
        var id = CamouflageData.at(chunk, pos);
        return id == null ? null : BuiltInRegistries.BLOCK.getOptional(id).map(b -> b.defaultBlockState()).orElse(null);
    }

    private static ModelData sampleData(BakedModel model, SkinView view, BlockPos pos, BlockState material) {
        try {
            return model.getModelData(view, pos, material, ModelData.EMPTY);
        } catch (RuntimeException missingSourceEntity) {
            // A sampled material has no source machine inventory or custom block entity.
            return ModelData.EMPTY;
        }
    }

    public static MultiBufferSource entitySurface(BlockEntity entity,
            MultiBufferSource original) {
        if (entity.getBlockState().getRenderShape() != RenderShape.ENTITYBLOCK_ANIMATED) return original;
        var state = material(entity.getBlockPos());
        if (state == null) return original;
        var model = Minecraft.getInstance().getBlockRenderer().getBlockModel(state);
        var data = sampleData(model, new SkinView(entity.getLevel()), entity.getBlockPos(), state);
        TextureAtlasSprite sprite;
        try {
            sprite = model.getParticleIcon(data);
        } catch (RuntimeException missingSourceData) {
            sprite = model.getParticleIcon(ModelData.EMPTY);
        }
        final var selected = sprite;
        return layer -> layer.format() == DefaultVertexFormat.NEW_ENTITY
                ? selected.wrap(original.getBuffer(Sheets.cutoutBlockSheet())) : original.getBuffer(layer);
    }

    public static void dirtySection(LevelChunk chunk, int section) {
        Minecraft.getInstance().levelRenderer.setSectionDirtyWithNeighbors(chunk.getPos().x, section, chunk.getPos().z);
    }

    public static BakedModel wrap(BakedModel model, BlockState state, BlockPos pos, BlockAndTintGetter region,
                                  ResourceLocation id) {
        if (id == null) return model;
        return BuiltInRegistries.BLOCK.getOptional(id).<BakedModel>map(b ->
                new CamouflageModel(model, state, b.defaultBlockState(), new SkinView(region), pos)).orElse(model);
    }

    @Override
    public ModelData getModelData(BlockAndTintGetter level, BlockPos pos, BlockState state, ModelData data) {
        return originalModel.getModelData(level, pos, state, data).derive().with(MODEL, this).build();
    }

    @Override
    public ChunkRenderTypeSet getRenderTypes(BlockState state, RandomSource random, ModelData data) {
        try {
            return skin.getRenderTypes(material, random, skinData);
        } catch (RuntimeException missingSourceData) {
            return originalModel.getRenderTypes(state, random, data);
        }
    }

    @Override
    public List<BakedQuad> getQuads(@Nullable BlockState state, @Nullable Direction side, RandomSource random,
                                     ModelData data, @Nullable RenderType layer) {
        try {
            return paintedQuads(state, side, random, data, layer);
        } catch (RuntimeException missingSourceData) {
            var sprite = skin.getParticleIcon(ModelData.EMPTY);
            return originalModel.getQuads(state, side, random, data, null).stream()
                    .map(q -> SampledStairsModel.retexture(q, new SampledStairsModel.MaterialFace(sprite, -1))).toList();
        }
    }

    private List<BakedQuad> paintedQuads(BlockState state, Direction side, RandomSource random, ModelData data, RenderType layer) {
        var faces = originalModel.getQuads(state, side, random, data, null);
        if (faces.isEmpty()) return faces;
        if (cube && side != null && faces.size() == 1 && CamouflageFaceHelper.fullFace(faces.getFirst())) {
            var tiles = skin.getQuads(material, side, random, skinData, layer);
            if (!tiles.isEmpty()) return tiles.stream().map(this::tint).toList();
        }
        var result = new ArrayList<BakedQuad>(faces.size());
        for (var face : faces) {
            var variants = skin.getQuads(material, face.getDirection(), RandomSource.create(pos.asLong()), skinData, layer);
            if (variants.isEmpty()) variants = skin.getQuads(material, null, RandomSource.create(pos.asLong()), skinData, layer)
                    .stream().filter(q -> q.getDirection() == face.getDirection()).toList();
            if (!variants.isEmpty() && CamouflageFaceHelper.project(face, variants, result, this::tint)) continue;
            var sprite = variants.isEmpty() ? skin.getParticleIcon(skinData) : variants.getFirst().getSprite();
            int tint = variants.isEmpty() ? -1 : variants.getFirst().getTintIndex();
            result.add(tint(SampledStairsModel.retexture(face, new SampledStairsModel.MaterialFace(sprite, tint))));
        }
        return result;
    }

    private BakedQuad tint(BakedQuad quad) {
        if (!quad.isTinted()) return quad;
        BlockColors colors = Minecraft.getInstance().getBlockColors();
        int rgb = colors.getColor(material, view, pos, quad.getTintIndex());
        int[] vertices = quad.getVertices().clone();
        for (int i = IQuadTransformer.COLOR; i < vertices.length; i += IQuadTransformer.STRIDE) {
            int c = vertices[i];
            vertices[i] = (c & 0xff000000) | ((c & 255) * ((rgb >> 16) & 255) / 255)
                    | ((((c >> 8) & 255) * ((rgb >> 8) & 255) / 255) << 8)
                    | ((((c >> 16) & 255) * (rgb & 255) / 255) << 16);
        }
        return new BakedQuad(vertices, -1, quad.getDirection(), quad.getSprite(), quad.isShade(), quad.hasAmbientOcclusion());
    }

    private record SkinView(BlockAndTintGetter delegate) implements BlockAndTintGetter {
        public BlockState getBlockState(BlockPos p) {
            BlockState skin = material(p);
            return skin != null ? skin : delegate.getBlockState(p);
        }
        public FluidState getFluidState(BlockPos p) { return delegate.getFluidState(p); }
        public BlockEntity getBlockEntity(BlockPos p) {
            return material(p) == null ? delegate.getBlockEntity(p) : null;
        }
        public float getShade(Direction dir, boolean shade) { return delegate.getShade(dir, shade); }
        public LevelLightEngine getLightEngine() { return delegate.getLightEngine(); }
        public int getBlockTint(BlockPos p, ColorResolver resolver) { return delegate.getBlockTint(p, resolver); }
        public int getHeight() { return delegate.getHeight(); }
        public int getMinBuildHeight() { return delegate.getMinBuildHeight(); }
    }
}
