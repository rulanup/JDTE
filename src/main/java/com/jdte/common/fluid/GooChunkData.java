package com.jdte.common.fluid;

import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.neoforged.neoforge.common.util.INBTSerializable;
import net.neoforged.neoforge.fluids.FluidStack;

public final class GooChunkData implements INBTSerializable<CompoundTag> {
    public record Source(long expires, FluidStack contents) {}

    public final Long2ObjectOpenHashMap<Source> sources = new Long2ObjectOpenHashMap<>();
    public net.minecraft.resources.ResourceLocation biome;
    public int progress;
    public final LongOpenHashSet flow = new LongOpenHashSet();

    @Override
    public CompoundTag serializeNBT(HolderLookup.Provider registries) {
        var result = new CompoundTag();
        var entries = new ListTag();
        for (var entry : sources.long2ObjectEntrySet()) {
            var source = entry.getValue();
            var tag = new CompoundTag();
            tag.putLong("pos", entry.getLongKey());
            tag.putLong("expires", source.expires());
            tag.put("contents", source.contents().save(registries));
            entries.add(tag);
        }
        if (biome != null) {
            result.putString("biome", biome.toString());
            result.putInt("progress", progress);
        }
        result.put("sources", entries);
        result.putLongArray("flow", flow.toLongArray());
        return result;
    }

    @Override
    public void deserializeNBT(HolderLookup.Provider registries, CompoundTag tag) {
        biome = tag.contains("biome") ? net.minecraft.resources.ResourceLocation.tryParse(tag.getString("biome")) : null;
        progress = Math.clamp(tag.getInt("progress"), 0, 256);
        sources.clear();
        flow.clear();
        for (long key : tag.getLongArray("flow")) flow.add(key);
        for (var element : tag.getList("sources", Tag.TAG_COMPOUND)) {
            var entry = (CompoundTag) element;
            var fluid = FluidStack.parseOptional(registries, entry.getCompound("contents"));
            if (fluid.getFluidType() instanceof GooFluid.Type) {
                sources.put(entry.getLong("pos"), new Source(entry.getLong("expires"), fluid));
            }
        }
    }
}
