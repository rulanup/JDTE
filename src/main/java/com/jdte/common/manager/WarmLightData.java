package com.jdte.common.manager;

import com.jdte.common.network.data.WarmLightPayload;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.saveddata.SavedData;
import net.neoforged.neoforge.network.PacketDistributor;

public final class WarmLightData extends SavedData {
    private static final Factory<WarmLightData> FACTORY = new Factory<>(WarmLightData::new, WarmLightData::read);
    private final Map<BlockPos, Integer> lights = new HashMap<>();

    private static WarmLightData get(ServerLevel level) {
        return level.getDataStorage().computeIfAbsent(FACTORY, "jdte_warm_lights");
    }

    static void load(ServerLevel level) {
        var data = get(level);
        if (!data.lights.isEmpty()) WarmLightIndex.of(level).restore(data.lights);
    }

    public static void update(ServerLevel level, BlockPos pos, int radius) {
        var data = get(level);
        int previous = data.lights.getOrDefault(pos, 0);
        if (previous == radius) return;
        if (radius == 0) data.lights.remove(pos);
        else data.lights.put(pos.immutable(), radius);
        data.setDirty();
        WarmLightIndex.of(level).update(pos, previous, radius);
        PacketDistributor.sendToPlayersInDimension(level, new WarmLightPayload(level.dimension().location(), Map.of(pos.immutable(), radius)));
    }

    static void sync(ServerPlayer player) {
        var level = player.serverLevel();
        var lights = get(level).lights;
        if (lights.isEmpty()) return;
        var batch = new HashMap<BlockPos, Integer>();
        for (var entry : lights.entrySet()) {
            batch.put(entry.getKey(), entry.getValue());
            if (batch.size() == 512) {
                PacketDistributor.sendToPlayer(player, new WarmLightPayload(level.dimension().location(), batch));
                batch = new HashMap<>();
            }
        }
        if (!batch.isEmpty()) PacketDistributor.sendToPlayer(player, new WarmLightPayload(level.dimension().location(), batch));
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
        var entries = new ListTag();
        lights.forEach((pos, radius) -> {
            var entry = new CompoundTag();
            entry.putLong("pos", pos.asLong());
            entry.putInt("radius", radius);
            entries.add(entry);
        });
        tag.put("lights", entries);
        return tag;
    }

    private static WarmLightData read(CompoundTag tag, HolderLookup.Provider registries) {
        var data = new WarmLightData();
        for (var element : tag.getList("lights", Tag.TAG_COMPOUND)) {
            var entry = (CompoundTag) element;
            int radius = entry.getInt("radius");
            if (radius == 32 || radius == 64 || radius == 128 || radius == 256) {
                data.lights.put(BlockPos.of(entry.getLong("pos")), radius);
            }
        }
        return data;
    }
}
