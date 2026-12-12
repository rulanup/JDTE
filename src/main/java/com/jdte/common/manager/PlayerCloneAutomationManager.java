package com.jdte.common.manager;

import com.jdte.common.containers.PlayerCloneContainer;
import com.jdte.common.entities.PlayerCloneActor;
import com.jdte.common.blockentities.CloneStationBE;
import com.jdte.common.items.MemoryChipItem;
import com.jdte.common.player.CloneLaborHelper;
import com.jdte.setup.JDTEConfig;
import com.jdte.common.entities.PlayerCloneEntity;
import com.jdte.common.network.data.PlayerCloneRecordingPayload;
import com.jdte.common.player.PlayerCloneAccessories;
import com.jdte.common.player.PlayerCloneAccessories.AutomationInventory;
import com.jdte.common.player.PlayerCloneAccessories.Key;
import com.jdte.common.player.PlayerCloneData;
import com.jdte.common.player.PlayerCloneData.Position;
import com.jdte.common.player.PlayerCloneRecording.Frame;
import com.jdte.setup.JDTEAttachments;
import it.unimi.dsi.fastutil.longs.LongArrayList;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.PacketDistributor;

import javax.annotation.Nullable;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

import static com.jdte.common.player.PlayerCloneRecording.*;

public final class PlayerCloneAutomationManager {
    public static final int STOP = 20;
    public static final int RECORD = 21;
    public static final int PLAY = 25;
    public static final int LOOP = 29;
    public static final int DELETE = 33;
    public static final int STANCE = 37;
    public static final int HOTBAR = 43;
    public static final int LOOK = 52;
    public static final int MOUNT = 62;
    public static final int DROP_INVENTORY = 65;
    public static final int CHIP = 68;
    public static final int LABOR = 69;
    public static final int MOTION = 100;
    public static final int MANUAL_STATUS = 1;
    public static final int PLAYING_STATUS = 2;
    public static final int LOOPING_STATUS = 3;
    public static final int[] INTERVALS = {1, 2, 4, 10, 20, 40, 100, 200};
    private static final int[] STANCES = {FORWARD, BACK, LEFT, RIGHT, SNEAK, SPRINT};
    private static final int[] ACTIONS = {USE, ATTACK, JUMP, DROP, DROP_STACK, SWAP};
    private static final Map<UUID, Recorder> RECORDERS = new HashMap<>();
    private static final Map<PlayerCloneData.Key, Playback> BODIES = new HashMap<>();
    private static int nextRecordingId;
    private static int firstWorker;

    private PlayerCloneAutomationManager() {}

    public static int status(ServerPlayer player) {
        return status(player, PlayerCloneData.current(player));
    }

    public static int status(ServerPlayer player, PlayerCloneData data) {
        Playback playback = BODIES.get(data.key(player));
        if (playback == null || !playback.acting) {
            return 0;
        }
        return playback.clip == null ? MANUAL_STATUS : playback.loop ? LOOPING_STATUS : PLAYING_STATUS;
    }

    @Nullable
    public static Inventory runtimeInventory(ServerPlayer player) {
        Playback playback = BODIES.get(PlayerCloneData.current(player).key(player));
        return playback == null ? null : playback.actor.getInventory();
    }

    public static boolean saveRuntimeInventory(ServerPlayer player) {
        Playback playback = BODIES.get(PlayerCloneData.current(player).key(player));
        if (playback == null) {
            return false;
        }
        playback.saveInventory();
        return true;
    }

    public static boolean editIdleAccessory(ServerPlayer player, Key key, ItemStack stack) {
        Playback playback = BODIES.get(PlayerCloneData.current(player).key(player));
        if (playback == null || playback.acting || playback.accessories == null) {
            return false;
        }
        playback.accessories.replace(key, stack);
        return true;
    }

    public static void saveRuntimeAccessories(ServerPlayer player) {
        Playback playback = BODIES.get(PlayerCloneData.current(player).key(player));
        if (playback != null && playback.accessories != null) {
            playback.accessories.save(playback.data);
            playback.saveInventory();
        }
    }

    public static int progress(ServerPlayer player) {
        Playback playback = BODIES.get(PlayerCloneData.current(player).key(player));
        return playback == null ? 0 : playback.cursor;
    }

