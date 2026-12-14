package com.jdte.common.manager;

import com.jdte.JDTE;
import com.jdte.common.journal.BrushClassroom;
import com.mojang.logging.LogUtils;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;
import net.minecraft.Util;
import net.minecraft.core.HolderSet;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.TicketType;
import net.minecraft.server.level.progress.ChunkProgressListener;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.chunk.status.ChunkStatus;
import net.minecraft.world.level.dimension.BuiltinDimensionTypes;
import net.minecraft.world.level.dimension.LevelStem;
import net.minecraft.world.level.levelgen.FlatLevelSource;
import net.minecraft.world.level.levelgen.flat.FlatLayerInfo;
import net.minecraft.world.level.levelgen.flat.FlatLevelGeneratorSettings;
import net.minecraft.world.level.storage.DerivedLevelData;
import net.minecraft.world.level.storage.LevelResource;
import net.minecraft.world.level.storage.LevelStorageSource;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.level.LevelEvent;

/** One active visitor per level. Only closed storage is touched off the server thread. */
@SuppressWarnings("deprecation")
final class WorkshopDimension {
    private static final ChunkProgressListener SILENT = new ChunkProgressListener() {
        public void updateSpawnPos(ChunkPos pos) {}
        public void onStatusChange(ChunkPos pos, ChunkStatus status) {}
        public void start() {}
        public void stop() {}
    };

    private static final ChunkPos CENTRE = new ChunkPos(BrushClassroom.WALL);
    private static final String MARKER = ".jdte-brush-workshop-v1";
    final ServerLevel level;
    private final LevelStorageSource.LevelStorageAccess storage;

    private WorkshopDimension(ServerLevel level, LevelStorageSource.LevelStorageAccess storage) {
        this.level = level;
        this.storage = storage;
    }

    private static ResourceKey<Level> key(int slot) {
        return ResourceKey.create(Registries.DIMENSION, JDTE.id("workshop/brush_" + slot));
    }

    private static Path root(MinecraftServer server) {
        return server.getWorldPath(LevelResource.ROOT).resolve("jdte-workshops");
    }

    static boolean owned(Path path) {
        if (!path.getFileName().toString().matches("brush-[0-9]+")
                || !Files.isDirectory(path, LinkOption.NOFOLLOW_LINKS)) return false;
        var marker = path.resolve(MARKER);
        try {
            return Files.isRegularFile(marker, LinkOption.NOFOLLOW_LINKS) && Files.size(marker) < 64
                    && path.getFileName().toString().equals(Files.readString(marker));
        } catch (IOException ignored) {
            return false;
        }
    }

    static void recover(MinecraftServer server) {
        var root = root(server);
        if (!Files.isDirectory(root, LinkOption.NOFOLLOW_LINKS)) return;
        // Snapshot names before admitting players. A new visit must never be a cleanup candidate.
        try (var entries = Files.newDirectoryStream(root, "brush-*")) {
            for (var path : entries) CompletableFuture.runAsync(() -> {
                if (!owned(path)) return;
                try (var storage = LevelStorageSource.createDefault(root).validateAndCreateAccess(path.getFileName().toString())) {
                    if (owned(path) && Files.isDirectory(root, LinkOption.NOFOLLOW_LINKS)) storage.deleteLevel();
                } catch (Exception ex) {
                    LogUtils.getLogger().warn("Cannot reclaim workshop {}", path, ex);
                }
            }, Util.ioPool());
        } catch (IOException ex) {
            LogUtils.getLogger().warn("Cannot list old workshops", ex);
        }
    }

