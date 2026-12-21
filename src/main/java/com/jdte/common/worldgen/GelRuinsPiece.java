package com.jdte.common.worldgen;

import com.jdte.common.blocks.CamouflageData;
import com.jdte.common.blocks.GlowCoating;
import com.jdte.setup.JDTEStructures;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceSerializationContext;

/** Each piece owns exactly one chunk column. All block, attachment and BE writes stay inside that column. */
public final class GelRuinsPiece extends StructurePiece {
    private int originX;
    private int originY;
    private int originZ;
    private final int tileX;
    private final int tileZ;
    private final GelRuinsVariant variant;
    private final long seed;

    public GelRuinsPiece(int x, int y, int z, int tileX, int tileZ, GelRuinsVariant variant, long seed) {
        super(JDTEStructures.GEL_RUINS_PIECE.get(), 0, new BoundingBox(x + tileX * 16, y + GelRuinsPlan.MIN_Y, z + tileZ * 16,
                x + tileX * 16 + 15, y + GelRuinsPlan.MAX_Y, z + tileZ * 16 + 15));
        originX = x;
        originY = y;
        originZ = z;
        this.tileX = tileX;
        this.tileZ = tileZ;
        this.variant = variant;
        this.seed = seed;
    }

    public GelRuinsPiece(CompoundTag tag) {
        super(JDTEStructures.GEL_RUINS_PIECE.get(), tag);
        originX = tag.getInt("OriginX");
        originY = tag.getInt("OriginY");
        originZ = tag.getInt("OriginZ");
        tileX = tag.getInt("TileX");
        tileZ = tag.getInt("TileZ");
        variant = GelRuinsVariant.CODEC.parse(net.minecraft.nbt.NbtOps.INSTANCE,
                net.minecraft.nbt.StringTag.valueOf(tag.getString("Variant"))).result().orElse(GelRuinsVariant.OVERWORLD);
        seed = tag.getLong("LayoutSeed");
        if (tileX < 0 || tileX >= 9 || tileZ < 0 || tileZ >= 9) throw new IllegalArgumentException("Invalid gel ruins tile");
    }

    @Override protected void addAdditionalSaveData(StructurePieceSerializationContext context, CompoundTag tag) {
        tag.putInt("OriginX", originX);
        tag.putInt("OriginY", originY);
        tag.putInt("OriginZ", originZ);
        tag.putInt("TileX", tileX);
        tag.putInt("TileZ", tileZ);
        tag.putString("Variant", variant.getSerializedName());
        tag.putLong("LayoutSeed", seed);
    }

    @Override public void move(int dx, int dy, int dz) {
        super.move(dx, dy, dz);
        originX += dx;
        originY += dy;
        originZ += dz;
    }

    @Override
    public void postProcess(WorldGenLevel level, StructureManager manager, ChunkGenerator generator, RandomSource random,
                            BoundingBox bounds, ChunkPos chunkPos, BlockPos pivot) {
        var drawing = GelRuinsPlan.canvas(variant, seed, tileX, tileZ);
        if (variant != GelRuinsVariant.NETHER) {
            var rotation = net.minecraft.world.level.block.Rotation.values()[GelRuinsSelections.roll(seed, 0, 4)];
            int[] foot = GelRuinsPlan.rotate(72, 143, rotation);
            if (tileX == foot[0] / 16 && tileZ == foot[1] / 16) {
                int ground = level.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.OCEAN_FLOOR,
                        originX + foot[0], originZ + foot[1]) - 1;
                GelRuinsPlan.landing(drawing, rotation, originY - ground, variant);
            }
        }
        Map<Long, ResourceLocation> skins = new HashMap<>();
        Map<BlockPos, Integer> lights = new HashMap<>();
        var pos = new BlockPos.MutableBlockPos();
        for (int y = GelRuinsPlan.MIN_Y; y <= GelRuinsPlan.MAX_Y; y++) {
            for (int z = 0; z < 16; z++) for (int x = 0; x < 16; x++) {
                var voxel = drawing.at(x, y, z);
                if (voxel == null) continue;
                pos.set(originX + tileX * 16 + x, originY + y, originZ + tileZ * 16 + z);
                if (!bounds.isInside(pos)) continue;
                var previous = level.getBlockState(pos);
                if (previous != voxel.state()) {
                    if (!level.setBlock(pos, voxel.state(), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE)) continue;
                    if (voxel.data() != null) {
                        var entity = level.getBlockEntity(pos);
                        if (entity != null) {
                            entity.loadWithComponents(voxel.data().copy(), level.registryAccess());
                            // ProtoChunk entities have no live Level. Dirty their owning chunk below.
                        }
                    }
                }
                if (voxel.skin() != null) skins.put(pos.asLong(), voxel.skin());
                if (voxel.light() > 0) lights.put(pos.immutable(), voxel.light());
                if (voxel.update()) level.getChunk(pos).markPosForPostprocessing(pos);
            }
        }
        var chunk = level.getChunk(getBoundingBox().minX() >> 4, getBoundingBox().minZ() >> 4);
        if (!skins.isEmpty()) CamouflageData.paintGenerated(chunk, skins);
        if (!lights.isEmpty()) GlowCoating.paintGenerated(chunk, lights);
        chunk.setUnsaved(true);
    }
}
