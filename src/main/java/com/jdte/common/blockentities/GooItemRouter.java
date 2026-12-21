package com.jdte.common.blockentities;

import com.jdte.common.blockentities.GooRoute.Distribution;
import com.jdte.common.integrations.MekanismGooIntegration;
import com.jdte.common.integrations.SophisticatedGooIntegration;
import com.jdte.common.integrations.ae2.GooMEInputHandler;
import com.jdte.common.manager.ExtendedTimeAccelerationManager;
import it.unimi.dsi.fastutil.objects.Object2IntOpenHashMap;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.AbstractFurnaceBlock;
import net.minecraft.world.level.block.Block;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.capabilities.BlockCapabilityCache;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.items.IItemHandler;

final class GooItemRouter {
    private static final Direction[] SIDES = Direction.values();
    private static final ResourceLocation ME_INTERFACE = ResourceLocation.parse("ae2:interface");
    private static final int SOURCE_WINDOW = 32;
    private static final int TARGET_WINDOW = 16;
    private static final int MAX_PROBES = 16384;
    private static final int MAX_BATCHES = 512;
    private static final long SLICE_NANOS = 750_000L;
    private final List<Device> sources = new ArrayList<>();
    private final Map<Integer, Channel> destinations = new HashMap<>();
    private final Map<Integer, List<Device>> suppliers = new HashMap<>();
    final GooControllerBE controller;
    private final Map<GooRoute.Medium, GooResourceRouter<?, ?>> resources = new EnumMap<>(GooRoute.Medium.class);
    private long remainingNanos;

    GooItemRouter(GooControllerBE controller) { this.controller = controller; }

    private int nextSource;
    private int probes;
    private int batches;
    private long deadline;
    private long moved;

    // Resolve a filtered destination in constant time even on lines with hundreds of distinct items.
    private static final class Channel {
        final Targets open = new Targets();
        final Map<Item, Targets> filtered = new HashMap<>();

        private final Map<GooFilter, List<Device>> groups = new HashMap<>();
        private final Map<Item, Targets> matches = new java.util.LinkedHashMap<>();
        private int generation;

        Targets resolve(Item item) {
            if (groups.isEmpty()) return filtered.get(item);
            if (generation != GooFilterEvents.generation) {
                generation = GooFilterEvents.generation;
                matches.clear();
            }
            var cached = matches.get(item);
            if (cached != null) return cached;
            var targets = new Targets();
            var exact = filtered.get(item);
            if (exact != null) targets.devices.addAll(exact.devices);
            groups.forEach((filter, devices) -> {
                if (filter.accepts(item)) targets.devices.addAll(devices);
            });
            int limit = Math.max(32, 8192 / Math.max(1, dynamicCount));
            if (matches.size() >= limit) matches.remove(matches.keySet().iterator().next());
            matches.put(item, targets);
            return targets;
        }

        private int dynamicCount;

        void add(Device device) {
            var plan = device.route.stock();
            if (!plan.ingredients().isEmpty()) {
                if (plan.valid()) for (var id : plan.ingredients().keySet()) {
                    var item = BuiltInRegistries.ITEM.get(id);
                    if (device.route.input().rules().accepts(item))
                        filtered.computeIfAbsent(item, key -> new Targets()).devices.add(device);
                }
                return;
            }
            var rules = device.route.input().rules();
            if (rules.empty()) open.devices.add(device);
            else if (rules.exactOnly()) {
                for (var rule : rules.rules()) {
                    filtered.computeIfAbsent(BuiltInRegistries.ITEM.get(rule.sample()), key -> new Targets()).devices.add(device);
                }
            } else {
                groups.computeIfAbsent(rules, key -> new ArrayList<>()).add(device);
                dynamicCount++;
            }
        }
    }

    static final class Targets {
        final List<Device> devices = new ArrayList<>();
        private Object2IntOpenHashMap<Item> byItem;
        int cursor;
        private int remainderCursor;
        private List<Device> ordered;
        private List<Device> prioritized;
        private final Map<Device, List<Device>> nearest = new HashMap<>();

        List<Device> sorted(Device from) {
            return switch (from.route.distribution()) {
                case NEAREST -> nearest.computeIfAbsent(from, origin -> devices.stream()
                        .sorted(Comparator.comparingDouble(to -> origin.pos.distSqr(to.pos))).toList());
                case ORDERED -> {
                    if (ordered == null) ordered = devices.stream().sorted(Comparator
                            .comparingInt((Device to) -> to.route.order() == 0 ? to.number : to.route.order())
                            .thenComparingInt(to -> to.number)).toList();
                    yield ordered;
                }
                case PRIORITY -> {
                    if (prioritized == null) prioritized = devices.stream().sorted(Comparator
                            .comparingInt((Device to) -> to.route.priority()).reversed()).toList();
                    yield prioritized;
                }
                default -> devices;
            };
        }

