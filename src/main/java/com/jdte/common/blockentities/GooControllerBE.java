package com.jdte.common.blockentities;

import com.jdte.common.content.JDTEContentControl;
import com.jdte.common.manager.ExtendedTimeAccelerationManager;
import com.jdte.common.manager.GooContributor;
import com.jdte.common.manager.GooLinkManager;
import com.jdte.setup.JDTEBlockEntities;
import com.jdte.setup.JDTEBlocks;
import java.util.ArrayList;
import java.util.BitSet;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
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
import net.neoforged.neoforge.capabilities.ICapabilityInvalidationListener;
import net.neoforged.neoforge.items.IItemHandler;

public final class GooControllerBE extends BlockEntity implements TimeAcceleratorMachine, GooContributor {
    public enum Status { ONLINE, PAUSED, CONFLICT, OVERFLOW }
    public static final int NAME_LENGTH = 32;
    private static final int MAX_LABELS = GooLinkManager.MAX_LINKS * 2;
    public record Label(int number, String alias, int color) {
        public String code() { return number < 10 ? "#0" + number : "#" + number; }
    }
    public record Row(BlockPos pos, Block block, GooRoute route, int faces, boolean canAccelerate, boolean moving,
                      boolean inherit, Label label, int activity, GooProfile profile) {
        public Row(BlockPos pos, Block block, GooRoute route, int faces, boolean canAccelerate, boolean moving,
                   boolean inherit, Label label, int activity) {
            this(pos, block, route, faces, canAccelerate, moving, inherit, label, activity, GooProfile.EMPTY);
        }
        public boolean sent(GooRoute.Medium medium) { return (activity & (1 << medium.ordinal())) != 0; }
        public boolean waiting(GooRoute.Medium medium) { return (activity & (16 << medium.ordinal())) != 0; }
        public boolean received(GooRoute.Medium medium) { return (activity & (256 << medium.ordinal())) != 0; }
        public boolean lacksEnergy() { return (activity & 4096) != 0; }
    }
    private record Identity(Block block, Label label) {}
    private final Map<BlockPos, Identity> identities = new LinkedHashMap<>();
    private final Set<BlockPos> removedNodes = new LinkedHashSet<>();

    public boolean containsNode(BlockPos pos) {
        return devices.containsKey(pos) && !removedNodes.contains(pos);
    }

    public List<BlockPos> removedNodes() {
        return removedNodes.stream().filter(devices::containsKey).toList();
    }

    // Resolve links on the server. Validate the entire replacement before publishing it.
    public boolean pasteNodes(int expected, BlockPos source, List<BlockPos> selection,
                              java.util.function.Predicate<BlockPos> mayEdit) {
        if (!(level instanceof ServerLevel server) || !validSelection(expected, selection)) return false;
        var original = devices.get(source);
        if (original == null || removedNodes.contains(source) || !original.available(server) || !mayEdit.test(source)) return false;
        var route = original.route;
        var targets = new LinkedHashSet<>(selection);
        targets.remove(source);
        if (targets.isEmpty()) return false;
        var nextRules = new HashMap<>(rules);
        for (var pos : targets) {
            var device = devices.get(pos);
            if (device == null || removedNodes.contains(pos) || !device.available(server) || !mayEdit.test(pos)
                    || route.accelerates() && !device.canAccelerate || route.logistics() && !device.supports(route)) return false;
            nextRules.put(pos, new Rule(device.block, route));
        }
        if (nextRules.size() > GooLinkManager.MAX_LINKS) return false;
        var next = new ArrayList<GooWire>();
        var attached = new ArrayList<GooWire>();
        for (var wire : wires) {
            boolean incoming = wire.to().equals(source);
            if (incoming || wire.from().equals(source)) {
                var peer = incoming ? wire.from() : wire.to();
                var device = devices.get(peer);
                if (targets.contains(peer) || device == null || removedNodes.contains(peer)
                        || !device.available(server) || !mayEdit.test(peer)
                        || !supports(device, wire.medium(), incoming ? wire.exit() : wire.entry())) return false;
                attached.add(wire);
            }
            if (targets.contains(wire.from()) || targets.contains(wire.to())) {
                if (!server.hasChunkAt(wire.from()) || !server.hasChunkAt(wire.to())
                        || !mayEdit.test(wire.from()) || !mayEdit.test(wire.to())) return false;
            } else next.add(wire);
        }
        if (next.size() + attached.size() * targets.size() > GooWire.LIMIT) return false;
        for (var pos : targets) {
            for (var wire : attached) {
                boolean incoming = wire.to().equals(source);
                if (!supports(devices.get(pos), wire.medium(), incoming ? wire.entry() : wire.exit())) return false;
                next.add(new GooWire(incoming ? wire.from() : pos, incoming ? pos : wire.to(),
                        wire.medium(), wire.exit(), wire.entry(), wire.filter()));
            }
        }
        rules.clear();
        rules.putAll(nextRules);
        for (var pos : targets) devices.get(pos).route = route;
        wires.clear();
        wires.addAll(next);
        revision++;
        updateRouting();
        setChanged();
        return true;
    }

