package com.jdte.common.blockentities;

import java.util.LinkedHashMap;
import java.util.Map;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

public record GooRoute(Mode mode, Port input, Port output, Distribution distribution, int priority, int order,
                       Ports energy, Ports fluid, Ports chemical, Stock stock) {
    public record Stock(Map<ResourceLocation, Integer> ingredients, int sets) {
        public static final Stock EMPTY = new Stock(Map.of(), 1);
        public static final int LIMIT = 4;

        public Stock {
            ingredients = java.util.Collections.unmodifiableMap(new LinkedHashMap<>(ingredients));
        }

        public boolean valid() {
            if (ingredients.size() > LIMIT || sets < 1 || sets > MAX_RANK) return false;
            for (var entry : ingredients.entrySet()) {
                if (!BuiltInRegistries.ITEM.containsKey(entry.getKey()) || entry.getValue() < 1
                        || (long) entry.getValue() * sets > Integer.MAX_VALUE) return false;
            }
            return true;
        }

        private void save(CompoundTag tag) {
            if (ingredients.isEmpty()) return;
            var list = new CompoundTag();
            ingredients.forEach((id, count) -> list.putInt(id.toString(), count));
            tag.put("stock", list);
            tag.putInt("sets", sets);
        }

        private static Stock load(CompoundTag tag) {
            var list = tag.getCompound("stock");
            if (list.isEmpty()) return EMPTY;
            var ingredients = new LinkedHashMap<ResourceLocation, Integer>();
            for (var key : list.getAllKeys()) {
                if (ingredients.size() >= LIMIT) break;
                ingredients.put(ResourceLocation.parse(key), list.getInt(key));
            }
            return new Stock(ingredients, tag.getInt("sets"));
        }

        private void write(FriendlyByteBuf buf) {
            buf.writeMap(ingredients, FriendlyByteBuf::writeResourceLocation, FriendlyByteBuf::writeVarInt);
            if (!ingredients.isEmpty()) buf.writeVarInt(sets);
        }

        private static Stock read(FriendlyByteBuf buf) {
            int size = buf.readVarInt();
            if (size == 0) return EMPTY;
            if (size < 0 || size > LIMIT) throw new IllegalArgumentException("Invalid ingredient count");
            var ingredients = new LinkedHashMap<ResourceLocation, Integer>();
            for (int i = 0; i < size; i++) ingredients.put(buf.readResourceLocation(), buf.readVarInt());
            return new Stock(ingredients, buf.readVarInt());
        }
    }

    public GooRoute(Mode mode, Port input, Port output, Distribution distribution, int priority, int order,
                    Ports energy, Ports fluid, Ports chemical) {
        this(mode, input, output, distribution, priority, order, energy, fluid, chemical, Stock.EMPTY);
    }

    public enum Medium {
        ITEM, ENERGY, FLUID, CHEMICAL;

        public int faces(int mask) { return (mask >>> (ordinal() * 6)) & 63; }
    }

    public record Ports(Port input, Port output) {
        boolean valid() {
            return input.filter == null && output.filter == null && input.valid() && output.valid();
        }

        private void save(CompoundTag tag, String key) {
            if (equals(CLOSED)) return;
            var pair = new CompoundTag();
            pair.put("input", input.save());
            pair.put("output", output.save());
            tag.put(key, pair);
        }

        private static Ports load(CompoundTag tag) {
            if (tag.isEmpty()) return CLOSED;
            var pair = new Ports(Port.load(tag.getCompound("input")), Port.load(tag.getCompound("output")));
            return pair.valid() ? pair : CLOSED;
        }

        private void write(FriendlyByteBuf buf) {
            buf.writeBoolean(!equals(CLOSED));
            if (!equals(CLOSED)) {
                input.write(buf);
                output.write(buf);
            }
        }

        private static Ports read(FriendlyByteBuf buf) {
            return buf.readBoolean() ? new Ports(Port.read(buf), Port.read(buf)) : CLOSED;
        }
    }

    public Port input(Medium medium) {
        return switch (medium) {
            case ITEM -> input;
            case ENERGY -> energy.input;
            case FLUID -> fluid.input;
            case CHEMICAL -> chemical.input;
        };
    }

    public Port output(Medium medium) {
        return switch (medium) {
            case ITEM -> output;
            case ENERGY -> energy.output;
            case FLUID -> fluid.output;
            case CHEMICAL -> chemical.output;
        };
    }

    public GooRoute(Mode mode, Port input, Port output, Distribution distribution, int priority, int order) {
        this(mode, input, output, distribution, priority, order, CLOSED, CLOSED, CLOSED);
    }

    public enum Distribution { ROUND_ROBIN, EVEN, NEAREST, ORDERED, PRIORITY, BALANCE }
    public static final int MAX_RANK = 9999;

    public GooRoute(Mode mode, Port input, Port output) {
        this(mode, input, output, Distribution.ROUND_ROBIN, 0, 0);
    }

    public boolean valid() {
        return stock.valid() && (stock.ingredients.isEmpty() || input.filter == null)
                && input.valid() && output.valid() && energy.valid() && fluid.valid() && chemical.valid()
                && priority >= -MAX_RANK && priority <= MAX_RANK
                && order >= 0 && order <= MAX_RANK;
    }

    public enum Mode { MONITOR, LOGISTICS, ACCELERATE, COMBINED }
    public static final int CHANNELS = 8;
    public static final Port OFF = new Port(0, null, null);
    public static final Ports CLOSED = new Ports(OFF, OFF);
    public static final GooRoute DEFAULT = new GooRoute(Mode.MONITOR, OFF, OFF);

    public GooRoute withChannel(Medium medium, boolean outgoing, int number) {
        Port old = outgoing ? output(medium) : input(medium);
        Port port = new Port(number, old.side, old.filter, old.rules);
        Ports pair = outgoing ? new Ports(input(medium), port) : new Ports(port, output(medium));
        Mode next = number == 0 || logistics() ? mode : accelerates() ? Mode.COMBINED : Mode.LOGISTICS;
        return new GooRoute(next, medium == Medium.ITEM ? pair.input : input, medium == Medium.ITEM ? pair.output : output,
                distribution, priority, order, medium == Medium.ENERGY ? pair : energy,
                medium == Medium.FLUID ? pair : fluid, medium == Medium.CHEMICAL ? pair : chemical, stock);
    }

    public boolean logistics() { return mode == Mode.LOGISTICS || mode == Mode.COMBINED; }

    public boolean routed() {
        for (var medium : Medium.values()) if (input(medium).channel() > 0 || output(medium).channel() > 0) return true;
        return false;
    }

    public GooRoute withMode(Mode next) {
        return new GooRoute(next, input, output, distribution, priority, order, energy, fluid, chemical, stock);
    }

    public GooRoute ranked(Distribution policy, int rank, int sequence) {
        return new GooRoute(mode, input, output, policy, rank, sequence, energy, fluid, chemical, stock);
    }

    public GooRoute withStock(Stock next) {
        return new GooRoute(mode, input, output, distribution, priority, order, energy, fluid, chemical, next);
    }

    public GooRoute withPort(Medium medium, boolean outgoing, Port port) {
        Ports pair = outgoing ? new Ports(input(medium), port) : new Ports(port, output(medium));
        return new GooRoute(mode, medium == Medium.ITEM ? pair.input : input, medium == Medium.ITEM ? pair.output : output,
                distribution, priority, order, medium == Medium.ENERGY ? pair : energy,
                medium == Medium.FLUID ? pair : fluid, medium == Medium.CHEMICAL ? pair : chemical, stock);
    }

    /** Acceleration is the only choice left to the player. Channels decide the rest of the mode. */
    public GooRoute boosted(boolean on) {
        return withMode(on ? routed() ? Mode.COMBINED : Mode.ACCELERATE : routed() ? Mode.LOGISTICS : Mode.MONITOR);
    }

    public boolean accelerates() { return mode == Mode.ACCELERATE || mode == Mode.COMBINED; }

    // Channel zero closes the port. A null side tries the six external faces, never internal access.
    public record Port(int channel, @Nullable Direction side, @Nullable ResourceLocation filter, GooFilter rules) {
        public Port(int channel, Direction side, ResourceLocation filter) {
            this(channel, side, filter, filter == null ? GooFilter.EMPTY : GooFilter.exact(java.util.List.of(filter)));
        }

        public Port withRules(GooFilter value) {
            return new Port(channel, side, value.icon(), value);
        }
        public boolean valid() {
            return channel >= 0 && channel <= CHANNELS && rules.valid() && java.util.Objects.equals(filter, rules.icon());
        }

        public boolean supported(int mask) {
            return channel == 0 || mask != 0 && (side == null || (mask & (1 << side.ordinal())) != 0);
        }

        boolean accepts(ItemStack stack) {
            return !stack.isEmpty() && rules.accepts(stack.getItem());
        }

        private CompoundTag save() {
            var tag = new CompoundTag();
            tag.putInt("channel", channel);
            if (side != null) tag.putString("face", side.getName());
            rules.save(tag);
            return tag;
        }

        private static Port load(CompoundTag tag) {
            var side = Direction.byName(tag.getString("face"));
            var filter = tag.contains("item") ? ResourceLocation.tryParse(tag.getString("item")) : null;
            if (tag.contains("face") && side == null || tag.contains("item") && filter == null) return OFF;
            var port = new Port(tag.getInt("channel"), side, filter);
            if (tag.contains("filters")) return port.withRules(GooFilter.load(tag));
            return port.valid() ? port : OFF;
        }

        private void write(FriendlyByteBuf buf) {
            buf.writeByte(channel);
            buf.writeNullable(side, FriendlyByteBuf::writeEnum);
            rules.write(buf);
        }

        private static Port read(FriendlyByteBuf buf) {
            return new Port(buf.readUnsignedByte(), buf.readNullable(b -> b.readEnum(Direction.class)),
                    null).withRules(GooFilter.read(buf));
        }
    }

    public CompoundTag save() {
        var tag = new CompoundTag();
        tag.putString("mode", mode.name());
        tag.put("input", input.save());
        tag.put("output", output.save());
        tag.putString("distribution", distribution.name());
        tag.putInt("priority", priority);
        tag.putInt("order", order);
        energy.save(tag, "energy");
        fluid.save(tag, "fluid");
        chemical.save(tag, "chemical");
        stock.save(tag);
        return tag;
    }

    public static GooRoute load(CompoundTag tag) {
        Distribution distribution = Distribution.ROUND_ROBIN;
        for (var value : Distribution.values()) {
            if (value.name().equals(tag.getString("distribution"))) distribution = value;
        }
        try {
            return new GooRoute(Mode.valueOf(tag.getString("mode")), Port.load(tag.getCompound("input")),
                    Port.load(tag.getCompound("output")), distribution, Math.clamp(tag.getInt("priority"), -MAX_RANK, MAX_RANK),
                    Math.clamp(tag.getInt("order"), 0, MAX_RANK), Ports.load(tag.getCompound("energy")),
                    Ports.load(tag.getCompound("fluid")), Ports.load(tag.getCompound("chemical")), Stock.load(tag));
        } catch (IllegalArgumentException ignored) {
            return DEFAULT;
        }
    }

    public void write(FriendlyByteBuf buf) {
        buf.writeEnum(mode);
        input.write(buf);
        output.write(buf);
        buf.writeEnum(distribution);
        buf.writeShort(priority);
        buf.writeShort(order);
        energy.write(buf);
        fluid.write(buf);
        chemical.write(buf);
        stock.write(buf);
    }

    public static GooRoute read(FriendlyByteBuf buf) {
        return new GooRoute(buf.readEnum(Mode.class), Port.read(buf), Port.read(buf),
                buf.readEnum(Distribution.class), buf.readShort(), buf.readShort(),
                Ports.read(buf), Ports.read(buf), Ports.read(buf), Stock.read(buf));
    }
}