        Device next(Item item) {
            int count = devices.size();
            if (count <= 4) {
                var target = devices.get(cursor);
                cursor = (cursor + 1) % count;
                return target;
            }
            // Independent cursors prevent alternating items from always testing the same four machines.
            if (byItem == null) byItem = new Object2IntOpenHashMap<>();
            int index = byItem.getInt(item);
            byItem.put(item, (index + 1) % count);
            return devices.get(index);
        }
    }

    static final class Device {
        final BlockPos pos;
        final Block block;
        final boolean canAccelerate;
        GooTraffic.Meter directMeter;
        GooProfile profile = GooProfile.EMPTY;
        private final net.minecraft.resources.ResourceLocation[] lastProduct;
        void product(GooRoute.Medium type, net.minecraft.resources.ResourceLocation id) {
            owner.lastProduct[type.ordinal()] = id;
        }

        void inspect(ServerLevel level) {
            var snapshot = GooProfile.inspect(level,pos,faceMask);
            var samples = new java.util.ArrayList<>(snapshot.samples());
            for (var medium : GooRoute.Medium.values()) {
                var product = lastProduct[medium.ordinal()];
                if (product == null || samples.size() >= 6 || samples.stream().anyMatch(s -> s.medium()==medium)) continue;
                int sides=snapshot.allowed(medium,faceMask,true);
                if (sides!=0) samples.add(new GooProfile.Material(medium,product,sides));
            }
            profile = new GooProfile(snapshot.known(),snapshot.inputs(),snapshot.outputs(),List.copyOf(samples));
        }
        int number, virtualTicks, faceMask;
        long lastAccelerated = Long.MIN_VALUE;
        boolean emptyEnergy;
        private int supplierCursor;
        private int productiveFace = -1;
        private Channel refill;
        GooRoute route;
        final Map<Direction, BlockCapabilityCache<IItemHandler, Direction>> faces;
        private final Device owner;
        private final IItemHandler[] meInputs;
        private final boolean mekanismBin;
        private final boolean sophisticatedStorage;
        private Direction sourceFace;
        private EjectionHandler[] ejectors;
        private int nextFace;
        private int repeatSlot;
        private Dispatch pending;
        private int priorityCursor;
        private int uniqueFaces;
        private int preferredFace;
        private final int[] nextExtract = new int[SIDES.length];
        private final int[] nextInsert = new int[SIDES.length];
        private final Map<Item, int[]> slotsByItem = new HashMap<>();
        private long retryAt;
        private int misses;
        private long lastSent = Long.MIN_VALUE;
        long lastTransfer = Long.MIN_VALUE;
        private final long[] offered = new long[4];
        private final long[] sent = new long[4];
        private final long[] received = new long[4];

        void offer(GooRoute.Medium medium, long now) { owner.offered[medium.ordinal()] = now + 20; }

        void record(Device to, GooRoute.Medium medium, long now) {
            owner.lastTransfer = to.owner.lastTransfer = now;
            owner.sent[medium.ordinal()] = to.owner.received[medium.ordinal()] = now + 20;
        }

        int activity(long now) {
            int result = 0;
            for (int i = 0; i < sent.length; i++) {
                if (sent[i] > now) result |= 1 << i;
                else if (offered[i] > now) result |= 16 << i;
                if (received[i] > now) result |= 256 << i;
            }
            return result;
        }

        Device(ServerLevel level, BlockPos pos, GooRoute route) {
            owner = this;
            lastProduct = new net.minecraft.resources.ResourceLocation[4];
            faces = new EnumMap<>(Direction.class);
            this.pos = pos;
            this.block = level.getBlockState(pos).getBlock();
            this.route = route;
            canAccelerate = ExtendedTimeAccelerationManager.canHostGoo(level, pos);
            var id = BuiltInRegistries.BLOCK.getKey(block);
            sophisticatedStorage = id.getNamespace().equals("sophisticatedstorage");
            mekanismBin = id.getNamespace().equals("mekanism") && id.getPath().endsWith("_bin")
                    && ModList.get().isLoaded("mekanism");
            if (ME_INTERFACE.equals(id) && ModList.get().isLoaded("ae2")) {
                meInputs = new IItemHandler[SIDES.length];
                for (var side : SIDES) meInputs[side.ordinal()] = new GooMEInputHandler(level, pos, side);
            } else meInputs = null;
            refreshFaces(level);
        }

