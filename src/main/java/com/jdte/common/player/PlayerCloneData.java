package com.jdte.common.player;

import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.common.util.INBTSerializable;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import com.jdte.setup.JDTEAttachments;
import com.jdte.common.items.EntitySample;
import net.minecraft.nbt.NbtOps;

/** The inactive body's state. The currently controlled body uses the real player's inventory. */
public final class PlayerCloneData implements INBTSerializable<CompoundTag> {
    // The first record retains the legacy flat NBT layout. Only the attachment root owns siblings.
    public record Key(UUID owner, UUID cloneId) {}
    private UUID id = UUID.randomUUID();
    private final List<PlayerCloneData> additional = new ArrayList<>();
    private int selected;
    private CompoundTag recovery;
    private int coreTier;
    private EntitySample appearance;

    @Nullable public EntitySample appearance() { return appearance; }
    public void setAppearance(@Nullable EntitySample sample) { appearance = sample; }
    private GlobalPos station;
    private int outage;
    public final Work work = new Work();

    public static final class Work {
        public int command;
        public int cursor;
        public int delay;
        public float yaw;
        public int stance;
        public final int[] intervals = new int[6];

        public void clear() {
            command = cursor = delay = stance = 0;
            yaw = 0;
            java.util.Arrays.fill(intervals, 0);
        }

        private CompoundTag save() {
            var tag = new CompoundTag();
            tag.putInt("command", command);
            tag.putInt("cursor", cursor);
            tag.putInt("delay", delay);
            tag.putFloat("yaw", yaw);
            tag.putInt("stance", stance);
            tag.putIntArray("intervals", intervals.clone());
            return tag;
        }

        private void load(CompoundTag tag) {
            clear();
            command = tag.getInt("command");
            cursor = Math.max(0, tag.getInt("cursor"));
            delay = Mth.clamp(tag.getInt("delay"), 0, 1200);
            yaw = tag.getFloat("yaw");
            stance = tag.getInt("stance") & 63;
            int[] saved = tag.getIntArray("intervals");
            for (int i = 0; i < Math.min(saved.length, intervals.length); i++) {
                intervals[i] = Mth.clamp(saved[i], 0, 200);
            }
        }
    }

    public int coreTier() { return coreTier; }
    public void setCoreTier(int tier) { coreTier = Mth.clamp(tier, 0, 2); }
    @Nullable public GlobalPos station() { return station; }
    public void link(GlobalPos location) { station = location; }
    public int outage() { return outage; }
    public void setOutage(int seconds) { outage = Math.max(seconds, 0); }

    public static PlayerCloneData current(ServerPlayer player) {
        return player.getData(JDTEAttachments.PLAYER_CLONE).selected();
    }

    public UUID id() { return id; }
    public Key key(ServerPlayer owner) { return new Key(owner.getUUID(), id); }
    public int size() { return additional.size() + 1; }
    public int index() { return selected; }
    public PlayerCloneData at(int index) { return index == 0 ? this : additional.get(index - 1); }
    public PlayerCloneData selected() { return at(selected); }

    public boolean select(int index) {
        if (index < 0 || index >= size() || selected().controllingClone()) return false;
        selected = index;
        return true;
    }

    public PlayerCloneData addClone() {
        var next = new PlayerCloneData();
        additional.add(next);
        return next;
    }

    private static final float DEFAULT_CLONE_HEALTH = 10.0F;
    @Nullable
    private Body parkedBody;
    private boolean controllingClone;
    private boolean stored;
    private ListTag dormantAccessories = new ListTag();
    private final long[][] recordings = new long[PlayerCloneRecording.CLIPS][];
    private static final long[] NO_RECORDING = {};
    private int inventoryRevision;
    private int accessoriesRevision;
    private float cloneHealth = DEFAULT_CLONE_HEALTH;

    @Nullable
    public Body parkedBody() {
        return parkedBody;
    }

    public boolean controllingClone() {
        return controllingClone;
    }

    public boolean stored() {
        return stored;
    }

    public boolean deployed() {
        return parkedBody != null && !stored;
    }

    public float cloneHealth() {
        return cloneHealth;
    }

    public void setCloneHealth(float health) {
        cloneHealth = Float.isFinite(health) ? Math.max(0, health) : DEFAULT_CLONE_HEALTH;
    }

    public long[] recording(int index) {
        long[] clip = recordings[index];
        return clip == null ? NO_RECORDING : clip;
    }

    public void setRecording(int index, long[] clip) {
        recordings[index] = clip;
    }

