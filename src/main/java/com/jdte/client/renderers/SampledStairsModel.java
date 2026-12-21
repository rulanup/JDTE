package com.jdte.client.renderers;

import com.jdte.common.blockentities.SampledStairsBE;
import com.jdte.setup.JDTEBlocks;
import com.jdte.setup.JDTEDataComponents;
import com.mojang.blaze3d.vertex.PoseStack;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.block.BlockModelShaper;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.block.model.ItemOverrides;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.client.resources.model.ModelResourceLocation;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.client.event.ModelEvent;
import net.neoforged.neoforge.client.event.RegisterColorHandlersEvent;
import net.neoforged.neoforge.client.model.BakedModelWrapper;
import net.neoforged.neoforge.client.model.IQuadTransformer;
import net.neoforged.neoforge.client.model.data.ModelData;
import org.jetbrains.annotations.Nullable;

public final class SampledStairsModel extends BakedModelWrapper<BakedModel> {
    private final ConcurrentHashMap<FaceKey, Optional<MaterialFace>> faces;
    private final ConcurrentHashMap<QuadKey, BakedQuad> quads = new ConcurrentHashMap<>();
    @Nullable
    private final ResourceLocation itemMaterial;

    private SampledStairsModel(BakedModel parent, ConcurrentHashMap<FaceKey, Optional<MaterialFace>> faces,
                               @Nullable ResourceLocation itemMaterial) {
        super(parent);
        this.faces = faces;
        this.itemMaterial = itemMaterial;
    }

    public static void install(ModelEvent.ModifyBakingResult event) {
        var block = JDTEBlocks.SAMPLED_STAIRS.get();
        var faces = new ConcurrentHashMap<FaceKey, Optional<MaterialFace>>();
        for (BlockState state : block.getStateDefinition().getPossibleStates()) {
            event.getModels().computeIfPresent(BlockModelShaper.stateToModelLocation(state),
                    (id, model) -> new SampledStairsModel(model, faces, null));
        }
        var item = ModelResourceLocation.inventory(BuiltInRegistries.BLOCK.getKey(block));
        event.getModels().computeIfPresent(item, (id, model) -> {
            var variants = new ConcurrentHashMap<ResourceLocation, BakedModel>();
            var overrides = new ItemOverrides() {
                @Override
                public BakedModel resolve(BakedModel original, ItemStack stack, @Nullable ClientLevel level,
                                          @Nullable LivingEntity entity, int seed) {
                    var material = stack.get(JDTEDataComponents.BUILDING_SAMPLE.get());
                    return material == null ? model : variants.computeIfAbsent(material,
                            sample -> new SampledStairsModel(model, faces, sample));
                }
            };
            return new BakedModelWrapper<>(model) {
                @Override
                public ItemOverrides getOverrides() {
                    return overrides;
                }
            };
        });
    }

    public static void registerBlockColor(RegisterColorHandlersEvent.Block event) {
        event.register((state, level, pos, tint) -> {
            ResourceLocation material = level != null && pos != null
                    && level.getBlockEntity(pos) instanceof SampledStairsBE stairs ? stairs.sample() : null;
            BlockState source = source(material);
            return source == null ? -1 : event.getBlockColors().getColor(source, level, pos, tint);
        }, JDTEBlocks.SAMPLED_STAIRS.get());
    }

    public static void registerItemColor(RegisterColorHandlersEvent.Item event) {
        event.register((stack, tint) -> {
            BlockState source = source(stack.get(JDTEDataComponents.BUILDING_SAMPLE.get()));
            return source == null ? -1 : Minecraft.getInstance().getBlockColors().getColor(source, null, null, tint);
        }, JDTEBlocks.SAMPLED_STAIRS.get());
    }

    @Override
    public BakedModel applyTransform(ItemDisplayContext context, PoseStack pose, boolean leftHand) {
        originalModel.applyTransform(context, pose, leftHand);
        return this;
    }

    @Override
    public List<BakedQuad> getQuads(@Nullable BlockState state, @Nullable Direction side, RandomSource random) {
        return retexture(originalModel.getQuads(state, side, random, ModelData.EMPTY, null), itemMaterial);
    }

