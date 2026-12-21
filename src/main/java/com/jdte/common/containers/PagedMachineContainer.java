package com.jdte.common.containers;

import com.direwolf20.justdirethings.common.blockentities.basebe.BaseMachineBE;
import com.direwolf20.justdirethings.common.containers.basecontainers.BaseMachineContainer;
import com.jdte.common.blockentities.GelGeneratorBE;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.DataSlot;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.items.SlotItemHandler;

public abstract class PagedMachineContainer extends BaseMachineContainer {
    public static final int NEXT_PAGE = 100;
    private int lastPage;
    private final DataSlot page = DataSlot.standalone();

    protected PagedMachineContainer(MenuType<?> type, int id, Inventory inventory, BlockPos pos) {
        super(type, id, inventory, pos);
        addDataSlot(page);
    }

    public static void writeOpeningData(FriendlyByteBuf buf, Player player, BlockPos pos) {
        buf.writeBlockPos(pos);
        var machine = (BaseMachineBE) player.level().getBlockEntity(pos);
        buf.writeVarInt(machine.getMachineHandler().getSlots());
        if (machine instanceof GelGeneratorBE gel) buf.writeVarInt(gel.inputSlots());
    }

    protected static BlockPos readOpeningData(FriendlyByteBuf buf, Inventory inventory) {
        BlockPos pos = buf.readBlockPos();
        if (!buf.isReadable()) return pos;
        int slots = buf.readVarInt();
        if (inventory.player.level().getBlockEntity(pos) instanceof BaseMachineBE machine) {
            if (machine instanceof GelGeneratorBE gel) {
                gel.setClientLayout(buf.readVarInt(), slots);
            } else if (machine.getMachineHandler().getSlots() != slots) {
                machine.getMachineHandler().setSize(slots);
                machine.MACHINE_SLOTS = slots;
            }
        }
        return pos;
    }

    protected void addPagedSlot(int index, int x, int y, int slotPage) {
        lastPage = Math.max(lastPage, slotPage);
        addSlot(new SlotItemHandler(machineHandler, index, x, y) {
            @Override public boolean isActive() { return slotPage == currentPage(); }
            @Override public boolean mayPlace(ItemStack stack) { return isActive() && super.mayPlace(stack); }
            @Override public boolean mayPickup(Player player) { return isActive() && super.mayPickup(player); }
        });
    }

    public int currentPage() { return page == null ? 0 : page.get(); }
    public int pageCount() { return lastPage + 1; }

    @Override
    public boolean clickMenuButton(Player player, int button) {
        if (button != NEXT_PAGE) return super.clickMenuButton(player, button);
        if (!stillValid(player) || lastPage == 0) return false;
        page.set((currentPage() + 1) % pageCount());
        broadcastChanges();
        return true;
    }
}