    public boolean toggleNodes(int expected, List<BlockPos> selection, boolean restore) {
        if (!(level instanceof ServerLevel server) || !validSelection(expected, selection)) return false;
        for (var pos : selection) {
            var device = devices.get(pos);
            if (device == null || !device.available(server) || removedNodes.contains(pos) != restore) return false;
        }
        if (restore) selection.forEach(removedNodes::remove);
        else removedNodes.addAll(selection);
        revision++;
        updateRouting();
        setChanged();
        return true;
    }

    private final BitSet numbers = new BitSet();
    private record Rule(Block block, GooRoute route) {}
    private final Map<Block, GooRoute> templates = new HashMap<>();
    private final Map<BlockPos, Rule> rules = new HashMap<>();
    private final Map<BlockPos, GooItemRouter.Device> devices = new LinkedHashMap<>();
    private final Map<BlockPos, ICapabilityInvalidationListener> listeners = new HashMap<>();
    private final Set<BlockPos> dirtyFaces = new LinkedHashSet<>();
    private final Set<BlockPos> boosted = new LinkedHashSet<>();
    private final Set<BlockPos> suppressed = new LinkedHashSet<>();
    private final Set<BlockPos> routed = new LinkedHashSet<>();
    private GooItemRouter router = new GooItemRouter(this);
    private final Map<GooRoute.Medium, Map<BlockPos, Tag>> deferred = new java.util.EnumMap<>(GooRoute.Medium.class);
    private GooLinkManager.Network network;
    private final List<GooWire> wires = new ArrayList<>();

    public List<GooWire> wires() {
        if (removedNodes.isEmpty()) return List.copyOf(wires);
        return wires.stream().filter(w -> !removedNodes.contains(w.from()) && !removedNodes.contains(w.to())).toList();
    }

    private boolean supports(GooItemRouter.Device device, GooRoute.Medium medium, net.minecraft.core.Direction side) {
        int mask = medium.faces(device.faceMask);
        return mask != 0 && (side == null || (mask & (1 << side.ordinal())) != 0);
    }

    public boolean installPlan(int expected,List<GooWire> links) {
        return installPlan(expected,links,Map.of());
    }