        // Private channels have independent cursors but share physical capabilities and activity.
        Device(Device base, GooRoute route) {
            lastProduct = base.lastProduct;
            owner = base;
            this.route = route;
            pos = base.pos;
            block = base.block;
            number = base.number;
            canAccelerate = base.canAccelerate;
            faces = base.faces;
            meInputs = base.meInputs;
            mekanismBin = base.mekanismBin;
            sophisticatedStorage = base.sophisticatedStorage;
            faceMask = base.faceMask;
        }

        void resetRouting() {
            ejectors = null;
            pending = null;
            supplierCursor = 0;
            productiveFace = -1;
            refill = null;
            emptyEnergy = false;
            java.util.Arrays.fill(offered, 0);
            java.util.Arrays.fill(sent, 0);
            java.util.Arrays.fill(received, 0);
            lastTransfer = Long.MIN_VALUE;
            retryAt = 0;
            misses = 0;
            slotsByItem.clear();
        }

        boolean refreshFaces(ServerLevel level) {
            boolean changed = false;
            for (var side : SIDES) {
                boolean present = level.getCapability(Capabilities.ItemHandler.BLOCK, pos, side) != null;
                if (faces.containsKey(side) == present) continue;
                if (present) faces.put(side, BlockCapabilityCache.create(Capabilities.ItemHandler.BLOCK, level, pos, side));
                else faces.remove(side);
                changed = true;
            }
            // A machine often returns the same handler on every face. Probe it just once on Auto.
            uniqueFaces = 0;
            for (var side : SIDES) {
                if (!faces.containsKey(side)) continue;
                var handler = faces.get(side).getCapability();
                boolean duplicate = false;
                for (int i = 0; i < side.ordinal(); i++) {
                    if ((uniqueFaces & (1 << i)) != 0 && faces.get(SIDES[i]).getCapability() == handler) {
                        duplicate = true;
                        break;
                    }
                }
                if (!duplicate) uniqueFaces |= 1 << side.ordinal();
            }
            int old = faceMask;
            faceMask = GooResourceRouter.detect(level, this);
            for (var side : faces.keySet()) faceMask |= 1 << side.ordinal();
            return changed || faceMask != old;
        }

        boolean supports(GooRoute route) {
            if (faceMask == 0) return false;
            for (var medium : GooRoute.Medium.values()) {
                int mask = medium.faces(faceMask);
                if (!route.input(medium).supported(mask) || !route.output(medium).supported(mask)) return false;
            }
            return true;
        }

        boolean available(ServerLevel level) {
            return level.shouldTickBlocksAt(pos) && level.getBlockState(pos).is(block);
        }

        int[] insertionCursors(Item item, int slots) {
            if (slots <= TARGET_WINDOW) return nextInsert;
            var cursors = slotsByItem.get(item);
            if (cursors == null) {
                if (slotsByItem.size() >= 2048) return nextInsert;
                cursors = nextInsert.clone();
                slotsByItem.put(item, cursors);
            }
            return cursors;
        }
    }

    void add(Device device) {
        var route = device.route;
        if (!route.logistics()) return;
        GooResourceRouter.register(this, device, resources);
        if (device.faces.isEmpty()) return;
        if (route.output().channel() > 0) {
            sources.add(device);
            suppliers.computeIfAbsent(route.output().channel(), ignored -> new ArrayList<>()).add(device);
        }
        if (route.input().channel() > 0) {
            destinations.computeIfAbsent(route.input().channel(), ignored -> new Channel()).add(device);
        }
    }

    private record Source(BlockPos pos, GooRoute.Medium medium, Direction side) {}
    private final Map<Source, Integer> privateChannels = new HashMap<>();
    private final Map<Device, List<Device>> linked = new HashMap<>();

    private Device endpoint(Device base, GooRoute.Medium medium, GooRoute.Ports ports) {
        var route = base.route;
        var closed = GooRoute.CLOSED;
        var local = new GooRoute(GooRoute.Mode.LOGISTICS,
                medium == GooRoute.Medium.ITEM ? ports.input() : GooRoute.OFF,
                medium == GooRoute.Medium.ITEM ? ports.output() : GooRoute.OFF,
                route.distribution(), route.priority(), route.order(),
                medium == GooRoute.Medium.ENERGY ? ports : closed,
                medium == GooRoute.Medium.FLUID ? ports : closed,
                medium == GooRoute.Medium.CHEMICAL ? ports : closed,
                medium == GooRoute.Medium.ITEM && ports.input().channel() > 0 ? route.stock() : GooRoute.Stock.EMPTY);
        var endpoint = new Device(base, local);
        linked.computeIfAbsent(base, key -> new ArrayList<>()).add(endpoint);
        return endpoint;
    }

