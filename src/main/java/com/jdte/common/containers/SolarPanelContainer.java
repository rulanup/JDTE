package com.jdte.common.containers;

import com.jdte.common.blockentities.SolarPanelBE;
import com.jdte.common.blocks.SolarPanelBlock;
import com.jdte.setup.JDTEMenus;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

public class SolarPanelContainer extends AbstractContainerMenu {
    private static final int DATA_COUNT = 14;
    private final BlockPos pos;
    private final Level level;
    private final SimpleContainerData data = new SimpleContainerData(DATA_COUNT);

    public SolarPanelContainer(int id, Inventory inventory, FriendlyByteBuf buf) {
        this(id, inventory, buf.readBlockPos());
    }

    public SolarPanelContainer(int id, Inventory inventory, BlockPos pos) {
        super(JDTEMenus.SOLAR_PANEL.get(), id);
        this.pos = pos.immutable();
        this.level = inventory.player.level();
        addPlayerSlots(inventory);
        updateData();
        addDataSlots(data);
    }

    private void addPlayerSlots(Inventory inventory) {
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                addSlot(new Slot(inventory, col + row * 9 + 9, 8 + col * 18, 92 + row * 18));
            }
        }
        for (int col = 0; col < 9; col++) {
            addSlot(new Slot(inventory, col, 8 + col * 18, 150));
        }
    }

    private void setInt(int slot, int value) {
        data.set(slot, value & 0xFFFF);
        data.set(slot + 1, value >>> 16);
    }

    private int getInt(int slot) {
        return (data.get(slot) & 0xFFFF) | ((data.get(slot + 1) & 0xFFFF) << 16);
    }

    private void updateData() {
        if (!level.isClientSide && level.getBlockEntity(pos) instanceof SolarPanelBE panel) {
            setInt(0, panel.storedEnergy());
            setInt(2, panel.capacity());
            setInt(4, panel.currentGeneration());
            setInt(6, panel.baseGeneration());
            data.set(8, panel.canGenerate() ? 1 : 0);
            data.set(9, panel.lastIsDay() ? 1 : 0);
            data.set(10, panel.lastSeesSky() ? 1 : 0);
            data.set(11, panel.lastNeighbors());
            data.set(12, panel.lastHeightPercent());
            data.set(13, panel.tier().creative() ? 1 : 0);
        }
    }

    @Override
    public void broadcastChanges() {
        updateData();
        super.broadcastChanges();
    }

    public int storedEnergy() { return getInt(0); }
    public int capacity() { return Math.max(1, getInt(2)); }
    public int currentGeneration() { return getInt(4); }
    public int baseGeneration() { return getInt(6); }
    public boolean canGenerate() { return data.get(8) != 0; }
    public boolean isDay() { return data.get(9) != 0; }
    public boolean seesSky() { return data.get(10) != 0; }
    public int neighbors() { return data.get(11); }
    public int heightPercent() { return data.get(12); }
    public boolean isCreative() { return data.get(13) != 0; }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        return ItemStack.EMPTY;
    }

    @Override
    public boolean stillValid(Player player) {
        return level.getBlockState(pos).getBlock() instanceof SolarPanelBlock
                && player.canInteractWithBlock(pos, 4.0);
    }
}
