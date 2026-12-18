package com.jdte.common.blockentities;

import com.jdte.common.blockentities.GooItemRouter.Device;
import com.jdte.common.blockentities.GooItemRouter.Share;
import com.jdte.common.blockentities.GooItemRouter.Targets;
import com.jdte.common.blockentities.GooRoute.Distribution;
import com.jdte.common.blockentities.GooRoute.Medium;
import com.jdte.common.integrations.MekanismChemicalHandler;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.capabilities.BlockCapabilityCache;

/** Separate typed channels, sharing the item router's per-controller tick budget. */
final class GooResourceRouter<H, S> {
    private static final Direction[] SIDES = Direction.values();
    private static final Map<Medium, GooResourceHandler<?, ?>> TYPES = types();
    private final Medium medium;
    private final GooResourceHandler<H, S> api;
    private final GooItemRouter budget;
    private final Map<Device, Endpoint> endpoints = new HashMap<>();
    private final Map<Integer, Targets> inputs = new HashMap<>();
    private final Map<Integer, List<Endpoint>> outputs = new HashMap<>();
    private final List<Endpoint> sources = new ArrayList<>();
    private int cursor;

    private static Map<Medium, GooResourceHandler<?, ?>> types() {
        var types = new EnumMap<Medium, GooResourceHandler<?, ?>>(Medium.class);
        types.put(Medium.ENERGY, GooResourceHandler.ENERGY);
        types.put(Medium.FLUID, GooResourceHandler.FLUID);
        if (ModList.get().isLoaded("mekanism")) types.put(Medium.CHEMICAL, new MekanismChemicalHandler());
        return types;
    }

    static int detect(ServerLevel level, Device device) {
        int mask = 0;
        for (var entry : TYPES.entrySet()) {
            var capability = entry.getValue().capability();
            for (var side : SIDES) {
                if (level.getCapability(capability, device.pos, side) != null) {
                    mask |= 1 << (entry.getKey().ordinal() * 6 + side.ordinal());
                }
            }
        }
        return mask;
    }

    static void register(GooItemRouter router, Device device, Map<Medium, GooResourceRouter<?, ?>> networks) {
        for (var medium : TYPES.keySet()) {
            if (medium.faces(device.faceMask) == 0) continue;
            var in = device.route.input(medium);
            var out = device.route.output(medium);
            if (in.channel() == 0 && out.channel() == 0) continue;
            networks.computeIfAbsent(medium, key -> new GooResourceRouter<>(router, key, TYPES.get(key))).add(device);
        }
    }

    private GooResourceRouter(GooItemRouter budget, Medium medium, GooResourceHandler<H, S> api) {
        this.budget = budget;
        this.medium = medium;
        this.api = api;
    }

    private final class Endpoint {
        final Device device;
        final Map<Direction, BlockCapabilityCache<H, Direction>> faces = new EnumMap<>(Direction.class);
        int sourceFace, targetFace, tank, supplier, nextTarget, priorityOffset;
        long lastSent = Long.MIN_VALUE;

        private Targets direct;

        Endpoint(Device device) { this.device = device; }

        Targets direct() {
            if (direct == null) {
                direct = new Targets();
                direct.devices.add(device);
            }
            return direct;
        }

        H handler(ServerLevel level, Direction side) {
            if ((medium.faces(device.faceMask) & (1 << side.ordinal())) == 0) return null;
            var cache = faces.get(side);
            if (cache == null) {
                cache = BlockCapabilityCache.create(api.capability(), level, device.pos, side);
                faces.put(side, cache);
            }
            return cache.getCapability();
        }
    }

    private void add(Device device) {
        var endpoint = new Endpoint(device);
        endpoints.put(device, endpoint);
        int in = device.route.input(medium).channel();
        int out = device.route.output(medium).channel();
        if (in > 0) inputs.computeIfAbsent(in, key -> new Targets()).devices.add(device);
        if (out > 0) {
            sources.add(endpoint);
            outputs.computeIfAbsent(out, key -> new ArrayList<>()).add(endpoint);
        }
    }

    private int remaining;