    public void moveParked(Position position, int selectedSlot) {
        if (parkedBody != null) {
            parkedBody = new Body(position, parkedBody.items(), selectedSlot, parkedBody.accessories());
        }
    }

    public int inventoryRevision() {
        return inventoryRevision;
    }

    public void saveParkedInventory(Inventory inventory) {
        if (parkedBody != null) {
            parkedBody.saveInventory(inventory);
            inventoryRevision++;
        }
    }

    public int accessoriesRevision() {
        return accessoriesRevision;
    }

    public void saveParkedAccessories(ListTag entries) {
        if (parkedBody != null && !parkedBody.accessories().equals(entries)) {
            parkedBody.accessories().clear();
            parkedBody.accessories().addAll(entries);
            accessoriesRevision++;
        }
    }

    public void place(Position position) {
        parkedBody = parkedBody == null ? new Body(position, new ListTag(), 0)
                : new Body(position, parkedBody.items(), parkedBody.selectedSlot(), parkedBody.accessories());
        stored = false;
    }

    public boolean store() {
        if (!deployed() || controllingClone) {
            return false;
        }
        stored = true;
        work.clear();
        return true;
    }

    public void exchange(Body outgoing) {
        parkedBody = outgoing;
        controllingClone = !controllingClone;
    }

    public void copyFrom(PlayerCloneData original) {
        coreTier = original.coreTier;
        appearance = original.appearance;
        work.load(original.work.save());
        station = original.station;
        outage = original.outage;
        id = original.id;
        selected = original.selected;
        recovery = original.recovery == null ? null : original.recovery.copy();
        additional.clear();
        for (var clone : original.additional) addClone().copyFrom(clone);
        Body body = original.parkedBody;
        parkedBody = body == null ? null : new Body(body.position(), body.items().copy(), body.selectedSlot(),
                body.accessories().copy());
        controllingClone = original.controllingClone;
        stored = original.stored;
        cloneHealth = original.cloneHealth;
        dormantAccessories = original.dormantAccessories.copy();
        for (int i = 0; i < recordings.length; i++) {
            recordings[i] = original.recording(i).clone();
        }
    }

    public ListTag dormantAccessories() {
        return dormantAccessories;
    }

    public void setDormantAccessories(ListTag accessories) {
        dormantAccessories = accessories;
    }

    @Override
    public CompoundTag serializeNBT(HolderLookup.Provider provider) {
        CompoundTag tag = writeBody();
        if (!additional.isEmpty()) {
            ListTag siblings = new ListTag();
            for (var clone : additional) siblings.add(clone.writeBody());
            tag.put("additional_clones", siblings);
            tag.putUUID("selected_clone", selected().id);
        }
        return tag;
    }

    private CompoundTag writeBody() {
        CompoundTag tag = new CompoundTag();
        tag.putUUID("clone_id", id);
        tag.putInt("core_tier", coreTier);
        if (appearance != null) {
            EntitySample.CODEC.encodeStart(NbtOps.INSTANCE, appearance).result().ifPresent(value -> tag.put("appearance", value));
        }
        tag.putInt("outage", outage);
        if (work.command != 0) tag.put("work", work.save());
        if (station != null) {
            tag.putString("station_level", station.dimension().location().toString());
            tag.putLong("station_pos", station.pos().asLong());
        }
        if (recovery != null) tag.put("recovery", recovery.copy());
        if (parkedBody != null) {
            Position pos = parkedBody.position();
            tag.putString("dimension", pos.dimension().location().toString());
            tag.putDouble("x", pos.x());
            tag.putDouble("y", pos.y());
            tag.putDouble("z", pos.z());
            tag.putFloat("yaw", pos.yaw());
            tag.putFloat("pitch", pos.pitch());
            tag.put("items", parkedBody.items().copy());
            if (!parkedBody.accessories().isEmpty()) {
                tag.put("accessories", parkedBody.accessories().copy());
            }
            tag.putInt("selected_slot", parkedBody.selectedSlot());
            tag.putFloat("clone_health", cloneHealth);
            tag.putBoolean("controlling_clone", controllingClone);
            if (stored) {
                tag.putBoolean("stored", true);
            }
        }
        if (!dormantAccessories.isEmpty()) {
            tag.put("dormant_accessories", dormantAccessories.copy());
        }
        for (int i = 0; i < recordings.length; i++) {
            if (recording(i).length != 0) {
                tag.putLongArray("recording_" + i, recordings[i]);
            }
        }
        return tag;
    }

