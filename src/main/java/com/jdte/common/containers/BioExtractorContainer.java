package com.jdte.common.containers;

import com.direwolf20.justdirethings.common.containers.basecontainers.BaseMachineContainer;
import com.jdte.common.blockentities.BioExtractorBE;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;

import javax.annotation.Nullable;

public abstract class BioExtractorContainer extends BaseMachineContainer {
    private final Block machineBlock;
    private final Player viewer;
    private long nextPreview;
    public java.util.Map<Integer, Integer> preview = java.util.Map.of();

    @Override
    public void broadcastChanges() {
        super.broadcastChanges();
        if (!(viewer instanceof net.minecraft.server.level.ServerPlayer player)
                || !(baseMachineBE instanceof com.jdte.common.blockentities.BioExtractorBE extractor)
                || player.level().getGameTime() < nextPreview || !stillValid(player)) return;
        nextPreview = player.level().getGameTime() + 10;
        var current = extractor.previewCounts();
        if (current.equals(preview)) return;
        preview = current;
        net.neoforged.neoforge.network.PacketDistributor.sendToPlayer(player,
                new com.jdte.common.network.data.BioPreviewPayload(containerId, current));
    }

    protected BioExtractorContainer(@Nullable MenuType<?> menuType, int windowId, Inventory playerInventory,
                                    BlockPos blockPos, Block machineBlock) {
        super(menuType, windowId, playerInventory, blockPos);
        this.machineBlock = machineBlock;
        viewer = playerInventory.player;
        addPlayerSlots(playerInventory);
    }

    @Override
    public boolean stillValid(Player player) {
        return stillValid(ContainerLevelAccess.create(player.level(), pos), player, machineBlock);
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        if (index < 0 || index >= slots.size()) {
            return ItemStack.EMPTY;
        }

        Slot slot = slots.get(index);
        if (!slot.hasItem()) {
            return ItemStack.EMPTY;
        }

        ItemStack currentStack = slot.getItem();
        ItemStack originalStack = currentStack.copy();
        int playerStart = Math.max(0, slots.size() - 36);
        int playerEnd = slots.size();

        if (index < playerStart) {
            if (!moveItemStackTo(currentStack, playerStart, playerEnd, true)) {
                return ItemStack.EMPTY;
            }
        } else {
            return super.quickMoveStack(player, index);
        }

        if (currentStack.isEmpty()) {
            slot.set(ItemStack.EMPTY);
        } else {
            slot.setChanged();
        }

        if (currentStack.getCount() == originalStack.getCount()) {
            return ItemStack.EMPTY;
        }

        slot.onTake(player, currentStack);
        return originalStack;
    }
}
