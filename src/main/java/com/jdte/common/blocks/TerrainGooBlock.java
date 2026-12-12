package com.jdte.common.blocks;

import com.jdte.common.blockentities.TerrainGooBE;
import com.jdte.common.region.GooBoundaryHelper;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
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
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.phys.BlockHitResult;

public final class TerrainGooBlock extends Block implements EntityBlock {
    public static final EnumProperty<Habitat> HABITAT = EnumProperty.create("habitat", Habitat.class);
    public static final int RADIUS = 4;
    public static final int HEIGHT_RADIUS = 2;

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
        if (state.getValue(HABITAT) != Habitat.FROST) return;
        var biome = level.registryAccess().registryOrThrow(Registries.BIOME)
                .getHolderOrThrow(Biomes.SNOWY_PLAINS).value();
        int width = 2 * RADIUS + 1;
        int x = Math.floorMod(level.getGameTime() / 20 + pos.asLong(), width) - RADIUS;
        for (int y = -HEIGHT_RADIUS; y <= HEIGHT_RADIUS; y++) {
            for (int z = -RADIUS; z <= RADIUS; z++) {
                BlockPos water = pos.offset(x, y, z);
                if (level.hasChunksAt(water.offset(-1, 0, -1), water.offset(1, 0, 1))
                        && level.getBlockState(water).is(Blocks.WATER)
                        && level.getFluidState(water).isSource() && level.canSeeSky(water.above())
                        && biome.shouldFreeze(level, water)) {
                    level.setBlockAndUpdate(water, Blocks.ICE.defaultBlockState());
                }
            }
        }
        level.scheduleTick(pos, this, 20);
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new TerrainGooBE(pos, state);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (player instanceof ServerPlayer observer) {
            player.displayClientMessage(Component.translatable("jdte.terrain_goo.status", state.getValue(HABITAT).label()), true);
            GooBoundaryHelper.show(observer, pos, RADIUS, HEIGHT_RADIUS);
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }
}
