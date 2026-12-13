package com.jdte.client.renderers;

import com.jdte.common.blocks.PhaseBlock;
import com.jdte.setup.JDTEBlocks;
import java.util.List;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.block.BlockModelShaper;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.level.BlockAndTintGetter;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.client.event.ModelEvent;
import net.neoforged.neoforge.client.model.BakedModelWrapper;
import net.neoforged.neoforge.client.model.IQuadTransformer;
import net.neoforged.neoforge.client.model.data.ModelData;
import net.neoforged.neoforge.client.model.data.ModelProperty;
import org.jetbrains.annotations.Nullable;

/** Six neighbor bits per mesh, four in-plane bits per cube face. */
public final class ConnectedPhaseModel extends BakedModelWrapper<BakedModel> {
    private static final Direction[] SIDES = Direction.values();
    private static final ModelProperty<Integer> LINKS = new ModelProperty<>();
    private static final ModelData[] MASKS = new ModelData[64];
    static {
        for (int i = 0; i < MASKS.length; i++) MASKS[i] = ModelData.builder().with(LINKS, i).build();
    }
    private final ConcurrentHashMap<Integer, List<BakedQuad>> variants = new ConcurrentHashMap<>();

    private ConnectedPhaseModel(BakedModel model) {
        super(model);
    }

    public static void install(ModelEvent.ModifyBakingResult event) {
        var cache = new java.util.IdentityHashMap<BakedModel, ConnectedPhaseModel>();
        for (var block : List.of(JDTEBlocks.PHASE_BLOCK.get(), JDTEBlocks.TIDE_GATE.get())) {
            for (var state : block.getStateDefinition().getPossibleStates()) {
                event.getModels().computeIfPresent(BlockModelShaper.stateToModelLocation(state),
                        (id, model) -> cache.computeIfAbsent(model, ConnectedPhaseModel::new));
            }
        }
    }

    @Override
    public ModelData getModelData(BlockAndTintGetter level, BlockPos pos, BlockState state, ModelData data) {
        int mask = 0;
        var cursor = new BlockPos.MutableBlockPos();
        for (var side : SIDES) {
            var adjacent = level.getBlockState(cursor.setWithOffset(pos, side));
            if (adjacent.is(state.getBlock()) && adjacent.getValue(PhaseBlock.OPEN) == state.getValue(PhaseBlock.OPEN)) {
                mask |= 1 << side.ordinal();
            }
        }
        var base = originalModel.getModelData(level, pos, state, data);
        return base == ModelData.EMPTY ? MASKS[mask] : base.derive().with(LINKS, mask).build();
    }

    private static int tile(int links, Direction face) {
        boolean flat = face.getAxis().isVertical();
        Direction right = flat ? Direction.EAST : face.getCounterClockWise();
        Direction top = flat ? (face == Direction.UP ? Direction.NORTH : Direction.SOUTH) : Direction.UP;
        return bit(links, top) | bit(links, right) << 1 | bit(links, top.getOpposite()) << 2
                | bit(links, right.getOpposite()) << 3;
    }

    private static int bit(int links, Direction direction) {
        return (links >>> direction.ordinal()) & 1;
    }

    @Override
    public List<BakedQuad> getQuads(@Nullable BlockState state, @Nullable Direction side, RandomSource random,
                                    ModelData data, @Nullable RenderType layer) {
        var original = originalModel.getQuads(state, side, random, data, layer);
        var links = data.get(LINKS);
        if (links == null || side == null || original.size() != 1) return original;
        int tile = tile(links, side);
        if (tile == 0) return original;
        int key = side.ordinal() * 16 + tile;
        var cached = variants.get(key);
        return cached != null ? cached : variants.computeIfAbsent(key, ignored -> connect(original, tile));
    }

    private static List<BakedQuad> connect(List<BakedQuad> original, int tile) {
        var quad = original.getFirst();
        var old = quad.getSprite();
        var name = old.contents().name().withSuffix("_connected");
        var sprite = Minecraft.getInstance().getTextureAtlas(InventoryMenu.BLOCK_ATLAS).apply(name);
        if (!sprite.contents().name().equals(name)) return original;
        int[] vertices = quad.getVertices().clone();
        for (int index = IQuadTransformer.UV0; index < vertices.length; index += IQuadTransformer.STRIDE) {
            float u = Mth.inverseLerp(Float.intBitsToFloat(vertices[index]), old.getU0(), old.getU1());
            float v = Mth.inverseLerp(Float.intBitsToFloat(vertices[index + 1]), old.getV0(), old.getV1());
            vertices[index] = Float.floatToRawIntBits(sprite.getU(((tile & 3) + u) * .25F));
            vertices[index + 1] = Float.floatToRawIntBits(sprite.getV(((tile >> 2) + v) * .25F));
        }
        return List.of(new BakedQuad(vertices, quad.getTintIndex(), quad.getDirection(), sprite, quad.isShade(),
                quad.hasAmbientOcclusion()));
    }
}
