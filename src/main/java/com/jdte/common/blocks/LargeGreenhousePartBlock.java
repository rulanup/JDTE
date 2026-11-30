package com.jdte.common.blocks;

import com.jdte.common.blockentities.LargeGreenhouseBE;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.util.RandomSource;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;

import java.util.Locale;

public class LargeGreenhousePartBlock extends MultiblockPartBlock {
    public static final EnumProperty<LayerPart> LAYER = EnumProperty.create("layer_part", LayerPart.class);
    /** Night lamps on: shows the warm glow overlay and lights the surroundings. */
    public static final BooleanProperty LIT = BlockStateProperties.LIT;
    /** Greenhouse working: shows the animated sprinkler mist overlay. */
    public static final BooleanProperty SPRAYING = BooleanProperty.create("spraying");

    public LargeGreenhousePartBlock() {
        super(Properties.of().sound(SoundType.GLASS).strength(3.0F)
                .lightLevel(state -> state.getValue(LIT) && isLampCell(state) ? 15 : 0));
        registerDefaultState(defaultBlockState()
                .setValue(FACING, Direction.NORTH)
                .setValue(X, HorizontalPart.CENTER)
                .setValue(DEPTH, DepthPart.FRONT)
                .setValue(LAYER, LayerPart.BASE)
                .setValue(LIT, false)
                .setValue(SPRAYING, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, X, DEPTH, LAYER, LIT, SPRAYING);
    }

    @Override
    public MultiblockStructure structure() {
        return LargeGreenhouseStructure.SHAPE;
    }

    @Override
    public int layer(BlockState state) {
        return state.getValue(LAYER).offset();
    }

    @Override
    public BlockState withLayer(BlockState state, int layer) {
        return state.setValue(LAYER, LayerPart.fromOffset(layer));
    }

    public LargeGreenhouseBE getController(Level level, BlockPos pos, BlockState state) {
        return getControllerEntity(level, pos, state) instanceof LargeGreenhouseBE controller ? controller : null;
    }

    /**
     * Client-only and called only for blocks near the player, so this costs
     * nothing when nobody watches. Each sprinkler drips onto its bed below.
     */
    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        if (!state.getValue(SPRAYING) || isLampCell(state) || random.nextInt(3) != 0) return;
        double x = pos.getX() + 0.5 + (random.nextDouble() - 0.5) * 0.5;
        double z = pos.getZ() + 0.5 + (random.nextDouble() - 0.5) * 0.5;
        level.addParticle(ParticleTypes.FALLING_WATER, x, pos.getY() + 0.02, z, 0.0, 0.0, 0.0);
    }

    /** The upper centre cell holds the pendant lamp, the only real light source. */
    public static boolean isLampCell(BlockState state) {
        return state.getValue(X) == HorizontalPart.CENTER && state.getValue(DEPTH) == DepthPart.MIDDLE
                && state.getValue(LAYER) == LayerPart.WALL;
    }

    public enum LayerPart implements StringRepresentable {
        BASE(0), WALL(1), ROOF(2);
        private final int offset;
        LayerPart(int offset) { this.offset = offset; }
        public int offset() { return offset; }
        public static LayerPart fromOffset(int offset) { return values()[offset]; }
        @Override public String getSerializedName() { return name().toLowerCase(Locale.ROOT); }
    }
}