    /** Validate the whole blueprint before rebuilding the routing graph once. */
    public boolean installPlan(int expected,List<GooWire> links,Map<BlockPos,GooRoute> routes) {
        if (links.size()>com.jdte.common.network.data.GooNetworkPayload.Plan.LIMIT || routes.size()>64
                || expected!=revision || !(level instanceof ServerLevel server) || wires.size()+links.size()>GooWire.LIMIT) return false;
        var positions=new LinkedHashSet<>(routes.keySet());
        var staged=new HashMap<>(rules);
        for (var entry:routes.entrySet()) {
            var pos=entry.getKey();
            var device=devices.get(pos);
            var route=entry.getValue();
            if (device==null || !device.available(server) || !device.route.equals(GooRoute.DEFAULT)
                    || removedNodes.contains(pos) || !route.valid() || route.accelerates() && !device.canAccelerate
                    || route.logistics() && !device.supports(route)) return false;
            staged.put(pos,new Rule(device.block,route));
        }
        if (staged.size()>GooLinkManager.MAX_LINKS) return false;
        var additions=new ArrayList<GooWire>();
        var occupied=new BitSet();
        for (var old:wires) if (old.group()>0 && old.group()<=GooWire.LIMIT) occupied.set(old.group());
        var groups=new HashMap<Integer,Integer>();
        for (var link : links) {
            if (!link.valid() || link.group()<0 || link.group()>GooWire.LIMIT
                    || removedNodes.contains(link.from()) || removedNodes.contains(link.to())
                    || wires.stream().anyMatch(link::samePair) || additions.stream().anyMatch(link::samePair)) return false;
            if (!usable(server,link.from(),link.medium(),link.exit(),true)
                    || !usable(server,link.to(),link.medium(),link.entry(),false)) return false;
            positions.add(link.from());
            positions.add(link.to());
            int id=link.group()==0?0:groups.computeIfAbsent(link.group(),key->{
                int free=occupied.nextClearBit(1);
                occupied.set(free);
                return free;
            });
            if (id>0) {
                boolean from=true,to=true;
                for (var other:additions) if (other.group()==id) {
                    if (other.medium()!=link.medium() || !other.filter().equals(link.filter())) return false;
                    from &= other.from().equals(link.from());
                    to &= other.to().equals(link.to());
                }
                if (!from && !to) return false;
            }
            additions.add(link.grouped(id));
        }
        if (!validSelection(expected,List.copyOf(positions))) return false;
        rules.clear();
        rules.putAll(staged);
        routes.forEach((pos,route)->devices.get(pos).route=route);
        wires.addAll(additions);
        revision++;
        updateRouting();
        setChanged();
        return true;
    }

    private boolean usable(ServerLevel server,BlockPos pos,GooRoute.Medium medium,Direction side,boolean output) {
        var device=devices.get(pos);
        if (device==null || !device.available(server)) return false;
        int mask=medium.faces(device.faceMask);
        if (side!=null) mask &= 1<<side.ordinal();
        if (mask==0 || !net.neoforged.fml.ModList.get().isLoaded("mekanism")) return mask!=0;
        var be=server.getBlockEntity(pos);
        for (var face:Direction.values()) if ((mask & (1<<face.ordinal()))!=0) {
            int role=com.jdte.common.integrations.MekanismGooIntegration.role(be,medium,face);
            if ((role & (output?2:1))!=0) return true;
        }
        return false;
    }

    public boolean wire(int expected, List<GooWire> changes, boolean remove) {
        return wire(expected, changes, remove, false);
    }

    public boolean wire(int expected, List<GooWire> changes, boolean remove, boolean bundle) {
        if (!(level instanceof ServerLevel server) || changes.isEmpty() || changes.size() > (remove ? GooWire.LIMIT : GooLinkManager.MAX_LINKS)) return false;
        var positions = new LinkedHashSet<BlockPos>();
        record Pair(BlockPos from, BlockPos to, GooRoute.Medium type) {}
        var keys = new java.util.HashSet<Pair>();
        for (var wire : changes) {
            if (!wire.valid() || !keys.add(new Pair(wire.from(), wire.to(), wire.medium()))) return false;
            var from = devices.get(wire.from());
            var to = devices.get(wire.to());
            if (from == null || to == null || !from.available(server) || !to.available(server)) return false;
            if (!remove && (!supports(from, wire.medium(), wire.exit()) || !supports(to, wire.medium(), wire.entry()))) return false;
            positions.add(wire.from());
            positions.add(wire.to());
        }
        if (!validSelection(expected, List.copyOf(positions))) return false;
        var next = new ArrayList<>(wires);
        next.removeIf(w -> keys.contains(new Pair(w.from(), w.to(), w.medium())));
        if (!remove) {
            int id = 0;
            if (bundle && changes.size() > 1) {
                var first = changes.getFirst();
                boolean sameSource = changes.stream().allMatch(w -> first.from().equals(w.from()));
                boolean sameTarget = changes.stream().allMatch(w -> first.to().equals(w.to()));
                if (!sameSource && !sameTarget) return false;
                var occupied = new BitSet();
                for (var w : next) if (w.group() > 0 && w.group() <= GooWire.LIMIT) occupied.set(w.group());
                id = occupied.nextClearBit(1);
            }
            for (var w : changes) next.add(w.grouped(id));
        }
        if (next.size() > GooWire.LIMIT) return false;
        wires.clear();
        wires.addAll(next);
        revision++;
        updateRouting();
        setChanged();
        return true;
    }

