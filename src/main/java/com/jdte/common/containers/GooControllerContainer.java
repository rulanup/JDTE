package com.jdte.common.containers;

import com.jdte.common.blockentities.GooControllerBE;
import com.jdte.common.blockentities.GooControllerBE.Row;
import com.jdte.common.blockentities.GooControllerBE.Status;
import com.jdte.common.network.data.GooNetworkPayload.Apply;
import com.jdte.common.network.data.GooNetworkPayload.View;
import com.jdte.setup.JDTEMenus;
import com.jdte.setup.JDTEItems;
import com.jdte.setup.JDTEDataComponents;
import net.minecraft.world.InteractionHand;
import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.List;
import com.jdte.common.blockentities.GooWire;
import com.jdte.common.network.data.GooNetworkPayload.Connect;
import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.network.PacketDistributor;

public final class GooControllerContainer extends AbstractContainerMenu {
    private final Player owner;
    private final InteractionHand terminal;
    private final BlockPos origin;
    private final GooControllerBE controller;
    private final Map<BlockPos, Row> devices = new LinkedHashMap<>();
    private BlockPos inspect;
    public BlockPos inspect() { return inspect; }
    private int revision = -1;
    private int links;
    private int updates;
    private int snapshots;
    private long nextSync;
    private long peak;
    private Map<Integer,Long> rates=Map.of();
    public long rate(int key) { return rates.getOrDefault(key,0L); }
    private Status status = Status.ONLINE;

    public GooControllerContainer(int id, Inventory inventory, RegistryFriendlyByteBuf data) {
        this(id, inventory, null, data.readBlockPos(), null);
        if (data.readableBytes() >= Long.BYTES) inspect = data.readBlockPos();
    }

    public GooControllerContainer(int id, Inventory inventory, GooControllerBE controller) {
        this(id, inventory, controller, controller.getBlockPos(), null);
    }

    public GooControllerContainer(int id, Inventory inventory, GooControllerBE controller, InteractionHand terminal) {
        this(id, inventory, controller, controller.getBlockPos(), terminal);
    }

    private GooControllerContainer(int id, Inventory inventory, GooControllerBE controller, BlockPos origin, InteractionHand terminal) {
        super(JDTEMenus.GOO_CONTROLLER.get(), id);
        this.origin = origin;
        this.terminal = terminal;
        this.owner = inventory.player;
        this.controller = controller;
        // EMI only exposes its sidebar for menus with slots. Never expose a real inventory here.
        addSlot(new net.minecraft.world.inventory.Slot(new net.minecraft.world.SimpleContainer(1), 0, 0, 0) {
            @Override public boolean isActive() { return false; }
            @Override public boolean mayPlace(ItemStack stack) { return false; }
            @Override public boolean mayPickup(Player player) { return false; }
        });
        addDataSlot(new net.minecraft.world.inventory.DataSlot() {
            public int get() { return controller == null ? signal.ordinal() : controller.signal().ordinal(); }
            public void set(int value) { signal = GooControllerBE.Signal.values()[value]; }
        });
    }

    private GooControllerBE.Signal signal = GooControllerBE.Signal.LOW;

    public GooControllerBE.Signal signal() { return signal; }

    @Override public boolean clickMenuButton(Player player, int id) {
        if (controller == null || !stillValid(player) || player.isSpectator() || !player.mayBuild()
                || id < 0 || id >= GooControllerBE.Signal.values().length) return false;
        controller.signal(GooControllerBE.Signal.values()[id]);
        nextSync = 0;
        broadcastChanges();
        return true;
    }

    public BlockPos origin() { return origin; }
    public int revision() { return revision; }
    public long peak() { return peak; }
    public int links() { return links; }
    public int snapshots() { return snapshots; }
    public int updates() { return updates; }
    public Status status() { return status; }
    public Collection<Row> rows() { return devices.values(); }
    public Row row(BlockPos pos) { return devices.get(pos); }

    @Override public boolean stillValid(Player player) {
        if (player != owner) return false;
        if (player.level().isClientSide) return true;
        if (controller == null || controller.isRemoved() || controller.getLevel() != player.level()) return false;
        var pos = controller.getBlockPos();
        if (terminal == null) {
            if (!player.canInteractWithBlock(pos, 1)) return false;
        } else {
            var held = player.getItemInHand(terminal);
            var target = held.get(JDTEDataComponents.GOO_TERMINAL_TARGET.get());
            if (!held.is(JDTEItems.GOO_TERMINAL.get()) || target == null || !target.pos().equals(pos)
                    || !target.dimension().equals(player.level().dimension())) return false;
        }
        return player.level().hasChunkAt(pos)
                && player.level().getBlockEntity(pos) == controller && player.level().mayInteract(player, pos);
    }

    @Override public ItemStack quickMoveStack(Player player, int index) { return ItemStack.EMPTY; }

    private List<GooWire> wires = List.of();
    public List<GooWire> wires() { return wires; }

