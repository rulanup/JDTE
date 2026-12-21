package com.jdte.common.worldgen;

import com.jdte.setup.JDTEStructures;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.NoiseColumn;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureType;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/** Terrain probes read generator noise only. No world access, chunk tickets or post-generation searches. */
public final class GelRuinsStructure extends Structure {
    public static final MapCodec<GelRuinsStructure> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
            settingsCodec(instance), GelRuinsVariant.CODEC.fieldOf("variant").forGetter(s -> s.variant)
    ).apply(instance, GelRuinsStructure::new));
    private final GelRuinsVariant variant;

    public GelRuinsStructure(StructureSettings settings, GelRuinsVariant variant) {
        super(settings);
        this.variant = variant;
    }

    @Override
    protected Optional<GenerationStub> findGenerationPoint(GenerationContext context) {
        int x = context.chunkPos().getMinBlockX() - 64;
        int z = context.chunkPos().getMinBlockZ() - 64;
        if (variant == GelRuinsVariant.END && (long) (x + 72) * (x + 72) + (long) (z + 72) * (z + 72) < 1200L * 1200) {
            return Optional.empty();
        }
        int floor = variant == GelRuinsVariant.NETHER ? netherFloor(context, x, z) : surfaceFloor(context, x, z);
        if (floor == Integer.MIN_VALUE || floor + GelRuinsPlan.MIN_Y < context.heightAccessor().getMinBuildHeight()
                || floor + GelRuinsPlan.MAX_Y >= context.heightAccessor().getMaxBuildHeight()) return Optional.empty();
        long seed = context.random().nextLong();
        return Optional.of(new GenerationStub(new BlockPos(x + 72, floor, z + 72), builder -> {
            for (int dz = 0; dz < 9; dz++) {
                for (int dx = 0; dx < 9; dx++) builder.addPiece(new GelRuinsPiece(x, floor, z, dx, dz, variant, seed));
            }
        }));
    }

    private int surfaceFloor(GenerationContext context, int x, int z) {
        int low = Integer.MAX_VALUE;
        int high = Integer.MIN_VALUE;
        // A 5 by 5 footprint sample rejects cliffs and small End islands before creating any pieces.
        for (int dz = 12; dz <= 132; dz += 30) {
            for (int dx = 12; dx <= 132; dx += 30) {
                int y = context.chunkGenerator().getBaseHeight(x + dx, z + dz, Heightmap.Types.OCEAN_FLOOR_WG,
                        context.heightAccessor(), context.randomState());
                if (variant == GelRuinsVariant.OVERWORLD && y <= context.chunkGenerator().getSeaLevel()) return Integer.MIN_VALUE;
                if (variant == GelRuinsVariant.END && y < 48) return Integer.MIN_VALUE;
                low = Math.min(low, y);
                high = Math.max(high, y);
            }
        }
        return high - low <= 32 ? high : Integer.MIN_VALUE;
    }

    private static int netherFloor(GenerationContext context, int x, int z) {
        // Nine bounded noise columns. Require solid footing and mostly open space up to every building's roof.
        List<NoiseColumn> columns = new ArrayList<>();
        for (int dz : new int[]{18, 72, 126}) for (int dx : new int[]{18, 72, 126}) {
            columns.add(context.chunkGenerator().getBaseColumn(x + dx, z + dz, context.heightAccessor(), context.randomState()));
        }
        for (int floor = 48; floor >= 34; floor--) {
            boolean valid = true;
            for (int i = 0; i < columns.size() && valid; i++) {
                NoiseColumn column = columns.get(i);
                boolean footing = false;
                for (int y = floor - 1; y >= floor - 32; y--) {
                    var state = column.getBlock(y);
                    if (!state.isAir() && state.getFluidState().isEmpty() && !state.is(Blocks.BEDROCK)) {
                        footing = true;
                        break;
                    }
                }
                if (!footing) { valid = false; break; }
                int roof = i == 4 ? 79 : 36;
                int allowance = i == 4 ? 42 : 22;
                int openAtBase = 0;
                int obstructed = 0;
                for (int y = floor + 1; y <= floor + roof; y++) {
                    var state = column.getBlock(y);
                    if (y <= floor + 12 && state.isAir()) openAtBase++;
                    if (state.is(Blocks.BEDROCK) || !state.getFluidState().isEmpty() || !state.isAir() && ++obstructed > allowance) {
                        valid = false;
                        break;
                    }
                }
                if (openAtBase < 6) valid = false;
            }
            if (valid) return floor;
        }
        return Integer.MIN_VALUE;
    }

    @Override public StructureType<?> type() { return JDTEStructures.GEL_RUINS.get(); }
}