    Tag deferred(GooRoute.Medium medium, BlockPos pos) {
        var store = deferred.get(medium);
        return store == null ? null : store.get(pos);
    }

    void defer(GooRoute.Medium medium, BlockPos pos, Tag value) {
        var store = deferred.computeIfAbsent(medium, key -> new HashMap<>());
        if (value == null) store.remove(pos);
        else store.put(pos, value);
        setChanged();
    }

    public enum Signal { LOW, HIGH, IGNORE, STOP }
    private Signal signal = Signal.LOW;
    private Status status = Status.ONLINE;

    public Signal signal() { return signal; }

    public void signal(Signal mode) {
        signal = mode;
        if (level instanceof ServerLevel server && (status == Status.ONLINE || status == Status.PAUSED)) {
            status = enabled(server) ? Status.ONLINE : Status.PAUSED;
        }
        setChanged();
    }

    private boolean enabled(ServerLevel server) {
        return switch (signal) {
            case LOW -> !server.hasNeighborSignal(worldPosition);
            case HIGH -> server.hasNeighborSignal(worldPosition);
            case IGNORE -> true;
            case STOP -> false;
        };
    }
    private long lastTick = Long.MIN_VALUE;
    private int revision;
    private final long[] traffic = new long[20];
    private int sample;

    public Map<Integer,Long> rates(List<GooWire> visible) {
        return router.traffic.snapshot(level.getGameTime(),visible);
    }

    public long peakPerTick() {
        long peak = 0;
        for (long count : traffic) peak = Math.max(peak, count);
        return peak;
    }

    public GooControllerBE(BlockPos pos, BlockState state) {
        super(JDTEBlockEntities.GOO_CONTROLLER.get(), pos, state);
    }

    public int revision() { return revision; }
    public int size() { return network == null ? 0 : network.links().size(); }
    public Status status() { return status; }

    private int monitorCursor, profileCursor;
    private long lastMonitor = Long.MIN_VALUE;

    public List<Row> rows() {
        var rows = new ArrayList<Row>(devices.size());
        long now = level.getGameTime();
        // Only open menus request samples. Multiple viewers share a bounded scan each game tick.
        int window = now == lastMonitor ? 0 : Math.min(32, devices.size());
        lastMonitor = now;
        int index = 0;
        for (var device : devices.values()) {
            int current = index++;
            if (removedNodes.contains(device.pos)) continue;
            if (window > 0 && Math.floorMod(current - profileCursor, devices.size()) < 8 && level instanceof ServerLevel server)
                device.inspect(server);
            boolean sampleEnergy = Math.floorMod(current - monitorCursor, devices.size()) < window;
            int faces = device.faceMask;
            int activity = device.activity(now);
            var energy = device.route.energy().input();
            if (sampleEnergy && routed.contains(device.pos) && GooRoute.Medium.ENERGY.faces(faces)!=0
                    && level instanceof ServerLevel server && server.hasChunkAt(device.pos)) {
                device.emptyEnergy = false;
                int mask = GooRoute.Medium.ENERGY.faces(faces);
                if (energy.channel()>0 && energy.side() != null) mask &= 1 << energy.side().ordinal();
                while (mask != 0) {
                    int face = Integer.numberOfTrailingZeros(mask);
                    mask &= mask - 1;
                    var storage = server.getCapability(net.neoforged.neoforge.capabilities.Capabilities.EnergyStorage.BLOCK,
                            device.pos, net.minecraft.core.Direction.from3DDataValue(face));
                    if (storage == null || !storage.canReceive()) continue;
                    if (storage.getEnergyStored() <= 0 && storage.getMaxEnergyStored() > 0) device.emptyEnergy = true;
                    break;
                }
            }
            if (device.emptyEnergy) activity |= 4096;
            rows.add(new Row(device.pos, device.block, device.route, faces, device.canAccelerate,
                    device.lastTransfer >= level.getGameTime() - 20, templates.containsKey(device.block), identities.get(device.pos).label, activity, device.profile));
        }
        if (window > 0) profileCursor = (profileCursor + 8) % devices.size();
        if (window > 0) monitorCursor = (monitorCursor + window) % devices.size();
        return rows;
    }

