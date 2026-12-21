package com.jdte.common.player;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.world.level.Level;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PlayerCloneDataTest {
    @Test
    void activeClonePersistsTheOwnersParkedInventoryAndLocation() {
        var clonePosition = new PlayerCloneData.Position(Level.NETHER, 10.5, 64, -19.5, 90, 10);
        var home = new PlayerCloneData.Position(Level.OVERWORLD, -7.5, 91, 36.5, 0, 0);
        var ownersItems = new ListTag();
        CompoundTag item = new CompoundTag();
        item.putString("id", "minecraft:diamond");
        item.putInt("count", 17);
        ownersItems.add(item);

        PlayerCloneData data = new PlayerCloneData();
        data.place(clonePosition);
        var cloneInventory = data.parkedBody();
        data.exchange(new PlayerCloneData.Body(home, ownersItems, 4));

        PlayerCloneData reloaded = new PlayerCloneData();
        reloaded.deserializeNBT(null, data.serializeNBT(null));
        assertTrue(reloaded.controllingClone());
        assertEquals(home, reloaded.parkedBody().position());
        assertEquals(4, reloaded.parkedBody().selectedSlot());
        assertEquals(ownersItems, reloaded.parkedBody().items());

        PlayerCloneData respawned = new PlayerCloneData();
        respawned.copyFrom(reloaded);
        respawned.exchange(cloneInventory);
        assertFalse(respawned.controllingClone());
        assertEquals(clonePosition, respawned.parkedBody().position());
        assertTrue(respawned.parkedBody().items().isEmpty());
        assertEquals(ownersItems, reloaded.parkedBody().items());
    }

    @Test
    void legacyFlatSavesAcquireStableIdsEvenBeforeFirstDeployment() {
        var legacy = new CompoundTag();
        var accessories = new ListTag();
        var ring = new CompoundTag();
        ring.putString("type", "ring");
        accessories.add(ring);
        legacy.put("dormant_accessories", accessories);
        legacy.putLongArray("recording_2", new long[]{77});
        var roster = new PlayerCloneData();
        roster.deserializeNBT(null, legacy);
        assertFalse(roster.deployed());
        assertEquals(77, roster.recording(2)[0]);
        assertEquals(accessories, roster.dormantAccessories());
        legacy.putString("dimension", "minecraft:the_nether");
        legacy.putBoolean("controlling_clone", true);
        legacy.put("accessories", accessories);
        roster.deserializeNBT(null, legacy);
        var id = roster.id();
        var loaded = new PlayerCloneData();
        loaded.deserializeNBT(null, roster.serializeNBT(null));
        assertEquals(id, loaded.id());
        assertTrue(loaded.controllingClone());
        assertEquals(Level.NETHER, loaded.parkedBody().position().dimension());
        assertEquals(accessories, loaded.parkedBody().accessories());
        legacy.putString("dimension", "!bad");
        loaded.deserializeNBT(null, legacy);
        assertEquals(legacy, loaded.serializeNBT(null).getCompound("recovery"));
    }

    @Test
    void emptySavesHaveNoClone() {
        PlayerCloneData data = new PlayerCloneData();
        data.deserializeNBT(null, new CompoundTag());
        assertNull(data.parkedBody());
        assertFalse(data.controllingClone());
    }

    @Test
    void recordingsPersistIndependentlyOfDeploymentAndAreCopiedOnRespawn() {
        PlayerCloneData data = new PlayerCloneData();
        long frame = new PlayerCloneRecording.Frame(PlayerCloneRecording.SNEAK | PlayerCloneRecording.USE,
                -173.25F, 32.5F, 8).pack();
        data.setRecording(3, new long[]{frame});

        var save = data.serializeNBT(null);
        save.putLongArray("recording_1", new long[PlayerCloneRecording.MAX_TICKS + 1]);
        PlayerCloneData loaded = new PlayerCloneData();
        loaded.deserializeNBT(null, save);
        assertFalse(loaded.deployed());
        assertEquals(0, loaded.recording(1).length);
        assertEquals(frame, loaded.recording(3)[0]);

        PlayerCloneData copy = new PlayerCloneData();
        copy.copyFrom(loaded);
        copy.recording(3)[0] = 0;
        assertEquals(frame, loaded.recording(3)[0]);

        var decoded = PlayerCloneRecording.Frame.unpack(frame);
        assertEquals(PlayerCloneRecording.SNEAK | PlayerCloneRecording.USE, decoded.flags());
        assertEquals(-173.25F, decoded.yaw(), 0.01F);
        assertEquals(32.5F, decoded.pitch(), 0.01F);
        assertEquals(8, decoded.slot());
    }

    @Test
    void parkedAndDormantAccessorySnapshotsSurviveSavingAndCopying() {
        var position = new PlayerCloneData.Position(Level.OVERWORLD, 10.5, 64, 10.5, 0, 0);
        PlayerCloneData data = new PlayerCloneData();
        data.place(position);
        CompoundTag accessory = new CompoundTag();
        accessory.putString("type", "ring");
        accessory.putInt("index", 1);
        accessory.putBoolean("cosmetic", true);
        data.parkedBody().accessories().add(accessory);
        CompoundTag dormant = new CompoundTag();
        dormant.putString("type", "belt");
        data.dormantAccessories().add(dormant);
        assertTrue(data.store());

        PlayerCloneData loaded = new PlayerCloneData();
        loaded.deserializeNBT(null, data.serializeNBT(null));
        PlayerCloneData copy = new PlayerCloneData();
        copy.copyFrom(loaded);
        copy.place(position);
        assertEquals(accessory, copy.parkedBody().accessories().getCompound(0));
        assertEquals(dormant, copy.dormantAccessories().getCompound(0));
        copy.parkedBody().accessories().clear();
        copy.dormantAccessories().clear();
        assertEquals(1, loaded.parkedBody().accessories().size());
        assertEquals(1, loaded.dormantAccessories().size());
    }

    @Test
    void storedCloneKeepsItsEquipmentWhenSavedAndRedeployed() {
        var oldLocation = new PlayerCloneData.Position(Level.OVERWORLD, 10.5, 64, 10.5, 0, 0);
        var newLocation = new PlayerCloneData.Position(Level.NETHER, 20.5, 70, 30.5, 90, 0);
        var items = new ListTag();
        CompoundTag item = new CompoundTag();
        item.putString("id", "minecraft:iron_pickaxe");
        items.add(item);

        PlayerCloneData data = new PlayerCloneData();
        data.place(oldLocation);
        data.exchange(data.parkedBody());
        assertFalse(data.store());
        data.exchange(new PlayerCloneData.Body(oldLocation, items, 2));
        assertTrue(data.store());
        assertFalse(data.deployed());
        assertFalse(data.store());

        PlayerCloneData reloaded = new PlayerCloneData();
        reloaded.deserializeNBT(null, data.serializeNBT(null));
        assertTrue(reloaded.stored());
        reloaded.place(newLocation);
        assertTrue(reloaded.deployed());
        assertEquals(newLocation, reloaded.parkedBody().position());
        assertEquals(items, reloaded.parkedBody().items());
        assertEquals(2, reloaded.parkedBody().selectedSlot());
    }
}