    public static int total(ServerPlayer player) {
        Playback playback = BODIES.get(PlayerCloneData.current(player).key(player));
        return playback == null || playback.clip == null ? 0 : playback.clip.length;
    }

    public static int heldActions(ServerPlayer player) {
        Playback playback = BODIES.get(PlayerCloneData.current(player).key(player));
        if (playback == null || !playback.acting || playback.clip != null) {
            return 0;
        }
        return playback.actions.held();
    }

    public static boolean isRecordingPlayback(int button) {
        return button == CHIP || button >= PLAY && button < DELETE;
    }

    public static boolean isActionButton(int button) {
        return button >= MOTION && button < MOTION + ACTIONS.length * (2 + INTERVALS.length);
    }

    public static final class ActionSchedule {
        private final int[] intervals = new int[ACTIONS.length];
        private final int[] due = new int[ACTIONS.length];
        private int stance;
        private int pulses;

        public int held() {
            int bits = stance;
            for (int i = 0; i < ACTIONS.length; i++) {
                if (intervals[i] > 0) bits |= ACTIONS[i];
            }
            return bits;
        }

        public void toggle(int button, int time) {
            if (button >= STANCE && button < HOTBAR) {
                int index = button - STANCE;
                stance ^= STANCES[index];
                if ((stance & STANCES[index]) != 0) stance &= ~STANCES[index ^ 1];
            } else if (isActionButton(button)) {
                int modes = 2 + INTERVALS.length;
                int index = (button - MOTION) / modes;
                int mode = (button - MOTION) % modes;
                if (mode == 0) {
                    pulses |= pulse(ACTIONS[index]);
                } else {
                    int interval = mode == 1 ? 1 : INTERVALS[mode - 2];
                    intervals[index] = intervals[index] == interval ? 0 : interval;
                    due[index] = time;
                }
            }
        }

        private static int pulse(int flag) {
            return flag == ATTACK ? ATTACK_ONCE : flag == USE ? USE_ONCE : flag;
        }

        public int next(int time) {
            int input = stance | pulses;
            pulses = 0;
            for (int i = 0; i < intervals.length; i++) {
                int interval = intervals[i];
                if (interval > 0 && time >= due[i]) {
                    due[i] = time + interval;
                    input |= interval == 1 ? ACTIONS[i] : pulse(ACTIONS[i]);
                }
            }
            return input;
        }
    }

    public static int actionButton(int action, int mode) {
        return MOTION + action * (2 + INTERVALS.length) + mode;
    }

    public static boolean command(ServerPlayer player, int button) {
        if (button == STOP) {
            finishRecording(player);
            PlayerCloneData.current(player).work.clear();
            Playback playback = BODIES.get(PlayerCloneData.current(player).key(player));
            if (playback != null) {
                playback.idle();
            }
            return true;
        }
        var data = PlayerCloneData.current(player);
        if (player.isFakePlayer() || player.isSpectator() || !player.isAlive()) {
            return false;
        }
        if (button >= RECORD && button < PLAY) {
            command(player, STOP);
            int id = ++nextRecordingId;
            RECORDERS.put(player.getUUID(), new Recorder(id, button - RECORD));
            player.closeContainer();
            PacketDistributor.sendToPlayer(player, new PlayerCloneRecordingPayload.State(id));
            message(player, "record_started");
            return true;
        }
        if (button >= DELETE && button < STANCE) {
            data.setRecording(button - DELETE, new long[0]);
            return true;
        }
        if (data.controllingClone() && data.deployed() && isRecordingPlayback(button)
                && player.containerMenu instanceof PlayerCloneContainer menu
                && menu.view().state() == PlayerCloneContainer.State.CONTROLLING) {
            var program = program(player.getInventory(), data, button);
            if (program == null) {
                message(player, "missing_chip");
                return false;
            }
            PacketDistributor.sendToPlayer(player, new PlayerCloneRecordingPayload.Playback(menu.containerId,
                    button, program.delay(), program.frames()));
            return true;
        }
        if (!data.deployed() || data.controllingClone() || !PlayerCloneManager.hasModule(player)) {
            message(player, "action_unavailable");
            return false;
        }
        if (button == LABOR || isRecordingPlayback(button)) {
            Playback playback = create(player, data);
            if (playback == null) {
                return false;
            }
            data.work.command = button;
            data.work.yaw = playback.actor.getYRot();
            if (!playback.resume()) {
                playback.idle();
                message(player, button == LABOR ? "missing_module" : "missing_chip");
                return false;
            }
            return true;
        }
        boolean scheduledAction = isActionButton(button);
        if (!scheduledAction && (button < STANCE || button >= DROP_INVENTORY + 3)) {
            return false;
        }
        Playback playback = BODIES.get(PlayerCloneData.current(player).key(player));
        if (playback == null || !playback.acting || playback.clip != null) {
            playback = create(player, data);
        }
        if (playback == null) {
            return false;
        }
        if (scheduledAction || button < HOTBAR) {
            playback.actions.toggle(button, playback.time);
        } else if (button < LOOK) {
            playback.actor.getInventory().selected = button - HOTBAR;
        } else if (button < MOUNT) {
            playback.look(button - LOOK);
        } else if (button < DROP_INVENTORY) {
            if (button == MOUNT + 2) {
                playback.shell.stopRiding();
            } else {
                playback.actor.mount(playback.shell, button == MOUNT + 1);
            }
        } else {
            playback.drop(button - DROP_INVENTORY);
        }
        data.work.command = STANCE;
        data.work.stance = playback.actions.stance;
        System.arraycopy(playback.actions.intervals, 0, data.work.intervals, 0, ACTIONS.length);
        return true;
    }