    private boolean validSelection(int expected, List<BlockPos> selection) {
        return level instanceof ServerLevel server && network != null && network.valid(server) && expected == revision
                && !selection.isEmpty() && selection.size() <= GooLinkManager.MAX_LINKS
                && status != Status.CONFLICT && status != Status.OVERFLOW
                && new java.util.HashSet<>(selection).size() == selection.size();
    }

    private static boolean validAlias(String alias) {
        return alias.length() <= NAME_LENGTH && alias.codePoints().allMatch(c -> c != 0xa7
                && !Character.isISOControl(c) && Character.getType(c) != Character.FORMAT);
    }

    // Labels belong to individual positions, never to the inherited machine template.
    public boolean label(int expected, List<BlockPos> selection, String alias, int color) {
        if (!(level instanceof ServerLevel server) || !validSelection(expected, selection) || color < 0 || color > 16
                || alias != null && (selection.size() != 1 || !validAlias(alias))) return false;
        for (var pos : selection) {
            var device = devices.get(pos);
            if (device == null || !device.available(server)) return false;
        }
        for (var pos : selection) {
            var old = identities.get(pos);
            var label = new Label(old.label.number, alias == null ? old.label.alias : alias.strip(), color);
            identities.put(pos, new Identity(old.block, label));
        }
        revision++;
        setChanged();
        return true;
    }

    public boolean changeChannel(int expected, List<BlockPos> selection, GooRoute.Medium medium, int outputs, int number) {
        if (!(level instanceof ServerLevel server) || !validSelection(expected, selection)
                || outputs < 0 || outputs > selection.size() || number < 0 || number > GooRoute.CHANNELS) return false;
        int index = 0;
        var updated = new HashMap<>(rules);
        for (var pos : selection) {
            var device = devices.get(pos);
            if (device == null || !device.available(server) || removedNodes.contains(pos)) return false;
            var route = device.route.withChannel(medium, index++ < outputs, number);
            if (!route.valid() || !device.supports(route)) return false;
            updated.put(pos, new Rule(device.block, route));
        }
        if (updated.size() > GooLinkManager.MAX_LINKS) {
            updated.keySet().removeIf(pos -> !devices.containsKey(pos) && server.hasChunkAt(pos));
            if (updated.size() > GooLinkManager.MAX_LINKS) return false;
        }
        rules.clear();
        rules.putAll(updated);
        for (var pos : selection) devices.get(pos).route = rules.get(pos).route;
        revision++;
        updateRouting();
        setChanged();
        return true;
    }

