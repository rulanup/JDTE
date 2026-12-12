package com.jdte.client.renderers;

import com.jdte.common.blocks.CamouflageData;
import com.jdte.setup.JDTEAttachments;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientChunkCache;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.SectionPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.client.model.data.ModelData;
import net.neoforged.neoforge.client.model.data.ModelProperty;
import org.jetbrains.annotations.Nullable;

/** Per-mesh visibility overrides for faces hidden by an opaque host wearing transparent glass. */
public final class CamouflageSection {
    private static final ModelProperty<Byte> EXPOSED_FACES = new ModelProperty<>();
    private static final Direction[] SIDES = Direction.values();
    private final SectionPos section;
    @Nullable private final CamouflageData paint;
    @Nullable private byte[] exposed;

    private CamouflageSection(SectionPos section, @Nullable CamouflageData paint) {
        this.section = section;
        this.paint = paint;
    }

    @Nullable
    public static CamouflageSection collect(SectionPos section) {
        var level = Minecraft.getInstance().level;
        if (level == null) return null;
        var source = level.getChunkSource();
        var center = lookup(source, section.x(), section.z());
        CamouflageSection result = null;
        if (center != null) {
            result = new CamouflageSection(section, center);
            center.forEachMaterial(result::exposeNeighbors);
        }
        // A transparent host on the other side of a chunk boundary can expose a face here.
        for (Direction side : SIDES) {
            if (side.getAxis().isVertical()) continue;
            var data = lookup(source, section.x() + side.getStepX(), section.z() + side.getStepZ());
            if (data == null) continue;
            if (result == null) result = new CamouflageSection(section, null);
            data.forEachMaterial(result::exposeNeighbors);
        }
        return result;
    }

    @Nullable
    private static CamouflageData lookup(ClientChunkCache source, int x, int z) {
        var chunk = source.getChunkNow(x, z);
        return chunk == null ? null : chunk.getExistingDataOrNull(JDTEAttachments.CAMOUFLAGE.get());
    }

    private void exposeNeighbors(long key, ResourceLocation id) {
        int x = BlockPos.getX(key), y = BlockPos.getY(key), z = BlockPos.getZ(key);
        if (y < section.minBlockY() - 1 || y > section.maxBlockY() + 1
                || x < section.minBlockX() - 1 || x > section.maxBlockX() + 1
                || z < section.minBlockZ() - 1 || z > section.maxBlockZ() + 1) return;
        var block = BuiltInRegistries.BLOCK.getOptional(id).orElse(null);
        if (block == null || block.defaultBlockState().canOcclude()) return;
        var neighbor = new BlockPos.MutableBlockPos();
        for (Direction side : SIDES) {
            neighbor.set(key).move(side);
            if (SectionPos.asLong(neighbor) != section.asLong()) continue;
            if (paint != null && id.equals(paint.material(neighbor))) continue;
            if (exposed == null) exposed = new byte[4096];
            exposed[SectionPos.sectionRelativePos(neighbor)] |= 1 << side.getOpposite().ordinal();
        }
    }

    @Nullable
    public ResourceLocation material(BlockPos pos) {
        return paint == null ? null : paint.material(pos);
    }

    public ModelData withVisibility(BlockPos pos, ModelData data) {
        if (exposed == null) return data;
        byte mask = exposed[SectionPos.sectionRelativePos(pos)];
        return mask == 0 ? data : data.derive().with(EXPOSED_FACES, mask).build();
    }

    public static boolean exposes(ModelData data, Direction face) {
        Byte mask = data.get(EXPOSED_FACES);
        return mask != null && (mask & (1 << face.ordinal())) != 0;
    }
}