    private List<BlockPos> removed = List.of();
    public List<BlockPos> removedNodes() { return removed; }

    public void nodes(ServerPlayer player, com.jdte.common.network.data.GooNetworkPayload.Nodes packet) {
        if (player.isSpectator() || !player.mayBuild() || packet.revision() != revision
                || !packet.selection().stream().allMatch(pos -> (packet.restore() ? removed.contains(pos) : devices.containsKey(pos))
                    && player.level().hasChunkAt(pos) && player.level().mayInteract(player, pos))
                || !(packet.source() == null
                    ? controller.toggleNodes(revision, packet.selection(), packet.restore())
                    : !packet.restore() && controller.pasteNodes(revision, packet.source(), packet.selection(),
                            pos -> player.level().mayInteract(player, pos)))) {
            player.displayClientMessage(Component.translatable("jdte.goo.rejected"), true);
        }
        revision = -1;
        broadcastChanges();
    }

    public void plan(ServerPlayer player, com.jdte.common.network.data.GooNetworkPayload.Plan packet) {
        if (player.isSpectator() || !player.mayBuild() || packet.revision()!=revision
                || packet.links().stream().anyMatch(w -> !devices.containsKey(w.from()) || !devices.containsKey(w.to())
                || !player.level().mayInteract(player,w.from()) || !player.level().mayInteract(player,w.to()))
                || packet.routes().keySet().stream().anyMatch(p -> !devices.containsKey(p) || !player.level().mayInteract(player,p))
                || !controller.installPlan(revision,packet.links(),packet.routes())) {
            player.displayClientMessage(Component.translatable("jdte.goo.rejected"),true);
        }
        revision=-1;
        broadcastChanges();
    }

    public void connect(ServerPlayer player, Connect packet) {
        if (player.isSpectator() || !player.mayBuild() || packet.revision() != revision
                || !packet.changes().stream().allMatch(w -> devices.containsKey(w.from()) && devices.containsKey(w.to())
                    && player.level().mayInteract(player, w.from()) && player.level().mayInteract(player, w.to()))
                || !controller.wire(revision, packet.changes(), packet.remove(), packet.bundle())) {
            player.displayClientMessage(Component.translatable("jdte.goo.rejected"), true);
        }
        revision = -1;
        broadcastChanges();
    }

    public void channel(ServerPlayer player, com.jdte.common.network.data.GooNetworkPayload.Channel change) {
        if (player.isSpectator() || !player.mayBuild() || change.revision() != revision
                || !change.selection().stream().allMatch(p -> devices.containsKey(p) && player.level().mayInteract(player, p))
                || !controller.changeChannel(revision, change.selection(), change.medium(), change.outputs(), change.number())) {
            player.displayClientMessage(Component.translatable("jdte.goo.rejected"), true);
        }
        revision = -1;
        broadcastChanges();
    }

    public void apply(ServerPlayer player, Apply apply) {
        if (player.isSpectator() || !player.mayBuild() || apply.revision() != revision
                || !apply.selection().stream().allMatch(pos -> devices.containsKey(pos) && player.level().mayInteract(player, pos))
                || !(apply.route() == null
                    ? controller.label(apply.revision(), apply.selection(), apply.alias(), apply.color())
                    : controller.configure(apply.revision(), apply.selection(), apply.route(), apply.inherit()))) {
            player.displayClientMessage(Component.translatable("jdte.goo.rejected"), true);
        }
        revision = -1;
        broadcastChanges();
    }

    @Override public void broadcastChanges() {
        super.broadcastChanges();
        if (!(owner instanceof ServerPlayer player) || !stillValid(player)) return;
        long now = player.level().getGameTime();
        boolean full = revision != controller.revision();
        if (!full && now < nextSync) return;
        nextSync = now + 10;
        var changed = new ArrayList<Row>();
        for (var row : controller.rows()) {
            if (full || !row.equals(devices.get(row.pos()))) changed.add(row);
        }
        long currentPeak = controller.peakPerTick();
        var currentWires=full ? controller.wires() : wires;
        var latest=controller.rates(currentWires);
        boolean sendRates=full || !latest.equals(rates);
        if (!full && !sendRates && changed.isEmpty() && status == controller.status() && peak == currentPeak) return;
        var view = new View(containerId, controller.revision(), controller.status(), controller.size(), currentPeak, full, changed, full ? currentWires : List.of(),
                full ? controller.removedNodes() : List.of(),sendRates?latest:null);
        receive(view);
        PacketDistributor.sendToPlayer(player, view);
    }

    public void receive(View view) {
        if (!view.full() && view.revision() != revision) return;
        if (view.full()) {
            devices.clear();
            wires = view.wires();
            removed = view.removed();
            snapshots++;
        }
        for (var row : view.rows()) devices.put(row.pos(), row);
        revision = view.revision();
        status = view.status();
        links = view.links();
        peak = view.peak();
        if (view.rates()!=null) rates=view.rates();
        if (view.full() || !view.rows().isEmpty() || view.rates()!=null) updates++;
    }
}