    @Override
    public List<BakedQuad> getQuads(@Nullable BlockState state, @Nullable Direction side, RandomSource random,
                                   ModelData data, @Nullable RenderType renderType) {
        var material = itemMaterial != null ? itemMaterial : data.get(SampledStairsBE.MATERIAL);
        return retexture(originalModel.getQuads(state, side, random, data, renderType), material);
    }

    @Override
    public TextureAtlasSprite getParticleIcon(ModelData data) {
        ResourceLocation material = data.get(SampledStairsBE.MATERIAL);
        if (material != null) {
            var face = faces.computeIfAbsent(new FaceKey(material, Direction.UP), SampledStairsModel::findFace);
            if (face.isPresent()) return face.orElseThrow().sprite();
        }
        return originalModel.getParticleIcon(data);
    }

    private List<BakedQuad> retexture(List<BakedQuad> source, @Nullable ResourceLocation material) {
        if (material == null || source.isEmpty()) {
            return source;
        }
        return source.stream().map(quad -> quads.computeIfAbsent(new QuadKey(material, quad), key ->
                faces.computeIfAbsent(new FaceKey(key.material(), quad.getDirection()), SampledStairsModel::findFace)
                        .map(face -> retexture(quad, face)).orElse(quad))).toList();
    }

    static BakedQuad retexture(BakedQuad quad, MaterialFace face) {
        TextureAtlasSprite old = quad.getSprite();
        TextureAtlasSprite replacement = face.sprite();
        int[] vertices = quad.getVertices().clone();
        for (int index = IQuadTransformer.UV0; index < vertices.length; index += IQuadTransformer.STRIDE) {
            float u = Mth.inverseLerp(Float.intBitsToFloat(vertices[index]), old.getU0(), old.getU1());
            float v = Mth.inverseLerp(Float.intBitsToFloat(vertices[index + 1]), old.getV0(), old.getV1());
            vertices[index] = Float.floatToRawIntBits(Mth.lerp(u, replacement.getU0(), replacement.getU1()));
            vertices[index + 1] = Float.floatToRawIntBits(Mth.lerp(v, replacement.getV0(), replacement.getV1()));
        }
        return new BakedQuad(vertices, face.tint(), quad.getDirection(), replacement, quad.isShade(), quad.hasAmbientOcclusion());
    }

    private static Optional<MaterialFace> findFace(FaceKey key) {
        BlockState source = source(key.material());
        if (source == null) {
            return Optional.empty();
        }
        BakedModel model = Minecraft.getInstance().getBlockRenderer().getBlockModel(source);
        try {
            RandomSource random = RandomSource.create(0);
            var faceQuads = model.getQuads(source, key.side(), random, ModelData.EMPTY, null);
            if (!faceQuads.isEmpty()) {
                var quad = faceQuads.getFirst();
                return Optional.of(new MaterialFace(quad.getSprite(), quad.getTintIndex()));
            }
            for (BakedQuad quad : model.getQuads(source, null, random, ModelData.EMPTY, null)) {
                if (quad.getDirection() == key.side()) {
                    return Optional.of(new MaterialFace(quad.getSprite(), quad.getTintIndex()));
                }
            }
        } catch (RuntimeException ignored) {
            // Some modded models need world or model data to resolve their faces.
        }
        return Optional.of(new MaterialFace(model.getParticleIcon(ModelData.EMPTY), -1));
    }

    @Nullable
    private static BlockState source(@Nullable ResourceLocation material) {
        return material == null ? null : BuiltInRegistries.BLOCK.getOptional(material)
                .filter(block -> block != JDTEBlocks.SAMPLED_STAIRS.get())
                .map(block -> block.defaultBlockState()).orElse(null);
    }

    private record QuadKey(ResourceLocation material, BakedQuad quad) {
    }

    private record FaceKey(ResourceLocation material, Direction side) {
    }

    record MaterialFace(TextureAtlasSprite sprite, int tint) {
    }
}
