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

public abstract class ItemReceiverBE extends BaseMachineBE implements FilterableBE, RedstoneControlledBE, AreaAffectingBE, BaseFilterMachine {
    public static final int STORAGE_SLOTS = 9;

    public FilterData filterData = new FilterData();
    public RedstoneControlData redstoneControlData = new RedstoneControlData();
    public AreaAffectingData areaAffectingData;
    protected final ItemStackHandler itemHandler;
    private int transferRetryTicks;
    private int transferFailureBackoff;
    private int incomingFilterFingerprint;
    private boolean incomingFilterFingerprintInitialized;

    protected ItemReceiverBE(BlockEntityType<?> type, BlockPos pos, BlockState state) {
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
                    ? OverclockDirectTransferHelper.transfer(this) > 0 : receiveItems());
            if (moved) onTransferSuccess();
            updateTransferBackoff(moved);
        }
    }

    protected boolean receiveItems() {
        if (!(level instanceof ServerLevel serverLevel)) return false;

        refreshIncomingFilterCache();
        int itemsToReceive = getItemsToReceive();
        int received = 0;

        for (BlockPos sourcePos : OverclockDirectTransferHelper.getCachedItemPositions(
                serverLevel, this, this)) {
            if (received >= itemsToReceive) break;

            Direction preferredSide = getSideFacingMachine(sourcePos);
            if (preferredSide != null) {
                received += receiveItemsFromSide(serverLevel, sourcePos, preferredSide, itemsToReceive - received);
            }
            for (Direction side : Direction.values()) {
                if (received >= itemsToReceive) break;
                if (side != preferredSide) {
                    received += receiveItemsFromSide(serverLevel, sourcePos, side, itemsToReceive - received);
                }
            }
            if (received < itemsToReceive) {
                received += receiveItemsFromSide(serverLevel, sourcePos, null, itemsToReceive - received);
            }
        }

        if (received > 0) {
            setChanged();
            return true;
        }
        return false;
    }

    private int receiveItemsFromSide(ServerLevel serverLevel, BlockPos sourcePos, Direction side, int limit) {
        IItemHandler sourceHandler = serverLevel.getCapability(Capabilities.ItemHandler.BLOCK, sourcePos, side);
        if (sourceHandler == null) return 0;

        int received = 0;
        for (int i = 0; i < sourceHandler.getSlots() && received < limit; i++) {
            ItemStack simulated = sourceHandler.extractItem(i, limit - received, true);
            if (simulated.isEmpty()) continue;
            if (!isStackValidFilter(simulated)) continue;

            ItemStack remainder = ItemHandlerHelper.insertItemStacked(itemHandler, simulated, true);
            int accepted = simulated.getCount() - remainder.getCount();
            if (accepted <= 0) continue;

            ItemStack extracted = sourceHandler.extractItem(i, accepted, false);
            if (extracted.isEmpty()) continue;

            ItemStack notInserted = ItemHandlerHelper.insertItemStacked(itemHandler, extracted, false);
            int actuallyReceived = extracted.getCount() - notInserted.getCount();
            received += actuallyReceived;
            if (!notInserted.isEmpty()) {
                sourceHandler.insertItem(i, notInserted, false);
            }
        }
        return received;
    }

    private Direction getSideFacingMachine(BlockPos sourcePos) {
        int dx = getBlockPos().getX() - sourcePos.getX();
        int dy = getBlockPos().getY() - sourcePos.getY();
        int dz = getBlockPos().getZ() - sourcePos.getZ();
        int absX = Math.abs(dx);
        int absY = Math.abs(dy);
        int absZ = Math.abs(dz);

        if (absX == 0 && absY == 0 && absZ == 0) return null;
        if (absY >= absX && absY >= absZ) return dy > 0 ? Direction.UP : Direction.DOWN;
        if (absX >= absZ) return dx > 0 ? Direction.EAST : Direction.WEST;
        return dz > 0 ? Direction.SOUTH : Direction.NORTH;
    }

    protected int getItemsToReceive() {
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

    /**
     * Checks an item against the receiver's filter before a direct-transfer path pulls it.
     * The vanilla JDT filter cache does not know when a filter slot changes, so refresh its
     * cache fingerprint before asking the shared filter implementation for the result.
     */
    public boolean allowsIncomingItem(ItemStack stack) {
        refreshIncomingFilterCache();
        return isStackValidFilter(stack);
    }

    protected void onTransferSuccess() {
    }

    private void refreshIncomingFilterCache() {
        FilterBasicHandler handler = getFilterHandler();
        if (handler == null) return;

        int fingerprint = filterData.hashCode();
        int baseFilterSlots = UpgradeHelper.getBaseFilterSlots(handler);
        int activeFilterSlots = Math.min(
                UpgradeHelper.getActiveFilterSlots(this, baseFilterSlots), handler.getSlots());
        for (int slot = 0; slot < activeFilterSlots; slot++) {
            fingerprint = 31 * fingerprint
                    + ItemStack.hashItemAndComponents(handler.getStackInSlot(slot));
        }
        if (!incomingFilterFingerprintInitialized || incomingFilterFingerprint != fingerprint) {
            filterData.filterCache.clear();
            incomingFilterFingerprint = fingerprint;
            incomingFilterFingerprintInitialized = true;
        }
    }

    @Override
    public void setFilterSettings(FilterData settings) {
        FilterableBE.super.setFilterSettings(settings);
        filterData.filterCache.clear();
        incomingFilterFingerprintInitialized = false;
    }

    public ItemStackHandler getItemHandler() {
        return itemHandler;
    }

    @Override
    public FilterBasicHandler getFilterHandler() {
        return getData(Registration.HANDLER_BASIC_FILTER);
    }

    /**
     * 黑名单兜底：JDT 的黑名单匹配在 compareNBT 开启时按完整组件比对，某些模组
     * 机器（如深度怪物学习的模拟室）的数据模型组件会随使用持续变化，过滤器里
     * 存放的副本永远无法与之匹配，导致黑名单形同虚设。这里在黑名单模式下于标准
     * 检查放行之后追加一次按物品类型的宽松比对——过滤器中存在同物品条目即拒绝。
     * 白名单语义保持 JDT 原样（不放宽，避免抽到未明确允许的变体）。
     */
    @Override
    public boolean isStackValidFilter(ItemStack testStack) {
        if (filterData.allowlist) {
            return FilterableBE.super.isStackValidFilter(testStack);
        }
        if (!FilterableBE.super.isStackValidFilter(testStack)) {
            return false;
        }
        FilterBasicHandler filter = getFilterHandler();
        for (int i = 0; i < filter.getSlots(); i++) {
            ItemStack entry = filter.getStackInSlot(i);
            if (!entry.isEmpty() && entry.getItem() == testStack.getItem()) {
                return false;
            }
        }
        return true;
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
        filterData.filterCache.clear();
        incomingFilterFingerprintInitialized = false;
        OverclockDirectTransferHelper.invalidate(this);
    }
}