    @Nullable
    private static MemoryChipItem.Program program(Inventory inventory, PlayerCloneData data, int command) {
        if (command == CHIP) return MemoryChipItem.read(inventory);
        if (command < PLAY || command >= DELETE) return null;
        long[] frames = data.recording(command - (command >= LOOP ? LOOP : PLAY));
        return frames.length == 0 ? null : new MemoryChipItem.Program(frames, 0);
    }

    private static Playback create(ServerPlayer player, PlayerCloneData data) {
        PlayerCloneEntity shell = PlayerCloneManager.parkedShell(player, data);
        if (shell == null || !PlayerCloneActor.areaLoaded((ServerLevel) shell.level(), shell.blockPosition())) {
            message(player, "action_unloaded");
            return null;
        }
        Playback playback = BODIES.get(data.key(player));
        if (playback == null || playback.shell != shell) {
            releaseBody(player, data);
            playback = createBody(player, data, shell);
        }
        if (playback != null) {
            playback.idle();
            playback.acting = true;
        }
        return playback;
    }

    public static void prepareIdle(ServerPlayer player, PlayerCloneEntity shell) {
        if (!player.isAlive() || player.isSpectator() || shell.isRemoved()) {
            return;
        }
        var data = PlayerCloneManager.resolve(player, shell);
        if (data == null || BODIES.containsKey(data.key(player))) return;
        var level = (ServerLevel) shell.level();
        if (data.deployed() && !data.controllingClone()
                && PlayerCloneActor.areaLoaded(level, shell.blockPosition()) && level.isPositionEntityTicking(shell.blockPosition())) {
            createBody(player, data, shell);
        }
    }

    static boolean hurtBody(ServerPlayer player, PlayerCloneData data, PlayerCloneEntity shell, DamageSource source, float damage) {
        var playback = BODIES.get(data.key(player));
        if (playback == null) {
            if (!PlayerCloneActor.areaLoaded((ServerLevel) shell.level(), shell.blockPosition())) {
                return false;
            }
            playback = createBody(player, data, shell);
        }
        if (playback == null || playback.shell != shell) {
            return false;
        }
        boolean hurt = playback.actor.hurt(source, damage);
        data.setCloneHealth(playback.actor.getHealth());
        if (!playback.actor.isAlive() && !playback.ticking) {
            releaseBody(player, data);
            PlayerCloneManager.recallDefeatedClone(player, data);
        }
        return hurt;
    }

    private static Playback createBody(ServerPlayer player, PlayerCloneData data, PlayerCloneEntity shell) {
        Playback playback = new Playback(player, data, shell);
        try {
            playback.loadAccessories();
            if (data.work.command != 0 && !playback.resume()) playback.idle();
        } catch (RuntimeException exception) {
            playback.actor.dispose();
            com.mojang.logging.LogUtils.getLogger().error("Could not load clone accessories for {}", player.getUUID(), exception);
            message(player, "action_failed");
            return null;
        }
        BODIES.put(data.key(player), playback);
        return playback;
    }