    @Override
    public void deserializeNBT(HolderLookup.Provider provider, CompoundTag tag) {
        selected = 0;
        additional.clear();
        readBody(tag);
        UUID chosen = tag.hasUUID("selected_clone") ? tag.getUUID("selected_clone") : id;
        var seen = new java.util.HashSet<UUID>();
        seen.add(id);
        for (var entry : tag.getList("additional_clones", Tag.TAG_COMPOUND)) {
            var clone = addClone();
            clone.readBody((CompoundTag) entry);
            if (!seen.add(clone.id)) clone.id = UUID.randomUUID();
            if (clone.id.equals(chosen)) selected = additional.size();
        }
        for (int i = 0; i < size(); i++) if (at(i).controllingClone()) selected = i;
    }

    private void readBody(CompoundTag tag) {
        setCoreTier(tag.getInt("core_tier"));
        appearance = tag.contains("appearance") ? EntitySample.CODEC.parse(NbtOps.INSTANCE,
                tag.getCompound("appearance")).result().orElse(null) : null;
        work.load(tag.getCompound("work"));
        setOutage(tag.getInt("outage"));
        var dimension = ResourceLocation.tryParse(tag.getString("station_level"));
        station = dimension != null && tag.contains("station_pos", Tag.TAG_LONG)
                ? GlobalPos.of(ResourceKey.create(Registries.DIMENSION, dimension), BlockPos.of(tag.getLong("station_pos"))) : null;
        this.id = tag.hasUUID("clone_id") ? tag.getUUID("clone_id") : UUID.randomUUID();
        recovery = tag.contains("recovery") ? tag.getCompound("recovery").copy() : null;
        ResourceLocation id = ResourceLocation.tryParse(tag.getString("dimension"));
        if ((tag.contains("dimension") && (id == null || !tag.contains("dimension", Tag.TAG_STRING)))
                || (!tag.contains("dimension") && (tag.contains("items") || tag.contains("accessories")))) {
            recovery = tag.copy();
        }
        if (tag.contains("dimension", Tag.TAG_STRING) && id != null) {
            Position pos = new Position(ResourceKey.create(Registries.DIMENSION, id),
                    tag.getDouble("x"), tag.getDouble("y"), tag.getDouble("z"), tag.getFloat("yaw"), tag.getFloat("pitch"));
            parkedBody = new Body(pos, tag.getList("items", Tag.TAG_COMPOUND).copy(),
                    Mth.clamp(tag.getInt("selected_slot"), 0, Inventory.getSelectionSize() - 1),
                    tag.getList("accessories", Tag.TAG_COMPOUND).copy());
        } else {
            parkedBody = null;
        }
        controllingClone = parkedBody != null && tag.getBoolean("controlling_clone");
        stored = parkedBody != null && !controllingClone && tag.getBoolean("stored");
        setCloneHealth(tag.contains("clone_health", Tag.TAG_ANY_NUMERIC) ? tag.getFloat("clone_health") : DEFAULT_CLONE_HEALTH);
        dormantAccessories = tag.getList("dormant_accessories", Tag.TAG_COMPOUND).copy();
        for (int i = 0; i < recordings.length; i++) {
            long[] clip = tag.getLongArray("recording_" + i);
            if (clip.length > PlayerCloneRecording.MAX_TICKS) recovery = tag.copy();
            recordings[i] = clip.length <= PlayerCloneRecording.MAX_TICKS ? clip : null;
        }
    }

    public record Body(Position position, ListTag items, int selectedSlot, ListTag accessories) {
        public Body(Position position, ListTag items, int selectedSlot) {
            this(position, items, selectedSlot, new ListTag());
        }

        public static Body capture(ServerPlayer player, Position position) {
            Inventory inventory = player.getInventory();
            return new Body(position, inventory.save(new ListTag()), inventory.selected);
        }

        public void loadInto(Inventory inventory) {
            inventory.load(items);
            inventory.selected = selectedSlot;
            inventory.setChanged();
        }

        public void saveInventory(Inventory inventory) {
            items.clear();
            inventory.save(items);
        }
    }

    public record Position(ResourceKey<Level> dimension, double x, double y, double z, float yaw, float pitch) {
        public static Position of(ServerPlayer player) {
            return new Position(player.level().dimension(), player.getX(), player.getY(), player.getZ(),
                    player.getYRot(), player.getXRot());
        }

        public BlockPos blockPos() {
            return BlockPos.containing(x, y, z);
        }
    }
}
