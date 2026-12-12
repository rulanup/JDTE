package com.jdte.common.manager;

import com.jdte.JDTE;
import com.jdte.common.entities.PlayerCloneEntity;
import com.jdte.common.items.EntitySample;
import com.jdte.common.network.data.CloneAppearancePayload;
import com.jdte.common.network.data.PlayerCloneRecordingPayload;
import com.jdte.setup.JDTEDataComponents;
import net.neoforged.neoforge.network.PacketDistributor;
import java.util.Optional;
import com.jdte.common.player.PlayerCloneData;
import com.jdte.common.player.PlayerCloneAccessories;
import com.jdte.common.player.PlayerCloneData.Body;
import com.jdte.common.player.PlayerCloneData.Position;
import com.jdte.setup.JDTEAttachments;
import com.jdte.setup.JDTEEntities;
import com.jdte.setup.JDTEConfig;
import com.jdte.setup.JDTEItems;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundSetCarriedItemPacket;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.TickTask;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.server.ServerStoppingEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

public final class PlayerCloneManager {
    private static final ResourceKey<DamageType> CLONE_LINK_DAMAGE = ResourceKey.create(Registries.DAMAGE_TYPE,
            ResourceLocation.fromNamespaceAndPath(JDTE.MODID, "clone_link"));
    private static final Map<PlayerCloneData.Key, PlayerCloneEntity> SHELLS = new HashMap<>();
    private static final Set<UUID> EXCHANGING = new HashSet<>();

    private PlayerCloneManager() {
    }

    public static float cloneMaxHealth(ServerPlayer owner) {
        return owner.getMaxHealth() * 0.5F;
    }

    public static boolean canAttackClone(ServerPlayer owner, Player attacker) {
        return attacker == owner || owner.canHarmPlayer(attacker) && attacker.canHarmPlayer(owner);
    }

    public static boolean blocksCloneDamage(ServerPlayer owner, DamageSource source) {
        return !owner.isAlive() || owner.isSpectator() || source.is(CLONE_LINK_DAMAGE)
                || source.getEntity() instanceof Player attacker && !canAttackClone(owner, attacker)
                || source.getDirectEntity() instanceof AbstractArrow arrow
                && arrow.getOwner() instanceof Player shooter && !canAttackClone(owner, shooter);
    }

    public static void shareCloneDamage(ServerPlayer owner, DamageSource source, float damage) {
        if (Float.isFinite(damage) && damage > 0 && !blocksCloneDamage(owner, source)) {
            owner.hurt(owner.damageSources().source(CLONE_LINK_DAMAGE), damage * 0.5F);
        }
    }

    public static boolean hurtClone(ServerPlayer owner, PlayerCloneEntity shell, DamageSource source, float amount) {
        var data = resolve(owner, shell);
        return data != null && data.deployed() && !data.controllingClone()
                && Float.isFinite(amount) && amount > 0 && !blocksCloneDamage(owner, source)
                && PlayerCloneAutomationManager.hurtBody(owner, data, shell, source, amount);
    }

    static void recallUnpowered(ServerPlayer owner, PlayerCloneData data) {
        if (data.store()) {
            discardShell(data.key(owner));
            message(owner, "recalled", false);
        }
    }

    static void recallDefeatedClone(ServerPlayer owner, PlayerCloneData data) {
        if (data.cloneHealth() <= 0 && data.store()) {
            discardShell(data.key(owner));
            owner.sendSystemMessage(Component.translatable("jdte.command.player_clone.defeated"));
        }
    }

    public static PlayerCloneData resolve(ServerPlayer player, PlayerCloneEntity shell) {
        var roster = player.getData(JDTEAttachments.PLAYER_CLONE);
        for (int i = 0; i < roster.size(); i++) {
            var data = roster.at(i);
            if (data.id().equals(shell.cloneId()) && SHELLS.get(data.key(player)) == shell) return data;
        }
        return null;
    }

    public static boolean select(ServerPlayer player, int index) {
        var roster = player.getData(JDTEAttachments.PLAYER_CLONE);
        if (!canOpenControls(player) || index < 0 || index >= roster.size()) return false;
        PlayerCloneAutomationManager.finishRecording(player);
        if (player.containerMenu != player.inventoryMenu) player.closeContainer();
        int previous = roster.index();
        boolean switchBody = roster.selected().controllingClone();
        if (switchBody && leave(player) != 1) return false;
        if (!roster.select(index)) return false;
        if (switchBody && roster.selected().deployed() && enter(player) != 1) {
            roster.select(previous);
            enter(player);
            return false;
        }
        return true;
    }