    public static void sample(ServerPlayer player, int id, long packed) {
        Recorder recorder = RECORDERS.get(player.getUUID());
        if (recorder == null || recorder.id != id || !player.isAlive() || player.isSpectator()) {
            return;
        }
        int tick = player.server.getTickCount();
        if (tick != recorder.lastTick) {
            recorder.lastTick = tick;
            recorder.samplesThisTick = 0;
        }
        // The ordered client samples represent client ticks. A busy server can receive a burst in one tick.
        if (recorder.samplesThisTick >= 64) {
            return;
        }
        recorder.samplesThisTick++;
        Frame sent = Frame.unpack(packed);
        if (recorder.frames.isEmpty()) {
            recorder.yaw = sent.yaw();
        }
        recorder.frames.add(new Frame(sent.flags(), sent.yaw() - recorder.yaw, sent.pitch(), sent.slot()).pack());
        if (recorder.frames.size() >= MAX_TICKS) {
            finishRecording(player);
        }
    }

    public static void finishRecording(ServerPlayer player) {
        Recorder recorder = RECORDERS.remove(player.getUUID());
        if (recorder != null) {
            if (!recorder.frames.isEmpty()) {
                PlayerCloneData.current(player).setRecording(recorder.slot, recorder.frames.toLongArray());
            }
            PacketDistributor.sendToPlayer(player, new PlayerCloneRecordingPayload.State(0));
            message(player, "record_finished");
        }
    }

    public static void stop(ServerPlayer player) {
        finishRecording(player);
        PlayerCloneData.current(player).work.clear();
        releaseBody(player, PlayerCloneData.current(player));
    }

    public static void stopAll(ServerPlayer player) {
        finishRecording(player);
        if (!player.hasData(JDTEAttachments.PLAYER_CLONE)) return;
        var roster = player.getData(JDTEAttachments.PLAYER_CLONE);
        for (int i = 0; i < roster.size(); i++) releaseBody(player, roster.at(i));
    }

    private static void releaseBody(ServerPlayer player, PlayerCloneData data) {
        Playback playback = BODIES.remove(data.key(player));
        if (playback != null) {
            try {
                playback.finish();
            } catch (RuntimeException exception) {
                com.mojang.logging.LogUtils.getLogger().error("Could not release clone actions for {}", player.getUUID(), exception);
            }
        }
    }

    public static void tickBodies() {
        if (BODIES.isEmpty()) return;
        var workers = java.util.List.copyOf(BODIES.values());
        int budget = Math.min(workers.size(), JDTEConfig.SERVER.actionsPerTick.get());
        for (int i = 0; i < workers.size(); i++) {
            var playback = workers.get((firstWorker + i) % workers.size());
            if (BODIES.get(playback.data.key(playback.owner)) == playback) tick(playback, i < budget);
        }
        firstWorker = (firstWorker + budget) % workers.size();
    }

    private static void tick(Playback playback, boolean admitted) {
        ServerPlayer player = playback.owner;
        if (!player.isAlive() || player.isSpectator() || playback.shell.isRemoved()
                || !playback.data.deployed() || playback.data.controllingClone() || !playback.actor.areaLoaded()) {
            releaseBody(player, playback.data);
            if (playback.acting) {
                message(player, "action_unloaded");
            }
            return;
        }
        if (!playback.actor.serverLevel().isPositionEntityTicking(playback.shell.blockPosition())) {
            releaseBody(player, playback.data);
            return;
        }
        try {
            if (!playback.supplied() || !admitted) return;
            if (!playback.tick()) {
                playback.idle();
            }
            if (playback.actor.isRemoved() || !playback.actor.isAlive()) {
                releaseBody(player, playback.data);
                if (playback.actor.getHealth() <= 0) {
                    PlayerCloneManager.recallDefeatedClone(player, playback.data);
                }
            }
        } catch (RuntimeException exception) {
            com.mojang.logging.LogUtils.getLogger().error("Clone automation failed for {}", player.getUUID(), exception);
            releaseBody(player, playback.data);
            message(player, "action_failed");
        }
    }

    public static void clear() {
        for (ServerPlayer player : BODIES.values().stream().map(playback -> playback.owner).toList()) {
            stopAll(player);
        }
        RECORDERS.clear();
    }

    private static void message(ServerPlayer player, String key) {
        player.sendSystemMessage(Component.translatable("jdte.screen.player_clone." + key));
    }

