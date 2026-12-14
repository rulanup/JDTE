package com.jdte.common.manager;

import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.protocol.game.ClientboundSetCarriedItemPacket;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.Vec3;

/** Keep the actual stacks for normal returns and an atomic recovery copy in the player's own save. */
final class WorkshopReturn {
    private static final String TAG = "jdte:brush_workshop_return_v1";
    private final Inventory inventory;

    WorkshopReturn(ServerPlayer player) {
        inventory = new Inventory(player);
        inventory.replaceWith(player.getInventory());
        var saved = new CompoundTag();
        saved.putString("level", player.level().dimension().location().toString());
        saved.putDouble("x", player.getX());
        saved.putDouble("y", player.getY());
        saved.putDouble("z", player.getZ());
        saved.putFloat("yaw", player.getYRot());
        saved.putFloat("pitch", player.getXRot());
        saved.putBoolean("flying", player.getAbilities().flying);
        saved.putInt("mode", player.gameMode.getGameModeForPlayer().getId());
        saved.putInt("selected", inventory.selected);
        saved.putInt("xpLevel", player.experienceLevel);
        saved.putInt("xpTotal", player.totalExperience);
        saved.putFloat("xpProgress", player.experienceProgress);
        saved.put("items", inventory.save(new ListTag()));
        player.getPersistentData().put(TAG, saved);
    }

    static boolean pending(ServerPlayer player) {
        return player.getPersistentData().contains(TAG, Tag.TAG_COMPOUND);
    }

    static boolean restore(ServerPlayer player, WorkshopReturn original) {
        if (!pending(player)) return false;
        var saved = player.getPersistentData().getCompound(TAG);
        var server = player.getServer();
        var home = server.getLevel(ResourceKey.create(Registries.DIMENSION, ResourceLocation.parse(saved.getString("level"))));
        var pos = new Vec3(saved.getDouble("x"), saved.getDouble("y"), saved.getDouble("z"));
        if (home == null) {
            home = server.overworld();
            pos = Vec3.atBottomCenterOf(home.getSharedSpawnPos());
        }
        player.closeContainer();
        player.inventoryMenu.setCarried(net.minecraft.world.item.ItemStack.EMPTY);
        player.teleportTo(home, pos.x, pos.y, pos.z, saved.getFloat("yaw"), saved.getFloat("pitch"));
        if (player.serverLevel() != home) return false;
        var inv = player.getInventory();
        if (original != null) inv.replaceWith(original.inventory);
        else inv.load(saved.getList("items", Tag.TAG_COMPOUND));
        inv.selected = saved.getInt("selected");
        if (saved.contains("xpLevel")) {
            player.experienceLevel = saved.getInt("xpLevel");
            player.totalExperience = saved.getInt("xpTotal");
            player.experienceProgress = saved.getFloat("xpProgress");
            player.connection.send(new net.minecraft.network.protocol.game.ClientboundSetExperiencePacket(
                    player.experienceProgress, player.totalExperience, player.experienceLevel));
        }
        player.setGameMode(GameType.byId(saved.getInt("mode")));
        player.getAbilities().flying = saved.getBoolean("flying") && player.getAbilities().mayfly;
        player.onUpdateAbilities();
        player.setDeltaMovement(Vec3.ZERO);
        player.fallDistance = 0;
        player.inventoryMenu.broadcastFullState();
        player.connection.send(new ClientboundSetCarriedItemPacket(inv.selected));
        player.getPersistentData().remove(TAG);
        return true;
    }
}
