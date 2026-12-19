package com.jdte.common.blocks;

import com.jdte.setup.JDTEAttachments;
import it.unimi.dsi.fastutil.longs.Long2ByteOpenHashMap;
import java.util.Collection;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.world.level.chunk.LevelChunk;
import net.neoforged.neoforge.attachment.AttachmentSyncHandler;
import net.neoforged.neoforge.attachment.IAttachmentHolder;
import net.neoforged.neoforge.common.util.INBTSerializable;

public final class GlowCoating implements INBTSerializable<CompoundTag> {
    // Lighting workers only read published snapshots. Never access the attachment map from a worker.
    public interface Access {
        int jdte$emission(long pos);
        void jdte$publish(Long2ByteOpenHashMap lights);
    }

    private final Long2ByteOpenHashMap lights = new Long2ByteOpenHashMap();
    private final Long2ByteOpenHashMap painted = new Long2ByteOpenHashMap();
    private final java.util.Map<Long, Long2ByteOpenHashMap> colonies = new java.util.HashMap<>();
    // Only populated by the client sync handler. Track animation age independently of light changes.
    private final it.unimi.dsi.fastutil.longs.Long2LongOpenHashMap spread = new it.unimi.dsi.fastutil.longs.Long2LongOpenHashMap();

    public it.unimi.dsi.fastutil.longs.LongIterator visible(boolean holdingBrush) {
        return holdingBrush ? lights.keySet().iterator() : spread.keySet().iterator();
    }

    public int frame(long key, long now) {
        return spread.containsKey(key) ? (int) Math.clamp(now - spread.get(key), 0L, 15L) : 15;
    }

    private long[] relight = new long[0];
    private long[] changes = new long[0];

    public static int at(LevelChunk chunk, BlockPos pos) {
        return ((Access) chunk).jdte$emission(pos.asLong());
    }

    public static void restore(LevelChunk chunk) {
        var data = chunk.getExistingDataOrNull(JDTEAttachments.GLOW_COATING.get());
        if (data == null) return;
        data.publish(chunk, data.lights.keySet().toLongArray());
        // Vanilla saves block light. Temporary emitters are rebuilt independently by their owners.
        for (long key : data.relight) {
            if (data.lights.containsKey(key)) continue;
            var pos = BlockPos.of(key);
            if (chunk.getPos().x == (pos.getX() >> 4) && chunk.getPos().z == (pos.getZ() >> 4)) {
                chunk.getLevel().getLightEngine().checkBlock(pos);
            }
        }
        data.relight = new long[0];
    }

    private void publish(LevelChunk chunk, long[] dirty) {
        ((Access) chunk).jdte$publish(lights.isEmpty() ? null : lights.clone());
        for (long key : dirty) chunk.getLevel().getLightEngine().checkBlock(BlockPos.of(key));
    }

    public static boolean hasSource(LevelChunk chunk, BlockPos pos, BlockPos source) {
        var data = chunk.getExistingDataOrNull(JDTEAttachments.GLOW_COATING.get());
        var sources = data == null ? null : data.colonies.get(pos.asLong());
        return sources != null && sources.containsKey(source.asLong());
    }

    public static boolean isPainted(LevelChunk chunk, BlockPos pos) {
        var data = chunk.getExistingDataOrNull(JDTEAttachments.GLOW_COATING.get());
        return data != null && data.painted.containsKey(pos.asLong());
    }

    public static void clear(LevelChunk chunk, BlockPos pos) {
        var data = chunk.getExistingDataOrNull(JDTEAttachments.GLOW_COATING.get());
        if (data == null) return;
        data.colonies.remove(pos.asLong());
        paint(chunk, java.util.List.of(pos), 0);
    }

    public static int paint(LevelChunk chunk, Collection<BlockPos> positions, int brightness) {
        return change(chunk, positions, brightness, null);
    }

    /** Permanent, pre-brushed worldgen lighting. No live world or packet access from generation workers. */
    public static void paintGenerated(net.minecraft.world.level.chunk.ChunkAccess chunk, java.util.Map<BlockPos, Integer> positions) {
        if (chunk instanceof net.minecraft.world.level.chunk.ImposterProtoChunk proxy) chunk = proxy.getWrapped();
        var data = chunk.getData(JDTEAttachments.GLOW_COATING);
        for (var entry : positions.entrySet()) {
            int brightness = Math.clamp(entry.getValue(), 0, 15);
            if (brightness == 0) continue;
            long key = entry.getKey().asLong();
            data.painted.put(key, (byte) brightness);
            data.lights.put(key, (byte) Math.max(brightness, data.lights.get(key)));
        }
        chunk.setUnsaved(true);
        if (chunk instanceof LevelChunk live) {
            data.changes = positions.keySet().stream().mapToLong(BlockPos::asLong).toArray();
            data.publish(live, data.changes);
            live.syncData(JDTEAttachments.GLOW_COATING);
            data.changes = new long[0];
        }
    }

