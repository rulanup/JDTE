package com.jdte.common.blockentities;

import com.jdte.common.blockentities.GooRoute.Medium;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Items;

public record GooWire(BlockPos from, BlockPos to, Medium medium, Direction exit, Direction entry,
                      List<ResourceLocation> items) {
    public static final int LIMIT = 2048;
    public static final int FILTERS = 9;

    public boolean valid() {
        return !from.equals(to) && (medium == Medium.ITEM || items.isEmpty()) && items.size() <= FILTERS
                && items.stream().distinct().count() == items.size()
                && items.stream().allMatch(id -> BuiltInRegistries.ITEM.get(id) != Items.AIR);
    }

    public boolean samePair(GooWire other) {
        return medium == other.medium && from.equals(other.from) && to.equals(other.to);
    }

    public void write(FriendlyByteBuf buf) {
        buf.writeBlockPos(from);
        buf.writeBlockPos(to);
        buf.writeEnum(medium);
        buf.writeNullable(exit, FriendlyByteBuf::writeEnum);
        buf.writeNullable(entry, FriendlyByteBuf::writeEnum);
        buf.writeByte(items.size());
        for (var id : items) buf.writeVarInt(BuiltInRegistries.ITEM.getId(BuiltInRegistries.ITEM.get(id)));
    }

    public static GooWire read(FriendlyByteBuf buf) {
        var from = buf.readBlockPos();
        var to = buf.readBlockPos();
        var medium = buf.readEnum(Medium.class);
        var exit = buf.readNullable(b -> b.readEnum(Direction.class));
        var entry = buf.readNullable(b -> b.readEnum(Direction.class));
        int size = buf.readUnsignedByte();
        if (size > FILTERS) throw new IllegalArgumentException("Too many filters");
        var items = new java.util.ArrayList<ResourceLocation>(size);
        for (int i = 0; i < size; i++) items.add(BuiltInRegistries.ITEM.getKey(BuiltInRegistries.ITEM.byId(buf.readVarInt())));
        return new GooWire(from, to, medium, exit, entry, List.copyOf(items));
    }

    CompoundTag save(BlockPos origin) {
        var tag = new CompoundTag();
        tag.putLong("from", from.subtract(origin).asLong());
        tag.putLong("to", to.subtract(origin).asLong());
        tag.putString("type", medium.name());
        if (exit != null) tag.putString("exit", exit.name());
        if (entry != null) tag.putString("entry", entry.name());
        tag.putInt("count", items.size());
        for (int i = 0; i < items.size(); i++) tag.putString("item" + i, items.get(i).toString());
        return tag;
    }

    static GooWire load(CompoundTag tag, BlockPos origin) {
        int size = tag.getInt("count");
        if (size < 0 || size > FILTERS) return null;
        try {
            var items = new java.util.ArrayList<ResourceLocation>();
            for (int i = 0; i < size; i++) items.add(ResourceLocation.parse(tag.getString("item" + i)));
            return new GooWire(origin.offset(BlockPos.of(tag.getLong("from"))), origin.offset(BlockPos.of(tag.getLong("to"))),
                    Medium.valueOf(tag.getString("type")), tag.contains("exit") ? Direction.valueOf(tag.getString("exit")) : null,
                    tag.contains("entry") ? Direction.valueOf(tag.getString("entry")) : null, List.copyOf(items));
        } catch (IllegalArgumentException | net.minecraft.ResourceLocationException invalid) {
            return null;
        }
    }
}