    public static boolean changeAppearance(ServerPlayer owner, boolean clear) {
        if (owner.isFakePlayer() || owner.isSpectator() || !hasModule(owner)) return false;
        EntitySample sample = null;
        if (!clear) {
            var inventory = owner.getInventory();
            for (int i = -1; i < inventory.getContainerSize() && sample == null; i++) {
                var stack = i == -1 ? owner.getMainHandItem() : inventory.getItem(i);
                if (stack.is(JDTEItems.PLAYER_CLONE_MODULE.get())) sample = stack.get(JDTEDataComponents.ENTITY_SAMPLE.get());
            }
            if (sample == null) {
                owner.displayClientMessage(Component.translatable("jdte.clone.sample_rock"), true);
                return false;
            }
        }
        var data = PlayerCloneData.current(owner);
        data.setAppearance(sample);
        var shell = SHELLS.get(data.key(owner));
        if (data.controllingClone()) syncAppearance(owner);
        else if (shell != null) shell.setAppearance(sample);
        owner.displayClientMessage(sample == null ? Component.translatable("jdte.screen.player_clone.clear_form")
                : Component.translatable("jdte.clone.form", sample.description()), true);
        return true;
    }

    private static CloneAppearancePayload appearance(ServerPlayer player) {
        var data = PlayerCloneData.current(player);
        return new CloneAppearancePayload(player.getUUID(), Optional.ofNullable(data.controllingClone() ? data.appearance() : null));
    }

    private static void syncAppearance(ServerPlayer player) {
        PacketDistributor.sendToPlayersTrackingEntityAndSelf(player, appearance(player));
    }

    public static void onTracking(PlayerEvent.StartTracking event) {
        if (event.getTarget() instanceof ServerPlayer target && event.getEntity() instanceof ServerPlayer viewer
                && target.hasData(JDTEAttachments.PLAYER_CLONE)) {
            PacketDistributor.sendToPlayer(viewer, appearance(target));
        }
    }

    public static void onDimensionChange(PlayerEvent.PlayerChangedDimensionEvent event) {
        if (event.getEntity() instanceof ServerPlayer player && player.hasData(JDTEAttachments.PLAYER_CLONE)) syncAppearance(player);
    }

    public static int place(ServerPlayer player) {
        return place(player, Position.of(player));
    }

    public static int place(ServerPlayer player, Position position) {
        if (!hasModule(player)) {
            return message(player, "module_required", false);
        }
        PlayerCloneData data = PlayerCloneData.current(player);
        if (data.deployed()) {
            return message(player, "already_placed", false);
        }
        if (!player.isAlive() || player.isSpectator() || player.isSleeping() || player.isPassenger()) {
            return message(player, "unavailable", false);
        }
        var roster = player.getData(JDTEAttachments.PLAYER_CLONE);
        int deployed = 0;
        for (int i = 0; i < roster.size(); i++) if (roster.at(i).deployed()) deployed++;
        if (deployed >= JDTEConfig.SERVER.maxDeployed.get()) return message(player, "limit", false);
        ServerLevel level = player.serverLevel();
        BlockPos pos = position.blockPos();
        if (!level.dimension().equals(position.dimension()) || !level.isInWorldBounds(pos)
                || pos.getY() >= level.getMaxBuildHeight() - 1 || !level.mayInteract(player, pos)
                || !level.mayInteract(player, pos.above())
                || !hasRoom(player, level, position)) {
            return message(player, "destination_blocked", false);
        }
        if (data.parkedBody() == null || data.cloneHealth() <= 0) {
            data.setCloneHealth(cloneMaxHealth(player));
        }
        data.place(position);
        data.setOutage(0);
        refreshShell(player, data);
        return message(player, "placed", true);
    }

    public static boolean hasModule(Player player) {
        Inventory inventory = player.getInventory();
        return inventory.items.stream().anyMatch(stack -> stack.is(JDTEItems.PLAYER_CLONE_MODULE.get()))
                || inventory.offhand.getFirst().is(JDTEItems.PLAYER_CLONE_MODULE.get());
    }

    public static boolean canOpenControls(ServerPlayer player) {
        if (!player.isAlive() || player.isFakePlayer()) {
            return false;
        }
        return (player.hasData(JDTEAttachments.PLAYER_CLONE)
                && (PlayerCloneData.current(player).controllingClone()
                || !player.isSpectator() && (PlayerCloneData.current(player).parkedBody() != null || player.getData(JDTEAttachments.PLAYER_CLONE).size() > 1)))
                || (!player.isSpectator() && hasModule(player));
    }

