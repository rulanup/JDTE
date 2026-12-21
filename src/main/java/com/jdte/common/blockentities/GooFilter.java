package com.jdte.common.blockentities;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;

public final class GooFilter {
    public static final int SIZE = 36;
    public enum Kind { ITEM, MOD, TAG, RESOURCE }
    public record Rule(Kind kind, ResourceLocation sample, ResourceLocation tag) {
        public String key() {
            return switch (kind) {
                case ITEM, RESOURCE -> sample.toString();
                case MOD -> "@" + sample.getNamespace();
                case TAG -> "#" + tag;
            };
        }
    }
    public static final GooFilter EMPTY = new GooFilter(false, List.of());
    private final boolean deny;
    private final List<Rule> rules;
    private final Set<Item> items = new HashSet<>();
    private final Set<String> mods = new HashSet<>();
    private final Set<TagKey<Item>> tags = new HashSet<>();

    public GooFilter(boolean deny, List<Rule> rules) {
        if (rules.size() > SIZE) throw new IllegalArgumentException("Too many filters");
        this.deny = deny;
        this.rules = List.copyOf(rules);
        for (var rule : rules) {
            switch (rule.kind) {
                case RESOURCE -> { /* Valid only on a typed direct wire. */ }
                case ITEM -> items.add(BuiltInRegistries.ITEM.get(rule.sample));
                case MOD -> mods.add(rule.sample.getNamespace());
                case TAG -> tags.add(TagKey.create(Registries.ITEM, rule.tag));
            }
        }
    }

    public static GooFilter resource(ResourceLocation id) {
        return new GooFilter(false,List.of(new Rule(Kind.RESOURCE,id,null)));
    }

    public boolean validFor(GooRoute.Medium medium) {
        if (medium == GooRoute.Medium.ITEM) return valid();
        if (empty()) return true;
        if (deny || rules.size()!=1 || rules.getFirst().kind!=Kind.RESOURCE
                || icon().getPath().isEmpty() || icon().toString().length()>256) return false;
        return switch (medium) {
            case FLUID -> BuiltInRegistries.FLUID.containsKey(icon());
            case CHEMICAL -> net.neoforged.fml.ModList.get().isLoaded("mekanism")
                    && com.jdte.common.integrations.MekanismGooIntegration.known(icon());
            default -> false;
        };
    }

    public static GooFilter exact(List<ResourceLocation> ids) {
        return ids.isEmpty() ? EMPTY : new GooFilter(false, ids.stream().map(id -> new Rule(Kind.ITEM, id, null)).toList());
    }

    public boolean deny() { return deny; }
    public List<Rule> rules() { return rules; }
    public boolean empty() { return rules.isEmpty(); }
    public boolean exactOnly() { return !deny && tags.isEmpty() && mods.isEmpty(); }
    public ResourceLocation icon() { return empty() ? null : rules.getFirst().sample; }

    public boolean valid() {
        return items.size() + mods.size() + tags.size() == rules.size()
                && rules.stream().allMatch(r -> BuiltInRegistries.ITEM.get(r.sample) != Items.AIR
                && (r.tag == null || r.tag.toString().length() <= 128));
    }

    public boolean accepts(Item item) {
        if (empty()) return true;
        if (items.contains(item) || !mods.isEmpty() && mods.contains(BuiltInRegistries.ITEM.getKey(item).getNamespace())) return !deny;
        for (var tag : tags) if (BuiltInRegistries.ITEM.wrapAsHolder(item).is(tag)) return !deny;
        return deny;
    }

    public void save(CompoundTag tag) {
        if (empty()) return;
        tag.putBoolean("deny", deny);
        var entries = new ListTag();
        for (var rule : rules) {
            var entry = new CompoundTag();
            entry.putString("kind", rule.kind.name());
            entry.putString("sample", rule.sample.toString());
            if (rule.tag != null) entry.putString("tag", rule.tag.toString());
            entries.add(entry);
        }
        tag.put("filters", entries);
    }

    public static GooFilter load(CompoundTag tag) {
        var rules = new ArrayList<Rule>();
        for (var element : tag.getList("filters", Tag.TAG_COMPOUND)) {
            var entry = (CompoundTag) element;
            var kind = Kind.valueOf(entry.getString("kind"));
            rules.add(new Rule(kind, ResourceLocation.parse(entry.getString("sample")),
                    kind == Kind.TAG ? ResourceLocation.parse(entry.getString("tag")) : null));
        }
        return rules.isEmpty() ? EMPTY : new GooFilter(tag.getBoolean("deny"), rules);
    }

    public void write(FriendlyByteBuf buf) {
        buf.writeByte(rules.size() | (deny ? 64 : 0));
        for (var rule : rules) {
            buf.writeEnum(rule.kind);
            if (rule.kind == Kind.RESOURCE) buf.writeUtf(rule.sample.toString(),256);
            else buf.writeVarInt(BuiltInRegistries.ITEM.getId(BuiltInRegistries.ITEM.get(rule.sample)));
            if (rule.kind == Kind.TAG) buf.writeUtf(rule.tag.toString(), 128);
        }
    }

    public static GooFilter read(FriendlyByteBuf buf) {
        int header = buf.readUnsignedByte();
        if (header == 0) return EMPTY;
        int size = header & 63;
        if (size > SIZE) throw new IllegalArgumentException("Too many filters");
        var rules = new ArrayList<Rule>(size);
        for (int i = 0; i < size; i++) {
            var kind = buf.readEnum(Kind.class);
            var sample = kind == Kind.RESOURCE ? ResourceLocation.parse(buf.readUtf(256))
                    : BuiltInRegistries.ITEM.getKey(BuiltInRegistries.ITEM.byId(buf.readVarInt()));
            rules.add(new Rule(kind, sample, kind == Kind.TAG ? ResourceLocation.parse(buf.readUtf(128)) : null));
        }
        return new GooFilter((header & 64) != 0, rules);
    }

    @Override public int hashCode() { return rules.hashCode() * 31 + Boolean.hashCode(deny); }
    @Override public boolean equals(Object obj) {
        return this == obj || obj instanceof GooFilter other && deny == other.deny && rules.equals(other.rules);
    }
}
