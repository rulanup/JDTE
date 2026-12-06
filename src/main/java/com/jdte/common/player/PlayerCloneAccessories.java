package com.jdte.common.player;

import com.jdte.common.integrations.curios.PlayerCloneCuriosIntegration;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.items.ItemHandlerHelper;
import net.neoforged.neoforge.items.wrapper.PlayerMainInvWrapper;

import javax.annotation.Nullable;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public final class PlayerCloneAccessories {
    private PlayerCloneAccessories() {
    }

    @Nullable
    public static Access find(Player player) {
        return ModList.get().isLoaded("curios") ? PlayerCloneCuriosIntegration.find(player) : null;
    }

    @Nullable
    public static AutomationInventory loadAutomation(Player actor, ListTag saved) {
        Access access = find(actor);
        return access == null ? null : new AutomationInventory(access, actor.registryAccess(), saved);
    }

    public static void exchange(Player player, PlayerCloneData data, PlayerCloneData.Body incoming,
                                PlayerCloneData.Body outgoing) {
        Access access = find(player);
        if (access == null) {
            outgoing.accessories().addAll(data.dormantAccessories());
            data.setDormantAccessories(incoming.accessories().copy());
            return;
        }
        var registries = player.registryAccess();
        var keys = new HashSet<Key>();
        for (Key key : access.equippedKeys()) {
            ItemStack stack = access.get(key);
            if (!stack.isEmpty()) {
                outgoing.accessories().add(key.save(stack, registries));
                keys.add(key);
                access.set(key, ItemStack.EMPTY);
            }
        }
        int extraIndex = 0;
        for (int i = 0; i < data.dormantAccessories().size(); i++) {
            CompoundTag entry = data.dormantAccessories().getCompound(i).copy();
            if (!keys.add(Key.read(entry))) {
                Key extra;
                do {
                    extra = new Key("", extraIndex++, false);
                } while (!keys.add(extra));
                extra.writeSlot(entry);
            }
            outgoing.accessories().add(entry);
        }
        restore(player, data, access, incoming.accessories());
    }

    public static void restoreDormant(Player player, PlayerCloneData data) {
        Access access = find(player);
        if (access != null && !data.dormantAccessories().isEmpty()) {
            restore(player, data, access, data.dormantAccessories());
        }
    }

    private static void restore(Player player, PlayerCloneData data, Access access, ListTag entries) {
        ListTag unresolved = new ListTag();
        PlayerMainInvWrapper inventory = new PlayerMainInvWrapper(player.getInventory());
        var registries = player.registryAccess();
        for (int i = 0; i < entries.size(); i++) {
            CompoundTag entry = entries.getCompound(i);
            Key key = Key.read(entry);
            ItemStack stack = key.load(entry, registries);
            if (stack.isEmpty()) {
                unresolved.add(entry.copy());
            } else if (access.exists(key) && access.get(key).isEmpty() && access.mayPlace(key, stack)
                    && stack.getCount() <= access.limit(key)) {
                access.set(key, stack);
            } else {
                ItemStack remaining = ItemHandlerHelper.insertItemStacked(inventory, stack, false);
                if (!remaining.isEmpty()) {
                    unresolved.add(key.save(remaining, registries));
                }
            }
        }
        data.setDormantAccessories(unresolved);
        if (!unresolved.isEmpty()) {
            player.sendSystemMessage(Component.translatable("jdte.screen.player_clone.accessory_retained"));
        }
    }

    public static final class AutomationInventory {
        private final Access access;
        private final HolderLookup.Provider registries;
        private final ListTag pending;
        private Map<Key, ItemStack> lastSaved = Map.of();
        private boolean dirty = true;

        private AutomationInventory(Access access, HolderLookup.Provider registries, ListTag saved) {
            this.access = access;
            this.registries = registries;
            pending = saved.copy();
            restoreAvailable();
        }

        private void restoreAvailable() {
            // A slot-granting curio may make initially unavailable slots usable on a later tick.
            pending.removeIf(tag -> {
                CompoundTag entry = (CompoundTag) tag;
                Key key = Key.read(entry);
                if (!access.exists(key) || !access.get(key).isEmpty()) {
                    return false;
                }
                ItemStack stack = key.load(entry, registries);
                if (stack.isEmpty() || stack.getCount() > access.limit(key) || !access.mayPlace(key, stack)) {
                    return false;
                }
                access.set(key, stack);
                dirty = true;
                return true;
            });
        }

        public void replace(Key key, ItemStack stack) {
            pending.removeIf(tag -> key.equals(Key.read((CompoundTag) tag)));
            if (!stack.isEmpty() && (!access.exists(key) || stack.getCount() > access.limit(key)
                    || !access.mayPlace(key, stack))) {
                if (access.exists(key)) {
                    access.set(key, ItemStack.EMPTY);
                }
                pending.add(key.save(stack, registries));
            } else if (access.exists(key)) {
                access.set(key, stack.copy());
            }
            dirty = true;
        }

        public void save(PlayerCloneData data) {
            restoreAvailable();
            Map<Key, ItemStack> equipped = new LinkedHashMap<>();
            for (Key key : access.equippedKeys()) {
                ItemStack stack = access.get(key);
                if (!stack.isEmpty()) {
                    equipped.put(key, stack);
                }
            }
            // Reading a resized slot can queue an ejected item. Return it before the backpack is saved.
            access.flushInvalidStacks();
            if (!dirty && equipped.size() == lastSaved.size() && equipped.entrySet().stream()
                    .allMatch(entry -> ItemStack.matches(entry.getValue(), lastSaved.getOrDefault(entry.getKey(), ItemStack.EMPTY)))) {
                return;
            }
            ListTag entries = new ListTag();
            equipped.forEach((key, stack) -> entries.add(key.save(stack, registries)));
            var used = new HashSet<>(equipped.keySet());
            int extraIndex = 0;
            for (int i = 0; i < pending.size(); i++) {
                CompoundTag entry = pending.getCompound(i).copy();
                if (!used.add(Key.read(entry))) {
                    Key extra;
                    do {
                        extra = new Key("", extraIndex++, false);
                    } while (!used.add(extra));
                    extra.writeSlot(entry);
                }
                entries.add(entry);
            }
            data.saveParkedAccessories(entries);
            equipped.replaceAll((key, stack) -> stack.copy());
            lastSaved = equipped;
            dirty = false;
        }

        public void release() {
            access.release();
        }
    }

    public record Key(String type, int index, boolean cosmetic) {
        public static Key read(CompoundTag tag) {
            return new Key(tag.getString("type"), tag.getInt("index"), tag.getBoolean("cosmetic"));
        }

        public static Key read(FriendlyByteBuf buffer) {
            return new Key(buffer.readUtf(), buffer.readVarInt(), buffer.readBoolean());
        }

        public void write(FriendlyByteBuf buffer) {
            buffer.writeUtf(type);
            buffer.writeVarInt(index);
            buffer.writeBoolean(cosmetic);
        }

        public CompoundTag save(ItemStack stack, HolderLookup.Provider registries) {
            CompoundTag tag = new CompoundTag();
            writeSlot(tag);
            tag.put("item", stack.save(registries));
            return tag;
        }

        private void writeSlot(CompoundTag tag) {
            tag.putString("type", type);
            tag.putInt("index", index);
            tag.putBoolean("cosmetic", cosmetic);
        }

        public ItemStack load(CompoundTag tag, HolderLookup.Provider registries) {
            return ItemStack.parseOptional(registries, tag.getCompound("item"));
        }
    }

    public interface Access {
        List<Key> equippedKeys();

        List<Key> baseKeys();

        boolean exists(Key key);

        ItemStack get(Key key);

        void set(Key key, ItemStack stack);

        int limit(Key key);

        boolean mayPlace(Key key, ItemStack stack);

        boolean mayPlaceParked(Key key, ItemStack stack);

        boolean mayTake(Key key);

        boolean mayTakeParked(Key key, ItemStack item);

        ResourceLocation icon(Key key);

        void flushInvalidStacks();

        void release();
    }
}
