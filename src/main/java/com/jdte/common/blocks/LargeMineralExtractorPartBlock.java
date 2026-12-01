package com.jdte.common.blocks;

import com.jdte.common.blockentities.LargeMineralExtractorBE;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.util.RandomSource;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;

import java.util.Locale;

public class LargeMineralExtractorPartBlock extends MultiblockPartBlock {
    public static final EnumProperty<LayerPart> LAYER = EnumProperty.create("layer_part", LayerPart.class);

    /** Extractor drilling: lights the lava in the bore, the motor vents and spins the drill. */
    public static final BooleanProperty RUNNING = BooleanProperty.create("running");

    public LargeMineralExtractorPartBlock() {
        super(Properties.of().sound(SoundType.METAL).strength(4.0F)
                .lightLevel(state -> state.getValue(RUNNING) ? 6 : 0));
        registerDefaultState(defaultBlockState()
                .setValue(FACING, Direction.NORTH)
                .setValue(X, HorizontalPart.CENTER)
                .setValue(DEPTH, DepthPart.FRONT)
                .setValue(LAYER, LayerPart.BASE)
                .setValue(RUNNING, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, X, DEPTH, LAYER, RUNNING);
    }

    @Override
    public MultiblockStructure structure() {
        return LargeMineralExtractorStructure.SHAPE;
    }

    @Override
    public int layer(BlockState state) {
        return state.getValue(LAYER).offset();
    }

    @Override
    public BlockState withLayer(BlockState state, int layer) {
        return state.setValue(LAYER, LayerPart.fromOffset(layer));
    }

    public LargeMineralExtractorBE getController(Level level, BlockPos pos, BlockState state) {
        return getControllerEntity(level, pos, state) instanceof LargeMineralExtractorBE controller ? controller : null;
    }

    /**
     * Client-only and called only for blocks near the player. While drilling, the bore cell
     * throws up a few rock chips and the odd spark around the drill bit.
     */
    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        if (!state.getValue(RUNNING) || !isBoreCell(state) || random.nextInt(2) != 0) return;
        double x = pos.getX() + 0.5 + (random.nextDouble() - 0.5) * 0.4;
        double z = pos.getZ() + 0.5 + (random.nextDouble() - 0.5) * 0.4;
        double y = pos.getY() + 0.45;
        level.addParticle(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.DEEPSLATE.defaultBlockState()),
                x, y, z, (random.nextDouble() - 0.5) * 0.1, 0.08, (random.nextDouble() - 0.5) * 0.1);
        if (random.nextInt(6) == 0) {
            level.addParticle(ParticleTypes.SMALL_FLAME, x, y, z, 0.0, 0.02, 0.0);
        }
    }

    /** The lower centre cell holds the bore and the drill bit. */
    public static boolean isBoreCell(BlockState state) {
        return state.getValue(X) == HorizontalPart.CENTER && state.getValue(DEPTH) == DepthPart.MIDDLE
                && state.getValue(LAYER) == LayerPart.BASE;
    }

    public enum LayerPart implements StringRepresentable {
        BASE(0), TOP(1);
        private final int offset;
        LayerPart(int offset) { this.offset = offset; }
        public int offset() { return offset; }
        public static LayerPart fromOffset(int offset) { return values()[offset]; }
        @Override public String getSerializedName() { return name().toLowerCase(Locale.ROOT); }
    }
}