    private static final class Recorder {
        private final int id;
        private final int slot;
        private final LongArrayList frames = new LongArrayList();
        private int lastTick = -1;
        private int samplesThisTick;
        private float yaw;

        private Recorder(int id, int slot) {
            this.id = id;
            this.slot = slot;
        }
    }

    private static final class Playback {
        private final ServerPlayer owner;
        private final PlayerCloneData data;
        private final PlayerCloneEntity shell;
        private final PlayerCloneActor actor;
        private final ItemStack[] lastSaved;
        private CloneLaborManager labor;
        @Nullable
        private AutomationInventory accessories;
        private ActionSchedule actions = new ActionSchedule();
        private int time;
        private int cursor;
        private boolean acting;
        private boolean ticking;
        private long[] clip;
        private boolean loop;
        private float yawOffset;

        private Playback(ServerPlayer player, PlayerCloneData data, PlayerCloneEntity shell) {
            owner = player;
            this.data = data;
            this.shell = shell;
            var body = data.parkedBody();
            actor = new PlayerCloneActor(player, (ServerLevel) shell.level(), data.id());
            actor.initializeHealth(data.cloneHealth());
            actor.moveTo(shell.getX(), shell.getY(), shell.getZ(), shell.getYRot(), shell.getXRot());
            actor.setOnGround(!actor.level().noCollision(actor, actor.getBoundingBox().move(0, -0.04, 0)));
            Inventory inventory = actor.getInventory();
            body.loadInto(inventory);
            lastSaved = new ItemStack[inventory.getContainerSize()];
            for (int i = 0; i < lastSaved.length; i++) {
                lastSaved[i] = inventory.getItem(i).copy();
            }
        }

        private void loadAccessories() {
            accessories = PlayerCloneAccessories.loadAutomation(actor, data.parkedBody().accessories());
        }

        private int loopDelay;

        private boolean resume() {
            int command = data.work.command;
            acting = true;
            if (command == LABOR) return !CloneLaborHelper.modules(actor, data.coreTier()).empty();
            if (command == STANCE) {
                actions.stance = data.work.stance;
                System.arraycopy(data.work.intervals, 0, actions.intervals, 0, ACTIONS.length);
                return true;
            }
            var program = program(actor.getInventory(), data, command);
            if (program == null) return false;
            clip = program.frames();
            loopDelay = program.delay();
            loop = command == CHIP || command >= LOOP;
            yawOffset = data.work.yaw;
            cursor = data.work.cursor;
            return cursor < clip.length;
        }

        private void idle() {
            data.work.clear();
            labor = null;
            loopDelay = 0;
            if (acting) {
                actor.finish();
                acting = false;
                actions = new ActionSchedule();
                cursor = 0;
                clip = null;
                loop = false;
                shell.updateAutomationPose(false, false, false, 0);
            }
        }

        private void look(int index) {
            switch (index) {
                case 0 -> actor.setYRot(180);
                case 1 -> actor.setYRot(0);
                case 2 -> actor.setYRot(-90);
                case 3 -> actor.setYRot(90);
                case 4 -> actor.setXRot(-90);
                case 5 -> actor.setXRot(90);
                case 6 -> actor.setYRot(actor.getYRot() - 90);
                case 7 -> actor.setYRot(actor.getYRot() + 90);
                case 8 -> actor.setYRot(actor.getYRot() + 180);
                case 9 -> {
                    actor.setYRot(owner.getYRot());
                    actor.setXRot(owner.getXRot());
                }
            }
            if (index < 4) {
                actor.setXRot(0);
            }
        }

        private void drop(int selection) {
            Inventory inventory = actor.getInventory();
            for (int slot = 0; slot < inventory.getContainerSize(); slot++) {
                if ((selection == 0 || slot == (selection == 1 ? inventory.selected : Inventory.SLOT_OFFHAND))
                        && !inventory.getItem(slot).isEmpty()) {
                    ItemStack stack = inventory.getItem(slot);
                    if (actor.drop(stack, false, true) != null) {
                        inventory.setItem(slot, ItemStack.EMPTY);
                    }
                }
            }
        }

        private int supplyCheck;
        private boolean powered;