    void connect(GooWire wire, Device from, Device to) {
        var medium = wire.medium();
        int line = privateChannels.computeIfAbsent(new Source(from.pos, medium, wire.exit()), key -> {
            int channel = GooRoute.CHANNELS + 1 + privateChannels.size();
            add(endpoint(from, medium, new GooRoute.Ports(GooRoute.OFF, new GooRoute.Port(channel, wire.exit(), null))));
            return channel;
        });
        var input = new GooRoute.Port(line, wire.entry(), null).withRules(wire.filter());
        var dest=endpoint(to,medium,new GooRoute.Ports(input,GooRoute.OFF));
        dest.directMeter=traffic.bind(wire);
        add(dest);
    }

    final GooTraffic traffic = new GooTraffic();

    void delivered(Device from,Device to,GooRoute.Medium medium,long now,long accepted) {
        if (to.directMeter!=null) to.directMeter.add(now,accepted);
        else traffic.add(medium,from.route.output(medium).channel(),now,accepted);
    }

    // Charge for unsuccessful scans too. Finish an in-flight transfer before yielding to the next tick.
    void recordBatch() { batches++; }

    boolean probe() {
        if (batches >= MAX_BATCHES) return false;
        if (++probes > MAX_PROBES) return false;
        if ((probes & 15) == 0 && System.nanoTime() - deadline >= 0) {
            probes = MAX_PROBES;
            return false;
        }
        return true;
    }

    long pulse(ServerLevel level) {
        remainingNanos = 0;
        if (resources.isEmpty() && (sources.isEmpty() || destinations.isEmpty())) return 0;
        long now = level.getGameTime();
        deadline = System.nanoTime() + SLICE_NANOS;
        moved = 0;
        probes = batches = 0;
        boolean more = !resources.isEmpty();
        if (more) for (var resource : resources.values()) resource.begin();
        int idle = 0;
        while ((more || idle < sources.size()) && probe()) {
            if (more) {
                more = false;
                for (var resource : resources.values()) more |= resource.step(level);
                if (idle >= sources.size()) continue;
            }
            var from = sources.get(nextSource);
            nextSource = (nextSource + 1) % sources.size();
            idle++;
            if (from.retryAt > now) continue;
            // A line that feeds itself must not bounce its inventory repeatedly in a single tick.
            if (from.lastSent == now && from.route.input().channel() == from.route.output().channel()) continue;
            var channel = destinations.get(from.route.output().channel());
            if (channel == null || !from.available(level)) continue;
            long before = moved;
            transfer(level, from, channel, false);
            if (moved != before) {
                idle = 0;
                from.misses = 0;
            } else if (probes < MAX_PROBES) {
                from.misses = Math.min(4, from.misses + 1);
                from.retryAt = now + from.misses;
            }
        }
        remainingNanos = deadline - System.nanoTime();
        return moved;
    }

    boolean hasBudget() {
        return remainingNanos > 0 && probes < MAX_PROBES && batches < MAX_BATCHES;
    }

    IItemHandler ejectionTarget(Device machine, Direction exit) {
        if (machine.ejectors == null) machine.ejectors = new EjectionHandler[SIDES.length];
        var handler = machine.ejectors[exit.ordinal()];
        if (handler == null) {
            handler = new EjectionHandler(machine, exit);
            handler.addOutput(machine);
            var extra = linked.get(machine);
            if (extra != null) for (var endpoint : extra) handler.addOutput(endpoint);
            machine.ejectors[exit.ordinal()] = handler;
        }
        return handler.outputs.isEmpty() ? null : handler;
    }

    // Only the ejector sees this sink. Mekanism owns the
    // source slots and removes exactly the accepted count after insertItem returns.
    private final class EjectionHandler implements IItemHandler {
        final Device machine;
        final Direction exit;
        final List<Device> outputs = new ArrayList<>(2);

        EjectionHandler(Device machine, Direction exit) {
            this.machine = machine;
            this.exit = exit;
        }

        void addOutput(Device device) {
            var port = device.route.output();
            if (device.route.logistics() && destinations.containsKey(port.channel())
                    && (port.side() == null || port.side() == exit)) outputs.add(device);
        }

        @Override public int getSlots() { return 1; }
        @Override public int getSlotLimit(int slot) { return Integer.MAX_VALUE; }
        @Override public ItemStack getStackInSlot(int slot) { return ItemStack.EMPTY; }
        @Override public ItemStack extractItem(int slot, int amount, boolean simulate) { return ItemStack.EMPTY; }
        @Override public boolean isItemValid(int slot, ItemStack stack) { return slot == 0 && !stack.isEmpty(); }