    public boolean configure(int expected, List<BlockPos> selection, GooRoute route, boolean inherit) {
        if (!(level instanceof ServerLevel server) || !validSelection(expected, selection)
                || !route.valid()) return false;
        Block type = null;
        boolean sameType = true;
        for (var pos : selection) {
            var device = devices.get(pos);
            if (device == null || !device.available(server) || route.accelerates() && !device.canAccelerate
                    || route.logistics() && !device.supports(route)) return false;
            if (type == null) type = device.block;
            else if (device.block != type) sameType = false;
        }
        if (inherit && (!sameType || !templates.containsKey(type) && templates.size() >= GooLinkManager.MAX_LINKS)) return false;
        // Pin the current devices before changing a default. Only newly discovered positions inherit it.
        var updated = new HashMap<>(rules);
        if (sameType && (inherit || templates.containsKey(type))) {
            for (var device : devices.values()) {
                if (device.block == type) updated.put(device.pos, new Rule(type, device.route));
            }
        }
        for (var pos : selection) {
            var block = devices.get(pos).block;
            if (route.equals(GooRoute.DEFAULT) && !inherit && (sameType || !templates.containsKey(block))) updated.remove(pos);
            else updated.put(pos, new Rule(block, route));
        }
        if (updated.size() > GooLinkManager.MAX_LINKS) {
            updated.keySet().removeIf(pos -> !devices.containsKey(pos) && server.hasChunkAt(pos));
            if (updated.size() > GooLinkManager.MAX_LINKS) return false;
        }
        if (inherit) templates.put(type, route);
        else if (sameType) templates.remove(type);
        rules.clear();
        rules.putAll(updated);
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
        if (lastTick != Long.MIN_VALUE && now != lastTick + 1) java.util.Arrays.fill(traffic, 0);
        lastTick = now;
        sample = (sample + 1) % traffic.length;
        traffic[sample] = 0;
        if (network == null || !network.valid(server)) rebuild(server);
        if (status == Status.CONFLICT || status == Status.OVERFLOW) return;
        if (!dirtyFaces.isEmpty()) refreshDevices(server);
        status = enabled(server) ? Status.ONLINE : Status.PAUSED;
        if (status != Status.ONLINE) return;
        if (!boosted.isEmpty() || !suppressed.isEmpty()) {
            ExtendedTimeAccelerationManager.controlGoo(server, this, boosted, suppressed);
        }
        traffic[sample] = router.pulse(server);
    }

    // Capability notifications can arrive during a transfer. Recheck at most eight positions next tick.
    private void refreshDevices(ServerLevel server) {
        boolean changed = false;
        for (int i = 0; i < 8 && !dirtyFaces.isEmpty(); i++) {
            var it = dirtyFaces.iterator();
            var pos = it.next();
            it.remove();
            var device = devices.get(pos);
            if (device == null) {
                changed |= discoverDevice(server, pos, server.getBlockState(pos).getBlock());
            } else if (device.refreshFaces(server)) {
                if (device.faceMask == 0 && !device.canAccelerate) devices.remove(pos);
                changed = true;
            }
        }
        if (changed) {
            revision++;
            updateRouting();
        }
    }

    private boolean discoverDevice(ServerLevel server, BlockPos pos, Block block) {
        var rule = rules.get(pos);
        var route = rule != null && rule.block == block ? rule.route : templates.getOrDefault(block, GooRoute.DEFAULT);
        var device = new GooItemRouter.Device(server, pos, route);
        if (device.faceMask == 0 && !device.canAccelerate) return false;
        var old = identities.get(pos);
        if (old == null || old.block != block) {
            // Reserve numbers across unloaded chunks. Reclaim only inactive entries at the history bound.
            if (old == null && identities.size() >= MAX_LABELS) {
                var it = identities.entrySet().iterator();
                while (it.hasNext()) {
                    var entry = it.next();
                    if (network.links().contains(entry.getKey())) continue;
                    removedNodes.remove(entry.getKey());
                    numbers.clear(entry.getValue().label.number);
                    it.remove();
                    break;
                }
            }
            removedNodes.remove(pos);
            if (old != null) wires.removeIf(w -> w.from().equals(pos) || w.to().equals(pos));
            int number = old == null ? numbers.nextClearBit(1) : old.label.number;
            numbers.set(number);
            identities.put(pos, new Identity(block, new Label(number, "", 0)));
            setChanged();
        }
        device.number = identities.get(pos).label.number;
        devices.put(pos, device);
        return true;
    }

