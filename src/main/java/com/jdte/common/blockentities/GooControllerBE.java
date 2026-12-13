package com.jdte.common.blockentities;

import com.jdte.common.content.JDTEContentControl;
import com.jdte.common.manager.ExtendedTimeAccelerationManager;
import com.jdte.common.manager.GooContributor;
import com.jdte.common.manager.GooLinkManager;
import com.jdte.setup.JDTEBlockEntities;
import com.jdte.setup.JDTEBlocks;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

public final class GooControllerBE extends BlockEntity implements TimeAcceleratorMachine, GooContributor {
    public enum Status { ONLINE, PAUSED, CONFLICT, OVERFLOW }
    public record Row(BlockPos pos, Block block, GooRoute route, int faces, boolean canAccelerate, boolean moving) {}
    private record Rule(Block block, GooRoute route) {}
    private final Map<BlockPos, Rule> rules = new HashMap<>();
    private final Map<BlockPos, GooItemRouter.Device> devices = new LinkedHashMap<>();
    private final Set<BlockPos> boosted = new LinkedHashSet<>();
    private final Set<BlockPos> suppressed = new LinkedHashSet<>();
    private GooItemRouter router = new GooItemRouter();
    private GooLinkManager.Network network;
    private Status status = Status.ONLINE;
    private long lastTick = Long.MIN_VALUE;
    private int revision;

    public GooControllerBE(BlockPos pos, BlockState state) {
        super(JDTEBlockEntities.GOO_CONTROLLER.get(), pos, state);
    }

    public int revision() { return revision; }
    public int size() { return network == null ? 0 : network.links().size(); }
    public Status status() { return status; }

    public List<Row> rows() {
        var rows = new ArrayList<Row>(devices.size());
        for (var device : devices.values()) {
            int faces = 0;
            for (var face : device.faces.keySet()) faces |= 1 << face.ordinal();
            rows.add(new Row(device.pos, device.block, device.route, faces, device.canAccelerate,
                    device.lastTransfer >= level.getGameTime() - 20));
        }
        return rows;
    }

    public boolean configure(int expected, List<BlockPos> selection, GooRoute route) {
        if (!(level instanceof ServerLevel server) || network == null || !network.valid(server) || expected != revision
                || selection.isEmpty() || selection.size() > GooLinkManager.MAX_LINKS || !route.input().valid()
                || !route.output().valid() || status == Status.CONFLICT || status == Status.OVERFLOW) return false;
        int additions = 0;
        for (var pos : selection) {
            var device = devices.get(pos);
            if (device == null || !device.available(server) || route.accelerates() && !device.canAccelerate
                    || route.logistics() && device.faces.isEmpty()) return false;
            if (!rules.containsKey(pos)) additions++;
        }
        if (rules.size() + additions > GooLinkManager.MAX_LINKS && !route.equals(GooRoute.DEFAULT)) {
            rules.keySet().removeIf(pos -> !devices.containsKey(pos) && server.hasChunkAt(pos));
            if (rules.size() + additions > GooLinkManager.MAX_LINKS) return false;
        }
        for (var pos : selection) {
            if (route.equals(GooRoute.DEFAULT)) rules.remove(pos);
            else rules.put(pos, new Rule(devices.get(pos).block, route));
        }
        revision++;
        for (var pos : selection) devices.get(pos).route = route;
        updateRouting();
        setChanged();
        return true;
    }

    @Override public boolean isActive() { return !isRemoved() && status == Status.ONLINE; }

    @Override public boolean hasHost(ServerLevel level, BlockPos pos) {
        var device = devices.get(pos);
        return device != null && boosted.contains(pos) && device.available(level);
    }

    public void tick(ServerLevel server) {
        long now = server.getGameTime();
        if (lastTick == now || !JDTEContentControl.current().isBlockEnabled(getBlockState().getBlock())) return;
        lastTick = now;
        if (network == null || !network.valid(server)) rebuild(server);
        if (status == Status.CONFLICT || status == Status.OVERFLOW) return;
        status = server.hasNeighborSignal(worldPosition) ? Status.PAUSED : Status.ONLINE;
        if (status != Status.ONLINE) return;
        if (!boosted.isEmpty() || !suppressed.isEmpty()) {
            ExtendedTimeAccelerationManager.controlGoo(server, this, boosted, suppressed);
        }
        if ((now + worldPosition.asLong()) % 5 == 0) router.pulse(server);
    }

    private void rebuild(ServerLevel server) {
        revision++;
        network = GooLinkManager.discover(server, worldPosition, state -> state.is(JDTEBlocks.GOO_CONTROLLER.get()));
        status = network.overflow() ? Status.OVERFLOW : Status.ONLINE;
        devices.clear();
        boosted.clear();
        suppressed.clear();
        router = new GooItemRouter();
        if (network.overflow()) return;
        for (var pos : network.links()) {
            if (pos.equals(worldPosition)) continue;
            var block = server.getBlockState(pos).getBlock();
            if (block == JDTEBlocks.GOO_CONTROLLER.get()) {
                status = Status.CONFLICT;
                continue;
            }
            var rule = rules.get(pos);
            var route = rule != null && rule.block == block ? rule.route : GooRoute.DEFAULT;
            var device = new GooItemRouter.Device(server, pos, route);
            if (device.faces.isEmpty() && !device.canAccelerate) continue;
            devices.put(pos, device);
        }
        updateRouting();
    }

    private void updateRouting() {
        boosted.clear();
        suppressed.clear();
        router = new GooItemRouter();
        for (var device : devices.values()) {
            device.nextTarget = 0;
            var route = device.route;
            var pos = device.pos;
            router.add(device);
            if (route.accelerates() && device.canAccelerate) boosted.add(pos);
            if (route.mode() == GooRoute.Mode.LOGISTICS) suppressed.add(pos);
        }
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        var entries = new ListTag();
        rules.forEach((pos, rule) -> {
            var entry = rule.route.save();
            entry.putLong("offset", pos.subtract(worldPosition).asLong());
            entry.putString("block", BuiltInRegistries.BLOCK.getKey(rule.block).toString());
            entries.add(entry);
        });
        tag.put("routes", entries);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        network = null;
        rules.clear();
        for (Tag value : tag.getList("routes", Tag.TAG_COMPOUND)) {
            if (rules.size() >= GooLinkManager.MAX_LINKS) break;
            var entry = (CompoundTag) value;
            var id = ResourceLocation.tryParse(entry.getString("block"));
            if (id == null || !BuiltInRegistries.BLOCK.containsKey(id)) continue;
            var pos = worldPosition.offset(BlockPos.of(entry.getLong("offset")));
            rules.put(pos, new Rule(BuiltInRegistries.BLOCK.get(id), GooRoute.load(entry)));
        }
    }
}
