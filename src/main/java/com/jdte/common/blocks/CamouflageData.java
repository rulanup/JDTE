package com.jdte.common.blocks;

import com.jdte.client.renderers.CamouflageModel;
import com.jdte.setup.JDTEAttachments;
import java.util.HashSet;
import java.util.Objects;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.BiConsumer;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.chunk.LevelChunk;
import net.neoforged.neoforge.attachment.AttachmentSyncHandler;
import net.neoforged.neoforge.attachment.IAttachmentHolder;
import net.neoforged.neoforge.common.util.INBTSerializable;

public final class CamouflageData implements INBTSerializable<CompoundTag> {
    private final ConcurrentHashMap<Long, ResourceLocation> materials = new ConcurrentHashMap<>();
    private java.util.Set<Long> changed = java.util.Set.of();

    public ResourceLocation material(BlockPos pos) { return materials.get(pos.asLong()); }

    public void forEachMaterial(BiConsumer<Long, ResourceLocation> consumer) {
        materials.forEach(consumer);
    }

    // Only populated by client sync. Opaque masonry never exposes adjacent faces.
    private final ConcurrentHashMap<Long, ResourceLocation> nonOccluding = new ConcurrentHashMap<>();

    public void forEachNonOccluding(BiConsumer<Long, ResourceLocation> consumer) {
        nonOccluding.forEach(consumer);
    }

    void applySynced(long key, @Nullable ResourceLocation id) {
        if (id == null) materials.remove(key);
        else materials.put(key, id);
        var block = id == null ? null : net.minecraft.core.registries.BuiltInRegistries.BLOCK.getOptional(id).orElse(null);
        if (block != null && !block.defaultBlockState().canOcclude()) nonOccluding.put(key, id);
        else nonOccluding.remove(key);
    }

    @Nullable
    public static ResourceLocation at(LevelChunk chunk, BlockPos pos) {
        return chunk != null && chunk.hasData(JDTEAttachments.CAMOUFLAGE)
                ? chunk.getData(JDTEAttachments.CAMOUFLAGE).materials.get(pos.asLong()) : null;
    }

    public static void paint(LevelChunk chunk, BlockPos pos, @Nullable ResourceLocation material) {
        if (material == null && !chunk.hasData(JDTEAttachments.CAMOUFLAGE)) return;
        var data = chunk.getData(JDTEAttachments.CAMOUFLAGE);
        long key = pos.asLong();
        ResourceLocation previous = material == null ? data.materials.remove(key) : data.materials.put(key, material);
        if (Objects.equals(material, previous)) return;
        data.changed = java.util.Set.of(key);
        chunk.setUnsaved(true);
        chunk.syncData(JDTEAttachments.CAMOUFLAGE);
        if (data.materials.isEmpty()) chunk.removeData(JDTEAttachments.CAMOUFLAGE);
    }

    public static void paintBatch(LevelChunk chunk, java.util.Map<Long, ResourceLocation> batch) {
        var data = chunk.getData(JDTEAttachments.CAMOUFLAGE);
        var changed = new HashSet<Long>();
        batch.forEach((pos, material) -> {
            ResourceLocation before = material == null ? data.materials.remove(pos) : data.materials.put(pos, material);
            if (!Objects.equals(material, before)) changed.add(pos);
        });
        if (changed.isEmpty()) return;
        data.changed = changed;
        chunk.setUnsaved(true);
        chunk.syncData(JDTEAttachments.CAMOUFLAGE);
        data.changed = java.util.Set.of();
        if (data.materials.isEmpty()) chunk.removeData(JDTEAttachments.CAMOUFLAGE);
    }

    /** World generation owns only the current chunk. Serializable attachments survive ProtoChunk promotion. */
    public static void paintGenerated(net.minecraft.world.level.chunk.ChunkAccess chunk, java.util.Map<Long, ResourceLocation> batch) {
        if (chunk instanceof net.minecraft.world.level.chunk.ImposterProtoChunk proxy) chunk = proxy.getWrapped();
        if (chunk instanceof LevelChunk live) {
            paintBatch(live, batch);
        } else {
            var data = chunk.getData(JDTEAttachments.CAMOUFLAGE);
            batch.forEach((key, material) -> {
                if (material != null) data.materials.put(key, material);
            });
            chunk.setUnsaved(true);
        }
    }

    @Override
    public CompoundTag serializeNBT(HolderLookup.Provider provider) {
        var tag = new CompoundTag();
        materials.forEach((key, id) -> tag.putString(Long.toString(key), id.toString()));
        return tag;
    }

    @Override
    public void deserializeNBT(HolderLookup.Provider provider, CompoundTag tag) {
        materials.clear();
        nonOccluding.clear();
        for (String key : tag.getAllKeys()) {
            var id = ResourceLocation.tryParse(tag.getString(key));
            if (id == null) continue;
            try {
                materials.put(Long.parseLong(key), id);
            } catch (NumberFormatException ignored) {
                // Ignore malformed positions while retaining the rest of this chunk.
            }
        }
    }

    public static final class Sync implements AttachmentSyncHandler<CamouflageData> {
        public void write(RegistryFriendlyByteBuf buf, CamouflageData data, boolean initial) {
            buf.writeBoolean(initial);
            if (initial) {
                buf.writeVarInt(data.materials.size());
                data.materials.forEach((pos, id) -> { buf.writeLong(pos); buf.writeResourceLocation(id); });
            } else {
                buf.writeVarInt(data.changed.size());
                for (long key : data.changed) {
                    buf.writeLong(key);
                    buf.writeNullable(data.materials.get(key), FriendlyByteBuf::writeResourceLocation);
                }
            }
        }

        public CamouflageData read(IAttachmentHolder holder, RegistryFriendlyByteBuf buf, @Nullable CamouflageData previous) {
            var chunk = (LevelChunk) holder;
            if (buf.readBoolean()) {
                var data = new CamouflageData();
                int count = buf.readVarInt();
                var sections = new HashSet<Integer>();
                for (int i = 0; i < count; i++) {
                    long key = buf.readLong();
                    data.applySynced(key, buf.readResourceLocation());
                    sections.add(BlockPos.getY(key) >> 4);
                }
                for (int y : sections) {
                    CamouflageModel.dirtySection(chunk, y);
                }
                return data;
            }
            var data = previous == null ? new CamouflageData() : previous;
            int count = buf.readVarInt();
            var sections = new HashSet<Integer>();
            for (int i = 0; i < count; i++) {
                long key = buf.readLong();
                var material = buf.readNullable(FriendlyByteBuf::readResourceLocation);
                data.applySynced(key, material);
                var pos = BlockPos.of(key);
                if (count == 1) chunk.getLevel().setBlocksDirty(pos, Blocks.AIR.defaultBlockState(), chunk.getBlockState(pos));
                else sections.add(pos.getY() >> 4);
            }
            for (int y : sections) CamouflageModel.dirtySection(chunk, y);
            return data;
        }
    }
}