        @Override
        public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
            if (simulate || !isItemValid(slot, stack) || !hasBudget()
                    || !(controller.getLevel() instanceof ServerLevel level)) return stack;
            deadline = System.nanoTime() + remainingNanos;
            remainingNanos = 0; // No nested transfers via another capability.
            moved = 0;
            try {
                if (!controller.canEject(level, GooItemRouter.this, machine)) return stack;
                for (var from : outputs) {
                    var output = from.route.output();
                    var channel = destinations.get(output.channel());
                    if (channel == null || !output.accepts(stack)) continue;
                    if (from.owner != from) from.offer(GooRoute.Medium.ITEM, level.getGameTime());
                    var exact = channel.resolve(stack.getItem());
                    if ((exact != null && send(level, from, null, -1, stack, exact))
                            || send(level, from, null, -1, stack, channel.open)) {
                        from.productiveFace = exit.ordinal();
                        break;
                    }
                }
                if (moved == 0) return stack;
                controller.recordEjection((int) moved);
                return moved == stack.getCount() ? ItemStack.EMPTY : stack.copyWithCount(stack.getCount() - (int) moved);
            } finally {
                remainingNanos = deadline - System.nanoTime();
            }
        }
    }

    // Share the native tick's time, probes and commit budget. Visit only this machine and its supply line.
    long service(ServerLevel level, Device machine) {
        if (!hasBudget()) return 0;
        deadline = System.nanoTime() + remainingNanos;
        remainingNanos = 0;
        moved = 0;
        servicePorts(level, machine);
        var extra = linked.get(machine);
        if (extra != null) for (var endpoint : extra) {
            if (!probe()) break;
            servicePorts(level, endpoint);
        }
        remainingNanos = deadline - System.nanoTime();
        return moved;
    }

    private void servicePorts(ServerLevel level, Device machine) {
        for (var resource : resources.values()) resource.service(level, machine);
        drain(level, machine, 36, null);
        var feeds = suppliers.get(machine.route.input().channel());
        if (feeds != null) {
            for (int i = 0; i < Math.min(4, feeds.size()) && probes < MAX_PROBES; i++) {
                var supplier = feeds.get(machine.supplierCursor);
                machine.supplierCursor = (machine.supplierCursor + 1) % feeds.size();
                if (supplier == machine) continue;
                // A machine that just consumed its buffer can be refilled directly. Keep the
                // regular source cursor and the priority of filtered receivers intact.
                Channel target = null;
                var line = destinations.get(machine.route.input().channel());
                if (line != null && supplier.route.distribution() == Distribution.ROUND_ROBIN
                        && line.filtered.isEmpty() && line.groups.isEmpty()) {
                    if (machine.refill == null) {
                        machine.refill = new Channel();
                        machine.refill.add(machine);
                    }
                    target = machine.refill;
                }
                drain(level, supplier, 12, target);
            }
        }
    }

    private void drain(ServerLevel level, Device source, int limit, Channel refill) {
        int line = source.route.output().channel();
        var channel = refill == null ? destinations.get(line) : refill;
        if (channel == null || line == source.route.input().channel() || !source.available(level)) return;
        for (int i = 0; i < limit && batches < MAX_BATCHES && probe(); i++) {
            long before = moved;
            // The regular pulse still rotates across all faces. In a short production
            // burst, resume at the face that actually yielded output.
            if (source.productiveFace >= 0 && source.pending == null) source.nextFace = source.productiveFace;
            transfer(level, source, channel, true);
            if (moved == before) break;
            source.misses = 0;
            source.retryAt = 0;
        }
    }

    private void transfer(ServerLevel level, Device from, Channel channel, boolean burst) {
        var output = from.route.output();
        var side = output.side();
        // Other furnace faces allow extraction of ingredients and fuel.
        if (side == null && from.block instanceof AbstractFurnaceBlock) side = Direction.DOWN;
        if (from.pending != null && !from.pending.matches(from)) from.pending = null;
        int window = SOURCE_WINDOW;
        int start = side == null ? from.nextFace : side.ordinal();
        for (int f = 0; f < (side == null ? SIDES.length : 1); f++) {
            int face = (start + f) % SIDES.length;
            if (side == null && (from.owner.uniqueFaces & (1 << face)) == 0) continue;
            var cache = from.faces.get(SIDES[face]);
            if (cache == null) continue;
            var source = cache.getCapability();
            if (source == null) continue;
            if (from.pending != null && (face != from.pending.face || from.pending.slot >= source.getSlots())) from.pending = null;
            from.sourceFace = SIDES[face];
            int size = source.getSlots();
            // A new batch can fill earlier slots while the cursor still points near
            // the end. Wrap once on the productive face within the same probe window.
            int remaining = size;
            if (size > 0 && !(burst && face == from.productiveFace)) remaining -= from.nextExtract[face] % size;
            int scan = Math.min(remaining, window);
            for (int i = 0; i < scan; i++) {
                if (!probe()) {
                    from.nextFace = face;
                    return;
                }
                int slot = from.nextExtract[face] % size;
                from.nextExtract[face] = (slot + 1) % size;
                if (side == null) from.nextFace = from.nextExtract[face] == 0 ? (face + 1) % SIDES.length : face;
                var stack = extract(level, from, source, slot, Integer.MAX_VALUE, true);
                if (from.pending != null && (slot != from.pending.slot || !ItemStack.isSameItemSameComponents(stack, from.pending.item))) {
                    from.pending = null;
                }
                if (!output.accepts(stack)) continue;
                if (from.owner != from) from.offer(GooRoute.Medium.ITEM, level.getGameTime());
                var exact = channel.resolve(stack.getItem());
                boolean sent = exact != null && (from.pending == null || from.pending.targets == exact)
                        && send(level, from, source, slot, stack, exact);
                if (!sent && (from.pending == null || from.pending.targets == channel.open)) {
                    sent = send(level, from, source, slot, stack, channel.open);
                }
                if (from.pending != null) {
                    from.nextExtract[face] = slot;
                    from.nextFace = face;
                    return;
                }
                if (sent) {
                    from.productiveFace = face;
                    // Stack-limited handlers may expose a huge reservoir behind a single slot.
                    // Drain short bursts, then let other item types and other faces take a turn.
                    if (size > 1 && from.repeatSlot < 7 && slot < source.getSlots()
                            && ItemStack.isSameItemSameComponents(stack, source.getStackInSlot(slot))) {
                        from.nextExtract[face] = slot;
                        from.nextFace = face;
                        from.repeatSlot++;
                    } else from.repeatSlot = 0;
                    return;
                }
                if (probes >= MAX_PROBES) {
                    // The budget may have expired before even reaching the matching input.
                    from.nextExtract[face] = slot;
                    from.nextFace = face;
                    return;
                }
            }
            // Small sided inventories can try every distinct face in one turn. A large face
            // shares the same probe allowance and resumes at its own cursor on the next turn.
            window -= scan;
            if (window == 0) {
                from.nextFace = (face + 1) % SIDES.length;
                if (from.nextExtract[face] != 0 || Integer.bitCount(from.owner.uniqueFaces) > 1) from.misses = 0;
                return;
            }
        }
    }

    private boolean send(ServerLevel level, Device from, IItemHandler source, int slot, ItemStack stack, Targets targets) {
        int count = targets.devices.size();
        if (count == 0) return false;
        if (count == 1 || from.route.distribution() == Distribution.ROUND_ROBIN) {
            for (int i = 0; i < Math.min(4, count) && probe(); i++) {
                var to = targets.next(stack.getItem());
                if (deliver(level, from, source, slot, stack, to, stack.getCount(), null) > 0) return true;
            }
            return false;
        }
        // A pushed stack is valid for this call only. Do not overwrite a suspended pull.
        if (source == null) return new Dispatch(from, slot, stack, targets).run(level, from, null, stack);
        var dispatch = from.pending;
        if (dispatch == null) dispatch = new Dispatch(from, slot, stack, targets);
        boolean sent = dispatch.run(level, from, source, stack);
        from.pending = dispatch.finished ? null : dispatch;
        return sent;
    }

    /** Resume large groups at their next probe. Never keep a capability or an extracted item between ticks. */
    private final class Dispatch {
        final Targets targets;
        final int face, slot, start;
        final ItemStack item;
        final List<Device> candidates;
        final List<Share> shares;
        int index, groupStart, groupEnd, stockSlot, delivery;
        int scannedFaces, scannedSlots;
        long stock;
        boolean finished, planned;

        Dispatch(Device from, int slot, ItemStack stack, Targets targets) {
            this.targets = targets;
            this.slot = slot;
            face = slot < 0 ? -1 : from.sourceFace.ordinal();
            item = stack.copyWithCount(1);
            candidates = targets.sorted(from);
            var policy = from.route.distribution();
            boolean split = policy == Distribution.EVEN || policy == Distribution.BALANCE;
            shares = split ? new ArrayList<>() : null;
            start = split ? targets.remainderCursor : 0;
        }

        boolean matches(Device from) {
            return from.nextFace == face && from.nextExtract[face] == slot && from.faces.containsKey(SIDES[face]);
        }

        private Device candidate(Device from) {
            if (from.route.distribution() != Distribution.PRIORITY) return candidates.get((index + start) % candidates.size());
            if (index == groupEnd) {
                groupStart = index;
                int rank = candidates.get(index).route.priority();
                while (groupEnd < candidates.size() && candidates.get(groupEnd).route.priority() == rank) groupEnd++;
            }
            return candidates.get(groupStart + Math.floorMod(index - groupStart + from.priorityCursor, groupEnd - groupStart));
        }

        boolean run(ServerLevel level, Device from, IItemHandler source, ItemStack stack) {
            while (index < candidates.size()) {
                if (!probe()) return false;
                var to = candidate(from);
                if (shares == null) {
                    if (deliver(level, from, source, slot, stack, to, stack.getCount(), this) > 0) {
                        if (from.route.distribution() == Distribution.PRIORITY) from.priorityCursor++;
                        finished = true;
                        return true;
                    }
                } else {
                    int room = deliver(level, from, source, slot, stack, to, 0, this);
                    if (room == 0 && probes >= MAX_PROBES) return false;
                    if (room > 0) {
                        if (from.route.distribution() == Distribution.BALANCE) {
                            var handler = to.faces.get(SIDES[to.preferredFace]).getCapability();
                            if (handler != null) {
                                int slots = handler.getSlots();
                                while (stockSlot < slots) {
                                    if (!probe()) return false;
                                    var stored = handler.getStackInSlot(stockSlot++);
                                    if (ItemStack.isSameItemSameComponents(item, stored)) stock += stored.getCount();
                                }
                            }
                        }
                        shares.add(new Share(to, stock, room));
                    }
                }
                if (shares == null && probes >= MAX_PROBES) return false;
                scannedFaces = scannedSlots = 0;
                stockSlot = 0;
                stock = 0;
                index++;
            }
            if (shares == null || shares.isEmpty()) {
                finished = true;
                return false;
            }
            if (!planned) {
                allocate(shares, stack.getCount());
                // Rotate past the actual first recipient, including skipped full or disabled devices.
                for (var share : shares) {
                    if (share.amount == 0) continue;
                    targets.remainderCursor = (candidates.indexOf(share.target) + 1) % candidates.size();
                    break;
                }
                planned = true;
            }
            boolean sent = false;
            while (delivery < shares.size()) {
                var share = shares.get(delivery);
                if (share.amount > 0) {
                    if (batches >= MAX_BATCHES || !probe()) return sent;
                    if (source != null && slot >= source.getSlots()) break;
                    var available = source == null ? stack.copyWithCount((int) share.amount)
                            : extract(level, from, source, slot, (int) share.amount, true);
                    if (!ItemStack.isSameItemSameComponents(item, available)) break;
                    int accepted = deliver(level, from, source, slot, available, share.target, (int) share.amount, this);
                    if (accepted == 0 && probes >= MAX_PROBES) return sent;
                    scannedFaces = scannedSlots = 0;
                    sent |= accepted > 0;
                    if (accepted > 0 && accepted < share.amount) {
                        share.amount -= accepted;
                        continue;
                    }
                }
                delivery++;
            }
            finished = true;
            return sent;
        }
    }

    static final class Share {
        final Device target;
        final long stock;
        final long room;
        long amount;

        Share(Device target, long stock, long room) {
            this.target = target;
            this.stock = stock;
            this.room = room;
        }

        long needed(long level) {
            return Math.clamp(level - stock, 0, room);
        }
    }

    // Find a common fill level, saturating smaller inventories first. Equal split uses zero starting stock.
    static void allocate(List<Share> shares, long count) {
        long low = Long.MAX_VALUE;
        for (var share : shares) low = Math.min(low, share.stock);
        long high = 0;
        for (var share : shares) high = Math.max(high, share.stock + Math.min(Long.MAX_VALUE - share.stock, Math.min(count, share.room)));
        while (low < high) {
            long mid = (low + high + 1) >>> 1;
            long needed = 0;
            for (var share : shares) {
                long amount = share.needed(mid);
                if (amount > count - needed) {
                    needed = -1;
                    break;
                }
                needed += amount;
            }
            if (needed >= 0) low = mid;
            else high = mid - 1;
        }
        for (var share : shares) {
            share.amount = share.needed(low);
            count -= share.amount;
        }
        for (var share : shares) {
            if (count == 0) break;
            if (share.stock <= low && share.amount < share.room) {
                share.amount++;
                count--;
            }
        }
    }

    // A zero limit queries capacity only. Actual delivery always validates the current face and slot again.
    private int deliver(ServerLevel level, Device from, IItemHandler source, int slot, ItemStack stack, Device to, int limit, Dispatch scan) {
        if (to.owner == from.owner || !to.available(level)) return 0;
        var side = to.route.input().side();
        int start = side == null ? to.preferredFace : side.ordinal();
        // Ranked strategies must exhaust a candidate before advancing to a lower-ranked one.
        for (int f = scan == null ? 0 : scan.scannedFaces; f < (side == null ? SIDES.length : 1); f++) {
            if (scan != null && scan.scannedFaces != f) {
                scan.scannedFaces = f;
                scan.scannedSlots = 0;
            }
            int face = (start + f) % SIDES.length;
            if (side == null && (to.owner.uniqueFaces & (1 << face)) == 0) continue;
            var cache = to.faces.get(SIDES[face]);
            if (cache == null) continue;
            if (!probe()) return 0;
            var dest = cache.getCapability();
            if (dest == null || dest == source) continue;
            if (to.meInputs != null) dest = to.meInputs[face];
            int slots = dest.getSlots();
            var plan = to.route.stock();
            int allowance = stack.getCount();
            if (!plan.ingredients().isEmpty()) {
                var amount = plan.ingredients().get(BuiltInRegistries.ITEM.getKey(stack.getItem()));
                if (amount == null) return 0;
                int missing = amount * plan.sets();
                // Count the exposed inventory on the actual insertion face. Never cache a simulated deficit.
                for (int slotIndex = 0; slotIndex < slots && missing > 0; slotIndex++) {
                    if (!probe()) return 0;
                    var current = dest.getStackInSlot(slotIndex);
                    if (current.is(stack.getItem())) missing -= current.getCount();
                }
                if (missing <= 0) continue;
                allowance = Math.min(allowance, missing);
            }
            // A satisfied stock target is idle, not a refused delivery.
            if (to.directMeter != null) to.directMeter.offer(level.getGameTime());
            else from.offer(GooRoute.Medium.ITEM, level.getGameTime());
            var cursors = to.insertionCursors(stack.getItem(), slots);
            int remaining = scan == null ? Math.min(slots, TARGET_WINDOW) : slots - scan.scannedSlots;
            for (int j = 0; j < remaining; j++) {
                if (!probe()) return 0;
                if (scan != null) scan.scannedSlots++;
                int index = cursors[face] % slots;
                cursors[face] = (index + 1) % slots;
                int amount = stack.getCount() - dest.insertItem(index, stack, true).getCount();
                if (amount <= 0) continue;
                if (scan != null) scan.scannedFaces = scan.scannedSlots = 0;
                to.preferredFace = face;
                to.nextInsert[face] = cursors[face];
                cursors[face] = index;
                if (limit == 0) {
                    // A partial first slot may have more room in adjacent slots. Execution rechecks each batch.
                    for (int k = 1; amount < stack.getCount() && k < Math.min(slots, TARGET_WINDOW) && probe(); k++) {
                        var rest = stack.copyWithCount(stack.getCount() - amount);
                        amount += rest.getCount() - dest.insertItem((index + k) % slots, rest, true).getCount();
                    }
                    return Math.min(allowance, amount);
                }
                int accepted = commit(level, from, source, slot, stack, dest, index, Math.min(allowance, Math.min(limit, amount)));
                if (accepted <= 0) return 0;
                from.lastSent = level.getGameTime();
                from.record(to, GooRoute.Medium.ITEM, from.lastSent);
                delivered(from,to,GooRoute.Medium.ITEM,from.lastSent,accepted);
                from.product(GooRoute.Medium.ITEM, BuiltInRegistries.ITEM.getKey(stack.getItem()));
                to.retryAt = 0;
                moved += accepted;
                batches++;
                return accepted;
            }
            if (to.meInputs != null) break;
        }
        return 0;
    }

    private static ItemStack extract(ServerLevel level, Device from, IItemHandler source, int slot, int amount, boolean simulate) {
        if (from.sophisticatedStorage) {
            return SophisticatedGooIntegration.extract(source, slot, amount, simulate);
        }
        if (from.mekanismBin && slot == 0) {
            return MekanismGooIntegration.extract(level, from.pos, from.sourceFace, source, amount, simulate);
        }
        if (source instanceof GooBulkOutputHandler bulk) return bulk.extractBatch(slot, amount, simulate);
        return source.extractItem(slot, amount, simulate);
    }

    private static int commit(ServerLevel level, Device from, IItemHandler source, int slot, ItemStack stack,
                              IItemHandler dest, int index, int amount) {
        if (source == null) {
            return amount - dest.insertItem(index, stack.copyWithCount(amount), false).getCount();
        }
        var actual = extract(level, from, source, slot, amount, false);
        if (actual.isEmpty()) return 0;
        int count = actual.getCount();
        var remainder = ItemStack.isSameItemSameComponents(actual, stack) ? dest.insertItem(index, actual, false) : actual;
        int accepted = count - remainder.getCount();
        if (!remainder.isEmpty()) {
            var rejected = source instanceof GooBulkOutputHandler bulk ? bulk.restoreBatch(slot, remainder)
                    : source.insertItem(slot, remainder, false);
            if (!rejected.isEmpty()) {
                level.addFreshEntity(new ItemEntity(level, from.pos.getX() + .5, from.pos.getY() + 1.1,
                        from.pos.getZ() + .5, rejected));
            }
        }
        return accepted;
    }
}
