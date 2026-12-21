package com.jdte.common.manager;

import com.jdte.common.journal.BrushClassroom;
import com.jdte.common.journal.MachineCourse;
import com.jdte.common.network.data.WorkshopPayload;
import com.jdte.common.player.PlayerCloneData;
import com.jdte.setup.JDTEAttachments;
import com.mojang.logging.LogUtils;
import java.io.IOException;
import java.util.ArrayDeque;
import java.util.HashMap;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.GameType;
import net.neoforged.neoforge.network.PacketDistributor;

/** Server thread only. Creation and retirement happen outside the server's level iteration. */
public final class WorkshopManager {
    private record Request(ServerPlayer player, int visit, String course, int mode) {}
    private static final class Visit {
        final int id;
        final WorkshopDimension room;
        final WorkshopReturn home;
        final String course;
        final int mode;
        int ticks;
        boolean leaving;
        boolean verified;
        boolean supplied;
        boolean stocked;
        final MachineCourse machine;

        Visit(Request request, WorkshopDimension room, WorkshopReturn home) {
            id = request.visit;
            course = request.course;
            machine = MachineCourse.find(course);
            mode = request.mode;
            this.room = room;
            this.home = home;
        }
    }

    private static final Map<ServerPlayer, Visit> active = new HashMap<>();
    private static final Map<ServerPlayer, Integer> cooldown = new WeakHashMap<>();
    private static final ArrayDeque<Request> waiting = new ArrayDeque<>();
    private static final ArrayDeque<WorkshopDimension> retiring = new ArrayDeque<>();
    private static ServerPlayer travelling;
    private static Request preparing;
    private static WorkshopDimension loading;
    private static int elapsed;

    private WorkshopManager() {}

    static boolean inside(ServerPlayer player) { return active.containsKey(player); }

    static boolean allowed(ServerPlayer player) { return travelling == player; }

    private static void send(ServerPlayer player, int visit, int action) {
        PacketDistributor.sendToPlayer(player, new WorkshopPayload(visit, action));
    }

    public static void request(ServerPlayer player, WorkshopPayload packet) {
        var visit = active.get(player);
        if (packet.action() == WorkshopPayload.LEAVE) {
            if (visit != null && visit.id == packet.visit()) visit.leaving = true;
            if (preparing != null && preparing.player == player && preparing.visit == packet.visit()) cancelLoading();
            waiting.removeIf(r -> r.player == player && r.visit == packet.visit());
        } else if (packet.action() == WorkshopPayload.ENTER) {
            var machine = MachineCourse.find(packet.course());
            boolean valid = packet.course().equals("glow-goo") ? packet.mode() <= WorkshopPayload.ADJUSTED
                    : machine != null && machine.enabled() && (packet.mode() <= WorkshopPayload.PRACTICE
                    || packet.mode() == WorkshopPayload.PLACED && machine.task() != MachineCourse.Task.SOLAR);
            if (!valid || packet.mode() < 0
                    || visit != null || preparing != null && preparing.player == player || waiting.stream().anyMatch(r -> r.player == player)
                    || cooldown.getOrDefault(player, 0) > player.getServer().getTickCount()) {
                send(player, packet.visit(), WorkshopPayload.FAILED);
                return;
            }
            cooldown.put(player, player.getServer().getTickCount() + 60);
            waiting.add(new Request(player, packet.visit(), packet.course(), packet.mode()));
        }
    }

    private static boolean eligible(ServerPlayer p) {
        return !p.isRemoved() && !p.hasDisconnected() && p.isAlive() && !p.isSleeping() && !p.isPassenger() && !p.isVehicle() && !p.isSpectator()
                && !p.isChangingDimension() && p.getCamera() == p && !WorkshopReturn.pending(p)
                && p.containerMenu == p.inventoryMenu && p.inventoryMenu.getCarried().isEmpty()
                && (!p.hasData(JDTEAttachments.PLAYER_CLONE) || !PlayerCloneData.current(p).controllingClone());
    }

    private static void cancelLoading() {
        loading.release();
        retiring.add(loading);
        loading = null;
        preparing = null;
    }

    private static void prepare() {
        if (loading != null) {
            if (loading.ready()) {
                var room = loading;
                var request = preparing;
                loading = null;
                preparing = null;
                try {
                    enter(request, room);
                } finally {
                    room.release();
                }
            } else if (++elapsed >= 400) {
                send(preparing.player, preparing.visit, WorkshopPayload.FAILED);
                cancelLoading();
            }
        } else if (!waiting.isEmpty()) {
            var request = waiting.remove();
            if (!eligible(request.player)) {
                send(request.player, request.visit, WorkshopPayload.FAILED);
                return;
            }
            try {
                loading = WorkshopDimension.open(request.player.getServer(), !request.course.equals("glow-goo"));
                preparing = request;
                elapsed = 0;
            } catch (IOException | RuntimeException ex) {
                LogUtils.getLogger().error("Cannot prepare brush workshop", ex);
                send(request.player, request.visit, WorkshopPayload.FAILED);
            }
        }
    }