    public static int change(LevelChunk chunk, Collection<BlockPos> positions, int brightness, BlockPos source) {
        var key = JDTEAttachments.GLOW_COATING;
        if (brightness == 0 && !chunk.hasData(key)) return 0;
        var data = chunk.getData(key);
        int paintedChanges = 0;
        var changed = new it.unimi.dsi.fastutil.longs.LongArrayList();
        for (var pos : positions) {
            long packed = pos.asLong();
            boolean temporary = data.colonies.containsKey(packed);
            boolean brushed = data.painted.containsKey(packed);
            if (source == null) {
                if (data.painted.get(packed) != brightness) paintedChanges++;
                if (brightness == 0) data.painted.remove(packed);
                else data.painted.put(packed, (byte) brightness);
                chunk.setUnsaved(true);
            } else if (brightness == 0) {
                var sources = data.colonies.get(packed);
                if (sources != null) {
                    sources.remove(source.asLong());
                    if (sources.isEmpty()) data.colonies.remove(packed);
                }
            } else {
                data.colonies.computeIfAbsent(packed, k -> new Long2ByteOpenHashMap()).put(source.asLong(), (byte) brightness);
            }
            int value = data.painted.get(packed);
            var sources = data.colonies.get(packed);
            if (sources != null) for (byte light : sources.values()) value = Math.max(value, light);
            if (data.lights.get(packed) == value && temporary == (sources != null)
                    && brushed == data.painted.containsKey(packed)) continue;
            if (value == 0) data.lights.remove(packed);
            else data.lights.put(packed, (byte) value);
            changed.add(packed);
        }
        if (changed.isEmpty()) return paintedChanges;
        chunk.setUnsaved(true);
        data.changes = changed.toLongArray();
        data.publish(chunk, data.changes);
        chunk.syncData(key);
        data.changes = new long[0];
        if (data.lights.isEmpty()) chunk.removeData(key);
        return source == null ? paintedChanges : changed.size();
    }

    @Override public CompoundTag serializeNBT(HolderLookup.Provider provider) {
        var tag = new CompoundTag();
        long[] keys = painted.keySet().toLongArray();
        byte[] values = new byte[keys.length];
        for (int i = 0; i < keys.length; i++) values[i] = painted.get(keys[i]);
        tag.putLongArray("keys", keys);
        tag.putByteArray("values", values);
        if (!colonies.isEmpty()) {
            long[] temporary = new long[colonies.size()];
            int i = 0;
            for (long key : colonies.keySet()) temporary[i++] = key;
            tag.putLongArray("relight", temporary);
        }
        return tag;
    }

    @Override public void deserializeNBT(HolderLookup.Provider provider, CompoundTag tag) {
        lights.clear();
        painted.clear();
        colonies.clear();
        relight = tag.getLongArray("relight");
        long[] keys = tag.getLongArray("keys");
        byte[] values = tag.getByteArray("values");
        for (int i = 0; i < Math.min(keys.length, values.length); i++) {
            if (values[i] > 0 && values[i] <= 15) lights.put(keys[i], values[i]);
        }
        painted.putAll(lights);
    }

    public static final class Sync implements AttachmentSyncHandler<GlowCoating> {
        public void write(RegistryFriendlyByteBuf buf, GlowCoating data, boolean initial) {
            buf.writeBoolean(initial);
            var keys = initial ? data.lights.keySet().toLongArray() : data.changes;
            buf.writeVarInt(keys.length);
            for (long key : keys) {
                buf.writeLong(key);
                buf.writeByte(data.lights.get(key) | (data.colonies.containsKey(key) ? 16 : 0)
                        | (data.painted.containsKey(key) ? 32 : 0));
            }
        }

        public GlowCoating read(IAttachmentHolder holder, RegistryFriendlyByteBuf buf, GlowCoating previous) {
            var data = buf.readBoolean() || previous == null ? new GlowCoating() : previous;
            long now = ((LevelChunk) holder).getLevel().getGameTime();
            long[] keys = new long[buf.readVarInt()];
            for (int i = 0; i < keys.length; i++) {
                long key = keys[i] = buf.readLong();
                int packed = buf.readUnsignedByte();
                byte value = (byte) (packed & 15);
                if ((packed & 16) != 0) data.spread.putIfAbsent(key, now);
                else data.spread.remove(key);
                if ((packed & 32) != 0) data.painted.put(key, value);
                else data.painted.remove(key);
                if (value == 0) data.lights.remove(key);
                else data.lights.put(key, value);
            }
            data.publish((LevelChunk) holder, keys);
            return data;
        }
    }
}