    static WorkshopDimension open(MinecraftServer server, boolean daylight) throws IOException {
        // Recycle keys only after complete removal. NeoForge keeps a timing array for every seen key.
        int slot = 0;
        while (server.getLevel(key(slot)) != null) slot++;
        var key = key(slot);
        var registry = server.registryAccess();
        var config = new FlatLevelGeneratorSettings(Optional.of(HolderSet.direct(List.of())),
                registry.registryOrThrow(Registries.BIOME).getHolderOrThrow(Biomes.PLAINS), List.of());
        config.getLayersInfo().add(new FlatLayerInfo(4, Blocks.BEDROCK));
        config.updateLayers();
        var stem = new LevelStem(registry.registryOrThrow(Registries.DIMENSION_TYPE)
                .getHolderOrThrow(BuiltinDimensionTypes.OVERWORLD), new FlatLevelSource(config));
        var rules = server.getGameRules().copy();
        rules.getRule(GameRules.RULE_DOMOBSPAWNING).set(false, null);
        rules.getRule(GameRules.RULE_DAYLIGHT).set(false, null);
        rules.getRule(GameRules.RULE_WEATHER_CYCLE).set(false, null);
        rules.getRule(GameRules.RULE_RANDOMTICKING).set(0, null);
        var data = new DerivedLevelData(server.getWorldData(), server.getWorldData().overworldData()) {
            @Override public GameRules getGameRules() { return rules; }
            @Override public long getDayTime() { return daylight ? 6000 : 12600; }
            @Override public boolean isRaining() { return false; }
            @Override public boolean isThundering() { return false; }
        };

        // Never point deleteLevel at the host save, a supplied path, or a pre-existing directory.
        Path root = root(server);
        Files.createDirectories(root);
        if (!Files.isDirectory(root, LinkOption.NOFOLLOW_LINKS)) throw new IOException("Invalid workshop directory");
        Path fresh = Files.createTempDirectory(root, "brush-");
        Files.writeString(fresh.resolve(MARKER), fresh.getFileName().toString(), StandardOpenOption.CREATE_NEW);
        var storage = LevelStorageSource.createDefault(root).createAccess(fresh.getFileName().toString());
        ServerLevel level = null;
        try {
            level = new ServerLevel(server, Util.backgroundExecutor(), storage, data, key, stem, SILENT,
                    false, 0L, List.of(), false, null);
            level.getChunkSource().setViewDistance(2);
            level.getChunkSource().setSimulationDistance(2);
            level.getWorldBorder().setCenter(8, 8);
            level.getWorldBorder().setSize(32);
            server.forgeGetWorldMap().put(key, level);
            server.markWorldsDirty();
            NeoForge.EVENT_BUS.post(new LevelEvent.Load(level));
            // Let normal chunk scheduling prepare the floor. Never wait for worldgen in the packet handler.
            level.getChunkSource().addRegionTicket(TicketType.FORCED, CENTRE, 2, CENTRE);
            return new WorkshopDimension(level, storage);
        } catch (RuntimeException ex) {
            if (level != null) new WorkshopDimension(level, storage).close();
            else delete(storage);
            throw ex;
        }
    }

    boolean ready() {
        return level.getChunkSource().getChunkNow(CENTRE.x, CENTRE.z) != null;
    }

    void release() {
        level.getChunkSource().removeRegionTicket(TicketType.FORCED, CENTRE, 2, CENTRE);
    }

    boolean drained() {
        if (!level.players().isEmpty()) return false;
        var source = level.getChunkSource();
        source.removeTicketsOnClosing();
        return !source.chunkMap.hasWork();
    }

    void close() {
        var server = level.getServer();
        if (server.forgeGetWorldMap().remove(level.dimension(), level)) {
            server.markWorldsDirty();
            NeoForge.EVENT_BUS.post(new LevelEvent.Unload(level));
        }
        try {
            level.close();
        } catch (IOException ex) {
            LogUtils.getLogger().warn("Closing workshop {}", level.dimension(), ex);
        } finally {
            delete(storage);
        }
    }

    void afterServerClose() { delete(storage); }

    private static void delete(LevelStorageSource.LevelStorageAccess storage) {
        CompletableFuture.runAsync(() -> {
            try (storage) {
                storage.deleteLevel();
            } catch (IOException ex) {
                LogUtils.getLogger().warn("Cannot remove temporary workshop {}", storage.getLevelId(), ex);
            }
        }, Util.ioPool());
    }
}