    private void rebuild(ServerLevel server) {
        revision++;
        network = GooLinkManager.discover(server, worldPosition, state -> state.is(JDTEBlocks.GOO_CONTROLLER.get()));
        status = network.overflow() ? Status.OVERFLOW : Status.ONLINE;
        devices.clear();
        dirtyFaces.clear();
        listeners.clear();
        if (network.overflow()) {
            updateRouting();
            return;
        }
        for (var pos : network.links()) {
            if (pos.equals(worldPosition)) continue;
            var block = server.getBlockState(pos).getBlock();
            if (block == JDTEBlocks.GOO_CONTROLLER.get()) {
                status = Status.CONFLICT;
                continue;
            }
            boolean device = discoverDevice(server, pos, block);
            if (device || server.getBlockState(pos).hasBlockEntity()) {
                var current = network;
                ICapabilityInvalidationListener listener = () -> {
                    if (isRemoved() || current != network) return false;
                    dirtyFaces.add(pos);
                    return true;
                };
                listeners.put(pos, listener);
                server.registerCapabilityListener(pos, listener);
            }
        }
        updateRouting();
    }

    private void detachRoutes() {
        if (level instanceof ServerLevel server) {
            for (var pos : routed) GooLinkManager.unbind(server, pos, this);
        }
        routed.clear();
    }

    @Override public void setRemoved() {
        detachRoutes();
        super.setRemoved();
    }

    public IItemHandler ejectionTarget(ServerLevel server, BlockPos pos, Direction exit) {
        if (server != level || !isActive() || lastTick != server.getGameTime() || !router.hasBudget()) return null;
        var device = devices.get(pos);
        return device == null ? null : router.ejectionTarget(device, exit);
    }

    boolean canEject(ServerLevel server, GooItemRouter source, GooItemRouter.Device machine) {
        return source == router && isActive() && lastTick == server.getGameTime() && enabled(server)
                && network != null && network.valid(server) && machine.available(server);
    }

    void recordEjection(int accepted) {
        traffic[sample] += accepted;
    }

    void accelerated(ServerLevel server, BlockPos pos, int ticks) {
        if (isRemoved() || lastTick != server.getGameTime() || status != Status.ONLINE || !routed.contains(pos)) return;
        var device = devices.get(pos);
        // A 512x request consists of 511 virtual ticks and one native tick. Count the
        // native tick once, even when a target gets multiple work-queue slices.
        if (device.lastAccelerated != lastTick) {
            device.lastAccelerated = lastTick;
            device.virtualTicks++;
        }
        device.virtualTicks += ticks;
        if (device.virtualTicks < 128) return;
        device.virtualTicks %= 128;
        if (network != null && network.valid(server) && enabled(server)) {
            traffic[sample] += router.service(server, device);
        }
    }

