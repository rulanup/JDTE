package com.jdte.common.blockentities;

import com.direwolf20.justdirethings.common.blockentities.basebe.AreaAffectingBE;
import com.direwolf20.justdirethings.common.blockentities.basebe.BaseMachineBE;
import com.direwolf20.justdirethings.common.blockentities.basebe.FilterableBE;
import com.direwolf20.justdirethings.common.blockentities.basebe.RedstoneControlledBE;
import com.direwolf20.justdirethings.common.containers.handlers.FilterBasicHandler;
import com.direwolf20.justdirethings.setup.Registration;
import com.direwolf20.justdirethings.util.interfacehelpers.AreaAffectingData;
import com.direwolf20.justdirethings.util.interfacehelpers.FilterData;
import com.direwolf20.justdirethings.util.interfacehelpers.RedstoneControlData;
import com.jdte.common.upgrades.UpgradeHelper;
import com.jdte.common.upgrades.UpgradeType;
import com.jdte.common.autoioconfig.OverclockDirectTransferHelper;
import com.jdte.setup.JDTEConfig;
import com.jdte.common.machines.MachineInventoryLayout;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.items.ItemHandlerHelper;
import net.neoforged.neoforge.items.ItemStackHandler;

public abstract class ItemSenderBE extends BaseMachineBE implements FilterableBE, RedstoneControlledBE, AreaAffectingBE, BaseFilterMachine {
    public static final int STORAGE_SLOTS = 9;

    public FilterData filterData = new FilterData();
    public RedstoneControlData redstoneControlData = new RedstoneControlData();
    public AreaAffectingData areaAffectingData;
    protected final ItemStackHandler itemHandler;
    private int transferRetryTicks;
    private int transferFailureBackoff;

    protected ItemSenderBE(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
        MACHINE_SLOTS = JDTEConfig.COMMON.senderStorageSlots.get();
        areaAffectingData = new AreaAffectingData(getBlockState().getValue(BlockStateProperties.FACING));
        // 设置默认半径为1，这样可以搜索相邻方块
        areaAffectingData.xRadius = 1;
        areaAffectingData.yRadius = 1;
        areaAffectingData.zRadius = 1;
        itemHandler = new ItemStackHandler(MACHINE_SLOTS) {
            @Override
            protected void onContentsChanged(int slot) {
                resetTransferBackoff();
                setChanged();
            }
        };
    }

    @Override
    public ItemStackHandler getMachineHandler() {
        return itemHandler;
    }

    @Override
    public AreaAffectingData getAreaAffectingData() {
        return areaAffectingData;
    }

    @Override
    public void setAreaSettings(double xRadius, double yRadius, double zRadius,
                                int xOffset, int yOffset, int zOffset, boolean renderArea) {
        AreaAffectingBE.super.setAreaSettings(
                xRadius, yRadius, zRadius, xOffset, yOffset, zOffset, renderArea);
        OverclockDirectTransferHelper.invalidate(this);
        resetTransferBackoff();
    }

    @Override
    public void tickServer() {
        super.tickServer();
        if (transferRetryTicks > 0) {
            transferRetryTicks--;
            return;
        }
        if (isActiveRedstone() && canRun()) {
            boolean moved = canRunTransfer() && (OverclockDirectTransferHelper.isEnabled(this)
                    ? OverclockDirectTransferHelper.transfer(this) > 0 : sendItems());
            if (moved) onTransferSuccess();
            updateTransferBackoff(moved);
        }
    }

    protected boolean sendItems() {
        if (!(level instanceof ServerLevel serverLevel)) return false;

        int itemsToSend = getItemsToSend();
        int sent = 0;

        for (BlockPos targetPos : OverclockDirectTransferHelper.getCachedItemPositions(
                serverLevel, this, this)) {
            if (sent >= itemsToSend) break;

            Direction preferredSide = getSideFacingMachine(targetPos);
            if (preferredSide != null) {
                sent += sendItemsToSide(serverLevel, targetPos, preferredSide, itemsToSend - sent);
            }
            for (Direction side : Direction.values()) {
                if (sent >= itemsToSend) break;
                if (side != preferredSide) {
                    sent += sendItemsToSide(serverLevel, targetPos, side, itemsToSend - sent);
                }
            }
            if (sent < itemsToSend) {
                sent += sendItemsToSide(serverLevel, targetPos, null, itemsToSend - sent);
            }
        }

        if (sent > 0) {
            setChanged();
            return true;
        }
        return false;
    }

