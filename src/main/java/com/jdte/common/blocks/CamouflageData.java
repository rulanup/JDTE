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
    private long changed;

    public ResourceLocation material(BlockPos pos) { return materials.get(pos.asLong()); }

    public void forEachMaterial(BiConsumer<Long, ResourceLocation> consumer) {
        materials.forEach(consumer);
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
        data.changed = key;
        chunk.setUnsaved(true);
        chunk.syncData(JDTEAttachments.CAMOUFLAGE);
        if (data.materials.isEmpty()) chunk.removeData(JDTEAttachments.CAMOUFLAGE);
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
                buf.writeLong(data.changed);
                buf.writeNullable(data.materials.get(data.changed), FriendlyByteBuf::writeResourceLocation);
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
                    data.materials.put(key, buf.readResourceLocation());
                    sections.add(BlockPos.getY(key) >> 4);
                }
                for (int y : sections) {
                    CamouflageModel.dirtySection(chunk, y);
                }
                return data;
            }
            var data = previous == null ? new CamouflageData() : previous;
            long key = buf.readLong();
            var material = buf.readNullable(FriendlyByteBuf::readResourceLocation);
            if (material == null) data.materials.remove(key); else data.materials.put(key, material);
            var pos = BlockPos.of(key);
            chunk.getLevel().setBlocksDirty(pos, Blocks.AIR.defaultBlockState(), chunk.getBlockState(pos));
            return data;
        }
    }
}