    public static int store(ServerPlayer player) {
        PlayerCloneData data = PlayerCloneData.current(player);
        if (data.controllingClone()) {
            return message(player, "return_first", false);
        }
        if (player.isSpectator() || !hasModule(player)) {
            return message(player, "module_required", false);
        }
        if (!data.store()) {
            return message(player, "missing", false);
        }
        PlayerCloneAutomationManager.stop(player);
        discardShell(data.key(player));
        return message(player, "stored", true);
    }

    public static int enter(ServerPlayer player) {
        PlayerCloneData data = PlayerCloneData.current(player);
        if (data.controllingClone()) {
            return message(player, "already_controlling", false);
        }
        if (!data.deployed()) {
            return message(player, "missing", false);
        }
        if (!hasModule(player)) {
            return message(player, "module_required", false);
        }
        PlayerCloneAutomationManager.stop(player);
        return exchange(player, data);
    }

    public static int leave(ServerPlayer player) {
        PlayerCloneData data = PlayerCloneData.current(player);
        if (!data.controllingClone()) {
            return message(player, "not_controlling", false);
        }
        return exchange(player, data);
    }

    private static int exchange(ServerPlayer player, PlayerCloneData data) {
        Body incoming = data.parkedBody();
        if (incoming == null) {
            return message(player, "missing", false);
        }
        if (!player.isAlive() || player.isSleeping() || (!data.controllingClone() && player.isSpectator())
                || !EXCHANGING.add(player.getUUID())) {
            return message(player, "unavailable", false);
        }

        try {
            Position target = incoming.position();
            ServerLevel level = player.server.getLevel(target.dimension());
            if (level == null || !level.getWorldBorder().isWithinBounds(target.blockPos())) {
                return message(player, "destination_unavailable", false);
            }

            level.getChunkAt(target.blockPos());
            Vec3 destination = new Vec3(target.x(), target.y(), target.z());
            if (!hasRoom(player, level, target)) {
                return message(player, "destination_blocked", false);
            }

            if (data.controllingClone()) {
                PlayerCloneAutomationManager.finishRecording(player);
                PacketDistributor.sendToPlayer(player, new PlayerCloneRecordingPayload.State(0));
            }
            // The menu returns its carried stack to the outgoing inventory before it is parked.
            player.stopUsingItem();
            if (player.containerMenu != player.inventoryMenu || !player.inventoryMenu.getCarried().isEmpty()) {
                player.closeContainer();
            }
            Body outgoing = Body.capture(player, Position.of(player));
            data.exchange(outgoing);
            boolean arrived;
            try {
                incoming.loadInto(player.getInventory());
                if (player.getCamera() != player) {
                    player.setCamera(player);
                }
                player.teleportTo(level, target.x(), target.y(), target.z(), Set.of(), target.yaw(), target.pitch());
            } finally {
                // Another mod can cancel a dimension transition. Leave the inventories with their original bodies.
                arrived = player.level() == level && player.position().distanceToSqr(destination) < 1.0E-6;
                if (!arrived) {
                    data.exchange(incoming);
                    outgoing.loadInto(player.getInventory());
                }
                player.connection.send(new ClientboundSetCarriedItemPacket(player.getInventory().selected));
                if (!arrived) {
                    player.inventoryMenu.broadcastFullState();
                }
            }

            if (!arrived) {
                return message(player, "destination_unavailable", false);
            }
            PlayerCloneAccessories.exchange(player, data, incoming, outgoing);
            // The real ServerPlayer keeps its health pool during possession. The unattended clone
            // resumes with its own saved health when the player returns to the original body.
            player.inventoryMenu.broadcastFullState();
            player.setDeltaMovement(Vec3.ZERO);
            player.resetFallDistance();
            discardShell(data.key(player));
            refreshShell(player, data);
            syncAppearance(player);
            return message(player, data.controllingClone() ? "entered" : "returned", true);
        } finally {
            EXCHANGING.remove(player.getUUID());
        }
    }

    private static boolean hasRoom(ServerPlayer player, ServerLevel level, Position position) {
        Vec3 feet = new Vec3(position.x(), position.y(), position.z());
        AABB standingBounds = EntityType.PLAYER.getDimensions().makeBoundingBox(feet);
        return level.getWorldBorder().isWithinBounds(standingBounds) && level.noCollision(player, standingBounds);
    }

    private static int message(ServerPlayer player, String key, boolean success) {
        player.sendSystemMessage(Component.translatable("jdte.command.player_clone." + key));
        return success ? 1 : 0;
    }

    public static void onClone(PlayerEvent.Clone event) {
        if (event.getOriginal().hasData(JDTEAttachments.PLAYER_CLONE)) {
            if (event.getOriginal() instanceof ServerPlayer player) {
                PlayerCloneAutomationManager.stopAll(player);
            }
            PlayerCloneData original = event.getOriginal().getData(JDTEAttachments.PLAYER_CLONE);
            event.getEntity().getData(JDTEAttachments.PLAYER_CLONE).copyFrom(original);
            discardAll(event.getOriginal().getUUID());
        }
    }