    private int sendItemsToSide(ServerLevel serverLevel, BlockPos targetPos, Direction side, int limit) {
        IItemHandler targetHandler = serverLevel.getCapability(Capabilities.ItemHandler.BLOCK, targetPos, side);
        if (targetHandler == null) return 0;

        int sent = 0;
        for (int i = 0; i < itemHandler.getSlots() && sent < limit; i++) {
            ItemStack stack = itemHandler.getStackInSlot(i);
            if (stack.isEmpty()) continue;

            int canSend = Math.min(stack.getCount(), limit - sent);
            ItemStack toSend = stack.copyWithCount(canSend);
            ItemStack remaining = ItemHandlerHelper.insertItemStacked(targetHandler, toSend, false);
            int actuallySent = canSend - remaining.getCount();
            if (actuallySent > 0) {
                itemHandler.extractItem(i, actuallySent, false);
                sent += actuallySent;
            }
        }
        return sent;
    }

    private Direction getSideFacingMachine(BlockPos targetPos) {
        int dx = getBlockPos().getX() - targetPos.getX();
        int dy = getBlockPos().getY() - targetPos.getY();
        int dz = getBlockPos().getZ() - targetPos.getZ();
        int absX = Math.abs(dx);
        int absY = Math.abs(dy);
        int absZ = Math.abs(dz);

        if (absX == 0 && absY == 0 && absZ == 0) return null;
        if (absY >= absX && absY >= absZ) return dy > 0 ? Direction.UP : Direction.DOWN;
        if (absX >= absZ) return dx > 0 ? Direction.EAST : Direction.WEST;
        return dz > 0 ? Direction.SOUTH : Direction.NORTH;
    }

    protected int getItemsToSend() {
        if (UpgradeHelper.hasCreativeUpgrade(this)
                || UpgradeHelper.countUpgrades(this, UpgradeType.OVERCLOCK) > 0) {
            return JDTEConfig.COMMON.senderReceiverOverclockItemTransferRate.get();
        }
        return JDTEConfig.COMMON.senderReceiverItemTransferRate.get();
    }

    private void updateTransferBackoff(boolean moved) {
        if (moved) {
            transferFailureBackoff = 0;
            return;
        }
        int maximum = JDTEConfig.COMMON.transferFailureBackoffMax.get();
        transferFailureBackoff = transferFailureBackoff <= 0
                ? Math.min(JDTEConfig.COMMON.transferFailureBackoffStart.get(), maximum)
                : Math.min(maximum, transferFailureBackoff * 2);
        transferRetryTicks = transferFailureBackoff;
    }

    private void resetTransferBackoff() {
        transferRetryTicks = 0;
        transferFailureBackoff = 0;
    }

    protected boolean canRunTransfer() {
        return true;
    }

    protected void onTransferSuccess() {
    }

    public ItemStackHandler getItemHandler() {
        return itemHandler;
    }

    @Override
    public FilterBasicHandler getFilterHandler() {
        return getData(Registration.HANDLER_BASIC_FILTER);
    }

    @Override
    public FilterData getFilterData() {
        return filterData;
    }

    @Override
    public RedstoneControlData getRedstoneControlData() {
        return redstoneControlData;
    }

    @Override
    public BlockEntity getBlockEntity() {
        return this;
    }

    @Override
    public void saveAdditional(CompoundTag tag, HolderLookup.Provider provider) {
        super.saveAdditional(tag, provider);
        tag.put("inventory", itemHandler.serializeNBT(provider));
        saveAreaSettings(tag);
    }

    @Override
    public void loadAdditional(CompoundTag tag, HolderLookup.Provider provider) {
        super.loadAdditional(tag, provider);
        if (tag.contains("inventory")) {
            var saved = tag.getCompound("inventory");
            itemHandler.deserializeNBT(provider, saved);
            if (level == null || !level.isClientSide()) {
                int size = MachineInventoryLayout.retainedSlots(itemHandler, 0, itemHandler.getSlots(),
                        JDTEConfig.COMMON.senderStorageSlots.get());
                if (size != itemHandler.getSlots()) {
                    var resized = saved.copy();
                    resized.putInt("Size", size);
                    itemHandler.deserializeNBT(provider, resized);
                }
            }
            MACHINE_SLOTS = itemHandler.getSlots();
        }
        loadAreaSettings(tag);
        areaAffectingData.area = null;
        OverclockDirectTransferHelper.invalidate(this);
    }
}