    void begin() { remaining = inputs.isEmpty() ? 0 : sources.size(); }

    boolean step(ServerLevel level) {
        if (remaining == 0 || !budget.probe()) return false;
        remaining--;
        var from = sources.get(cursor);
        cursor = (cursor + 1) % sources.size();
        // A single power supply commonly drives a whole row of machines. Give it a bounded
        // pass over receivers, then resume at the next source even when there is more demand.
        var route = from.device.route;
        var targets = inputs.get(route.output(medium).channel());
        if (targets != null) {
            boolean split = route.distribution() == Distribution.EVEN || route.distribution() == Distribution.BALANCE;
            int attempts = split ? 1 : Math.min(16, targets.devices.size());
            for (int i = 0; i < attempts; i++) {
                if (!send(level, from)) break;
            }
        }
        return remaining > 0;
    }

    void service(ServerLevel level, Device device) {
        var endpoint = endpoints.get(device);
        if (endpoint == null) return;
        send(level, endpoint);
        var feeds = outputs.get(device.route.input(medium).channel());
        if (feeds == null) return;
        for (int i = 0; i < Math.min(4, feeds.size()) && budget.probe(); i++) {
            var from = feeds.get(endpoint.supplier);
            endpoint.supplier = (endpoint.supplier + 1) % feeds.size();
            if (from == endpoint) continue;
            // In round-robin mode refill the machine that just consumed its buffer. Leave
            // the native pass's cursor intact so slower receivers keep their regular turns.
            if (from.device.route.distribution() == Distribution.ROUND_ROBIN) {
                if (send(level, from, endpoint.direct())) break;
            } else if (send(level, from)) break;
        }
    }

    private boolean send(ServerLevel level, Endpoint from) {
        return send(level, from, inputs.get(from.device.route.output(medium).channel()));
    }

    private boolean send(ServerLevel level, Endpoint from, Targets targets) {
        var device = from.device;
        var out = device.route.output(medium);
        if (targets == null || !device.available(level) || from.lastSent == level.getGameTime()
                && out.channel() == device.route.input(medium).channel()) return false;
        var pending = budget.controller.deferred(medium, device.pos);
        if (pending != null) {
            var stack = api.read(pending, level.registryAccess());
            return api.amount(stack) > 0 && distribute(level, from, null, stack, targets);
        }
        int start = out.side() == null ? from.sourceFace : out.side().ordinal();
        H previousSource = null;
        for (int i = 0; i < (out.side() == null ? 6 : 1) && budget.probe(); i++) {
            int index = (start + i) % 6;
            var source = from.handler(level, SIDES[index]);
            if (source == null || source == previousSource) continue;
            previousSource = source;
            int size = api.tanks(source);
            for (int t = 0; t < Math.min(16, size) && budget.probe(); t++) {
                int tank = from.tank % size;
                from.tank = (tank + 1) % size;
                var sample = api.sample(source, tank);
                long amount = api.amount(sample);
                if (amount <= 0) continue;
                var offered = api.extract(source, sample, amount, true);
                if (api.amount(offered) <= 0) continue;
                boolean sent = distribute(level, from, source, offered, targets);
                if (sent || budget.controller.deferred(medium, device.pos) != null) {
                    from.sourceFace = index;
                    return true;
                }
            }
        }
        return false;
    }