    public static void onRespawn(PlayerEvent.PlayerRespawnEvent event) {
        if (!event.isEndConquered() && event.getEntity() instanceof ServerPlayer player
                && player.hasData(JDTEAttachments.PLAYER_CLONE)
                && PlayerCloneData.current(player).controllingClone()) {
            // The respawn packet handler still owns the old player until PlayerList.respawn returns.
            player.server.tell(new TickTask(player.server.getTickCount(), () -> {
                if (player.server.getPlayerList().getPlayer(player.getUUID()) == player) {
                    returnToBody(player);
                }
            }));
        }
    }

    public static void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            returnToBody(player);
            if (player.hasData(JDTEAttachments.PLAYER_CLONE)) syncAppearance(player);
        }
    }

    private static void returnToBody(ServerPlayer player) {
        if (player.isAlive() && player.hasData(JDTEAttachments.PLAYER_CLONE)) {
            PlayerCloneData data = PlayerCloneData.current(player);
            PlayerCloneAccessories.restoreDormant(player, data);
            if (data.controllingClone()) {
                exchange(player, data);
            }
        }
    }

    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            PlayerCloneAutomationManager.stopAll(player);
        }
        discardAll(event.getEntity().getUUID());
    }

    public static void onServerTick(ServerTickEvent.Post event) {
        PlayerCloneAutomationManager.tickBodies();
        if (event.getServer().getTickCount() % 20 != 0) {
            return;
        }
        for (ServerPlayer player : event.getServer().getPlayerList().getPlayers()) {
            if (player.hasData(JDTEAttachments.PLAYER_CLONE)) {
                var roster = player.getData(JDTEAttachments.PLAYER_CLONE);
                for (int i = 0; i < roster.size(); i++) refreshShell(player, roster.at(i));
            }
        }
    }

    public static void onServerStopping(ServerStoppingEvent event) {
        PlayerCloneAutomationManager.clear();
    }

    public static void onServerStopped(ServerStoppedEvent event) {
        SHELLS.clear();
        EXCHANGING.clear();
    }

    private static void refreshShell(ServerPlayer player, PlayerCloneData data) {
        Body body = data.parkedBody();
        if (!data.deployed() || body == null) {
            return;
        }
        PlayerCloneEntity previous = SHELLS.get(data.key(player));
        if (previous != null && !previous.isRemoved()) {
            if (previous.isPassenger() && PlayerCloneAutomationManager.status(player, data) == 0) {
                data.moveParked(new Position(previous.level().dimension(), previous.getX(), previous.getY(),
                        previous.getZ(), previous.getYRot(), previous.getXRot()), body.selectedSlot());
            }
            return;
        }
        Position pos = body.position();
        ServerLevel level = player.server.getLevel(pos.dimension());
        if (level == null || !level.hasChunkAt(pos.blockPos())) {
            return;
        }

        Inventory equipment = new Inventory(player);
        body.loadInto(equipment);
        PlayerCloneEntity shell = new PlayerCloneEntity(JDTEEntities.PLAYER_CLONE.get(), level);
        shell.bind(data.id());
        if (!data.controllingClone()) shell.setAppearance(data.appearance());
        shell.initialize(player, slot -> PlayerCloneEntity.equipmentFrom(equipment, slot));
        shell.moveTo(pos.x(), pos.y(), pos.z(), pos.yaw(), pos.pitch());
        if (level.addFreshEntity(shell)) {
            SHELLS.put(data.key(player), shell);
        }
    }

    private static void discardAll(UUID owner) {
        SHELLS.entrySet().removeIf(entry -> {
            if (!entry.getKey().owner().equals(owner)) return false;
            entry.getValue().discard();
            return true;
        });
    }

    private static void discardShell(PlayerCloneData.Key owner) {
        PlayerCloneEntity shell = SHELLS.remove(owner);
        if (shell != null) {
            shell.discard();
        }
    }

    public static PlayerCloneEntity parkedShell(ServerPlayer player, PlayerCloneData data) {
        refreshShell(player, data);
        return SHELLS.get(data.key(player));
    }

    public static void updateParkedEquipment(ServerPlayer player, Inventory inventory) {
        PlayerCloneEntity shell = SHELLS.get(PlayerCloneData.current(player).key(player));
        if (shell != null && !shell.isRemoved()) {
            shell.updateEquipment(slot -> PlayerCloneEntity.equipmentFrom(inventory, slot));
        }
    }
}
