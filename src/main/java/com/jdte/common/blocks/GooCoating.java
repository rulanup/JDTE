package com.jdte.common.blocks;

import com.jdte.setup.JDTEAttachments;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import java.util.Collection;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.level.chunk.LevelChunk;
import net.neoforged.neoforge.common.util.INBTSerializable;

public final class GooCoating implements INBTSerializable<CompoundTag> {
    private final LongOpenHashSet positions = new LongOpenHashSet();
    public static final StreamCodec<RegistryFriendlyByteBuf, GooCoating> STREAM_CODEC = StreamCodec.of(
            (buf, data) -> buf.writeLongArray(data.positions.toLongArray()), buf -> {
                var data = new GooCoating();
                for (long key : buf.readLongArray()) data.positions.add(key);
                return data;
            });

    public static boolean contains(LevelChunk chunk, BlockPos pos) {
        var data = chunk.getExistingDataOrNull(JDTEAttachments.GOO_COATING.get());
        return data != null && data.positions.contains(pos.asLong());
    }

    public static int paint(LevelChunk chunk, Collection<BlockPos> points, boolean erase) {
        var key = JDTEAttachments.GOO_COATING;
        if (erase && !chunk.hasData(key)) return 0;
        var data = chunk.getData(key);
        int changed = 0;
        for (var point : points) {
            if (erase ? data.positions.remove(point.asLong()) : data.positions.add(point.asLong())) changed++;
        }
        if (changed > 0) {
            chunk.setUnsaved(true);
            chunk.getData(JDTEAttachments.GOO_LINKS).changed();
            if (data.positions.isEmpty()) chunk.removeData(key);
            else chunk.syncData(key);
        }
        return changed;
    }

    public static void clear(LevelChunk chunk, BlockPos pos) {
        if (contains(chunk, pos)) paint(chunk, java.util.List.of(pos), true);
    }

    public it.unimi.dsi.fastutil.longs.LongIterator iterator() {
        return positions.iterator();
    }

    @Override
    public CompoundTag serializeNBT(HolderLookup.Provider registries) {
        var tag = new CompoundTag();
        tag.putLongArray("positions", positions.toLongArray());
        return tag;
    }

    @Override
    public void deserializeNBT(HolderLookup.Provider registries, CompoundTag tag) {
        positions.clear();
        for (long key : tag.getLongArray("positions")) positions.add(key);
    }
}