    private boolean distribute(ServerLevel level, Endpoint from, H source, S stack, Targets targets) {
        from.device.offer(medium, level.getGameTime());
        var policy = from.device.route.distribution();
        var candidates = targets.sorted(from.device);
        int size = candidates.size();
        boolean split = size > 1 && (policy == Distribution.EVEN || policy == Distribution.BALANCE);
        int start = split || policy == Distribution.ROUND_ROBIN ? targets.cursor : from.nextTarget;
        var shares = split ? new ArrayList<Share>() : null;
        long count = api.amount(stack);
        // Rotate large groups in bounded windows so planning cannot consume the entire tick.
        int window = split ? Math.min(size, 16) : size;
        int groupStart = -1, groupEnd = -1;
        for (int i = 0; i < window; i++) {
            int index = (start + i) % size;
            if (!budget.probe()) {
                if (policy == Distribution.ROUND_ROBIN) targets.cursor = index;
                else from.nextTarget = index;
                return false;
            }
            int candidate = index;
            if (policy == Distribution.PRIORITY) {
                if (index < groupStart || index >= groupEnd) {
                    groupStart = index;
                    groupEnd = index + 1;
                    int rank = candidates.get(index).route.priority();
                    while (groupEnd < size && candidates.get(groupEnd).route.priority() == rank) groupEnd++;
                }
                candidate = groupStart + Math.floorMod(index - groupStart + from.priorityOffset, groupEnd - groupStart);
            }
            var to = endpoints.get(candidates.get(candidate));
            if (to == from || !to.device.available(level)) continue;
            var input = to.device.route.input(medium);
            if (input.filter() != null && !input.filter().equals(api.id(stack))) continue;
            if (to.device.directMeter!=null) to.device.directMeter.offer(level.getGameTime());
            var side = input.side();
            int face = side == null ? to.targetFace : side.ordinal();
            H previousTarget = null;
            for (int f = 0; f < (side == null ? 6 : 1) && budget.probe(); f++) {
                int next = (face + f) % 6;
                var dest = to.handler(level, SIDES[next]);
                if (dest == null || dest == source || dest == previousTarget) continue;
                previousTarget = dest;
                long room = api.insert(dest, stack, count, true);
                if (room <= 0) continue;
                to.targetFace = next;
                if (!split) {
                    targets.cursor = (index + 1) % size;
                    from.nextTarget = 0;
                    boolean sent = commit(level, from, source, to, dest, stack, Math.min(room, count)) > 0;
                    if (sent && policy == Distribution.PRIORITY) from.priorityOffset++;
                    return sent;
                }
                long stock = 0;
                if (policy == Distribution.BALANCE) {
                    for (int t = 0; t < api.tanks(dest) && budget.probe(); t++) {
                        var stored = api.sample(dest, t);
                        if (api.same(stored, stack)) stock += Math.min(Long.MAX_VALUE - stock, api.amount(stored));
                    }
                }
                shares.add(new Share(to.device, stock, room));
                break;
            }
        }
        from.nextTarget = 0;
        if (!split) return false;
        targets.cursor = (start + (window == size ? 1 : window)) % size;
        if (shares.isEmpty()) return false;
        GooItemRouter.allocate(shares, count);
        boolean moved = false;
        for (var share : shares) {
            if (share.amount <= 0) continue;
            if (!budget.probe()) break;
            var to = endpoints.get(share.target);
            var dest = to.handler(level, SIDES[to.targetFace]);
            if (dest == null || dest == source) continue;
            long room = api.insert(dest, stack, share.amount, true);
            if (room <= 0) continue;
            moved |= commit(level, from, source, to, dest, stack, Math.min(room, share.amount)) > 0;
            if (source == null || budget.controller.deferred(medium, from.device.pos) != null) break;
        }
        return moved;
    }

    private long commit(ServerLevel level, Endpoint from, H source, Endpoint to, H dest, S stack, long limit) {
        var actual = source == null ? stack : api.extract(source, stack, limit, false);
        long count = api.amount(actual);
        if (count <= 0) return 0;
        long accepted = api.same(actual, stack) ? api.insert(dest, actual, Math.min(limit, count), false) : 0;
        long rest = count - accepted;
        if (rest > 0 && source != null) rest -= api.insert(source, actual, rest, false);
        // Output-only machines may reject rollback if a receiver changed during extraction.
        if (rest > 0 || source == null && accepted > 0) {
            budget.controller.defer(medium, from.device.pos, rest > 0 ? api.save(actual, rest, level.registryAccess()) : null);
        }
        if (accepted > 0) {
            from.lastSent = level.getGameTime();
            from.device.record(to.device, medium, from.lastSent);
            budget.delivered(from.device,to.device,medium,from.lastSent,accepted);
            if (medium != Medium.ENERGY) from.device.product(medium,api.id(stack));
            budget.recordBatch();
        }
        return accepted;
    }
}