        private boolean supplied() {
            var location = data.station();
            if (location == null && data.coreTier() == 0) return true;
            var level = location == null ? null : owner.server.getLevel(location.dimension());
            if (level != null && !level.hasChunkAt(location.pos())) return false;
            var station = level != null && level.getBlockEntity(location.pos()) instanceof CloneStationBE support
                    && support.linkedTo(owner.getUUID()) ? support : null;
            if (station != null && level.hasNeighborSignal(location.pos())) return false;
            if (supplyCheck-- <= 0) {
                supplyCheck = 19;
                powered = station != null && station.supply(actor.getInventory());
                saveInventory();
                data.setOutage(powered ? 0 : data.outage() + 1);
                if (!powered && data.outage() >= JDTEConfig.SERVER.recallSeconds.get()) {
                    releaseBody(owner, data);
                    PlayerCloneManager.recallUnpowered(owner, data);
                }
            }
            return powered && station != null;
        }

        private boolean tick() {
            if (data.work.delay > 0) {
                data.work.delay--;
                return true;
            }
            int input;
            if (clip == null) {
                input = actions.next(time);
            } else {
                var frame = Frame.unpack(clip[cursor++]);
                actor.setYRot(Mth.wrapDegrees(yawOffset + frame.yaw()));
                actor.setXRot(frame.pitch());
                actor.getInventory().selected = frame.slot();
                input = frame.flags();
            }
            Vec3 before = actor.position();
            ticking = true;
            try {
                var modules = CloneLaborHelper.modules(actor, data.coreTier());
                boolean autonomous = acting && data.work.command == LABOR && !shell.isPassenger();
                if (autonomous && modules.empty()) return false;
                actor.setPickupModule(modules.recovery().isEmpty() ? modules.harvest() : modules.recovery());
                if (autonomous) {
                    if (labor == null) labor = new CloneLaborManager(actor);
                    input = labor.tick(modules);
                }
                actor.act(input, shell, autonomous);
                if (acting && time % 20 == 0 && actor.isAlive()) {
                    CloneLaborHelper.work(actor, modules, time / 20, autonomous);
                }
            } finally {
                ticking = false;
            }
            sync(before);
            time++;
            if (!actor.isAlive() || actor.isRemoved()) {
                return false;
            }
            if (!acting) {
                return true;
            }
            if (clip != null && cursor == clip.length) {
                if (!loop) {
                    return false;
                }
                actor.finish();
                cursor = 0;
                data.work.delay = loopDelay;
            }
            data.work.cursor = cursor;
            return data.work.command == LABOR || clip != null || actions.held() != 0
                    || actor.getDeltaMovement().lengthSqr() > 0.03;
        }

        private void sync(Vec3 before) {
            data.setCloneHealth(actor.getHealth());
            try {
                if (accessories != null) {
                    accessories.save(data);
                }
            } finally {
                saveInventory();
            }
            Inventory inventory = actor.getInventory();
            if (!shell.isRemoved()) {
                if (!shell.isPassenger()) {
                    shell.moveTo(actor.getX(), actor.getY(), actor.getZ(), actor.getYRot(), actor.getXRot());
                } else {
                    shell.setYRot(actor.getYRot());
                    shell.setXRot(actor.getXRot());
                }
            }
            shell.updateAutomationPose(actor.isShiftKeyDown(), actor.isSprinting(), actor.swinging,
                    (float) actor.position().subtract(before).horizontalDistance());
            shell.updateEquipment(slot -> PlayerCloneEntity.equipmentFrom(inventory, slot));
            data.moveParked(Position.of(actor), inventory.selected);
        }

        private void saveInventory() {
            Inventory inventory = actor.getInventory();
            boolean changed = false;
            for (int i = 0; i < lastSaved.length; i++) {
                ItemStack current = inventory.getItem(i);
                if (!ItemStack.matches(lastSaved[i], current)) {
                    lastSaved[i] = current.copy();
                    changed = true;
                }
            }
            if (changed) {
                data.saveParkedInventory(inventory);
            }
        }

        private void finish() {
            try {
                try {
                    actor.finish();
                } finally {
                    if (shell.isPassenger()) {
                        actor.setPos(shell.position());
                    }
                    sync(actor.position());
                }
            } finally {
                try {
                    if (accessories != null) {
                        accessories.release();
                    }
                } finally {
                    actor.dispose();
                    shell.updateAutomationPose(false, false, false, 0);
                }
            }
        }
    }
}
