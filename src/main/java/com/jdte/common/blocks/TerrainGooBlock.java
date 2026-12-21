package com.jdte.common.blocks;

import com.jdte.common.blockentities.TerrainGooBE;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BiomeTags;
import net.minecraft.util.RandomSource;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.phys.BlockHitResult;

public final class TerrainGooBlock extends Block implements EntityBlock {
    public static final EnumProperty<Habitat> HABITAT = EnumProperty.create("habitat", Habitat.class);

    public TerrainGooBlock() {
        super(Properties.of().strength(1.2F).sound(SoundType.SLIME_BLOCK));
        registerDefaultState(defaultBlockState().setValue(HABITAT, Habitat.BLANK));
    }

    public enum Habitat implements StringRepresentable {
        BLANK("blank"), FROST("frost"), REEF("reef"), MYCELIUM("mycelium");

        private final String name;

        Habitat(String name) { this.name = name; }

        public String getSerializedName() { return name; }

        public Component label() { return Component.translatable("jdte.habitat." + name); }

        public static Habitat sample(Holder<Biome> biome, BlockPos pos) {
            if (biome.is(BiomeTags.PRODUCES_CORALS_FROM_BONEMEAL)) return REEF;
            if (biome.is(Biomes.MUSHROOM_FIELDS)) return MYCELIUM;
            if (biome.value().getPrecipitationAt(pos) == Biome.Precipitation.SNOW) return FROST;
            return BLANK;
        }
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(HABITAT);
    }

    @Override
    protected void tick(BlockState state, ServerLevel level, BlockPos pos,
                        RandomSource random) {
        if (level.getBlockEntity(pos) instanceof TerrainGooBE goo) goo.infect(level);
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new TerrainGooBE(pos, state);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (player instanceof ServerPlayer observer) {
            if (level.getBlockEntity(pos) instanceof TerrainGooBE goo) goo.describe(observer);
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }
}
