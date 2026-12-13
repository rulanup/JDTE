package com.jdte.common.blockentities;

import com.jdte.common.blockentities.GooRoute.Medium;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;

public record GooWire(BlockPos from, BlockPos to, Medium medium, Direction exit, Direction entry,
                      GooFilter filter, int group) {
    public GooWire(BlockPos from, BlockPos to, Medium medium, Direction exit, Direction entry, GooFilter filter) {
        this(from, to, medium, exit, entry, filter, 0);
    }

    public GooWire grouped(int id) { return new GooWire(from, to, medium, exit, entry, filter, id); }

    public GooWire(BlockPos from, BlockPos to, Medium medium, Direction exit, Direction entry, List<ResourceLocation> items) {
        this(from, to, medium, exit, entry, GooFilter.exact(items));
    }
    public static final int LIMIT = 2048;
    public boolean valid() {
        return !from.equals(to) && (medium == Medium.ITEM || filter.empty()) && filter.valid();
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
        filter.write(buf);
        buf.writeVarInt(group);
    }

    public static GooWire read(FriendlyByteBuf buf) {
        var from = buf.readBlockPos();
        var to = buf.readBlockPos();
        var medium = buf.readEnum(Medium.class);
        var exit = buf.readNullable(b -> b.readEnum(Direction.class));
        var entry = buf.readNullable(b -> b.readEnum(Direction.class));
        return new GooWire(from, to, medium, exit, entry, GooFilter.read(buf), buf.readVarInt());
    }

    CompoundTag save(BlockPos origin) {
        var tag = new CompoundTag();
        tag.putLong("from", from.subtract(origin).asLong());
        tag.putLong("to", to.subtract(origin).asLong());
        tag.putString("type", medium.name());
        if (exit != null) tag.putString("exit", exit.name());
        if (entry != null) tag.putString("entry", entry.name());
        filter.save(tag);
        if (group > 0) tag.putInt("group", group);
        return tag;
    }

    static GooWire load(CompoundTag tag, BlockPos origin) {
        int size = tag.getInt("count");
        if (size < 0 || size > GooFilter.SIZE) return null;
        try {
            var items = new java.util.ArrayList<ResourceLocation>();
            for (int i = 0; i < size; i++) items.add(ResourceLocation.parse(tag.getString("item" + i)));
            return new GooWire(origin.offset(BlockPos.of(tag.getLong("from"))), origin.offset(BlockPos.of(tag.getLong("to"))),
                    Medium.valueOf(tag.getString("type")), tag.contains("exit") ? Direction.valueOf(tag.getString("exit")) : null,
                    tag.contains("entry") ? Direction.valueOf(tag.getString("entry")) : null, tag.contains("filters") ? GooFilter.load(tag) : GooFilter.exact(items), tag.getInt("group"));
        } catch (IllegalArgumentException | net.minecraft.ResourceLocationException invalid) {
            return null;
        }
    }
}