    private void updateRouting() {
        detachRoutes();
        boosted.clear();
        suppressed.clear();
        router = new GooItemRouter(this);
        for (var device : devices.values()) {
            device.resetRouting();
            if (removedNodes.contains(device.pos)) continue;
            var route = device.route;
            var pos = device.pos;
            router.add(device);
            if (level instanceof ServerLevel server && route.logistics() && status != Status.CONFLICT) {
                routed.add(pos);
                GooLinkManager.bind(server, pos, this);
            }
            if (route.accelerates() && device.canAccelerate) boosted.add(pos);
            if (route.mode() == GooRoute.Mode.LOGISTICS) suppressed.add(pos);
        }
        if (!(level instanceof ServerLevel server) || status == Status.CONFLICT) return;
        for (var wire : wires) {
            if (removedNodes.contains(wire.from()) || removedNodes.contains(wire.to())) continue;
            var from = devices.get(wire.from());
            var to = devices.get(wire.to());
            if (from == null || to == null || !supports(from, wire.medium(), wire.exit())
                    || !supports(to, wire.medium(), wire.entry())) continue;
            router.connect(wire, from, to);
            if (routed.add(from.pos)) GooLinkManager.bind(server, from.pos, this);
            if (routed.add(to.pos)) GooLinkManager.bind(server, to.pos, this);
        }
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.putString("signal", signal.name());
        var connections = new ListTag();
        for (var wire : wires) connections.add(wire.save(worldPosition));
        tag.put("wires", connections);
        var pending = new ListTag();
        deferred.forEach((medium, store) -> store.forEach((pos, value) -> {
            var entry = new CompoundTag();
            entry.putLong("offset", pos.subtract(worldPosition).asLong());
            entry.putString("medium", medium.name());
            entry.put("value", value);
            pending.add(entry);
        }));
        if (!pending.isEmpty()) tag.put("deferred", pending);
        var entries = new ListTag();
        rules.forEach((pos, rule) -> {
            var entry = rule.route.save();
            entry.putLong("offset", pos.subtract(worldPosition).asLong());
            entry.putString("block", BuiltInRegistries.BLOCK.getKey(rule.block).toString());
            entries.add(entry);
        });
        tag.put("routes", entries);
        var labels = new ListTag();
        identities.forEach((pos, identity) -> {
            var entry = new CompoundTag();
            entry.putLong("offset", pos.subtract(worldPosition).asLong());
            entry.putString("block", BuiltInRegistries.BLOCK.getKey(identity.block).toString());
            entry.putInt("number", identity.label.number);
            if (removedNodes.contains(pos)) entry.putBoolean("removed", true);
            if (!identity.label.alias.isEmpty()) entry.putString("alias", identity.label.alias);
            if (identity.label.color != 0) entry.putByte("color", (byte) identity.label.color);
            labels.add(entry);
        });
        tag.put("labels", labels);
        var defaults = new CompoundTag();
        templates.forEach((block, route) -> defaults.put(BuiltInRegistries.BLOCK.getKey(block).toString(), route.save()));
        tag.put("templates", defaults);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        signal = Signal.LOW;
        for (var mode : Signal.values()) if (mode.name().equals(tag.getString("signal"))) signal = mode;
        detachRoutes();
        network = null;
        deferred.clear();
        for (var value : tag.getList("deferred", Tag.TAG_COMPOUND)) {
            var entry = (CompoundTag) value;
            var pos = worldPosition.offset(BlockPos.of(entry.getLong("offset")));
            for (var medium : GooRoute.Medium.values()) {
                if (medium.name().equals(entry.getString("medium")) && entry.contains("value")) {
                    deferred.computeIfAbsent(medium, key -> new HashMap<>()).put(pos, entry.get("value"));
                }
            }
        }
        rules.clear();
        devices.clear();
        identities.clear();
        removedNodes.clear();
        numbers.clear();
        for (Tag value : tag.getList("labels", Tag.TAG_COMPOUND)) {
            if (identities.size() >= MAX_LABELS) break;
            var entry = (CompoundTag) value;
            var id = ResourceLocation.tryParse(entry.getString("block"));
            var pos = worldPosition.offset(BlockPos.of(entry.getLong("offset")));
            int number = entry.getInt("number");
            if (id == null || !BuiltInRegistries.BLOCK.containsKey(id) || identities.containsKey(pos)
                    || number <= 0 || number > MAX_LABELS || numbers.get(number)) continue;
            numbers.set(number);
            String alias = entry.getString("alias");
            var label = new Label(number, validAlias(alias) ? alias : "", Math.clamp(entry.getByte("color"), 0, 16));
            identities.put(pos, new Identity(BuiltInRegistries.BLOCK.get(id), label));
            if (entry.getBoolean("removed")) removedNodes.add(pos);
        }
        wires.clear();
        for (var tagWire : tag.getList("wires", Tag.TAG_COMPOUND)) {
            if (wires.size() >= GooWire.LIMIT) break;
            var wire = GooWire.load((CompoundTag) tagWire, worldPosition);
            if (wire != null && wire.valid() && identities.containsKey(wire.from()) && identities.containsKey(wire.to())) wires.add(wire);
        }
        templates.clear();
        var defaults = tag.getCompound("templates");
        for (String key : defaults.getAllKeys()) {
            if (templates.size() >= GooLinkManager.MAX_LINKS) break;
            var id = ResourceLocation.tryParse(key);
            if (id != null && BuiltInRegistries.BLOCK.containsKey(id)) {
                templates.put(BuiltInRegistries.BLOCK.get(id), GooRoute.load(defaults.getCompound(key)));
            }
        }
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