    private static void enter(Request request, WorkshopDimension room) {
        var p = request.player;
        if (!eligible(p)) {
            retiring.add(room);
            send(p, request.visit, WorkshopPayload.FAILED);
            return;
        }
        try {
            var machine = MachineCourse.find(request.course);
            if (machine == null) BrushClassroom.build(room.level);
            else machine.build(room.level);
            var visit = new Visit(request, room, new WorkshopReturn(p));
            active.put(p, visit);
            travelling = p;
            var start = BrushClassroom.START;
            p.teleportTo(room.level, start.x, start.y, start.z, 0, 2);
            if (p.serverLevel() == room.level) {
                p.setGameMode(GameType.SURVIVAL);
                if (p.gameMode.getGameModeForPlayer() == GameType.SURVIVAL) {
                    if (machine == null) BrushClassroom.equip(p, visit.mode);
                    else {
                        machine.equip(p);
                        if (visit.mode == WorkshopPayload.PLACED) machine.prepareCheckpoint(p);
                    }
                    send(p, visit.id, WorkshopPayload.READY);
                    return;
                }
            }
        } catch (RuntimeException ex) {
            LogUtils.getLogger().error("Cannot prepare brush workshop", ex);
        } finally {
            travelling = null;
        }
        if (active.containsKey(p)) leave(p);
        else retiring.add(room);
        send(p, request.visit, WorkshopPayload.FAILED);
    }

    static void logout(ServerPlayer player) {
        leave(player);
        // Another mod may veto travel during logout. The saved return record survives until login.
        var visit = active.remove(player);
        if (visit != null) retiring.add(visit.room);
        cooldown.remove(player);
    }

    private static void leave(ServerPlayer player) {
        if (preparing != null && preparing.player == player) cancelLoading();
        waiting.removeIf(r -> r.player == player);
        var visit = active.get(player);
        if (visit == null) return;
        try {
            travelling = player;
            if (!WorkshopReturn.restore(player, visit.home)) {
                visit.leaving = true;
                return;
            }
            active.remove(player);
            retiring.add(visit.room);
            if (!player.hasDisconnected()) send(player, visit.id, WorkshopPayload.CLOSED);
        } finally {
            travelling = null;
        }
    }

    static void tick() {
        if (!retiring.isEmpty()) {
            var room = retiring.remove();
            if (room.drained()) room.close();
            else retiring.add(room);
        }
        if (loading != null || !waiting.isEmpty()) prepare();
        if (active.isEmpty()) return;
        ServerPlayer finished = null;
        for (var entry : active.entrySet()) {
            var player = entry.getKey();
            var visit = entry.getValue();
            if (++visit.ticks > 12000 || visit.leaving || player.hasDisconnected()
                    || player.serverLevel() != visit.room.level || !player.isAlive()) {
                finished = player;
                break;
            }
            if (visit.machine != null && !visit.verified && visit.ticks % 5 == 0) {
                var level = visit.room.level;
                if (!level.isLoaded(MachineCourse.POS) || !level.getBlockState(MachineCourse.POS).is(visit.machine.block())) continue;
                if (!visit.supplied) {
                    visit.machine.supply(level);
                    visit.supplied = true;
                }
                if (visit.machine.task() == MachineCourse.Task.NETWORK && !visit.stocked && visit.machine.filtered(level)) {
                    visit.machine.stock(level);
                    visit.stocked = true;
                }
                if (visit.machine.matches(player)) {
                    visit.verified = true;
                    send(player,visit.id,WorkshopPayload.VERIFIED);
                }
            }
        }
        if (finished != null) leave(finished);
    }

    /** Run the 35-block check only on a real paint operation in the owner's dimension. */
    public static void painted(ServerPlayer player) {
        var visit = active.get(player);
        if (visit == null || visit.verified || !visit.course.equals("glow-goo") || player.serverLevel() != visit.room.level) return;
        int errors = BrushClassroom.mistakes(visit.room.level);
        if (errors != 0) {
            player.displayClientMessage(net.minecraft.network.chat.Component.translatable(
                    errors < 0 ? "jdte.journal.live.damaged" : "jdte.journal.live.errors", errors), false);
        } else {
            visit.verified = true;
            send(player, visit.id, WorkshopPayload.VERIFIED);
        }
    }

    static void stopping() {
        waiting.clear();
        if (loading != null) cancelLoading();
        for (var player : java.util.List.copyOf(active.keySet())) leave(player);
    }

    static void stopped() {
        if (loading != null) loading.afterServerClose();
        loading = null;
        preparing = null;
        for (var visit : active.values()) visit.room.afterServerClose();
        for (var room : retiring) room.afterServerClose();
        retiring.clear();
        active.clear();
        cooldown.clear();
        waiting.clear();
        travelling = null;
    }
}
