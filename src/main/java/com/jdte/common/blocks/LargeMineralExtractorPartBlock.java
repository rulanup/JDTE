package com.jdte.common.blocks;

import com.jdte.common.blockentities.LargeMineralExtractorBE;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;

import java.util.Locale;

public class LargeMineralExtractorPartBlock extends MultiblockPartBlock {
    public static final EnumProperty<LayerPart> LAYER = EnumProperty.create("layer_part", LayerPart.class);

    /** Extractor drilling: shows the bore glow, spinning auger, moving belts and status lamps. */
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

    public enum LayerPart implements StringRepresentable {
        BASE(0), TOP(1);
        private final int offset;
        LayerPart(int offset) { this.offset = offset; }
        public int offset() { return offset; }
        public static LayerPart fromOffset(int offset) { return values()[offset]; }
        @Override public String getSerializedName() { return name().toLowerCase(Locale.ROOT); }
    }
}
